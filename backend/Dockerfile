# Multi-stage lean JVM production image for La Passion 2.0 Quarkus API (Virtual Threads)
FROM eclipse-temurin:21-jdk AS builder
WORKDIR /build

COPY mvnw ./
COPY .mvn .mvn
COPY pom.xml ./
COPY lp-domain/pom.xml lp-domain/
COPY lp-engine-api/pom.xml lp-engine-api/
COPY lp-engine-baseline/pom.xml lp-engine-baseline/
COPY lp-engine-smile/pom.xml lp-engine-smile/
COPY lp-persistence/pom.xml lp-persistence/
COPY lp-api/pom.xml lp-api/
COPY lp-simulator/pom.xml lp-simulator/

RUN chmod +x mvnw && ./mvnw --batch-mode -pl lp-api -am dependency:go-offline

COPY lp-domain/src lp-domain/src
COPY lp-engine-api/src lp-engine-api/src
COPY lp-engine-baseline/src lp-engine-baseline/src
COPY lp-engine-smile/src lp-engine-smile/src
COPY lp-persistence/src lp-persistence/src
COPY lp-api/src lp-api/src

RUN ./mvnw --batch-mode -pl lp-api -am package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S lapassion && adduser -S lapassion -G lapassion \
    && chown -R lapassion:lapassion /app

COPY --from=builder --chown=lapassion:lapassion /build/lp-api/target/quarkus-app/lib/ /app/lib/
COPY --from=builder --chown=lapassion:lapassion /build/lp-api/target/quarkus-app/*.jar /app/
COPY --from=builder --chown=lapassion:lapassion /build/lp-api/target/quarkus-app/app/ /app/app/
COPY --from=builder --chown=lapassion:lapassion /build/lp-api/target/quarkus-app/quarkus/ /app/quarkus/

USER lapassion
EXPOSE 8080

ENV JAVA_OPTS="-XX:+UseSerialGC -Xms48m -Xmx160m -XX:MaxMetaspaceSize=96m -Djava.util.logging.manager=org.jboss.logmanager.LogManager -Dquarkus.http.host=0.0.0.0"

HEALTHCHECK --interval=5s --timeout=3s --start-period=15s --retries=12 \
    CMD wget -qO- http://127.0.0.1:8080/readyz >/dev/null 2>&1 || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/quarkus-run.jar"]
