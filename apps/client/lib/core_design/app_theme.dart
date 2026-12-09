import 'package:material_ui/material_ui.dart';

/// Shared adaptive design tokens (Dark Mobility + High-Contrast Light) for La Passion 2.0.
class LaPassionTheme {
  const LaPassionTheme._();

  static const Color primaryBlue = Color(0xFF3B82F6);
  static const Color primaryBlueDark = Color(0xFF1D4ED8);
  static const Color emerald = Color(0xFF10B981);
  static const Color amber = Color(0xFFF59E0B);
  static const Color slate = Color(0xFF64748B);

  static ThemeData dark() {
    const ColorScheme scheme = ColorScheme.dark(
      primary: primaryBlue,
      onPrimary: Colors.white,
      secondary: emerald,
      onSecondary: Colors.black,
      surface: Color(0xFF131C31),
      onSurface: Color(0xFFF1F5F9),
      surfaceContainerHighest: Color(0xFF1E293B),
      outline: Color(0xFF334155),
    );
    return ThemeData(
      brightness: Brightness.dark,
      colorScheme: scheme,
      scaffoldBackgroundColor: const Color(0xFF0B1220),
      cardTheme: CardThemeData(
        color: const Color(0xFF131C31),
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(16),
          side: const BorderSide(color: Color(0xFF24324D)),
        ),
      ),
      appBarTheme: const AppBarTheme(
        backgroundColor: Color(0xFF0B1220),
        foregroundColor: Color(0xFFF1F5F9),
        elevation: 0,
      ),
      useMaterial3: true,
    );
  }

  static ThemeData light() {
    const ColorScheme scheme = ColorScheme.light(
      primary: primaryBlueDark,
      onPrimary: Colors.white,
      secondary: Color(0xFF059669),
      onSecondary: Colors.white,
      surface: Colors.white,
      onSurface: Color(0xFF0F172A),
      surfaceContainerHighest: Color(0xFFE2E8F0),
      outline: Color(0xFFCBD5E1),
    );
    return ThemeData(
      brightness: Brightness.light,
      colorScheme: scheme,
      scaffoldBackgroundColor: const Color(0xFFF1F5F9),
      cardTheme: CardThemeData(
        color: Colors.white,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(16),
          side: const BorderSide(color: Color(0xFFE2E8F0)),
        ),
      ),
      appBarTheme: const AppBarTheme(
        backgroundColor: Colors.white,
        foregroundColor: Color(0xFF0F172A),
        elevation: 0,
      ),
      useMaterial3: true,
    );
  }

  static Color confidenceColor(String confidence) {
    return switch (confidence.toLowerCase()) {
      'high' => emerald,
      'medium' => amber,
      _ => slate,
    };
  }
}
