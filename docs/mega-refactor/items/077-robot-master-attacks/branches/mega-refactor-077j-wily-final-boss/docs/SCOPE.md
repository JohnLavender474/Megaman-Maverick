# Scope: mega-refactor-077j-wily-final-boss

What this branch changes and why, and its contract. Write this file after the scan and before
`BRIEF.src.html`. This is Claude's record. The owner approves the brief, not this file. If the scope
changes later, update this file and the brief, and ask the owner again.

- Status: draft
- Approved: <date, or "no">

## Goal

A refined Dr. Wily final fight (`WilyFinalBoss`, the boss room `wily_room` of `WILY_STAGE_3`): difficulty per mode,
one clear damage rule for the blinking ship, and better art, motion and attacks in all 3 phases.

Prepared on `master` on 2026-12-01, before the scan. The sections below hold the inputs for the scan; they are not a
scope yet.

## Item

`077` (#117), branch ticket #417. The item goal and decisions in `ITEM.md` apply (new and panic attacks, mixed aims,
a richer death; a boss with health phases gets its harder attacks in its last phase).

## Owner's notes (2026-12-01)

From the play test of `fix/wily-final-boss-level-reset` (PR #416). Not done in that fix.

1. **Difficulty.** The fight is too easy in normal mode. The current hard fight is a better reference for the new
   normal fight, and the hard fight gets more difficult.
2. **Blinking ship damage.** After phase 1 is beaten, the ship blinks as it rises off screen and cannot damage the
   player. The blinking ship that falls back down from the ceiling can damage the player. The two must match: the
   mismatch confuses the player.
3. **Look and feel.** General cleanup and refinement of the sprites, the animations and the movements. Notably:
   - the ship: its look, feel, speed and weight;
   - the laser beams go through the floor: they need a good-looking collision with the floor;
   - the balls launched from the ship's mouth are weak (look and effect);
   - phase 2: the boss does not use its tentacles to their full potential;
   - phase 3: too repetitive, and the look and feel need refinement.
4. **Player hidden behind the boss.** The ship and the capsule always draw over the player, so a player behind them
   cannot see where they are. Find ideas to handle it. Owner's suggestion: the player's silhouette blinks at a fast
   interval while the boss covers the player. This can apply to other cases in the game where a large sprite draws
   over the player: the brief asks whether the branch makes it a shared draw rule or keeps it to this fight.

The visible background change in the two rooms before the boss room is a level issue, not part of this branch: see
bug #418 (`WILY_STAGE_3`, `room8` and `room9`).

## Bug folded in

- #304 "Refine the final Dr. Wily boss fight" (owner, 2026-10-29): candidate 1, the two air platforms in `wily_room`
  (objects 656 and 657) stop the boss projectiles and Mega Man's head; candidate 2, in phase 3 the fake capsule's
  missiles hit the floor before their first turn when the capsule is at a low spawn point (723, 724). The ticket body
  holds the facts, the `file:line` references and the possible fixes. The brief asks the owner which candidates to
  take.

## Current state

What the scan found: the classes, call sites, events and data involved, how they connect, and
their problems. Use `file_path:line` references.

Inputs for the scan: `WilyFinalBoss.kt` (3 phases), `WilyFakeCapsule.kt`, `HomingMissile.kt`,
`BigAssMaverickRobotOrb.kt` (shared with 5 other entities), `DrWily.kt`, the map `WilyStage3_v4.tmx`. The defeat end
(`onDefeatEnd()`) changes in PR #416; start from `master` after it merges.

## In scope

## Out of scope

## Affected areas and risks

The files and systems this branch touches, and what could break.

## Overlap with other branches

## Objective check

The always-on rules in `objectives/README.md` and the rules of the linked objectives that this branch
can affect. Effect: `helps`, `no effect`, `waiting` or `conflict`. A conflict goes to the owner before
approval.

| Rule | Effect | Note |
|------|--------|------|

## Open questions

## Steps

Only for a small branch (see "Planning" in `docs/mega-refactor/CLAUDE.md`). Other branches use `PLAN.md`.

# Contract

The behavior that this branch changes on purpose, the behavior that it must not change, and how to
check them. Do the checks before the branch merges, and write the result in the branch process log.

## Automated checks

- [ ] `./gradlew engine:test` passes.
- [ ] `./gradlew core:test` passes.
- [ ] `./gradlew core:smokeTest` passes.
- [ ] `./gradlew lwjgl3:jar` builds.
- [ ] The review before the play test (see `docs/mega-refactor/CLAUDE.md`) finds that every
  manual check compiles, launches and runs as written. No game launch.

## Manual playthrough

| Level | What to check |
|-------|---------------|

## Behaviors to check

Behaviors that are not tied to one level, for example the pause menu, death and respawn, game
over, or the save state.

## Intended changes

Gameplay changes that this branch makes on purpose. Leave empty if there are none.
