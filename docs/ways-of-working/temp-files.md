# Temporary files, working notes and one-time scripts

Read this file before you write working notes, a plan, a helper script, a generator or a draft.

- **Temporary work files go in `temp/`** at the repo root (git-ignored by `**/temp/`), one subfolder per task, for
  example `temp/x-sabre-gifs/`. This includes working notes, plans, review notes, GIFs, sprite drafts, contact
  sheets, previews, level drafts and one-off helper scripts. Use it in place of a session scratchpad under `/tmp`, so
  that the owner can find the files later. Subagents write there too. Never commit files from `temp/`.

- **Working notes go in `temp/<task>/`** (owner, 2026-12-02, #436). Working notes, process logs, plans, review notes,
  research and anything else worth a record go in `temp/<task>/` at the repo root, for example
  `temp/<branch>/notes.md` and `temp/<branch>/plan.md`. They are git-ignored, never committed and not on GitHub. The
  only committed docs of a change are the ticket and the pull request (`tickets.md`). Where an older rule says
  "process log", "branch docs" or "notes", use `temp/<task>/notes.md`. Use the `temp/` of the main checkout, also
  from a worktree: `git worktree remove` deletes the worktree's own `temp/`.
- **A branch that must share its notes commits them in `wip/`, and deletes them before the merge** (owner,
  2026-12-16, branch `079b`; first done in `078p`). When the owner wants a branch's notes, ideas or design work on
  GitHub before the code exists (for example a branch created ahead of its implementation, or design work that
  another session takes over), commit them in `wip/<id><letter>-<slug>/` (for example `wip/079b-met-wall-jump/`),
  with a `README.md` that says what the folder holds and that it is deleted before the merge. Commit messages for
  it start with `<id><letter>: wip:`. The pull request body says in bold that the folder must be deleted before
  the merge. Delete it in the last commit before the merge: a `wip/` folder never reaches `master`. All other
  notes stay in `temp/<task>/`.
- **A one-time script stays in `temp/`** (owner, 2026-11-17, branch `076a`). A script that makes or converts content
  once (for example a tile or sprite generator, a map remap or repaint, a check of a single change) is a temporary
  file, also when a branch uses it: keep it and its notes in `temp/<task>/`, not elsewhere in git. Commit only its
  output (the assets, the map). A tool goes in git only when it is meant for reuse, and then it goes in `utils/` with
  a `run.sh` and a `run_tests.sh`, like the other Python tools there.
