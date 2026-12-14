# Diorama Extras - More options / FTB Chunks compact

A Mixin addon for the **original [Diorama](https://github.com/SunkenInTime/diorama) 0.13.0** on **Forge 1.20.1** and **NeoForge 1.21.1**. Install the original Diorama jar for your loader and this one together; nothing of Diorama is replaced.

## What it adds

- **FTB Chunks claiming on the fullscreen map** (needs FTB Chunks): right-click a chunk for Claim / Unclaim / Enable or Disable force loading. Right-drag a rectangle (up to 1024 chunks) and let go to do the same for the whole area.
- **Claim styles**: Surface (Diorama's own), Ground outline, Walls. The two flat styles stay aligned with the chunk grid on the tilted map and also show in caves. Force-loaded chunks get a checker pattern.
- **Minimap info lines**: separate size for coordinates, biome, claim and time (Off hides one), line order, text alignment, and a claim line with the owner's colour (icon, text, both, none).
- **Radar text size**: its own size for the names on the minimap's radar.
- **Portuguese (pt_br) translation** of all of Diorama 0.13.0.

Settings are in the **Extras** button next to Done in Diorama's own settings (or Mods > Diorama Extras > Config): the minimap stays on the right and shows every change live. Size sliders offer the same steps as Diorama's own, and the Time and claim options are hidden while Game time is Off or FTB Chunks is missing. The file is `config/diorama-mods.json`. Diorama's own settings file is not touched, and its own Minimap-tab text size still sets the compass.

## Limits (be aware)

- Tested in game on NeoForge 1.21.1; Forge 1.20.1 builds but is less tested.
- Every hook is optional: if a Diorama update renames something, that feature switches itself off and the game still starts (see the log for `diorama_mods`). It is written for Diorama **0.13.x** only.
- Claim lines and menu entries read claims from FTB Chunks through Diorama; "Unclaim" is offered for any claimed chunk and the server decides.
- Diorama's original "Coordinates / Biome" tickboxes no longer hide those lines; use the sizes here.

## Building

One source tree (`common/`), one jar per loader: `forge-1.20.1/` and `neoforge-1.21.1/`.

**On GitHub (easiest):** enable Actions on the repository, then push to this branch or push a tag like `v0.1.0`. The workflow downloads the original Diorama version named in `diorama-version.txt` from Modrinth by itself. The jars are in the run's artifacts (and on the Release for a tag).

**Locally:** put the original jars in `libs/forge/` and `libs/neoforge/` (they are only compiled against, never packed), then `./gradlew build` (Gradle needs JDK 25). Jars: `forge-1.20.1/build/libs/` and `neoforge-1.21.1/build/libs/`.

Neither jar has been compiled or run yet by its author: the first build may need small fixes. The NeoForge port is the less checked of the two.
