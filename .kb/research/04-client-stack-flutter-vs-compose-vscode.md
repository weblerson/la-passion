# Client Stack Evaluation — Flutter vs. Kotlin Compose Multiplatform in VS Code (2026)

**Category:** Research  
**Date:** 2026-12-09  
**Decision Context:** Selecting the client UI stack for **La Passion 2.0** to deliver **both**:
1. An **easy-to-demonstrate & testable PWA** (interactive mobility demo + time-travel clock & cluster inspector), AND
2. A **cross-platform native mobile app** (Android + iOS) with **no React and no JavaScript**,
developed primarily inside **Visual Studio Code (VS Code)** inside the monorepo.

---

## 1. Clarification: Jetpack Compose vs. Compose Multiplatform

- **Jetpack Compose** alone is **Android-only** (it does not compile to iOS or Web).
- To build a **cross-platform** app in Kotlin with Compose UI, the stack is **Kotlin Multiplatform (KMP) + Compose Multiplatform (CMP)** targeting Android, iOS, Desktop, and Web (Kotlin/Wasm).
- Therefore, the fair cross-platform comparison is **Flutter (Dart)** vs. **Compose Multiplatform / KMP (Kotlin)**—specifically evaluated through the lens of **VS Code productivity** and **PWA + Mobile delivery**.

---

## 2. Head-to-Head Comparison in VS Code

| Dimension | **Flutter (Dart)** | **Compose Multiplatform / KMP (Kotlin)** |
| :--- | :--- | :--- |
| **VS Code Official Support** | **Tier-1 / Gold Standard** (`Dart-Code.flutter` + `Dart-Code.dart-code`). Built and maintained specifically with VS Code as a primary IDE. | **Alpha / Secondary.** JetBrains' official Kotlin VS Code extension is Alpha; IntelliJ IDEA and Android Studio remain the real first-class IDEs. |
| **Setup & Onboarding (`M0`)** | **Seamless:** Install extensions, run `flutter doctor`, press `F5`. Zero Gradle multiplatform boilerplate. | **High Friction in VS Code:** No KMP project wizards or preflight checks; manual multi-target `build.gradle.kts` (`commonMain`, `androidMain`, `iosMain`, `wasmJsMain`) troubleshooting. |
| **Hot Reload in VS Code** | **Industry Best:** Stateful Hot Reload via `Ctrl+S` in `< 500 ms` across Android, iOS, and Web while preserving full widget & state trees. | **Fragmented in VS Code:** JetBrains' *Compose Hot Reload* works well on Desktop JVM and inside IntelliJ/Android Studio, but wiring reliable mobile hot reload purely from VS Code requires manual Gradle plugin setup and is less fluid. |
| **UI Preview & Visual Debugging** | **Outstanding:** Embedded **Dart DevTools**, live **Widget Inspector**, layout explorer, frame profiler, and network inspector directly inside VS Code. | **Severely Limited in VS Code:** No native `@Preview` rendering in VS Code; layout debugging requires falling back to Android Studio Layout Inspector or Xcode View Hierarchy. |
| **Refactoring & Indexing** | Fast Dart Analyzer LSP; instant "Wrap with Widget", "Extract Widget", safe renames. | Heavy Gradle/Kotlin multiplatform indexing; `expect`/`actual` navigation and cross-target refactoring frequently degrade in VS Code. |
| **Cross-Platform Mobile Performance** | **Native ARM machine code** via Impeller rendering engine (60–120 FPS, zero JS bridge, zero React). | **Native Android (ART) + Kotlin/Native (iOS)** via Skiko/Skia (60–120 FPS, zero JS). |
| **Single-Codebase PWA Synergy** | **Production-Ready:** `flutter build web --wasm` compiles Dart to **WasmGC + `skwasm`** (with automatic JS fallback for iOS WebKit browsers) + built-in PWA `manifest.json` & Service Worker! | **Early / Maturing:** Compose for Web uses Kotlin/Wasm (`wasmJs`), which has narrower browser fallback maturity (especially on iOS Safari) and steeper configuration. |

---

## 3. Single-Codebase PWA + Mobile Advantage (Flutter)

A standout architectural insight for La Passion 2.0 is that **Flutter lets one single Dart codebase inside the monorepo (`apps/client/`) serve BOTH client deliverables**:

1. **Interactive Demo PWA (Web / Desktop / Mobile Browser):**
   - Built with `flutter build web --wasm` (WasmGC + automatic fallback).
   - Serves an Uber-like mobility interface + a live **"Time-Travel & Context Simulator"** panel (change simulated hour/day-of-week, switch user personas, inspect real-time cluster scores from `/v1/recommendations/query`).
   - During the extension project presentation, anyone in the audience can scan a QR code and test the live PWA immediately without installing an APK!
2. **Cross-Platform Native Mobile App (Android & iOS):**
   - Compiles the exact same UI, state management, and generated OpenAPI client to native Android (`.apk`/`.aab`) and iOS binaries—**zero React, zero JavaScript written**, sharing **90–95%+** of the codebase.

### Important Flutter Web / PWA Caveats (and Why They Are Manageable Here)
1. **No SEO (Canvas Rendering):** `skwasm`/CanvasKit renders to `<canvas>` rather than semantic HTML DOM. *Impact for La Passion:* **Negligible**—the PWA is an interactive showcase app/dashboard, not a public content site indexed by search engines.
2. **iOS Safari Wasm Fallback:** Because Apple restricts iOS browsers to WebKit, Flutter's `--wasm` build automatically falls back to its compiled JS bundle on iOS browsers. Always verify the PWA on an iOS browser or simulator, while Android/desktop Chromium & Firefox run full WasmGC.
3. **Modern Web Interop Only:** Never depend on legacy `dart:html` packages; strictly use Wasm-compatible packages (`package:web`, modern `http`/`dio`, `geolocator`, `flutter_map`).
4. **COOP/COEP Headers (Optional Boost):** Serving `Cross-Origin-Opener-Policy: same-origin` and `Cross-Origin-Embedder-Policy: require-corp` unlocks multithreaded `skwasm` rendering on the static web host (Nginx/Cloudflare/GitHub Pages fallback runs single-threaded gracefully).

---

## 4. Recommendation

**Choose Flutter (Dart)** as the unified client stack for **La Passion 2.0** (`apps/client/` in the monorepo):
- **Uncontested winner for VS Code development** (Hot Reload, Dart DevTools, Widget Inspector, zero JetBrains IDE lock-in).
- **100% compliant with "No React and No JavaScript"** for authoring (pure strongly-typed Dart, compiling to native ARM on mobile and WasmGC on Web).
- **Eliminates double maintenance** by delivering both the **demonstration PWA** and the **cross-platform native mobile app** from a single shared codebase against the Quarkus OpenAPI `/v1` contract.

*(Compose Multiplatform would only become competitive if the team explicitly migrated from VS Code to IntelliJ IDEA / Android Studio as the primary IDE.)*

---

## 5. References
- Flutter WebAssembly (Wasm) & PWA Documentation: `https://docs.flutter.dev/platform-integration/web/wasm`
- Dart-Code VS Code Extension Suite: `https://dartcode.org/`
- JetBrains Official Kotlin Extension for VS Code (Alpha announcement & KMP IDE guidance): `https://kotlinlang.org/docs/multiplatform.html`
- JetBrains Compose Hot Reload Overview: `https://github.com/JetBrains/compose-hot-reload`
