# Process log: mega-refactor-007a-json-save-slots

## Status

- State: active
- Ticket: #241
- Goal: First pass of 5 JSON save slots with a `SaveStorage` interface; no legacy import (owner, 2026-11-26)
- Done: `PLAN.md` steps 1 to 4 (docs, storage and schema, game and UI, tests); not compiled here
- Next: push, draft PR, CI run as the first compile and test check; review before the play test; owner reviews the PR
- Brief: in chat (Claude on the web, `claude-web.md`)
- Blocked: no local Gradle (the proxy blocks the Gradle and Maven hosts)

## Entries

Add one dated entry for each work session. Put the newest entry at the bottom.

## 2026-11-26

- Branch started from the phone. Owner decision: no backwards compatibility, 5 slots in total. Draft PR, no HTML brief.

## 2026-11-26 (implementation agent)

- Scan of `master` at `2ebb704`; `SCOPE.md` (approved by owner decision 2026-11-26), `PLAN.md`, `NOTES.md` and
  `TODO.md` written. Decisions made without the owner are in `NOTES.md`.
- Implementation, in 3 code commits (storage and schema; game, screens and titles; tests).
- Gradle: `./gradlew` not tried (its wrapper downloads from `services.gradle.org`, blocked on 2026-11-25). The system
  Gradle 8.14.3 (`/opt/gradle`) ran once:
  `gradle --no-daemon core:test lost-memories-core:compileKotlin desktop-common:compileKotlin`. It failed at plugin
  resolution in 10 s: the proxy answers 403 for `plugins.gradle.org`, `repo.maven.apache.org`, `oss.sonatype.org` and
  `dl.google.com`. No `kotlinc` is installed. So nothing was compiled and no test ran: `engine:test`, `core:test`,
  `core:smokeTest`, `lwjgl3:jar` and `lost-memories-desktop:jar` are **not run**. The CI run of the PR is the first
  check. The code was reviewed by reading only.
- Mutation checks: not run (no Gradle). To do with the first local or CI-backed run: break the newer-version refusal in
  `SaveSlots.write`, the unknown-name skip in `SaveFileJson.readNames`, the backup move in `FileSaveStorage.write`, and
  the slot bounds `require` in `SaveSlots.fileName`; each must fail a case of `SaveSlotsTest`, `SaveFileJsonTest` or
  `FileSaveStorageTest`.
- `GameStateWeaponsTest` ("weapons are not in the save") now goes through `SaveFileJson` in place of `fromString`.
- Package docs: new `state/saves/README.md`; `titles/README.md` updated for `saveFolderName`. Root `CLAUDE.md` changes
  wait for the merge (`NOTES.md`, "Docs outside the branch folder").

## 2026-11-26 (confirm dialog)

- Owner decision: every save asks for confirmation, also for an empty slot. `SaveSlotScreen` has a YES/NO confirm state in SAVE mode; BACK cancels. Not compiled (no Gradle here); CI is the check.

## 2026-11-26 (test coverage review)

- Review of the save tests against `SCOPE.md` and `NOTES.md`. The first tests covered the main rules; gaps were: the
  round trip of every level, tank, enhancement and difficulty; unknown health tanks and enhancements; duplicate names;
  a missing `version` and more wrongly typed fields; slot independence when another slot holds a save; `write(0)`;
  a newer version in one slot not blocking another slot; the `.bak` and corrupt-file rules through `SaveSlots` on
  `FileSaveStorage` (unreadable overwrite keeps the bad text as `.bak`, a corrupt file does not fall back, a newer
  version leaves the folder unchanged, a crash between the moves keeps the `.bak`); `applyTo` clearing tanks and
  enhancements; and `PreferencesSaveStorage` (no test at all).
- Added cases to `SaveFileJsonTest`, `SaveSlotsTest` and `FileSaveStorageTest`, and the new
  `PreferencesSaveStorageTest` (uses the test `FakePreferences` of `players/`).
- Not unit tested: `SaveSlotScreen` and its confirm dialog (GL and menu input), and `MegamanMaverickGame.saveState`,
  `loadSavedState` and the save folder choice (they need the whole game object). The manual checks of `SCOPE.md` cover
  them.
- Gradle not run (blocked, see the entry above). The tests were reviewed by reading only; CI is the first run.

## 2026-11-29

- `master` merged in (17 commits behind, no conflict). A trial merge with `187a` (#30, which merges first and also changes `MainMenuScreen.kt`) has no conflict.
- Review before the play test: one Sonnet code-review agent (the diff, the contract, no launch). No compile error after the merge. Findings: (1) a save over an unreadable slot replaces the old `.bak` with the damaged file (owner question); (2) an IO error in `FileSaveStorage` throws uncaught from the slot screen (accepted: fail fast); (3) a version written as `99.0` or `"99"` reads as unreadable (nit, kept); (4) the contract line for `--difficulty`/`--heartTanks` missed the YES step and the way to the save screen (fixed in `SCOPE.md`); (5) `--saveFile` takes any path text (dev flag, kept); (6) root `CLAUDE.md` text of `--saveFile` (at the merge, as `NOTES.md` says); (7) Kotlin `arrayOf` in `SaveSlotScreen` (fixed to `gdxArrayOf`; the literal booleans go to Java methods, which take no named arguments); (8) BACK from the slot list puts the main menu cursor on START NEW GAME and, with `187a`, replays the title entrance (noted for the owner).
- Play scripts in `temp/play/` of the worktree.

## 2026-11-30 (play test feedback)

- Owner: the slot screen title was drawn in the blue bar, not in the black strip above it. `font.draw` takes the top
  of the text, so the title at row 11 hung down over the bar line (10.88 tiles). `TITLE_ROW` is now 11.6, inside the
  strip (10.88 to 11.94 tiles, measured on `menu_screen_bkg_v2.png`). Not compiled here; CI is the check.
- PR body rewritten to the template of `tickets.md`.
- Owner nit: the slot row says `1 LEVEL` for one completed level, `<k> LEVELS` otherwise.
