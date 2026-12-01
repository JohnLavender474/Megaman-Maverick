# Notes: mega-refactor-077k-reactor-monkey-blue-ball

## Decisions

- 2026-12-01, owner accepted the recommendation: the monkey's eyes stay green in the crack frames of `blow_apart`;
  the outer blast ring uses his body magenta `D800CC`; the ball explosion stays cyan.
- 2026-12-01, owner: fold the `TubeBeamerV2` beam overshoot into this branch. Owner accepted the recommendation:
  clamp the growth step to the contact point (the beam drew one extra tile inside the block for one frame), with a
  `TubeBeamerV2Test` case, and one play check on the giga laser.
- Not in scope: a beam that hits a target in the middle of a tile still shows its last tile up to 31 px past it, in
  every frame (cells are whole tiles). The boss rooms are tile-aligned. No owner decision asked yet.
