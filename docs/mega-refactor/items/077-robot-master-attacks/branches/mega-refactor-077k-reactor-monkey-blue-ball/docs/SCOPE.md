# Scope: mega-refactor-077k-reactor-monkey-blue-ball

Status: approved (owner, 2026-12-01, in the request; small branch, no brief)

## Scope

- Recolor the calm Reactor Monkey ball from green to a Cherenkov blue (NES palette blues) in every frame where it is drawn:
  `Projectiles1/ReactorMonkeyBall/0..3.png` and `explode.png`, and the held ball inside the monkey frames of
  `ReactorMonkey`, `ReactorMonkey2` and `ReactorMonkey3` (throw, tell, skip release and their damaged versions).
- Not changed: the red mad ball (`ReactorMonkey2/ReactorMonkeyBall/mad/*`), the monkey's own body colors (eyes, core,
  steam), Reactor Man, his shots, the drips, the stage tiles and backgrounds, and all code.
- Credit: the `Reactor Monkey` entry of the root `README.md` already names the original and the Fable update; no
  new line.

- Added 2026-12-01 (owner, after round 1): the monkey's death explosion takes the colors of his body (the magenta
  `D800CC` and `940084` family) in place of green: `ReactorMonkey3/ReactorMonkey/blast.png` and the blast and crack
  pixels of `blow_apart.png`. His hair, eyes and debris greens stay.
- Added 2026-12-01 (owner): fix the `TubeBeamerV2` beam that draws one tile into the block for one frame
  (`TubeBeamerV2.kt` growth step). See `NOTES.md`.

## Contract

- Intended change: the calm ball, its explosion and the held ball show blue; green no longer shows on the ball.
- Must not change: every other region of the 4 atlases (names and pixels, checked by script after the repack),
  the ball's sizes, frame counts and timings.
- Checks: `core:smokeTest` (regions), a script check of the unchanged regions, and the play checks in the PR.

## Steps

1. Fable art agent: plan the blue palette and recolor the ball pixels (frames in `assets/sprites/frames/`).
2. Main session: repack the changed atlases with TexturePacker (`Basic`), check unchanged regions by script.
3. `core:smokeTest`, push, PR with play checks.
