# DominoRivalsDZ

Native Android Algerian domino project built with Kotlin, Jetpack Compose and Google Filament (SceneView). The app does not use WebView.

## Development branch

Active work is on `feature/game-engine-and-apk`. The `main` branch is intentionally unchanged.

## Implemented foundation

- Native Android app, Kotlin and Jetpack Compose.
- Filament scene with offline-generated GLB assets; no runtime asset downloads.
- Three table felt themes (emerald, midnight blue and burgundy).
- Double-Six tile set models (28 unique face combinations), softened ivory tile bodies, brass dividers and dark pips.
- Premium tabletop details: walnut frame/legs, brass trim, player rails, tea-glass props and an ashtray prop.
- Four-seat partnership round model: seats 1 and 3 are teammates; seats 2 and 4 are the opposing team.
- Seven tiles per seat, legal left/right matching, turn validation and hidden opponent tile values in the renderer.
- Local human-versus-three-computer turn loop with a lightweight heuristic opponent.
- Blocked-round detection after four consecutive passes, lower-pip team wins, tied block is replayed.
- Configurable 100 / 150 / 200 or custom point match target.
- Finish bonuses: double-zero +50 and double-six +100.
- All Fives and All Threes exposed-end scoring.
- Synthesized «جر» friction Foley and two-hit «قرقبة» tabletop Foley, plus «فايت» and «بلعة» tones.
- Classic Bluetooth RFCOMM host/connect transport for already-paired Android devices (no internet transport or discovery). A versioned, privacy-safe snapshot/command wire contract and host-authoritative turn coordinator are now covered by unit tests; snapshots include only the receiving player's hand plus opponents' hand counts, and the host validates remote turns/moves/passes before advancing AI seats. This controller is not yet wired into the game UI, so this is not yet a playable Bluetooth multiplayer mode.\n- GitHub Actions builds a debug APK and runs core-engine unit tests.

## Honest limitations / remaining work

This repository is still an evolving prototype, not a finished commercial game. Do not interpret a successful CI build as proof of complete gameplay or device compatibility.

- Cross is not implemented as a four-arm/spinner board.
- Kozel's exact variant-specific rules and scoring are not implemented; the menu keeps it disabled.
- The current chain renderer is a compact serpentine display, not a physically simulated domino chain.
- Drag/drop hit testing still uses a legacy transparent touch layer; its coordinate mapping must be calibrated against Filament on real phones.
- Bluetooth gameplay integration: authoritative host state, remote seat control, move validation, reconnect and resynchronization are not implemented. Internet multiplayer is intentionally out of scope.
- The AI is a local heuristic, not advanced partnership strategy or hidden-hand inference.
- Sound effects are synthesized locally, not authentic recorded Foley.
- No signed release APK or physical-device QA has been completed.

## Build from source

The GLB assets are generated before Gradle builds the app:

```bash
python -m pip install trimesh scipy
python tools/generate_filament_assets.py
gradle :core-engine:testDebugUnitTest
gradle :app:assembleDebug
```

CI uses JDK 21, Android SDK 36 and Gradle 8.11.1. It uploads `DominoRivalsDZ-filament-debug-apk` as a short-lived debug artifact. The generated `app/src/main/assets/models/` directory is a build output; run the generator before opening/building the project locally.

## Project modules

- `:app`: Android UI, Filament renderer and sound effects.
- `:core-engine`: domino rules, partnership round state and unit tests.
- `tools/generate_filament_assets.py`: offline GLB asset generator.
