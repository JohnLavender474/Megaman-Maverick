# Gameplay and play tests

Read this file before you change gameplay that the owner play-tests in rounds (a moveset, a boss, timings, damage),
or before you write play checks or hand over a play test.

## Play test and checks

- **Do not launch the game** (the run scripts, `lwjgl3:run` or a JAR) during
  a branch, also not as a short smoke launch (owner, 2026-11-06: the game windows distract the owner). To check that
  the code compiles, use Gradle (`./gradlew lwjgl3:jar` and the tests). To check
  that a level or a room loads, use the review before the play test. Launch the game only when the owner asks. Put
  this rule in each subagent brief.
- **Review before the play test** (owner, 2026-11-06: the owner often runs only some checks, and a skipped check must
  still be correct). Before you ask the owner to play:
  1. The automated checks pass.
  2. Dispatch one code-review subagent with the branch diff, the ticket goal, the play checks, `docs/CODE_STYLE.md`
     and the rule "do not launch the game". Use an available model from any provider that can review the Kotlin code
     and validate the play checks. Use a second agent only when one cannot hold the diff and the checks.
  3. It reviews the diff (bugs, behavior changes that the ticket does not name, the code style) and makes sure that
     **every** play check compiles, launches and runs as written:
     - the command is valid: the `--level` is the `name` of a `MaverickLevels` level, the `--room` is a room of the live TMX with a player spawn in it, and
       each other option value (for example `--weapons`) is valid;
     - the level loads: each layer name has a builder or is skipped on purpose, each spawner `name` resolves to a
       class under `com.megaman.maverick.game.entities`, the required spawn properties are present with the right types,
       object references point to objects that exist, and the rooms have painted `tiles`;
     - the code does not throw at start: new or changed entities get through `init()` and `onSpawn()` with the spawn
       properties of the map (the `smokeTest` suite covers only `init()`), and new code on the level start path has no
       missing asset or bad cast;
     - the check can show what it says: the room holds the setup that the check describes, and the result follows
       from the code.

     The `mega-code-review` skill with the lenses `correctness handover` covers this review.
  4. Fix each real finding, run the automated checks again, and review the fixed parts again. Then hand over the
     checks and mark the pull request ready (`tickets.md`). While the branch has test debt, hand over the checks
     and keep the pull request a draft (`tickets.md`, "Test debt").
- **One play test, after the implementation** (owner, 2026-10-23). The owner knows the baseline behavior: ask for a
  baseline run only for a check whose current behavior is unclear, and say why.
- **Order of the checks.** Experimental checks (new or changed behavior) come before control checks (existing
  behavior did not change) (owner, 2026-10-30); a fix after an experimental check means the control checks run again.
  Within each group, the simplest launch comes first: 1 player before 2, the default mode before `--mode coop` or
  `--mode pvp`, no extra flags before extra flags (owner, 2026-11-20).
- **Group checks into one launch where it makes sense** (owner, 2026-12-07, PR #497: 6 checks with the same command
  were listed apart). Checks with the same command that one play session can cover are one check: the command once,
  then each thing to look at, in the order the session reaches it. Grouping comes before the experimental-then-control
  order. Keep a check apart only when it needs other flags, a fresh start (an earlier step changes the state it
  needs), or a session too long to play at once.
- **Format of the handover.** A list, not a table. First the worktree as a `cd` command in its own inline code span
  (for example `cd /home/johnlavender/IdeaProjects/Megaman-Maverick/.worktrees/<branch>`), then each full command in
  its own inline code span on its own line, followed by what to look at. The pull request body has the same commands
  with no `cd` (`tickets.md`). Example:
  - `./run-game-alpha.sh --level REFACTOR_TEST_029 --room enemy_aim`: `Met` and `SniperJoe` face
    Megaman on both sides, aim and fire.
- **A `--room` on every check**, also in real levels, so the owner never plays a level from its start. Several checks
  in one level each get their own `--room`. For a boss, give the room before the boss room (the room that holds the
  boss `Gate`; a `game_rooms` object with `event=boss` is the boss room), or the nearest room before it with a player
  spawn, and say so. Do not name the boss room. Find the rooms in the live TMX file that `tmxMapSource` names.
- **A boss check adds `--heartTanks all --healthTanks all`** (owner, 2026-11-10), except when the check is about
  health or tanks. With either option the game does not write the save file.
- **Play scripts** (owner, 2026-11-20, branch `077g`). With the handover, write one script per check in
  `<worktree>/temp/play/`, named `play-1.sh`, `play-2.sh`, ... in the order of the checks. Each prints its check
  number and what to look at, `cd`s to the worktree and runs the run script with the full options; extra arguments
  pass through. When the checks change, rewrite the folder. Give the folder path in the handover.
- Real levels stay in the checks where the behavior depends on real level content or on the level type (for example
  a `MARIO_LEVEL` sound), and as one short sanity pass of a real stage. Test maps are in `levels.md`.

## Rounds and check content

- **Iterate fast; test when the design is final.** While the owner play-tests and changes a moveset or a feel (a
  boss's attacks, timings, motion), each round is: change the production code and hand it back for
  play. Do not run Gradle (not even `lwjgl3:jar`): the run scripts (`./gradlew lwjgl3:run`) compile the change when
  the owner launches, so a build of your own only adds a wait. Do not write new unit tests, run mutation checks,
  update broken tests or dispatch review agents in these rounds.
  A brief for a subagent in such a round carries these limits, and asks for no measurement sweeps and no GIFs, unless
  the owner asks for them (owner, 2026-12-22, branch `077j`: an agent spent almost 1.5 hours on proof of a design that
  one play test could reject).
  When the owner says the moveset is final, do one pass: tests for the final design, mutation checks, the full
  automated checks and the review before the play test. Meanwhile, keep the spec in plain words: one line per rule of
  behavior that must stay true (and one line per existing test that a round broke), in
  `temp/<branch>/test-debt.md`, and list the same items under `Test debt:` in the pull request body. The pull request
  stays a draft while that line is there (`tickets.md`, "Test debt"). The final pass turns each item into a test and
  deletes the line. The merge rules do not change: a branch still merges only with every check passed. (Owner, 2026-11-14, branch `077a`: waiting for test rewrites at each
  boss change was too slow.)

- **No JAR build during a play test round.** After the play checks are handed over, push each fix and let CI run
  the tests (`git.md`, "CI runs the test suite of a pushed branch"); run no local Gradle task in the worktree, and
  no jar task (`lwjgl3:jar`): the owner's next launch compiles the change. The full automated checks run once, when
  the round closes. (Owner, 2026-11-14, branch `024a`: the play test already covers the JAR build.)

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
