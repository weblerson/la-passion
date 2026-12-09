package io.lapassion.simulator;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.EventType;
import io.lapassion.domain.GeoPoint;
import io.lapassion.domain.RequestContext;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Deterministic synthetic routine generator modeling realistic Manaus mobility commuters,
 * midnight-crossing night-shift workers, multi-vertical food delivery users, and habit-drift cohorts.
 */
public final class RoutineSimulator {

    public enum PersonaType {
        MANA_COMMUTER,
        NIGHT_SHIFT,
        FOOD_DELIVERY,
        HABIT_DRIFT
    }

    public record SimulatedUser(
            String externalUserId,
            PersonaType persona,
            String timezone,
            List<BehavioralEvent> chronologicalEvents) {}

    public record SimulatedDataset(
            UUID tenantId,
            long seed,
            int weeks,
            Map<UUID, CatalogItem> catalogById,
            List<CatalogItem> catalogItems,
            List<SimulatedUser> users) {}

    private static final String TZ_MANAUS = "America/Manaus";
    private static final ZoneId ZONE_MANAUS = ZoneId.of(TZ_MANAUS);
    private static final LocalDate START_DATE = LocalDate.of(2026, 9, 1);

    private RoutineSimulator() {}

    public static SimulatedDataset generate(long seed, int weeks) {
        return generate(seed, weeks, 5);
    }

