# Rules and feature status

This document describes the current implementation on `feature/game-engine-and-apk`. A successful APK build does not mean every mode or online feature is complete.

## Playable local modes

- **Draw**: four seats receive seven tiles each from the 28-tile Double-Six set. Because all 28 tiles are dealt, there is no boneyard; a player with no legal move passes.
- **Block**: a player passes when no legal placement exists.
- **All Fives**: the active team scores the exposed-end sum when it is a positive multiple of five.
- **All Threes**: the active team scores the exposed-end sum when it is a positive multiple of three.

## Partnership rules implemented

- Seats 0 and 2 form team 0; seats 1 and 3 form team 1.
- A legal move must match the selected left or right exposed end.
- A player cannot play out of turn or pass while a legal tile exists.
- Four consecutive passes end a blocked round. The team with fewer remaining pips wins; a tie is replayed.
- Emptying a player's hand wins for that player's team; the opposing team's remaining pips are awarded.
- Finishing with double-zero adds 50; finishing with double-six adds 100.
- Match target can be selected as 100, 150, 200 or a custom value.

## Not implemented / not yet release-ready

- **Cross**: no four-arm/spinner board or Cross-specific placement validator yet.
- **Kozel**: the exact agreed local variant and its scoring/deal structure are not implemented.
- Bluetooth RFCOMM host/connect transport exists for paired devices. A versioned snapshot/command protocol and host-authoritative turn coordinator now have unit tests and exclude opponent tile values from snapshots. The coordinator validates remote seat ownership, legal moves and passes, and advances AI seats. However, it is not yet wired into the game UI; live remote seat control, reconnect and resynchronization remain incomplete. Internet multiplayer is intentionally excluded.
- Advanced AI with partnership coordination and hidden-hand inference.
- Physical-device calibration of Filament hit testing, drag/drop and rendering performance.
- Signed release build and device QA.

## 3D and audio status

- Google Filament renders offline-generated GLB models.
- Three felt themes: green, blue and burgundy.
- Tile bodies use subdivision and Taubin smoothing for softened edges; ivory PBR material, brass centre divider and dark pips.
- Table includes walnut frame/legs, brass trim, player rails, tea-glass props and ashtray detail.
- Chain layout is a compact serpentine arrangement, not a physics simulation; collision-aware animation remains future work.
- «جر» is a synthesized stone-on-table scrape effect.
- «قرقبة» is two synthesized tabletop knocks in quick succession.
- «فايت» and «بلعة» have simple synthesized notification tones.
- Audio is generated locally and is not an authentic field recording.

## Build verification

CI must pass `:core-engine:testDebugUnitTest` and `:app:assembleDebug`. A successful CI artifact proves compilation and test success only. Install and play-test on physical Android devices before calling any build release-ready.
