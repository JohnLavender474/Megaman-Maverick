# Lenses

The questions of each optional lens of `mega-code-review`. Read only the lenses that you run. The named docs hold the
rules; this file only says what to ask.

## `gameplay`: effect on play, and fun

**Worth it when** the diff changes an enemy, a boss, a hazard, a player move, a weapon, damage, a timing or a room.

**Rules:** `docs/ways-of-working/gameplay.md`; the design rules in the `level-designer` and `gauntlet-stages` skills for
rooms.

Judge from code, TMX and numbers. Write the numbers down first, in tiles and seconds: speed, reach, wind-up, active
time, pause, cooldown, health, damage. Compare them with the player (`MegamanValues.kt`, and the values of the other
characters) and with the view of 16 x 14 tiles (`ConstVals`).

- **Change:** what does the player now meet that was not there before? Does it also reach live levels that the ticket
  does not name? Search the TMX files for the entity, and keep only the maps that a `tmxMapSource`
  names.
- **Answer:** does the player have an answer to it with the default weapon and no upgrades? Can they dodge, block,
  outrun or outwait it, also in the tightest room that holds it?
- **Warning:** is there a pose, a sound or a pause before the danger, and is it long enough to see and react? Two
  states that look alike but act differently are a finding.
- **Fairness:** can it hit from off screen, at spawn, in a room transition, or with no gap after the last hit? Can it
  trap the player, or chain hits?
- **Exploit:** is there a spot or a rhythm that makes it harmless, stuck or endless?
- **Fun:** does it ask for a new decision, or only for more waiting or more health? Does it repeat with no change? Is
  the reward (an opening, a kill, a route) worth the risk?
- **Difficulty:** what does hard mode change? Does the harder version stay fair?

**Say what only a play test can settle** (feel, rhythm, look) under "Watch in the play test", with the old and new
values, not as a defect. Taste belongs to the owner: a question with options and a recommendation. Never launch the game.

## `design`: cleanness of the structure

**Worth it when** the diff adds a type, a shared helper, a parameter, a state or more than about 200 lines to one class.

**Rules:** `docs/CODE_STYLE.md`, "Design" (the style review reports its broken rules; do not report them twice);
`engine/README.md` and `core/README.md` for what belongs in which module; the package `README.md`.

- **Owner:** does each new state, tuning and function live on the type that owns the concern? Would the next reader
  look for it there?
- **Size:** what is the smallest design that does the same? Which flag, parameter, nullable or callback could go?
- **States:** can the fields hold a combination that means nothing? Would one enum or one object remove it?
- **Coupling:** must a caller know an order, a hidden field or a frame of reference to call it right? Can the signature
  say it?
- **Reuse:** does the repo already have this mechanism? Did the diff copy logic that now has two homes?
- **Growth:** did a class get a second job? Name the part that could move out, and what it would take.

A cleaner design is optional unless it breaks a rule of a doc. Give the gain and the cost, and say when to leave it.

## `correctness`: behavior, states and pooled entities

**Worth it when** the diff changes logic, a state machine, events, timers or `onSpawn`/`onDestroy`. Always for a fix.

**Rules:** the ticket and the pull request body; `engine/README.md` (life cycle), `core/README.md`, the
`utils/README.md` of `core` (scratch objects); `docs/ways-of-working/bugs.md` for a fix.

- **Scope:** does the diff do what the ticket says, and does it change a behavior that the ticket does not name?
- **States:** for each new state: who enters it, who leaves it, and what if the event that ends it never comes? Is
  each transition that the code requests allowed by the transition table? Do damage, freeze, stun, push and death end it
  cleanly?
- **Second spawn:** is every changed field set again in `onSpawn`? Does a listener, a target or a child from the last
  life stay behind?
- **Time and order:** does it depend on the order of systems, or on an event that arrives one frame later? What if two
  things happen in the same step?
- **Edges:** zero, negative and equal values; a division by a speed that can be 0; a missing or dead target; an empty
  list; a room transition or a level reset in the middle.
- **Callers:** does every other caller of a changed function still get what it needs?

## `gravity`: turned gravity and facing

**Worth it when** the diff uses positions, velocities, sides, `direction`, `facing`, fixtures or sprite flips.

