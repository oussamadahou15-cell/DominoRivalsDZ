# Rules and feature status

This file describes the current implementation on `feature/game-engine-and-apk`. It is not a claim that the whole game is release-ready.

## Active playable modes
- **Draw**: four seats receive seven tiles each from the 28-tile double-six set. With four players there is no remaining boneyard, so a player with no legal tile passes.
- **Block**: no draw pile; a player must pass when no legal placement exists.
- **All Fives**: the active team scores the sum of the exposed ends whenever that sum is a positive multiple of five.
- **All Threes**: same scoring approach using multiples of three.

## Partnership and round rules
- Seats 0 and 2 form one team; seats 1 and 3 form the other.
- A legal move must match the selected left or right exposed end.
- A seat cannot play out of turn and cannot pass while it has a legal move.
- Four consecutive passes end a blocked round. The team with fewer remaining pips wins; a tie is replayed.
- A player emptying their hand wins for their team; the opposing team's remaining pips are awarded.
- Finishing with double-zero adds 50; finishing with double-six adds 100.
- Match target can be set to 100, 150 or 200.

## Not yet implemented
- Cross: requires a four-arm board and a confirmed rule variant.
- Kozel: scoring and deal/round structure need the exact variant agreed for this game.
- «قرقبة»: no implementation until its exact local meaning and scoring consequence are confirmed.
- «جر» and «قرقبة» are teammate-hint callouts in the agreed terminology; their exact trigger conditions still need to be encoded.
- Online matchmaking, server-authoritative turns, Bluetooth/Wi-Fi Direct, reconnection and anti-cheat.
- Production GLB/Filament models, physically based materials, shadows, collision-aware placement and full placement animations.

## Current visual/audio additions
- OpenGL ES 2.0 procedural 3D tabletop and domino geometry.
- Up to 28 chain tiles arranged in five serpentine rows so the board does not silently truncate after nine tiles.
- The player's seven hand tiles are rendered as smaller 3D domino pieces and can be dragged to the left or right end of the chain.
- Green, blue and burgundy felt themes; camera angle presets and touch rotation.
- Synthesized «جر» scrape and two-tap «قرقبة» placement effects, plus temporary «فايت» and «بلعة» tones. These are generated effects, not authentic recorded sounds; verify levels and timing on a physical phone.

## Verification
GitHub Actions must pass both `:core-engine:testDebugUnitTest` and `:app:assembleDebug` before an APK can be considered buildable. A successful CI artifact still needs installation and play testing on a physical Android device.
