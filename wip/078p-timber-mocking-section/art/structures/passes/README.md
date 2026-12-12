# Critique passes

Question of every pass: is this a designed building with a purpose and a silhouette, or planks thrown together? Does
it have pizazz? Does it sit in Ansimuz's world and in the lumber facility of THEME.md?

| Pass | Looked at | Finding | Change |
|---|---|---|---|
| p1 | First kit sheet; the fort rebuilt (`p1_fort_before_after_first_kit`) | The fort reads as a gate with a sign, a pylon, a booth and a tower at once: the gain comes from giving cells different roles, not from the pixels. Chevron boards 4 px wide were noise at game scale | Chevron boards 8 px wide |
| p2 | Hall, boss room, room6, room5 (`p2_*`) | Room6 reads as a mill. Horizontal boards with butt joints read as bricks; the lumber stack too. The hall's back wall (seam every 4 px) was as busy as the side walls and merged with them. The autotiler made a column of nodes inside the floor | No butt joints; stack redrawn as aligned board ends on stickers; back wall with a seam every 8 px, a dado rail and horizontal boards below; node only by stamp or over a single post |
| p3 | Concept sheet, fort, hall (`p3_*`) | The booth had the same yellow cap as everything else: no silhouette of its own. Saw teeth were single dots, the emblem read as a gear with studs | Red corrugated roof on the booth (his coil reds); teeth as blocks with a lit leading half; back posts fill their cell |
| p4 | Boss room (`p4_*`) | Only a ceiling and one post are wood there: beam + nodes alone is thin for the boss room | Crane beam: hazard sleeves, two pulleys with hooks, the sign between two small emblems; pylon over the door |
| p5 | Fort and mill next to Ansimuz's own preview and the bridge's mill screen, same scale (`p5_cmp_*`) | Same grammar as his frame + rock + coils; same reds as the bridge saw; nothing reads as a second artist. The infill is the trunk color, the frame is lighter: built wood stays apart from trees by the frame and the gaps | none |
| p6 | Check by script + seam matrix (`p6_*`) | The two truss tiles each ended in half a gusset plate (a light and a shade line met in the middle of a plate) | Truss drawn as one 2-tile drawing that wraps; plates cross the seams. 115 edge checks pass |
| p7 | Room6 whole, close-ups (`p7_*`) | The two long posts of room6 were only shaft + strap for 12 and 23 tiles; stack and teeth confirmed at 4x | Emblem plate at eye height and a hazard sleeve near the foot on both posts |
| p8 | Final build, all renders, check (`p8_*`) | The footprint check found 5 decor cells of room5 inside block objects: the cells under the left deck are empty in the map but solid (blocks 124,29 11x5 and 135,29 5x14). Answers below | Braces and lamp under that deck removed, railing shortened; the check now fails on any decor in a block |

## Answers at p8

- **Designed, or planks thrown together?** Designed. Each structure has a frame, bays, edges that say what a
  surface is, and a purpose that can be named (gate, pylon, booth, hall, mill, retaining wall, crane). No tile
  repeats more than a bay.
- **Silhouette?** Fort: the pylon with its lamp, the red-roofed booth, the tower with the medallion. Mill: stepped
  storeys with nodes at the corners. The silhouettes are those of the block objects, so they are only as strong as
  the map's shapes: the boss room is still a ceiling and a post.
- **Pizazz?** The emblem (three sizes), the sign, lit windows, the truss, the log course. Weakest: the boss room and
  the rooms that only the autotiler has touched (2, 3, 4, 7).
- **Ansimuz's world, THEME.md?** His metal, his reds, his crystal greens, the stage's wood; frame + infill + heroes
  as in his preview. Tech built with wood: steel joints, plates and lamps on a timber frame; nothing rustic, nothing
  damaged.
