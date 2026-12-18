# Style study: what makes a tile read as "Mega Man" (round 2)

Study of the references that `THEME.md` lists (`assets/tiled_maps/png/`), shown in `style_study_sheet_4x.png`
(4 px per NES px; upscaled copies in `study/`). Style only: no tile was copied.

| Reference | What it does | What round 2 takes from it |
|---|---|---|
| `MM2wood_01.png` (Wood Man) | Trunks are stacked ring segments, not painted bark; one fence tile repeats along the whole floor; the canopy is one leaf texture, darker where it is deeper; black behind everything | Trunks and canopy are tiles with a beat; the dark far layer; grass blades behind the ground line |
| `PlantManTileset.png` | Nature and tech side by side: gold riveted frames and pipes (light line, mid, dark line, 2 px rivets in the corners), a glass grid inside the frame, a trunk with bands | "Frame + inlay": steel frame, wood panel inside; bands (collars) on trunks |
| `mm9plug.png`, `mm10blade.png` | Beveled bars with a rivet at each end, panels in a strict 16 px grid, hazard marks, the same wall again in 2 dark tones as background | Rivets at plate corners, hazard bands on machines, the far layer in 2 dark tones |
| `TileSet_Factory_stage_1.png` | Pipes: black outline, one bright specular line off-centre, a mid tone, a dark edge; flange joints on the grid | Every beam, pier and tube uses that 4-step shading; flange joints every 16 px |
| `Mega Man 7 Backgrounds.png` | Far layers use 2 or 3 close dark tones of one hue, with small lights | Far trunks, far walkway and the Mother's tower in `004058` / `008888` |
| `SprBGTomahawk.png` | Sunset in flat horizontal bands, no dither, black land | The sunset of screen 4: flat bands with stepped streaks, flat far treelines |
| `GearTrolley.png` | A rail with regular dashes | Cable tray and conveyor: a regular beat of clamps / rollers |
| Reactor / Inferno / Glacier / Desert Man (this game) | Big plates with a 1 px bevel, vent grilles, lattice girders; bold 3-tone bands; chunky 3-tone stone | Plinth plates, vents, crane lattice, the clod pattern of the bank soil |

## The rules round 2 follows

1. **Metal shading**: black outline; mid `BCBCBC`; one specular line `FCFCFC` on the lit side (top / left), never
   in the centre; dark `7C7C7C` on the bottom / right. Paint (blue, red, yellow) uses the same 3 steps.
2. **Modularity**: everything sits on the 16 px grid and repeats: deck, pier, wall, light rail, flume, conveyor,
   boom, mast, trunk, soil are tiles; machines are multiples of 8 or 16 px.
3. **Frame + inlay**: wood is never a structure by itself. It is a panel, a deck or a lining inside a steel frame,
   set 1 px back with a shadow line under the frame (depth).
4. **Outline weight**: 1 px black around every solid; inner seams are a dark tone, not black.
5. **Detail per tile**: one idea per tile (a slot, a rivet pair, a lamp segment), about 3 colors plus black.
6. **Depth**: foreground in full color; far layer in 2 dark tones on the black backdrop; mist in flat bars; cast
   shadows one tone darker under the canopy and under decks.
7. **Nature + tech**: nature keeps round organic shapes and the green/brown ramps; tech keeps hard edges and
   steel/paint. They meet at a fitted part (collar, clamp, flange), never by piercing or peeling.
8. **Lights**: short cyan strips, one per fitting; red only for a sensor lens; amber only on the beacon.
