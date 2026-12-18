# Mapping: Tileset1 -> TimberWood

Two ways to swap; both keep the map working with **no change to the tile layers** for way A.

## A. Drop-in (same ids): `TimberWood_Tileset1Layout.png` + `.tsx`

A 1024x1024 sheet with Tileset1's layout (32 columns, 1024 tiles). The six tiles sit at Tileset1's own ids; every
other cell is transparent. Point the map's second tileset at it and nothing else changes:

```xml
<tileset firstgid="71" source="../tsx/TimberWood_Tileset1Layout.tsx"/>   <!-- was ../tsx/Tileset1.tsx -->
```

Flip flags, layers and gids stay as they are. `Tileset1` itself stays untouched for the other stages that use it.

## B. Compact sheet: `TimberWood.png` + `TimberWood.tsx` (8 columns, 32 px tiles)

| Tileset1 id | gid in the map (first gid 71) | TimberWood id | Piece | Used turned (V+D) |
|---|---|---|---|---|
| 122 | 193 | 0 | `beam_l` | yes |
| 123 | 194 | 1 | `beam_m` | yes |
| 124 | 195 | 2 | `beam_r` | yes |
| 130 | 201 | 3 | `ladder` | no |
| 99 | 170 | 4 | `spikes` | no |
| 870 | 941 | 5 | `fill_black` | no |

Ids 6 and 7 are empty. A swap to the compact sheet must rewrite the gids of the three tile layers (new gid = new
first gid + TimberWood id, keeping the top three flag bits) and move the first gids of `pipe_forest` (1095) and
`Anokolisa_Cave_Tileset` (1116), or add TimberWood after them. `scripts/wood.py` holds the same table (`MAPPING`);
`scripts/render_room_wood.py --wood` applies it at render time.

## Extras: `TimberWood_extras.png` + `.tsx` (not placed by the map)

| Id | Piece | Use |
|---|---|---|
| 0 | `mid_knot` | variant of `beam_m`: a knot |
| 1 | `mid_butt` | variant of `beam_m`: two board ends, nailed |
| 2 | `mid_plate` | variant of `beam_m`: bolted plate with his slot |
| 3 | `mid_vent` | variant of `beam_m`: vent plate |
| 4 | `mid_light` | variant of `beam_m`: a crystal-green light in a slot |
| 5 | `mid_clamp` | variant of `beam_m`: mid-span strap |
| 6 | `mid_rail` | transition: Ansimuz's full 8 px rail over one board (meets the bridge deck and his frames) |
| 7 | `bg_plank` | recessed plank wall for a background layer (not solid) |
| 8 | `bg_plank_strap` | the same with a strap in shade metal |
| 9 | `ladder_top` | top tile of a ladder |

Ids 0 to 6 replace one middle tile and turn with the beam (same flags). `passes/p7_extras_mock.png` shows them
scattered in room6, room3 and the fort by the render script (`--extras`); the map is not edited.
