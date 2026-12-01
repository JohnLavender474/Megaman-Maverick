# 192: NES grid draw sizes for shared entity sprites

- Ticket: #409
- Type: feature
- Objectives: `O9`, `O4`
- Depends on: none
- Related: `078` (branch `078h`), `067`, `183`
- Branches: none yet

## Goal

Draw the shared entity sprites that are off the NES 2 px grid at an integer scale, and fix the areas with more than 3
colors, so that they match the NES look in every level that uses them.

Branch `078h` (Moon Man art) recolored and snapped these sprites to the NES palette, but it did not change a draw
size in code or a sprite shape. These entities are shared art, so a fix changes every level that uses them. That is
why `078h` left them out (`078h` `docs/NOTES.md`, "entity pass", "Not done").

## Proposed scope

Not approved. The branch `SCOPE.md` decides the final scope.

Draw sizes off the grid (scale = draw size in code / frame size; scale 2 is on the grid). Facts from the `078h`
entity scan, 2026-11-29:

| Entity | Today | Proposal from the scan |
|---|---|---|
| `BunbyTank` (`entities/enemies/BunbyTank.kt:379`, `:396`) | 175 px frames drawn at 80 px (`2.5f * PPM`), `translateX` 0.15 PPM | Native about 44 px art at x2, or a redraw at 40 px; `translateX` 0.15 -> 0.125 PPM |
| `RocketPlatform` (`RocketPlatform_v2`, `entities/blocks/RocketPlatform.kt:167`) | 24x64 frames drawn at 54x144 (x2.25) | Draw at 48x128 (`1.5f` x `4f` tiles), or redraw the frames at 27x72 |
| `StagedMoonLandingFlag` (`entities/enemies/StagedMoonLandingFlag.kt`) | x2.5 | Draw at x2 |
| `SpaceLazer` (`entities/projectiles/SuperCoolActionStarWarsSpaceLazer.kt`) | x3 | Draw at x2 or x4 |
| `Gate` standard (`entities/sensors/Gate.kt:376`) | 32x64 frames drawn at 64x96 (vertical x1.5) | Integer vertical scale; 19 maps other than Moon Man use it |
| `BunbyRedRocket` (`entities/projectiles/BunbyRedRocket.kt:139`) | x1, off the 2 px grid | 16 px art at x2, `000000 F83800 F8F8F8` |

Shape changes (more than 3 colors plus transparency in an 8x8 area):

- `Eyee`: the lid grey.
- `PortalHopper` (`PortalHopperV2`): the black core.

A draw size change can change how an entity looks next to its body, so each entity needs a look check in a level
that uses it. The body sizes do not change.

## Owner's input

2026-11-29 (branch `078h`, entity pass): the owner chose "misfits plus NES snaps" for `078h`; the changes of draw
sizes in code were left for a later item.

## Open questions

- For each entity: change the draw size in code, or redraw the frames at the current draw size?
- `Gate` standard is in 20 maps: one change for all of them, or a new skin?

## Sources

- Branch `078h` `docs/TODO.md` (backlog candidate) and `docs/NOTES.md` (entity pass, 2026-11-29).
- Scan reports (not committed): main checkout `temp/078h-entity-scan/enemies/REPORT.md` and
  `temp/078h-entity-scan/objects/REPORT.md`, with one contact sheet per entity.
