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
`wip/078p-timber-mocking-section/` or the archive described in its [README](README.md). Update the paths before
running the scripts. Keep this folder for the stage integration branch.

## The latest version of each piece

| Piece | Latest | Status |
|---|---|---|
| Stage theme | `THEME.md` | Agreed; the tree-power story is the lead's proposal (owner did not object) |
| Structure kit (buildings, catwalks, doors, windows, meters, trunks, canopy, nest pods) | `art/structures_v3_1/` (`StructureKit_v3.png` + `.tsx`, `tiles.md`, `kit_rules.md`, `autotile.md`) | Owner: "Looking good". The `.tsx` was validated by script only; open it in Tiled first |
| Mud, sinking log, lily pad, CanonHopper | Game assets and code | Implemented in the bayou test rooms in `RefactorTest078.tmx` |
| Room mockups (targets for the level redesign) | `art/structures_v3_1/mockups/` (room14 S1-S3, S6, mother_room, room15; debug role tints; tile-id grids in `grids/`) | Previews; the level design itself is still to be redesigned (owner) |
| Climbable cable vine | `art/vine_r4/` (+ the bracket top in the kits) | Owner: good; blue cord, plug at the bottom |
| Robot trees / overgrowth / vine anchors | `art/trees_r2/` (superseded in style by the kit's trunks and generator meters) | Use the kit first |
| Expansion tiles in Ansimuz's style | `art/theme_bridge/pipe_forest_expansion.png` + `.tsx` | Base of the kit's style |
| Gator | Game assets and code | Implemented in the gator test rooms in `RefactorTest078.tmx` |
| Mother MockingByte | `art/mother_r2/` | Fable's redesign; owner had not given a final verdict |
| Screech sound | `sound/mother_screech.ogg` (variants A/B/C) | Not yet heard by the owner in game |
| Remaining behavior specs | `specs/mother.md`, `specs/glass_reflections.md` | Specs; numbers to tune in play |
| Planned layout | `layout2/` (room14 136x14 bayou, mother_room, room15, boss_room moved; map grows 550 -> 660 tiles) | Draft; the owner plans to redesign the level |
| Gameplay GIF tool | `utils/gameplay_gif/` (committed, CI) + spec plugins in `gif_specs/` | Use it for any gameplay GIF (owner rule: real physics, choreographed in code, approximations recorded) |

## Integration plan (suggested order)

1. Open `StructureKit_v3.tsx` and `pipe_forest_expansion.tsx` in Tiled; fix anything the script validation missed
   (terrain/wang sets). Move the final PNGs into `assets/tiled_maps/png/` and the TSX files into `assets/tiled_maps/tsx/`
   with credits (Ansimuz, Anokolisa; see each `design_notes.md`).
2. Code, each with a test room in `RefactorTest078` and play checks (docs/ways-of-working/levels.md, gameplay.md):
   - the climbable cable vine entity (vine_r4/vine_notes.md: segment pieces, idle wind with breeze offset, brushed,
     rustled, settle);
   - the Mother mini boss (specs/mother.md; `wake_on_call` on MockingByte; poop uses the mud's friction model; art scale
     4x4 tiles; add the screech to `SoundAsset`);
   - `ReflectiveGlass` (specs/glass_reflections.md; the game's first shader; glass must be pure black: the kit's glass is
     `00262D`, align one side).
3. The level: redesign room14 / mother_room / room15 (and the rest of the stage as the owner plans) with the kit, using
   the mockups and `layout2/` as a starting point; room13 stays as live minus the two LumberJoes (done).
4. Open questions for the owner (from notes.md): room13 nest `rise` 3 -> 2; darker mud body; map growth; mud gator;
   checkpoint count; the gator's `submerge` red eye; the screech pick; the 078f ticket (#235) brief -> "a bayou lumber
   village" (proposal, ticket untouched).
5. Before merging the finished section, remove this task's `wip/` folder, add any remaining art credits in
   README.md, and verify CI.