**Rules:** `GravityFrame.kt` (the local frame), `WorldGravity.kt`; the notes on declarations that name a frame.

- Work each new formula out for `UP`, `DOWN`, `LEFT` and `RIGHT`, with both facings: 8 rows, not one.
- Is each value in the world frame or in the local frame, and does no line mix the two? The local frame mirrors two of
  the directions; a fixture or a sprite only rotates.
- Does code with `x` as "sideways" or `y` as "up" run for an entity that can turn?
- Are width and height swapped where the body is on its side?
- If a direction is not supported, does the code say so and fail fast, or is it silently wrong?

## `performance`: cost on weak hardware

**Worth it when** the diff adds work per frame or per physics step, a world query, a search, many entities or drawing.

**Rules:** `docs/CODE_STYLE.md`, "Allocation and pooled objects"; `core/.../utils/README.md`; `Performance.kt` for the
frame rates and physics steps; the `diagnostics-analyzer` skill for a measured problem.

- How often does it run: once, per frame, per physics step, per entity? Multiply it out for the worst room.
- Can it run less often, stop early, or skip when off screen or when nothing changed?
- What is the worst case of each loop, search or simulated path, not the common one?
- Is there hidden garbage: a captured lambda, boxing, a string, a `vararg`, a Kotlin collection call?
- Does the result stay the same at every step size of `Performance.kt`? Look for "per step" where "per second" is
  meant, and for a tolerance smaller than one step of movement.

Say which costs you computed and which need a capture. Do not report a cost that nobody can feel.

## `players`: co-op, PvP and characters

**Worth it when** the diff reads or changes a player, a target, the camera, damage, score, spawns or the HUD.

**Rules:** `core/.../players/README.md`; "Players through `players`" in `core/README.md`;
`docs/ways-of-working/levels.md` for a co-op level.

- With two players: which one does it choose, and what if that one dies, leaves the room or is out of view?
- Is state that belongs to one player kept per player, not once for all?
- In PvP: can it hurt, help or lock the wrong player?
- Does it hold for each class in `PlayerRoster.kt`, with its own body size, moves and weapons? Look for a cast to, or a
  value of, one character.
- Is player damage in `PlayerDamageNegotiator`, not on the damager?

## `tests`: do they guard the rules?

**Worth it when** the diff adds a rule of behavior, fixes a bug, or changes a test.

**Rules:** `core/src/test/AGENTS.md`; `docs/CODE_STYLE.md`, "Tests"; "Mutation checks" in `docs/ways-of-working/git.md`;
"Test debt" in `docs/ways-of-working/tickets.md`.

- List the new rules of behavior. Which test fails when each one breaks? A rule with no test is a finding; name the
  test that is missing.
- Can a test pass for the wrong reason: an entity that never spawned, an `if` around the assert, a loop over an empty
  list, an expected value computed by the code under test?
- Is it brittle: an exact frame count, a tuning copied as a number, an order that does not matter, state left by
  another spec?
- For a fix: does the test fail on the old code?
- Is a case checked in both facings, or at each physics step, only where the rule depends on it?

Name the 1 to 3 mutations that are worth a run. Do not run Gradle unless the user asks.

## `handover`: maps, assets, play checks and the pull request

**Worth it when** the diff has a TMX file, an asset or a new entity, or the branch is about to go to the owner.

**Rules:** `docs/ways-of-working/gameplay.md` ("Review before the play test" lists what to check for **every**
play check); `levels.md`, `assets.md` and `art.md` there; "Pull requests" in `tickets.md`; `.github/pull_request_template.md`.

- Go through that list for each play check, by reading the code and the TMX: command, room, spawn, weapons, the setup in
  the room, and that the check can show what it says.
- Does each new or changed spawn object name a class that exists, with the properties that its `onSpawn` reads?
- Is the changed map the live one (`tmxMapSource`)? Do its tiles agree with its blocks?
- Does each new atlas region that the code asks for exist, for every variant? Are new entities in `entity-tags.txt`, and
  is new art credited in `README.md`?
- Does the body follow the template, link its ticket, list each test map, and still match the code?
- Does a package `README.md` or a trap KDoc still tell the truth after this change?
