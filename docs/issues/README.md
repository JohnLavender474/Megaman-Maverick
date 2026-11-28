# Bugs

Bugs and behavior questions are GitHub tickets with the label `bug` (owner decision, 2026-11-28). Until then each bug
was a Markdown file in this folder; those files moved into tickets, and the table at the end maps each old file to its
ticket. Refactor ideas are not bugs: they are mega-refactor items (see `docs/mega-refactor/CLAUDE.md`).

The ticket format (title, labels, body) and the commands are in `docs/ways-of-working/tickets.md`.

## Rules

- One ticket per bug. Its body starts with a list: `verified`, `area`, `gameplay-change`, `found-by` (the branch or
  session, and the date) and the related items. Then the sections `Where`, `What happens`, `What should happen`,
  `How to reproduce`, and optional `Notes`.
  - `verified: yes`: confirmed by reading the code or by a test. `verified: no`: found by reading; needs a check in
    the game. `verified: question`: maybe intended; the owner decides. Each value is also a label.
  - `gameplay-change`: whether the fix changes how the game plays (the label `gameplay-change` when yes).
- Any session can file a bug ticket at once, also from a branch: a ticket cannot conflict with another branch.
- A fix goes in its own branch `fix/<slug>` off `master`, with a short contract: what changes and what must not
  change, and the named checks for both. Put the short contract in the pull request body (`Closes #<bug ticket>`).
  A fix reads the always-on rules in `docs/mega-refactor/objectives/README.md`, and a conflict goes in the short
  contract.
- A fix that changes gameplay lists its play checks in the short contract, with each full command and what to look
  at. Use the format in "Test maps" in `docs/mega-refactor/CLAUDE.md`: a list, the worktree path first, experimental
  checks before control checks, and a `--level` and `--room` on each check. List a control check for each live level
  that the change can affect. When the scope of a fix grows, update the short contract and its checks in the same
  session.
- Choose the home of a new bug (owner decision 2026-11-23):
  - **Fold it into an item** when the item rewrites the buggy code anyway, so a separate fix would be thrown away.
    Write the bug in the item's `ITEM.md` (section "Bugs folded in": what happens, `file:line`, found by) and later
    under "Intended changes" in the branch contract. Make no ticket. Add one line to "Folded into items" below.
  - **Make a bug ticket and a `fix/` branch** when players feel the bug before the item lands, or when the fix stands
    alone. If an item is related, name it in the ticket ("related items"). The item does not copy the fix: its
    contract keeps the fixed behavior like all other behavior.
- A refactor branch that must change the buggy behavior of an open bug names the ticket in its contract (the
  "Contract" part of `SCOPE.md`) under "Intended changes".
- A merged fix closes its ticket through `Closes #<n>`. A bug closed without a fix (not a bug, or not worth it) is
  closed as not planned, with a comment that gives the reason.

## Folded into items

Bugs that an item fixes as part of its own rewrite. They have no ticket; the item's `ITEM.md` holds the facts.

| Bug | Item | Found |
|-----|------|-------|
| `Bat` and `FloatingCan` set the re-path interval from a tier event, and the mapping looks inverted | [`010`](../mega-refactor/items/010-fixed-tick/ITEM.md) | 2026-11-23 |
| `WorldSystem` loops on `accumulator >= fixedStep` but subtracts `fixedStep / fixedStepScalar` | [`010`](../mega-refactor/items/010-fixed-tick/ITEM.md) | 2026-11-23 |
| `LaserRules` casts a polygon block shape to `GameRectangle` (`ClassCastException` on a `GroundSlope`) | [`182`](../mega-refactor/items/182-polygon-ceilings/ITEM.md) | 2026-11-23 |
| `build-game.sh` unzips `jdk.zip` on every platform, also after a Linux `.tar.gz` download | [`185`](../mega-refactor/items/185-second-title/ITEM.md) | 2026-11-23 |
| `build.gradle:85` `version = '$projectVersion'` in single quotes, so the version is not filled in | [`185`](../mega-refactor/items/185-second-title/ITEM.md) | 2026-11-23 |

## Old bug files

The files that were in this folder until 2026-11-28, and their tickets. Old docs link the files; follow the
ticket instead (the file is in git history).

<!-- old-bug-files -->
