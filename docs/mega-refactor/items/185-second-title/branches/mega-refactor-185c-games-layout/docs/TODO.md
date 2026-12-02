# TODO: mega-refactor-185c-games-layout

## Tasks

Loose tasks that are not steps in `PLAN.md`.

## Backlog candidates

Ideas found during this branch that are out of scope. When the branch merges, make each one a
new item on `master` (a row in `ITEMS.md` and a folder in `items/`).

## Merge tasks: master-only docs

These files change only on `master` (`docs/mega-refactor/CLAUDE.md`, "Files"; `docs/ways-of-working/`). After the
squash of this branch, change each line on `master`. The line numbers are from the branch base.

| File:line | Old | New |
|---|---|---|
| `docs/mega-refactor/CLAUDE.md:291` | the run scripts, `lwjgl3:run` or the JAR | the run scripts, `maverick-desktop:run`, `lost-memories-desktop:run` or a JAR |
| `docs/mega-refactor/CLAUDE.md:293` | `./gradlew lwjgl3:jar` and the tests | `./gradlew maverick-desktop:jar lost-memories-desktop:jar` and the tests of each module |
| `docs/mega-refactor/CLAUDE.md:326` | the `--level` is a `LevelDefinition` entry | the `--level` is a `name` in the `levels` map of the title of the run script (`MaverickLevels`, `LostMemoriesLevels`) |
| `docs/mega-refactor/CLAUDE.md:330` | matches a class in the package of the layer's `EntityType` | matches a class `<root>.<packageSuffix>.<name>` under one of the title's `entityPackageRoots`, with the `packageSuffix` of the layer's `EntityType` |
| `docs/mega-refactor/CLAUDE.md:334` | `core:smokeTest` covers only `init()` | the `smokeTest` suites of `core`, `maverick-core` and `lost-memories-core` cover only `init()` |
| `docs/mega-refactor/CLAUDE.md:494-495` | a `LevelDefinition` entry `REFACTOR_TEST_<id>` of type `TEST_LEVEL` | a `LevelDefinition` `val REFACTOR_TEST_<id>` in `MaverickLevels` (and in `MaverickLevels.all`), with type `MaverickLevelTypes.TEST_LEVEL` |
| `docs/mega-refactor/CLAUDE.md:525` | it goes in the package of its `EntityType` | it goes in the package of its `EntityType`, in the module of the game whose test map uses it (`maverick-core` for a `RefactorTest<id>.tmx`), with a line in that module's `entity-tags.txt` |
| `docs/mega-refactor/CLAUDE.md:554` | the live TMX file that `LevelDefinition` names | the live TMX file that the level's `tmxMapSource` names |
| `docs/mega-refactor/_templates/branch/docs/SCOPE.md:54-56` | `core:test`, `core:smokeTest`, `lwjgl3:jar` | `core:test maverick-core:test lost-memories-core:test`, `core:smokeTest maverick-core:smokeTest lost-memories-core:smokeTest`, `maverick-desktop:jar lost-memories-desktop:jar` |
| `docs/mega-refactor/objectives/O6-safe-to-change.md:27` | `engine:test`, `core:test`, `core:smokeTest` and `lwjgl3:jar` pass | the Gradle step of `.github/workflows/ci.yml` passes (the tests and the smoke tests of each module, and the jar of each game) |
| `docs/mega-refactor/objectives/O2-multiplayer.md:166` | checks `core`, `engine` and `lwjgl3` main sources | checks the main sources of every module (`engine`, `core`, `desktop-common`, `maverick-core`, `maverick-desktop`, `lost-memories-core`, `lost-memories-desktop`) |
| `docs/mega-refactor/objectives/O4-level-and-gameplay-depth.md:58` | `LevelDefinition.kt:157` | `MaverickLevels.kt:201` (the `val REFACTOR_TEST_051`) |
| `docs/mega-refactor/objectives/O7-content-from-data.md:47` | search for `LevelDefinition.` comparisons in gameplay code | search for comparisons with a level `val` (`MaverickLevels.<NAME>`) or a level `name` in gameplay code |
| `docs/mega-refactor/objectives/O7-content-from-data.md:60` | 56 non-import `LevelDefinition.<NAME>` lines | a recount of the non-import `MaverickLevels.<NAME>` lines after the merge |
| `docs/ways-of-working/gameplay.md:7` | not even `lwjgl3:jar`; the run scripts (`./gradlew lwjgl3:run`) | not even a jar task; the run scripts (`./gradlew maverick-desktop:run`, `./gradlew lost-memories-desktop:run`) |
| `docs/ways-of-working/gameplay.md:19` | (`engine:test`, `core:test`); Do not run `lwjgl3:jar` | (`engine:test`, `core:test`, and the `test` task of the game module); Do not run a jar task (`maverick-desktop:jar`, `lost-memories-desktop:jar`) |

## Bug candidates

Bugs found during this branch. File each one in the bug tracker (see `CLAUDE.md`).