    public static SimulatedDataset generate(long seed, int weeks, int usersPerPersona) {
        Random rng = new Random(seed);
        UUID tenantId = UUID.nameUUIDFromBytes(("la-passion-sim-" + seed).getBytes());

        CatalogItem fmm = item(tenantId, "fmm", "Fundacao Matias Machline", "education", -3.13421, -59.97942);
        CatalogItem ufam = item(tenantId, "ufam", "UFAM Setor Norte", "education", -3.08941, -59.96452);
        CatalogItem gym = item(tenantId, "gym", "Academia Vieiralves", "fitness", -3.10450, -60.01790);
        CatalogItem studio5 = item(tenantId, "studio5", "Studio 5 Shopping", "shopping", -3.12801, -59.98255);
        CatalogItem pontaNegra = item(tenantId, "ponta-negra", "Praia da Ponta Negra", "leisure", -3.06639, -60.10514);
        CatalogItem hospital = item(tenantId, "h28", "Hospital 28 de Agosto", "healthcare", -3.10610, -60.01120);
        CatalogItem homeNorth = item(tenantId, "home-n", "Residencia Parque 10", "home", -3.08250, -60.00850);
        CatalogItem saladBowl = item(tenantId, "bowl", "Manaus Poke & Bowl", "food_lunch", -3.11200, -60.02050);
        CatalogItem pizzaNight = item(tenantId, "pizza", "Pizzaria Ponta Negra", "food_dinner", -3.07100, -60.09500);
        CatalogItem oldOffice = item(tenantId, "office-old", "Escritorio Centro", "work", -3.13190, -60.02180);
        CatalogItem newOffice = item(tenantId, "office-new", "Hub Inovacao Aleixo", "work", -3.08910, -59.99240);

        List<CatalogItem> catalog = List.of(
                fmm, ufam, gym, studio5, pontaNegra, hospital, homeNorth, saladBowl, pizzaNight, oldOffice, newOffice);
        Map<UUID, CatalogItem> catalogById = new LinkedHashMap<>();
        for (CatalogItem ci : catalog) {
            catalogById.put(ci.itemId(), ci);
        }

        List<SimulatedUser> users = new ArrayList<>();
        int totalDays = weeks * 7;

        for (int u = 1; u <= usersPerPersona; u++) {
            // 1. Manaus Commuter
            List<BehavioralEvent> commuterEvents = new ArrayList<>();
            CatalogItem campus = (u % 2 == 0) ? ufam : fmm;
            for (int d = 0; d < totalDays; d++) {
                LocalDate date = START_DATE.plusDays(d);
                int dow = date.getDayOfWeek().getValue();
                if (dow <= 5) {
                    commuterEvents.add(noisyEvent(rng, tenantId, "commuter-" + u, EventType.DESTINATION_SELECTED,
                            campus.itemId(), date, LocalTime.of(7, 30), 22, homeNorth.location(), 60.0, 1.5));
                    if (d % 2 == 0) {
                        commuterEvents.add(noisyEvent(rng, tenantId, "commuter-" + u, EventType.DESTINATION_SELECTED,
                                gym.itemId(), date, LocalTime.of(18, 30), 25, campus.location(), 60.0, 1.2));
                    }
                    if (rng.nextDouble() < 0.05) {
                        commuterEvents.add(noisyEvent(rng, tenantId, "commuter-" + u, EventType.DESTINATION_SELECTED,
                                hospital.itemId(), date, LocalTime.of(14, 15), 40, homeNorth.location(), 100.0, 1.0));
                    }
                } else {
                    CatalogItem weekendTarget = (dow == 6) ? pontaNegra : studio5;
                    commuterEvents.add(noisyEvent(rng, tenantId, "commuter-" + u, EventType.DESTINATION_SELECTED,
                            weekendTarget.itemId(), date, LocalTime.of(19, 45), 30, homeNorth.location(), 60.0, 1.4));
                }
            }
            users.add(finalizeUser("commuter-" + u, PersonaType.MANA_COMMUTER, commuterEvents));

            // 2. Night-Shift Healthcare Worker (crosses midnight 23:55 <-> 00:10)
            List<BehavioralEvent> nightEvents = new ArrayList<>();
            for (int d = 0; d < totalDays; d++) {
                LocalDate date = START_DATE.plusDays(d);
                int dow = date.getDayOfWeek().getValue();
                if (dow == 1 || dow == 3 || dow == 5 || dow == 6) {
                    int minuteOffset = rng.nextInt(31) - 10; // spans 23:50 to 00:20
                    ZonedDateTime shiftBase = ZonedDateTime.of(date, LocalTime.of(23, 55), ZONE_MANAUS).plusMinutes(minuteOffset);
                    nightEvents.add(eventAtInstant(rng, tenantId, "nightshift-" + u, EventType.DESTINATION_SELECTED,
                            hospital.itemId(), shiftBase.toInstant(), homeNorth.location(), 50.0, 1.6));
                    nightEvents.add(noisyEvent(rng, tenantId, "nightshift-" + u, EventType.TRIP_COMPLETED,
                            homeNorth.itemId(), date.plusDays(1), LocalTime.of(7, 15), 20, hospital.location(), 50.0, 1.3));
                }
            }
            users.add(finalizeUser("nightshift-" + u, PersonaType.NIGHT_SHIFT, nightEvents));

            // 3. Multi-Vertical Food Delivery User
            List<BehavioralEvent> foodEvents = new ArrayList<>();
            for (int d = 0; d < totalDays; d++) {
                LocalDate date = START_DATE.plusDays(d);
                int dow = date.getDayOfWeek().getValue();
                if (dow <= 5) {
                    foodEvents.add(noisyEvent(rng, tenantId, "foodie-" + u, EventType.ITEM_PURCHASED,
                            saladBowl.itemId(), date, LocalTime.of(12, 15), 25, oldOffice.location(), 40.0, 1.4));
                }
                if (dow >= 5) {
                    foodEvents.add(noisyEvent(rng, tenantId, "foodie-" + u, EventType.ITEM_PURCHASED,
                            pizzaNight.itemId(), date, LocalTime.of(20, 45), 30, homeNorth.location(), 40.0, 1.5));
                }
            }
            users.add(finalizeUser("foodie-" + u, PersonaType.FOOD_DELIVERY, foodEvents));

            // 4. Habit-Drift User (workplace shifts after week 5)
            List<BehavioralEvent> driftEvents = new ArrayList<>();
            int pivotDay = (weeks * 7 * 5) / 8;
            for (int d = 0; d < totalDays; d++) {
                LocalDate date = START_DATE.plusDays(d);
                int dow = date.getDayOfWeek().getValue();
                if (dow <= 5) {
                    CatalogItem office = d < pivotDay ? oldOffice : newOffice;
                    driftEvents.add(noisyEvent(rng, tenantId, "drift-" + u, EventType.DESTINATION_SELECTED,
                            office.itemId(), date, LocalTime.of(8, 15), 20, homeNorth.location(), 55.0, 1.5));
                    driftEvents.add(noisyEvent(rng, tenantId, "drift-" + u, EventType.DESTINATION_SELECTED,
                            homeNorth.itemId(), date, LocalTime.of(17, 45), 25, office.location(), 55.0, 1.2));
                }
            }
            users.add(finalizeUser("drift-" + u, PersonaType.HABIT_DRIFT, driftEvents));
        }

        return new SimulatedDataset(tenantId, seed, weeks, catalogById, catalog, List.copyOf(users));
    }

