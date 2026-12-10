# Diorama 0.13.0 with modifications

[Diorama](https://github.com/SunkenInTime/diorama) 0.13.0 plus the changes below. Everything else is the original project. This branch is the one to build and play.

## What this branch adds

**FTB Chunks claiming from the fullscreen map** (needs FTB Chunks; no compile-time dependency)
- Right-click a chunk: Claim / Unclaim chunk, Enable / Disable force loading.
- Right-drag a rectangle (up to 1024 chunks) to do the same for a whole area.

**Claim styles** (Overlays tab, "Claim style"): Surface (original), Ground outline, Walls. The two flat styles stay aligned with the chunk grid on the tilted 3D map and also show on cave layers. Force-loaded chunks are drawn with a checker pattern.

**Minimap info lines** (Minimap tab)
- Separate size for the coordinates, biome, claim and game time lines (Off hides one; replaces the old Coordinates and Biome checkboxes, existing settings are migrated).
- Reorderable lines, text alignment (Auto / Left / Center / Right), and a claim line with the owner's colour (icon, text, both or none).

**Radar text size** (Radar tab): its own size for the names shown on the radar.

**Portuguese (pt_br) translation**, new, covering every key of 0.13.0.

The web map dimension-tabs fix from the earlier branches is already part of upstream 0.13.0, so it is not repeated here.

## Building

`./gradlew :1.20.1-forge:build` (Gradle needs JDK 25). The jar is in `versions/1.20.1-forge/build/libs/`. Not compiled or tested yet on 0.13.0; 1.20.1 Forge is the target.

## Branches of this fork

| Branch | Contents |
|---|---|
| `release/0.13.0-with-mods` | This branch: upstream 0.13.0 + all changes above |
| `release/0.10.2-with-mods` | Older: 0.10.2 + the same changes + web map fix |
| `feature/ftb-chunks-claims-0.10.2` | Same changes on an old upstream `master`; head of [upstream PR #430](https://github.com/SunkenInTime/diorama/pull/430) (outdated by 0.13.0) |
| `fix/web-map-dimension-tabs` | Web map fix only (now in upstream 0.13.0) |
| `screenshots` | Screenshots and captions |
| `master` | Overview of this fork |
