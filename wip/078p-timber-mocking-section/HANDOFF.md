# Handoff: integrating 078p into the real level

For the Claude Code session that picks up branch `mega-refactor-078p-timber-mocking-section` (#512, PR #519). Written
2026-12-12 at the end of the design and art phase, done from Claude mobile (no Gradle, no game run, no Tiled).

## Read first

1. `notes.md`: every owner decision with its date, in order. The owner's word wins over anything else in this folder.
2. `THEME.md`: the stage theme (a high-tech bayou lumber facility, tech built with wood, woods only, the tree-power
   reason for the cable vines, art made for the future level design).
3. This file.

Paths inside scripts and notes say `temp/mega-refactor-078p-timber-mocking-section/...` (the cloud session's working
folder) or absolute `/home/claude/...` paths. In this repo the same files are under
`wip/078p-timber-mocking-section/`. Copy the folder to `temp/` (git-ignored) to run the scripts unchanged, or fix the
paths. `wip/` is removed before merge (owner).

## The latest version of each piece

| Piece | Latest | Status |
|---|---|---|
| Stage theme | `THEME.md` | Agreed; the tree-power story is the lead's proposal (owner did not object) |
| Structure kit (buildings, catwalks, doors, windows, meters, trunks, canopy, nest pods) | `art/structures_v3_1/` (`StructureKit_v3.png` + `.tsx`, `tiles.md`, `kit_rules.md`, `autotile.md`) | Owner: "Looking good". The `.tsx` was validated by script only; open it in Tiled first |
| Mud (Water_v2 layout), lily pad | `art/structures_v3_1/Mud/`, `LilyPad/` | Same files/frames as `Specials1/Water_v2`, so `Mud` can reuse Water's sprite code |
| Room mockups (targets for the level redesign) | `art/structures_v3_1/mockups/` (room14 S1-S3, S6, mother_room, room15; debug role tints; tile-id grids in `grids/`) | Previews; the level design itself is still to be redesigned (owner) |
| Climbable cable vine | `art/vine_r4/` (+ the bracket top in the kits) | Owner: good; blue cord, plug at the bottom |
| Robot trees / overgrowth / vine anchors | `art/trees_r2/` (superseded in style by the kit's trunks and generator meters) | Use the kit first |
| Expansion tiles in Ansimuz's style | `art/theme_bridge/pipe_forest_expansion.png` + `.tsx` | Base of the kit's style |
| Gator | `art/gator_r5/` | Latest round; owner had not given a final verdict. Open: red eye in `submerge`? |
| Mother MockingByte | `art/mother_r2/` | Fable's redesign; owner had not given a final verdict |
| Bayou terrain v1 (log, CanonHopper `mud_stand`/`skate`) | `art/bayou_r1/` | Mud and lily pad superseded by v3.1 |
| Screech sound | `sound/mother_screech.ogg` (variants A/B/C) | Not yet heard by the owner in game |
| Behavior specs | `specs/bayou_terrain.md`, `specs/gator.md`, `specs/mother.md`, `specs/glass_reflections.md` | Specs; numbers to tune in play |
| Planned layout | `layout2/` (room14 136x14 bayou, mother_room, room15, boss_room moved; map grows 550 -> 660 tiles) | Draft; the owner plans to redesign the level |
| Gameplay GIF tool | `utils/gameplay_gif/` (committed, CI) + spec plugins in `gif_specs/` | Use it for any gameplay GIF (owner rule: real physics, choreographed in code, approximations recorded) |

## Integration plan (suggested order)

1. Open `StructureKit_v3.tsx` and `pipe_forest_expansion.tsx` in Tiled; fix anything the script validation missed
   (terrain/wang sets). Move the final PNGs into `assets/tiled_maps/png/` and the TSX files into `assets/tiled_maps/tsx/`
   with credits (Ansimuz, Anokolisa; see each `design_notes.md`).
2. Code, each with a test room in `RefactorTest078` and play checks (docs/ways-of-working/levels.md, gameplay.md):
   - `Mud` on the water contract + the silhouette pass, and a shared `SpriteSilhouetteDrawer` (specs/bayou_terrain.md,
     specs/glass_reflections.md);
   - `SinkingLog`, `LilyPad`, `MudSurface`, CanonHopper mud stand + `SKATE`;
   - the climbable cable vine entity (vine_r4/vine_notes.md: segment pieces, idle wind with breeze offset, brushed,
     rustled, settle);
   - the gator (specs/gator.md; Mega Man's real run is about 4.4 tiles/s, not 6; the contact shadow as its own sprite);
   - the Mother mini boss (specs/mother.md; `wake_on_call` on MockingByte; poop uses the mud's friction model; art scale
     4x4 tiles; add the screech to `SoundAsset`);
   - `ReflectiveGlass` (specs/glass_reflections.md; the game's first shader; glass must be pure black: the kit's glass is
     `00262D`, align one side).
3. The level: redesign room14 / mother_room / room15 (and the rest of the stage as the owner plans) with the kit, using
   the mockups and `layout2/` as a starting point; room13 stays as live minus the two LumberJoes (done).
4. Open questions for the owner (from notes.md): room13 nest `rise` 3 -> 2; darker mud body; map growth; mud gator;
   checkpoint count; the gator's `submerge` red eye; the screech pick; the 078f ticket (#235) brief -> "a bayou lumber
   village" (proposal, ticket untouched).
5. Before merge: remove `wip/`, credits in README.md, CI green.
