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
- **Work in progress that other branches or sessions need goes in `wip/`, and reaches `master`** (owner,
  2026-12-18, branch `078p`; replaces the 2026-12-16 rule that deleted `wip/` before the merge). `temp/` is for
  files with no purpose on `master` (research notes, old art versions, previews); `wip/` is the shared scratchpad
  for design work that a later branch will build on, for example the art and specs of a section that the next
  branch makes. Rules:
  - One folder per task: `wip/<id><letter>-<slug>/` (for example `wip/079b-met-wall-jump/`), with a `README.md`
    that names the task, its ticket and what the folder holds.
  - Only the latest version of each piece. Old rounds, previews and finished art go to `temp/<task>/`, so that
    `master` does not carry them for ever.
  - Only the folder's own task changes it. Other branches read it.
  - Delete the folder in the branch that finishes its task (when its last branch merges), or when the task is
    dropped.
  - Commit messages for it start with `<id><letter>: wip:`.
- **A one-time script stays in `temp/`** (owner, 2026-11-17, branch `076a`). A script that makes or converts content
  once (for example a tile or sprite generator, a map remap or repaint, a check of a single change) is a temporary
  file, also when a branch uses it: keep it and its notes in `temp/<task>/`, not elsewhere in git. Commit only its
  output (the assets, the map). A tool goes in git only when it is meant for reuse, and then it goes in `utils/` with
  a `run.sh` and a `run_tests.sh`, like the other Python tools there.
