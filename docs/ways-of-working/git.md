# Git and processes

Read this file before you commit, start or merge a branch, run Gradle or stop a process. It applies to every task.

- **Stage by path.** Never use `git add -A` or `git add .`. The owner keeps local edits during a play test (for
  example a muted run script), and other sessions change files. Run `git status --short` before each commit. Before a
  squash merge, run `git diff --stat <base> <branch>` with no path filter, and confirm the list of files.
- **The main checkout is shared.** All sessions that work on `master` use the same index there, and a plain
  `git commit` takes what another session staged. Before a merge or a commit in the main checkout, run
  `git status --short`. If a change is staged or modified that is not yours, commit it to `master` in its own
  commit first (by its paths), and then continue (owner, 2026-11-23). Stop and ask the owner only when the change
  conflicts with your merge or commit: it touches the same files, it does not compile, or it looks like half-done
  work of another session. Commit with explicit paths where you can, and check `git show --stat HEAD` after the
  commit.
- **Do not wait for other sessions; tell the owner** (owner, 2026-11-23, after `183b`: a wait loop on another
  session's Gradle run matched its own shell and hung for over 20 minutes). Never write a loop, a background wait or
  a poll that waits for another session's process (Gradle, a test JVM, a shell) to end. When you cannot run the build
  or the tests now (another session runs Gradle in the same checkout, memory is too low, or a run fails for a reason
  outside your change, for example `NoClassDefFoundError` from a parallel build), stop and tell the owner: which
  check, why it cannot run, and what is still open. The owner keeps track and says when to retry.
- **No waiters** (owner, 2026-12-02, #443: a subagent's `Monitor` on `tail -F` of its build log never ended, and
  the agent showed "waiting on one monitor" for hours after its report). Never start a command whose only job is to
  wait: no `Monitor`, no `tail -f` or `tail -F`, no `until`/`while ... sleep` loop, no `pgrep` poll, no `wait` on a
  process, no loop around `gh run watch`, `gh run list` or `gh pr checks`. In their place:
  - A command of up to 10 minutes runs in the foreground with a `timeout`.
  - A longer command (for example Gradle) runs itself with `run_in_background`. The harness notifies when it exits.
    Read the log only after the notification.
  - The CI of a pull request or a commit: `utils/github_board/run.sh ci-wait <pr|sha>` in the background. It is the
    one permitted wait, because it always ends by itself (`--timeout`, exit 3).
  - Start a CI wait only after the last push of a batch of work: when more fixes are about to follow, push them
    first, then wait once on the last commit. A newer push cancels the CI run of the older commit, so its wait only
    reports a cancel. When a push replaces a commit whose wait still runs, stop that wait at once (owner, 2026-12-17).
  - A subagent stops each background command that it started before its final report. A brief for a subagent that
    runs long commands repeats this rule.

  The hook `.claude/hooks/block-poll-loops.sh` blocks the `Monitor` tool, `tail -f`/`-F`, sleep loops,
  `pgrep -f` and `gradle --stop` (see "Free memory from Gradle").
- **Free memory from Gradle with `utils/gradle_daemons/run.sh stop-idle`**, never `./gradlew --stop` (owner,
  2026-12-17). `--stop` stops every daemon of the machine, also the busy ones: the owner's play test runs the game
  inside a daemon (`./run-game-*.sh`), and it died twice with "stop command received" when another session ran
  `--stop`. `stop-idle` signals only the daemons that `./gradlew --status` lists as `IDLE`. Stuck test JVMs are
  stopped by the owner's reaper hook, not by `--stop`.
- **Select a process by its PID.** Several sessions run Gradle at once on this machine. List the candidates with
  the PID, the age (`etimes`), the working folder (`readlink /proc/<pid>/cwd`) and the parent, keep only those whose
  folder is your worktree, and act on those PIDs. Never use `pkill -f <name>`, and never take `pgrep ... | head -1`
  as yours. (A `pkill -f` on 2026-11-11 stopped the test JVMs of other sessions.) A `pgrep -f` pattern also matches
  the shell whose command line holds it. A Gradle daemon's folder is `~/.gradle/daemon/<version>`, not the worktree.
- **CI runs the test suite of a pushed branch** (owner, 2026-12-05, branch `078i`). On a branch with a pull
  request, commit, push, and wait for CI with `utils/github_board/run.sh ci-wait <sha>` in the background. Do not run
  the full suite (`engine:test`, `core:test`) locally as well: CI runs it on each push. Run tests locally only when a
  result is needed before the push, and then only the target specs (see the next rule). A result is needed:
  - for a mutation check;
  - when the commit writes or changes a test, or fixes a failing CI check (owner, 2026-12-08, `078n`: a test fix was
    pushed with no local run). Run the specs that the commit touches, or the spec that failed in CI, and see them
    pass before the push. CI then runs the rest of the suite.

  When a push starts a new CI run, stop any local run of an older commit: its result no longer counts. The full
  automated checks before a merge or after a play-test round (`tickets.md`, `gameplay.md`) are the CI run of the last
  push.
- **Mutation checks: few, batched runs** (owner, 2026-11-16). A mutation check shows that a new test fails when its
  rule breaks. Each run recompiles `core`, so the cost is the number of Gradle runs, not the number of tests:
  - Scope: one mutation per rule (or per group of asserts on one rule), only for new or changed rules. Rules that a
    move keeps "rule for rule" are covered by the tests written on the old code; a move needs no new mutations.
  - Batch: put 3 to 6 independent mutations in one run. Each mutation breaks a different rule, and the failing case
    names show which mutation each failure belongs to. Split a batch only when 2 mutations make the same case fail.
  - Run only the target specs: `--tests 'full.package.ClassName'` (a `*Name` pattern finds nothing with Kotest).
  - Keep the compiler warm for the loop: run it with the daemon and the Kotlin compiler in the daemon, and a short
    idle time, so the daemon stops by itself after the loop:
    `./gradlew --daemon -Dorg.gradle.daemon.idletimeout=120000 -Pkotlin.compiler.execution.strategy=in-process ...`.
    Do not use `./gradlew --stop`: it stops the daemons of every session. After the loop, if memory is short,
    use `utils/gradle_daemons/run.sh stop-idle`.
  - Restore the code exactly after each run (`git diff` of the mutated file is empty, or equal to the uncommitted
    change it had before), and write the mutations and the failing cases in `temp/<branch>/notes.md`.

## Branches

Merges are in `tickets.md` ("Merge").

- **Worktrees.** The main checkout stays on `master`. Never switch branches in it (`git switch`,
  `git checkout <branch>`). Every other branch, whatever its type, goes in its own worktree in
  `.worktrees/<branch>/` (git-ignored): `git worktree add -b <branch> .worktrees/<branch> master`. `master`
  itself never goes in a worktree: work that belongs on `master`, such as a merge or an ad-hoc change, is done in the
  main checkout.
- **T3 Code worktrees.** T3 Code makes its own worktrees in `~/.t3/worktrees/Megaman-Maverick/`, with folder names that
  hide the branch. They are fine for the temporary checkouts of agents. Before you hand a branch to the owner to play
  or review, give it its worktree in `.worktrees/<branch>/` (owner, 2026-12-24): commit all work, run
  `git switch --detach` in the T3 checkout, then `git worktree add .worktrees/<branch> <branch>` in the main checkout,
  and copy the `temp/` files that the owner needs (for example play scripts). All later work on the branch happens
  there.
- **Names.** A branch of an item has the item ID plus a letter (`001a`, `001b`, ...) and is named
  `mega-refactor-<id><letter>-<slug>`, for example `mega-refactor-001a-package-rename`. A fix cut from an item's
  parent branch is `mega-refactor-<id>-fix-<slug>`, with no letter, and merges back into the parent (owner,
  2026-10-31). A bug fix is `fix/<slug>` (`bugs.md`).
- **Branch start.** Set the branch ticket to `status:active` (and the item ticket, if this is its first branch).
  Create the worktree from `master`, or from the parent branch when the item has one. Add the branch name to the
  ticket's `## Branches` list (`tickets.md`, "List each branch in its ticket"). After the first push, open
  the draft pull request (`tickets.md`).
- **Item start: merge target.** Before the first branch of an item starts, offer the owner a choice, with a
  recommendation, and write the answer in the item ticket's goal:
  - directly into `master`, each branch on its own: recommend it for a small item, or one whose branches are each
    safe to ship alone;
  - into a parent branch (below): recommend it for a major item (many files, an intermediate state that must not
    ship, or branches that only make sense together).
- **Small out-of-scope changes.** A very small quality-of-life change that is out of scope (for example a run
  script option or a docs line) may go into the current branch with no new approval. It must not change gameplay.
  Name it in the pull request ("Fix"). Anything larger, or anything that changes gameplay, needs a new ticket:
  propose it to the owner (`tickets.md`, "Ask before you create a ticket").
- **Parallel branches.** Before a branch starts and before it merges, look at the other active branches (the tickets
  with `status:active`, `status:review` or `status:tentative`; their worktrees or pull requests). Look for overlap,
  for example two branches that change the same classes or plan the same feature. Tell the owner of each overlap.
- **Small ad-hoc changes on `master`.** Code changes go through a branch. The exception is a small cleanup that the
  owner asks for (for example a wrong name, a misleading message or a missing test in code that a branch just
  merged). It must not change gameplay or belong to an active branch. It is one commit whose message says that it is
  a direct change to `master`, what it changes and why it did not go through a branch. It passes the build and the
  tests before the commit. A change to code comments only needs no build and no tests (owner, 2026-11-23). Anything
  larger needs a ticket and a branch, which the owner approves (`tickets.md`).

## Parent branches

An item that uses a parent branch collects its branches there before they reach `master`.

- **Name and worktree:** `mega-refactor-<id>-master`, in `.worktrees/mega-refactor-<id>-master/`. Create it from
  `master` when the item starts. It has no ticket of its own: the item ticket stands for it.
- **A branch of the item** starts from the parent. Its pull request has the parent as its base, and it squash-merges
  into the parent with the steps of "Merge" in `tickets.md`, compared with the parent, not with `master`. GitHub does
  not close the ticket on a merge into a parent, so close the branch ticket in the same step. Run the automated
  checks in the parent's worktree after the merge.
- **Keep the parent current:** after a code change reaches `master`, merge `master` into the parent and run the
  automated checks there. Then merge the parent into each active branch of the item that needs the change.
- **Merge the parent into `master`** when the item, or a set of its branches that the owner agrees on, is done:
  1. Merge `master` into the parent and run the automated checks.
  2. The owner plays the combined result with the play checks of the merged branches (the owner may choose a
     subset). A passed play test with no other request is the approval; the conflict rules of "Merge" apply.
  3. Open a pull request from the parent to `master` (`Part of #<item ticket>`), and merge it with
     `merge_method=merge` (a merge commit), with a message that lists the merged branches. Do not squash: each
     branch keeps its own squash commit, and the SHAs in `.git-blame-ignore-revs` stay valid.
  4. Update the tickets. If the item has more branches to come, keep the parent; otherwise remove its worktree and
     delete it.
- A branch of the item never merges directly into `master`. A `fix/` branch or a branch of another item still
  merges into `master`.
