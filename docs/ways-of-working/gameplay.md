# Gameplay iteration

Read this file before you change gameplay that the owner play-tests in rounds (a moveset, a boss, timings, damage).

- **Iterate fast; test when the design is final.** While the owner play-tests and changes a moveset or a feel (a
  boss's attacks, timings, motion), each round is: change the production code and hand it back for
  play. Do not run Gradle (not even `maverick-desktop:jar`): the run scripts (`./gradlew maverick-desktop:run`) compile the change when
  the owner launches, so a build of your own only adds a wait. Do not write new unit tests, run mutation checks,
  update broken tests or dispatch review agents in these rounds. Small changes are made directly, not through an agent.
  When the owner says the moveset is final, do one pass: tests for the final design, mutation checks, the full
  automated checks and the review before the play test. Meanwhile, keep the spec in plain words: one line per rule of
  behavior that must stay true (and one line per existing test that a round broke), in the branch
  `docs/TEST-DEBT.md`. The final pass turns each line into a test. The merge rules
  do not change: a branch still merges only
  with every check of its contract passed. (Owner, 2026-11-14, branch `077a`: waiting for test rewrites at each
  boss change was too slow.)

- **No JAR build during a play test round.** After the play checks are handed over, a fix runs only the unit tests
  (`engine:test`, `core:test`, and the `test` of the game module), and only when the owner says no game runs from the
  worktree. Do not run a jar task (`maverick-desktop:jar`, `lost-memories-desktop:jar`):
  the owner's next launch compiles the change. The full automated checks run once, when the round closes. (Owner,
  2026-11-14, branch `024a`: the play test already covers the JAR build.)

- **A play check's `--room` names a room with a player spawn.** `--room` needs a `player` layer spawn inside that
  room, and the launch fails if it has none (most boss and mini-boss rooms have none). Before you hand over a launch
  command, read the TMX by script and list the rooms that hold a player spawn. If the room to check has none, give the
  nearest room before it that has one, and say how far the player must go from there. (Owner, 2026-11-30, branch
  `077i`: `--room mini_boss_room_2` failed at launch; the spawn is in `room12`.)

- **A play check gives the weapons that the path to the check needs.** When the owner must pass a gap, a wall or a
  fight before the check (for example a Rush Jet gap, or a boss weakness that the check expects), add
  `--weapons <ids>` (or `--weapons all`) to the launch command. Before you hand over the command, read the rooms from
  the start room to the check and list the weapons they need; the ids are the `WeaponDef` ids of the character's
  loadout. (Owner, 2026-12-01, bug `#413`: the play check did not give the weapons needed to reach the fight.)

- **A check of a hit area adds `--debugShapes`.** When a play check asks the owner to judge a damage, hit, shield or
  contact area (its size, its position or when it is on), add `--debugShapes` to the launch command. Make sure the
  entity puts that fixture in its debug shapes (`DrawableShapesComponent`), and add it if not, so the area shows.
  (Owner, 2026-11-30, branch `077i`: a check of the ball explosion damager radius came without the flag.)

- **A rare timing is checked by a unit test, not a play check.** When a fix is about a timing that is hard to reach
  in play (a hit in one short state, a defeat right after one attack) and its result is a state that a test can read
  (an animation key, a destroyed entity), a unit test that drives the public flow replaces the play check, with a
  mutation check. Keep a play check, through a test map or a `Test*` entity, when the owner must judge a look or a
  feel. (Owner accepted the recommendation, 2026-11-30, branch `078h`: phase 2 during the `MoonHead` wake, and the
  slam asteroids at its defeat.)

- **Damage to the player per fight goes in the player damage table.** Set what a fight's damagers do to the player in
  `PlayerDamageNegotiator` (`players/`), one entry per damager tag, not in a value on the damager class. When a damager
  class is shared by several owners (for example `BigAssMaverickRobotOrb`, used by 3 bosses), the entry chooses by its
  owner: `dmgNeg { if ((it as X).owner is SomeBoss) 1 else 3 }`, and the `else` keeps the damage of the other owners.
  Then one place holds the whole damage of a fight. (Owner, 2026-11-14, branch `077a`: every damager of the intro
  boss does 1 bit.)
