import 'package:geolocator/geolocator.dart';

import 'dtos.dart';

/// How the active origin coordinates were obtained.
enum LocationSource {
  demoOverride,
  deviceGps,
  manualFallback,
}

/// Permission state observed when querying device GPS.
enum LocationPermissionState {
  demoSimulated,
  granted,
  denied,
  serviceDisabled,
  error,
}

/// Result returned by LocationContextPort.
class LocationResolution {
  const LocationResolution({
    required this.origin,
    required this.source,
    required this.permissionState,
    this.statusDetail,
  });

  final GeoPointDto origin;
  final LocationSource source;
  final LocationPermissionState permissionState;
  final String? statusDetail;
}

/// Abstract port isolating device GPS plugins from Time-Travel simulator and Wasm builds.
abstract interface class LocationContextPort {
  Future<LocationResolution> resolveOrigin({
    required GeoPointDto demoFallback,
    required bool demoOverrideActive,
  });
}

/// Cross-platform geolocator adapter (Android, iOS, and Web Wasm-safe) with graceful fallback.
class GeolocatorLocationAdapter implements LocationContextPort {
  const GeolocatorLocationAdapter();

  @override
  Future<LocationResolution> resolveOrigin({
    required GeoPointDto demoFallback,
    required bool demoOverrideActive,
  }) async {
    if (demoOverrideActive) {
      return LocationResolution(
        origin: demoFallback,
        source: LocationSource.demoOverride,
        permissionState: LocationPermissionState.demoSimulated,
      );
    }

    try {
      final bool enabled = await Geolocator.isLocationServiceEnabled();
      if (!enabled) {
        return LocationResolution(
          origin: demoFallback,
          source: LocationSource.manualFallback,
          permissionState: LocationPermissionState.serviceDisabled,
          statusDetail: 'Location services disabled; using manual origin pin.',
        );
      }

      LocationPermission permission = await Geolocator.checkPermission();
      if (permission == LocationPermission.denied) {
        permission = await Geolocator.requestPermission();
      }
      if (permission == LocationPermission.denied ||
          permission == LocationPermission.deniedForever) {
        return LocationResolution(
          origin: demoFallback,
          source: LocationSource.manualFallback,
          permissionState: LocationPermissionState.denied,
          statusDetail: 'Location permission denied; using manual origin pin.',
        );
      }

      final Position position = await Geolocator.getCurrentPosition(
        locationSettings: const LocationSettings(
          accuracy: LocationAccuracy.medium,
          timeLimit: Duration(seconds: 6),
        ),
      );
      return LocationResolution(
        origin: GeoPointDto(lat: position.latitude, lon: position.longitude),
        source: LocationSource.deviceGps,
        permissionState: LocationPermissionState.granted,
      );
    } catch (err) {
      return LocationResolution(
        origin: demoFallback,
        source: LocationSource.manualFallback,
        permissionState: LocationPermissionState.error,
        statusDetail: err.toString(),
      );
    }
  }
}

/// Deterministic test double for headless widget and contract tests.
class StubLocationContextPort implements LocationContextPort {
  StubLocationContextPort({required this.simulatedDeviceGps});

  final GeoPointDto simulatedDeviceGps;

  @override
  Future<LocationResolution> resolveOrigin({
    required GeoPointDto demoFallback,
    required bool demoOverrideActive,
  }) async {
    if (demoOverrideActive) {
      return LocationResolution(
        origin: demoFallback,
        source: LocationSource.demoOverride,
        permissionState: LocationPermissionState.demoSimulated,
      );
    }
    return LocationResolution(
      origin: simulatedDeviceGps,
      source: LocationSource.deviceGps,
      permissionState: LocationPermissionState.granted,
    );
  }
}
