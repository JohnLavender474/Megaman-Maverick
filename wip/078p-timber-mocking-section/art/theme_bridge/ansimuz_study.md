# Study: the original art of Timber Woman's stage (Ansimuz, with Anokolisa)

Made for `theme_bridge` (round 3 of the theme, branch 078p). Sources are in `study/` (upscaled copies; the live room
renders `live_room*.png` come from `render_room.py`).

## What the stage really uses (finding)

The map `TimberWoman_16x14_v4.tmx` lists four tilesets. Counted over its three tile layers:

| Tileset | Artist | Tiles placed | Role |
|---|---|---|---|
| `Anokolisa_Swamp_Tileset` | Anokolisa | 4358 | ground, mud, trunks, canopy masks and leaves, log platforms, rope |
| `Anokolisa_Cave_Tileset` | Anokolisa | 2630 | the cave rooms (9 to 12) |
| `Tileset1` | (not credited per stage in the README) | 1138 | orange plank blocks (boss room, room14, room5), ladder, spikes |
| `pipe_forest` | **Ansimuz** (Mega Bot) | **0** | listed in the map, no tile placed |

So Ansimuz's part of the look today is **the background and the palette**, not the tiles:

- `ForestBKG_v2.png` (the `backgrounds` layer, drawn at 2x) is built from his `pipe_forest_bkg.png`: the leaf
  crowns, the thin trunks with straps, the brown pipes that run from trunk to trunk, the green crystal plants, the
  ferns. It is what you see behind every forest room.
- The Anokolisa swamp tiles are already recolored to his colors (bark `794100` / `C37100`, leaves `495900` /
  `8A8A00` / `EBD320`). That is why the stage reads as one set.
- His foreground tiles (`pipe_forest.png`: yellow metal frames, orange rock, coil columns, machine blocks; see
  `pipe forest preview.png`) are in the repo but unused in v4. They are his "tech", and they already match the
  forest. The bridge brings them into the stage and grows the new pieces from them.

## Palette (13 colors in his preview)

| Group | Colors | Where |
|---|---|---|
| Backdrop | `000000` | everything sits on black; black is also the gap between parts |
| Metal | `8A8A00` / `EBD320` / `FFF392` | frames, blocks, coil caps. The two darker tones are also his leaf tones |
| Rock and coil | `A23000` / `E35100` / `FF7930` | rock inlay, coil windings |
| Leaves | `495900` / `8A8A00` / `EBD320` | crowns and ferns |
| Bark and pipes | `794100` / `C37100` | thin trunks, pipes (pipes use the dark tone only) |
| Crystal plants | `306141` / `49A269` / `71E392` | the only cool colors of the set |

Anokolisa's tiles add, in the stage: `C8913E` (log-end light), `1F2000` / `515200` / `A6A725` / `D9DA9D` (grass cap),
`105C68` (water), and the cave greys `3C3C3C` / `A0A0A0` / `FEFFFF`. Tileset1 adds the plank oranges `E45C10` /
`FCA044` / `FCE0A8`. None of his colors is an exact NES master-palette color (they are close neighbours).

## How he draws (rules the expansion follows)

1. **Three flat tones per material, no dither.** Light, body, shade. No gradients, no anti-aliasing.
2. **No outline around a piece.** Black is the backdrop and the **gap between parts**: a 1 px black line separates a
   post from the rock, a rail from what is under it, one winding from the next.
3. **Light from the top left, as lines.** A plate has a light line on its top and left edge (often 2 px wide on big
   blocks) and a shade line on its bottom and right edge.
4. **The rail.** The top of his frame is a rounded rail, 8 px high: body, body, light, light, body, black gap, body,
   shade. It repeats every 16 px with no seam.
5. **Slots, rivets, vents.** A slot is a black line with a light line under it. A rivet is one black px (two on the
   post heads). A vent is a row of black bars with a shade bar beside each.
6. **Clamps and straps.** Where two parts meet he adds a small part: a clamp over the rail (tile 3), a cap on each
   end of a coil, a strap on a trunk (a line, a slotted band, a line).
7. **Modularity.** 16 px tiles (32 px in the file, every pixel doubled). Posts, rail and rock tile freely; the
   machine blocks are 16x16 and 32x32 objects placed on top.
8. **Nature and tech already mix.** In the background his pipes run into the trunks and the trunks wear straps; in
   the preview yellow machines stand in the ferns. Nothing is damaged or rusty: the same idea as THEME.md.
9. **Pipes.** A double line (a thick and a thin one) with a small tick at each joint and rounded-off corners.
10. **Depth.** Foreground metal is bright yellow and red; the background stays in the dark browns and greens, so the
    play layer pops without outlines.

## What that means for the tech of round 2

Round 2 used grey steel, blue and red paint, cyan lights and black outlines (NES master colors). Against the live
rooms it is a second artist. In his language the same pieces become: steel -> his yellow metal; paint -> none (the
metal is the color), red only from his coil reds; cyan lights -> his crystal greens; wood -> the stage's own log
ends, bark and planks; outlines -> black gaps; small fittings -> his clamp, strap, slot and rivet.
