# Temporary files, working notes and one-time scripts

Read this file before you write working notes, a plan, a helper script, a generator or a draft. Where `temp/` is and
what goes in it is in the root `CLAUDE.md` ("Temporary files").

- **Working notes go in `temp/<task>/`** (owner, 2026-12-02, #436). Working notes, process logs, plans, review notes,
  research and anything else worth a record go in `temp/<task>/` at the repo root, for example
  `temp/<branch>/notes.md` and `temp/<branch>/plan.md`. They are git-ignored, never committed and not on GitHub. The
  only committed docs of a change are the ticket and the pull request (`tickets.md`). Where an older rule says
  "process log", "branch docs" or "notes", use `temp/<task>/notes.md`. Use the `temp/` of the main checkout, also
  from a worktree: `git worktree remove` deletes the worktree's own `temp/`.
- **A one-time script stays in `temp/`** (owner, 2026-11-17, branch `076a`). A script that makes or converts content
  once (for example a tile or sprite generator, a map remap or repaint, a check of a single change) is a temporary
  file, also when a branch uses it: keep it and its notes in `temp/<task>/`, not elsewhere in git. Commit only its
  output (the assets, the map). A tool goes in git only when it is meant for reuse, and then it goes in `utils/` with
  a `run.sh` and a `run_tests.sh`, like the other Python tools there.
