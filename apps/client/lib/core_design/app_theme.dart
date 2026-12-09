import 'package:material_ui/material_ui.dart';

/// Shared visual tokens for the La Passion 2.0 adaptive Mobile + PWA shell.
class LaPassionTheme {
  const LaPassionTheme._();

  static ThemeData dark() {
    return ThemeData(
      brightness: Brightness.dark,
      colorScheme: const ColorScheme.dark(
        primary: Color(0xFF3B82F6),
        secondary: Color(0xFF22C55E),
        surface: Color(0xFF1E293B),
      ),
      scaffoldBackgroundColor: const Color(0xFF0F172A),
      useMaterial3: true,
    );
  }
}
