# Diorama FTB Claims

An addon for [Diorama](https://github.com/SunkenInTime/diorama) (0.12.0 or later) on **Forge 1.20.1**. It adds a claims screen for **FTB Chunks** drawn on Diorama's map, built on Diorama's addon API (`MapView`).

- Press **K** (rebindable) to open it.
- Pick a tool (buttons or keys 1-4): Claim, Unclaim, Force load, Stop force loading.
- **Left-drag** over chunks to select a rectangle (up to 1024 chunks) and release to apply. **Right-drag** moves the map, **scroll** zooms.
- Requests are sent to FTB Chunks by reflection, as its own map does, so no FTB Chunks jar is needed to build; the server decides what is allowed.
- Turn on claims in Diorama's settings to see who owns what on the map.
- English and Portuguese (pt_br).

Chunks are picked at the player's height, so on hills the highlighted outline (drawn on the tilted map) is what gets applied.

## Building

`./gradlew build` (needs JDK 17+ for the toolchain, and JDK 21+ to run Gradle 9). The jar is `build/libs/diorama-ftb-claims-<version>.jar`. Put it in `mods/` next to Diorama 0.12.0+.

Not compiled or tested yet: first build may need small fixes.
