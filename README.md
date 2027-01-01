# DominoRivalsDZ

Native Android Algerian domino project built with Kotlin, Jetpack Compose and OpenGL ES 2.0.

## Current development branch

Work is being done on `feature/game-engine-and-apk`. The `main` branch is intentionally left unchanged.

### Implemented in this branch
- Android-native application (no WebView).
- Double-Six set and four seats, seven tiles per seat.
- Partnership model: seats 1 and 3 are teammates; seats 2 and 4 are the opposing team.
- Turn validation, legal end matching, left/right placement and hidden opponent hands in the UI.
- Heuristic computer moves that balance pip shedding, immediate scoring and follow-up mobility.
- Synthesized «جر» scrape and double-tap «قرقبة» placement effects.
- Pass handling and blocked-round detection after four consecutive passes.
- Team score tracking and configurable 100 / 150 / 200 point match targets.
- 0-0 finish bonus (+50) and 6-6 finish bonus (+100).
- Per-move exposed-end scoring for All Fives and All Threes.
- Procedural 3D table and domino geometry through OpenGL ES 2.0; drag to rotate the camera.
- GitHub Actions workflow for unit tests and a debug APK artifact.

### Known work still required
This is an active prototype, not a finished commercial game. The following must not be treated as complete yet:
- Cross needs a true four-arm/spinner board and its own placement validation.
- Kozel needs its exact agreed scoring/round rules.
- The special local rules «قرقبة» and any variant-specific «بلعة» details need their exact agreed definitions before they can be encoded safely.
- The current renderer uses procedural geometry, not production GLB/Filament assets, realistic physics or full placement animations.
- Online matchmaking, Bluetooth/Wi-Fi multiplayer, reconnect handling and secure authoritative networking are not implemented.
- AI is a lightweight heuristic, not full partnership strategy or hidden-hand inference.
- Authentic recorded Algerian sound effects and physical-device audio calibration remain outstanding.
- Device testing and a successful CI build are required before calling the APK release-ready.

## Build

GitHub Actions runs on pushes to `main` and `feature/**`, pull requests to `main`, and manual dispatch. It runs:

```bash
gradle :core-engine:testDebugUnitTest
gradle :app:assembleDebug
```

The generated debug APK is uploaded as the `DominoRivalsDZ-debug-apk` workflow artifact when the build succeeds.

## Project modules
- `:app`: Android application and OpenGL table renderer.
- `:core-engine`: deterministic game/rules logic and unit tests.