    private static SimulatedUser finalizeUser(
            String userId, PersonaType persona, List<BehavioralEvent> events) {
        List<BehavioralEvent> sorted = events.stream()
                .sorted(Comparator.comparing(e -> e.context().occurredAt()))
                .toList();
        return new SimulatedUser(userId, persona, TZ_MANAUS, sorted);
    }

    private static CatalogItem item(
            UUID tenantId, String slug, String name, String category, double lat, double lon) {
        return new CatalogItem(
                UUID.nameUUIDFromBytes((tenantId + ":" + slug).getBytes()),
                tenantId,
                slug,
                name,
                category,
                category,
                new GeoPoint(lat, lon),
                Map.of("simulated", true));
    }

    private static BehavioralEvent noisyEvent(
            Random rng,
            UUID tenantId,
            String userId,
            EventType type,
            UUID itemId,
            LocalDate date,
            LocalTime baseTime,
            int clockJitterMinutes,
            GeoPoint baseOrigin,
            double gpsJitterMeters,
            double weight) {
        int deltaMin = rng.nextInt(clockJitterMinutes * 2 + 1) - clockJitterMinutes;
        Instant occurredAt = ZonedDateTime.of(date, baseTime, ZONE_MANAUS).plusMinutes(deltaMin).toInstant();
        return eventAtInstant(rng, tenantId, userId, type, itemId, occurredAt, baseOrigin, gpsJitterMeters, weight);
    }

    private static BehavioralEvent eventAtInstant(
            Random rng,
            UUID tenantId,
            String userId,
            EventType type,
            UUID itemId,
            Instant occurredAt,
            GeoPoint baseOrigin,
            double gpsJitterMeters,
            double weight) {
        GeoPoint origin = jitterCoord(rng, baseOrigin, gpsJitterMeters);
        UUID eventId = new UUID(rng.nextLong(), rng.nextLong());
        return new BehavioralEvent(
                eventId,
                tenantId,
                userId,
                "sim-" + eventId,
                type,
                itemId,
                new RequestContext(occurredAt, TZ_MANAUS, null, origin, "sim", null),
                weight);
    }

    private static GeoPoint jitterCoord(Random rng, GeoPoint base, double maxMeters) {
        if (base == null || maxMeters <= 0.0) {
            return base;
        }
        double metersLat = (rng.nextDouble() * 2.0 - 1.0) * maxMeters;
        double metersLon = (rng.nextDouble() * 2.0 - 1.0) * maxMeters;
        double dLat = metersLat / 111_320.0;
        double dLon = metersLon / (111_320.0 * Math.cos(Math.toRadians(base.lat())));
        return new GeoPoint(base.lat() + dLat, base.lon() + dLon);
    }
}
