# Timber Woman's stage: theme guide (draft 2)

Agreed with the owner on 2026-12-12 (branch 078p, #512). Every art, level and enemy pass of the stage works from this
page. It replaces the 078 line "a logging camp eats an old bayou", which the owner has not yet changed in ticket #235
(078f); a change there is proposed, not made.

## The idea

**A bayou lumber village: a harmonious mix of tech and woods.** The logging camp is neither invasive nor falling apart.
It is a well-kept, working forest town where robots and the bayou live together, in the optimistic, cartoonish spirit of
the Mega Man universe. Timber Woman is its lumber boss, a Robot Master built for useful work; Wily reprogrammed her and
her machines, so the robots are hostile, but the place itself is pleasant.

Owner (verbatim): "Maybe the logging camp is neither invasive nor deteriorating. The stage is a harmonious mix of tech
and woods, which might be better fitting for the Mega Man universe's more optimistic and cartoonish depiction of
things." And: "it's worth keeping in mind that this is Timber Woman's stage. Her name is 'timber', so woodworking is a
central part of the theme."

## Correction after the first mockups (owner, 2026-12-12 14:00)

Owner (verbatim): "Ideas are there, but the new tile artwork seems cheap. It looks more like dime-a-dozen fantasy
platformer than artwork that would appear in a Mega Man game. The mill and other wood structures need more of a techy
futuristic look".

So the balance moves toward **Mega Man tech**: the village is a high-tech lumber facility in the bayou, not a rustic
fairy-tale village. Wood stays the material and the theme (timber, lumber, woodworking), but the STRUCTURES are Mega Man
machines:

- **Buildings and walkways**: metal frameworks (girders, riveted plates, panel seams in neat grids, pipes, vents, light
  strips) with wood as the panels, decks and inlays between them. Think Dr. Light lab or a Robot Master stage built for
  a lumber job, not a cabin.
- **Woodworking as technology**: the mill is a processing plant: conveyor belts carrying logs, hydraulic presses, a big
  circular saw in a steel housing, robot arms, laser cutters, gauges and screens; the flume is a steel channel with a
  wooden lining; cranes are steel booms with hooks.
- **Trees**: the tech fitted to them is sleek and clean (metal collars with light strips, sensor pods, access panels in
  the trunk with a screen), still on purpose and in harmony, never damage.
- **Shapes**: hard edges, bevels and plating, bold outlines, Capcom-style metal shading (a bright specular line, a mid
  tone, a dark edge). Avoid soft rustic shapes: shingled roofs, cottage windows, flower boxes, fairy-tale birdhouses,
  hand-carved ornaments.
- **References in the repo** (style only, never copy): `assets/tiled_maps/png/MM2wood_01.png` (Wood Man's stage),
  `PlantManTileset.png`, `mm9plug.png`, `mm10blade.png`, `Mega Man 7 Backgrounds.png`, `SprBGTomahawk.png`,
  `TileSet_Factory_stage_1.png`, `GearTrolley.png`, and the stage tilesets of this game (Reactor Man, Inferno Man,
  Glacier Man, Desert Man).

The first mockups (`art/theme_poc/edge_stilts`, `village_mill`) keep their good ideas (birdhouse nests, bark doors,
cable trays, flume, water wheel, sunset yard), redone in this techier style.

## Art is made for the future level design (owner, 2026-12-12)

Owner (verbatim): "it's already planned to improve the level design. The new artwork should be designed with that in mind:
the current level design is only temporary". So tilesets and kits are general building kits for the redesigned
rooms, not fitted to today's block footprints; renders over live rooms are previews only.

## Why the vines are wires: the facility runs on tree power (proposal, 2026-12-12)

The owner asked (verbatim): "There's still no core theme or explanation for why the vines appear to be wires with
plugs". The lead's proposal, to confirm with the owner:

- **Generator trees.** The lumber facility does not cut every tree: the biggest, oldest trees are tended as living
  power stations. A trunk access panel is a generator meter (a gauge, a few lights, a socket strip); the tree's sap
  and leaves make the power (a cartoon "bio-dynamo", the optimistic Mega Man idea of tech and nature working
  together).
- **Grown wiring.** The facility does not lay cable, it GROWS it: the cable-vines are engineered creepers trained from
  the generator trees along trellis brackets and branch anchors to the machines, nest pods and lights that need power.
  That is why they have insulation, a twist and leaves at once.
- **The plug.** A cable-vine ends in a plug because its job is to be plugged in. Plugged vines run in trays to a
  socket on a machine or a nest pod (decorative, dark, not climbable). A vine that hangs free, plug dangling, is
  unplugged slack the robots left hanging to plug in later: bright, full leaves, climbable.
- **Visible clues that tell the story without text:** generator panels on the trees that the cables leave from; a
  socket on each machine, pod and lamp with a cable-vine plugged in; a few empty sockets near the hanging plugs; the
  same cord colors on generator panels, trays and vines.

## The whole stage is in the woods (owner, 2026-12-12)

Owner (verbatim): "Not sure why some of the PNGs you shared have the sunset hills background since the whole stage
takes place in the woods, unless you mean for it to represent the cleared or felled sections of the woods". The
sunset came from the old 078 plan ("sunset in the boss room"). Rule from now on: every room is under the forest
(canopy, trunks, the Ansimuz forest background); sky shows only through a gap in the canopy where trees were felled,
and only if the owner wants a clearing.

## The one rule

**Tech is built WITH wood, not under it.** Every machine looks made on purpose: steel frames and plating with wood panels
and decks, brass fittings, painted panels, cables in trays. Tech is fitted to things, trained along things, housed in things. No
metal skin showing through peeled bark, no wires stuck on as an afterthought, no rust, grime or decay.

Test for any piece: "Would a cheerful robot carpenter have built this on purpose?" If it looks like damage, an invasion
or an accident, it is out.

## What is in and out

| Element | In | Out |
|---|---|---|
| Trees | Healthy, tended trees. A carved, hinged **bark door** that opens on a small control panel with lights; a **sap tap** with a copper tube; numbered **brass tags**; a **birdhouse junction box**; a carved **wooden bracket or pulley** on a branch | Peeled or torn bark showing metal skin; trees that are robots inside |
| Stumps | Clean cuts with a **sprouting sapling** or a **planter**; ring marks; a stool or a sign on top | Splintered, burnt or rotting stumps |
| Vines | **Power cables grown on purpose**: trained along wooden **trellis brackets** and **cable trays** on trunks, with bayou creeper woven in like a garden vine. The climbable vine hangs from a carved bracket or a pulley; it may keep the cartoon **plug** at the bottom | Loose wires, frayed cables (except a tidy stripped end), cables that pierce or strangle trees |
| Decorative cables | Darker, no shine, pinned flat to bark by brackets (the climbable-vs-decorative rule of `art/trees_r2/design_notes.md` stays) | Bright cords anywhere but a climbable vine |
| Logging | Neat **lumber stacks**, a **water-wheel sawmill**, a **plank log flume**, **plank walkways on stilts** over the mud, **rope-and-wood pulleys**, log rafts, sawhorses, signs, lanterns | Clear-cut wasteland, wreckage, smoke |
| Machines | Painted panels (Mega Man reds and blues), brass gauges, rivets in neat rows, wood-paneled casings, carved trim | Rust, grime, broken parts |
| Bayou | Mud, lily pads, moss, cypress, mist in the morning; nature and town side by side | Polluted water, dead trees |

## The enemies in this story

All are helpful machines that Wily reprogrammed; their design shows their old job.

- **LumberJoe / AxeJoe**: camp workers.
- **Gator ("Dredge Gator", `art/gator_r5`)**: a log-hauling and dredging helper. Keep the design; lean its colors and
  details toward a painted work machine (painted panels, brass gauge) rather than a war machine.
- **MockingBytes**: forest-monitor bird drones that live in the birdhouse boxes. Their nests can be built birdhouses.
- **The Mother MockingByte**: the guardian of their nesting station.
- **CanonHopper**: a cheerful machine gone wrong; already on theme.
- **Timber Walker** (078g, #220): a big logging machine of the camp.

## Palette

Warm woods and greens, plus the bright, saturated machine colors of Mega Man. NES colors (see `docs/ways-of-working/art.md`);
exceptions are allowed where they serve the look and are listed.

| Role | Colors |
|---|---|
| Wood (dark / mid / light / cut face) | `503000` / `AC7C00` / `FCA044` / `FCE0A8` (the stage's tiles keep their existing browns until 078f repaints them) |
| Foliage and moss | `005800` / `00A800` / `58D854` |
| Brass fittings, lights (warm) | `AC7C00` / `F8B800` / `FCE0A8` |
| Painted machine red | `A81000` / `F83800` |
| Painted machine blue, lights (cool) | `0000BC` / `0058F8` / `3CBCFC` |
| Steel (bolts, blades, rails) | `7C7C7C` / `BCBCBC` / `FCFCFC` |
| Mud | `503000` / `AC7C00` / `F8D878` (as `art/bayou_r1`) |
| Outline | `000000` |

Lights are small and few: a blink on a panel, a lantern, a gauge needle; never a light show.

## The stage as a tour

The stage reads as a visit to a working forest town, with more town as you go:

1. **Bayou edge** (rooms 1-12 today): quiet nature, a trail marker, a birdhouse, a sap tap; the first plank bridges.
2. **The mud and the stilts** (room14 intro): plank walkways on stilts, log rafts, lily pads, the first trellis cables
   and the climbable vine on a carved bracket.
3. **The village** (rest of room14, room13's canopy): tended trees with bark doors and tags, cable trellises, the plank
   flume, birdhouse nests of the MockingBytes, the Mother's nesting station.
4. **The sawmill and the felling yard at sunset** (pre-boss hall, boss room): the water-wheel mill, lumber stacks, the
   yard where Timber Woman works.

## What changes in the art made so far

- `art/vine_r4`: keep the cable and twist work; the tops become carved brackets / pulleys on branches (not cables
  splitting into the wood); keep the plug.
- `art/trees_r1`, `trees_r2`: the peeled bark becomes hinged bark doors and fitted instruments; cables run in
  trellis brackets and trays; keep the climbable-vs-decorative rule.
- `art/gator_r5`: recolor and detail toward a painted work machine.
- `art/mother_r2`: her nest can become a built nesting station (birdhouse tower).
- 078f (#235): its brief would change to "a bayou lumber village" (proposal for the owner).
