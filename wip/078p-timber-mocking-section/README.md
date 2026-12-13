# 078p work in progress (remove before merge)

The owner asked on 2026-12-12 to push all work, notes and ideas of branch 078p (#512) to GitHub. This folder is a copy
of the task's `temp/mega-refactor-078p-timber-mocking-section/`. That conflicts with `docs/ways-of-working/temp-files.md`
("Never commit files from `temp/`"), so this folder must be removed from the branch, or its final assets moved into
`assets/`, before PR #519 merges. Paths inside the scripts and notes still say `temp/...`.

## Where things are

| Folder or file | What |
|---|---|
| `HANDOFF.md` | For the Claude Code session that integrates this: the latest version of each piece and the integration plan. Start here with notes.md. |
| `THEME.md` | The stage theme guide (owner, 2026-12-12): a bayou lumber village, tech built with wood. Every art and level pass works from it. |
| `notes.md` | Working notes: the owner's decisions with dates, findings, open points. Start here. |
| `BRIEF.md`, `BRIEF2.md` | Briefs given to the agents, with the owner's direction verbatim. |
| `designs/A`, `B`, `C` | Round 1: three pitched redesigns of the section (layouts, renders, first GIFs, Fable mockups). |
| `page/` | The options page of round 1 (published as a claude.ai artifact). |
| `specs/` | Behavior specs: `bayou_terrain.md` (mud, sinking log, lily pad, CanonHopper on mud), `gator.md`, `mother.md`. |
| `layout2/` | The chosen layout: room13 as live, room14 grown into the bayou, mother_room, room15, boss_room moved; renders and jump math. |
| `art/bayou_r1/` | Mud, mud splash, sinking log, lily pad, CanonHopper mud_stand and skate frames, scene mockups. |
| `art/gator_r1` .. `gator_r5/` | The gator rounds; `gator_r5` is the latest ("Dredge Gator"). |
| `art/mother_r1`, `mother_r2/` | The Mother MockingByte rounds; `mother_r2` is Fable's opinionated redesign (full frame set, wet poop). |
| `art/vine_r1` .. `vine_r4/` | The bayou wire-vine rounds; `vine_r4` is the latest (blue cord, cable tangle at the branch, plug at the bottom). |
| `art/trees_r1/`, `art/trees_r2/` | Robotic trees: edited swamp-tileset tree tiles, new variant tiles with blinking lights, before/after renders. r2 adds wire-vine overgrowth and the anchors of the climbable vine (latest). |
| `art/theme_poc/`, `art/theme_poc_r2/` | Proof-of-concept screens of the theme (THEME.md): bayou edge, mud and stilts, village, sawmill at sunset, with style tile sheets. r2 is the techier Mega Man version (latest). |
| `art/theme_bridge/` | The bridge: an expansion tileset in Ansimuz's style (yellow metal, his palette) joining the old set and the tech pieces; four screens and a room13 before/after (latest theme work). |
| `art/wood_tiles/` | Custom 1:1 replacements for the Tileset1 wood tiles (plank beam, ladder, spikes) in Ansimuz's style, extras, before/after renders of every room. |
| `art/structures/` | Designed wooden structures: design language, StructureKit tileset (99 tiles), rebuilt fort, hall, mill and boss crane with unchanged footprints, tile grids per structure (latest). |
| `art/structures_v2/` | Kit v2, level-design-ready: read rules (solid, background, one-way, climbable, hazard), stretchable modules, terrain sets; mockups of room14 S1-S3 and S6, mother_room and room15 with debug tints (latest). |
| `art/structures_v3/` | Kit v3: depth pass, roofs, tinted glass doors, framed windows, woods only, tree-power clues, mud in the Water_v2 layout, mockups and ambient GIFs (latest). |
| `art/structures_v3_1/` | Kit v3.1: v3 with the generator-tree meter redrawn as a clear gauge (latest). |
| `sound/` | The Mother's screech: three synthesized variants; the pick is `mother_screech.ogg`. |
| `gif_specs/` | GIF plugins for entities that exist only as specs (mud, log, lily pad, gator, Mother) for `utils/gameplay_gif`. |
| `gifs2/` | The code-based gameplay GIFs (bayou intro, gator, Mother, bytes return), each with its `.sources.md`. |
| `gifkit_runs/` | The first GIFs of `utils/gameplay_gif` (jump test, MockingByte cycle in live room13). |
| `before/`, `before.txt`, `before.json` | Renders and analysis of the live rooms 12-14 before the change. |
| `render_room.py`, `render_schematic.py`, `kit/` | One-time render helpers of round 1 (folded into `utils/gameplay_gif` since). |
