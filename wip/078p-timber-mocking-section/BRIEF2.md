# Brief 2: the bayou + Mother MockingByte plan (owner direction, 2026-12-10 23:14)

Repo: `/home/claude/megaman-maverick` (Megaman Maverick, Mega Man fan game, Kotlin/LibGDX, NES look).
Working folder: `/home/claude/megaman-maverick/temp/mega-refactor-078p-timber-mocking-section/` (`$T`). Background:
`$T/BRIEF.md` (the first round; the facts about MockingByte, MockingByteEgg, MockingBit, MockingByteNest hold).
The three first-round designs are in `$T/designs/A|B|C/` (ideas only; the owner picked parts, below).

## The owner's direction (verbatim)

> There are some creative ideas here. As you might expect, my assessment of the mockups is that they're very
> roughshod and need serious deep refinement, but overall I like the creativity.
>
> I'm imagining something like the following:
> - The mocking bytes keep the "drop eggs from nests" behavior you described
> - The first room plays out almost exactly as already designed in the live stage, except remove the Lumber Joe. The
>   concept of his axes destroying the birds is introduced in a later stage.
> - The room that currently serves as the pre-boss room becomes the intro to the muddy bayou. This room teaches the
>   basics of logs, lilly pads, and mud. The mud acts like a combo of water and quicksand (see Desert Man's stage): the
>   player swims in it, but extra friction is applied. The mud-submerged part of the player appears as a silhouette
>   through the mud. The logs slightly bob when landed on, then start to sink into the mud, and rise when not stood
>   on. Lily pads bounce the player (see springy object). The green jumping enemy can stand, jump from, and slide on
>   the mud (sliding is like a water bug; needs new animation). This room later on reintroduces the mocking bytes into
>   the area with logs, springy lily pads, floating platforms and climbable vines.
> - I like the idea of a new "gator" enemy. Have Fable draw the gator artwork. Opus should design the behavior. The
>   gator depicted as snoring and asleep when not disturbed would be funny. The gator can spin to speed up its
>   assault. Make sure Fable is instructed to make the gator robotic and Mega-Man-like.
> - A "mother" mini boss is a cool idea. Have Opus design the new behavior spec, and have Fable draw the artwork.
>   Feathers as projectiles works. Spawning Mocking Bytes can be part of the fight. The bird can screech at the player
>   with a sound effect. The bird can drop a large white-and-black poop puddle which the player sticks too (applies
>   extra friction like mud does); poop gets swept away intermittently by flapping feathers, the bird landing on it,
>   or enough of the player jumping in it to make it splatter away
>
> One more thing: make sure GIFs are based on assessment of real code. Part of the roughness of the generated GIFs is
> that they don't depict interactions or physics that would look and feel like that in real gameplay

## Code facts already checked

- The "green jumping enemy" is `CanonHopper` (`entities/enemies/CanonHopper.kt`; frames `Enemies1/CanonHopper/`).
- The "springy object" is `SpringBouncer` (`entities/special/SpringBouncer.kt`).
- Desert Man's quicksand: `entities/special/QuickSand.kt` (also `SandReactionComponent`). Water: `special/Water.kt`,
  `IWater.kt`, `PolygonWater.kt`. Sinking platform: `blocks/FeetRiseSinkBlock.kt`. Climbable vine:
  `special/GrowingVine.kt` (has a `LADDER` fixture). Mini boss pattern: `bosses/PenguinMiniBoss.kt` and the Timber
  Walker of branch 078g (test map `RefactorTest078`), `AbstractBoss`.
- Live room13 is already changed on branch 078p: both LumberJoes are removed (owner).
- Gradle cannot run in this cloud session (the proxy blocks services.gradle.org). Nothing can be launched.

## Shared rules

- Read `docs/ways-of-working/README.md` and the files its table names for your task (`levels.md`, `art.md`,
  `gameplay.md`, `planning.md`; `docs/CODE_STYLE.md` for code). Read package READMEs next to code you study.
- Ground every number in the real code: cite `File.kt` and the constant or line. When you invent a number for a new
  entity, say so and give the reason (compare it with a real one, e.g. "as fast as `MockingBit.SPEED` = 8").
- 1 tile = 32 game px = `ConstVals.PPM`. The screen is 16x14 tiles. NES pixel = 2x2 game px.
- GIFs: only with the GIF kit in `$T/gifkit/` (built by a separate agent; it simulates the real physics and the real
  behaviors from the code). Never hand-animate positions.
- Everything is one branch, 078p (#512): no new tickets or branches. Write only in your own folder under `$T/`. No git, no Gradle, no edits to the repo outside `$T/`.
