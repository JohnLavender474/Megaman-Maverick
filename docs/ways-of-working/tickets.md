# Tickets, the board and pull requests

Read this file before you create, change or close a ticket, open a pull request, or merge. It applies to every task.

2026-11-28, owner: all work on Maverick is tracked as GitHub issues ("tickets") in this repo, shown on one GitHub
project board linked to the repo. Each change is reviewed in a pull request linked to its ticket.

2026-12-02, owner (#436): GitHub is the single source of truth. Each change writes only two docs, both concise:

| Doc | Holds |
|---|---|
| The ticket | The problem and the goal. |
| The pull request | `Closes #<ticket>`, what changed, why it was done this way, and the tests. |

There are no other committed process docs: no item or branch folders, no plans, scopes, briefs, logs or roadmaps,
and no plans or specs as ticket comments. Working notes go in `temp/<task>/` (`temp-files.md`). The one exception
is a task's `wip/` folder, deleted when the task is done (`temp-files.md`).

## The board

- One board covers all Maverick work: the mega refactor, bugs, fixes, art, levels, tooling. Its "Auto-add to project"
  workflow adds every issue and pull request of the repo, so a new ticket needs no step to reach it.
- The board's Status column has `Idea`, `Planned`, `Blocked`, `In progress`, `In review`, `Done` and `Dropped`.
- **The `status:<s>` label is the source of truth**, because every session can set a label through the REST API. The
  board's Status field needs GraphQL, which Claude on the web cannot use. The workflow
  `.github/workflows/board-status.yml` sets the Status field within seconds of each label change, close or reopen
  (and adds a ticket that the board missed), with the repo secret `PROJECT_TOKEN` and the repo variable
  `PROJECT_NUMBER`. When a pull request is marked ready for review, the same workflow gives the tickets it closes
  `status:review`. If the board drifts (for example after the token expired), run the workflow by
  hand (Actions → Board status → Run workflow, also from the phone) or `utils/github_board/run.sh sync --project <number>`
  on the laptop: both fix every card at once.

| Label | Board Status | Meaning |
|---|---|---|
| `status:idea` | Idea | Under discussion. Not agreed yet. |
| `status:planned` | Planned | Agreed, but no branch exists yet. |
| `status:blocked` | Blocked | It waits for other tickets. The ticket body names them. |
| `status:active` | In progress | A branch exists and work is in progress. |
| `status:review` | In review | The pull request is open for the owner's review and play test. |
| `status:tentative` | In review | Implemented, but not merged. The owner holds it until a design decision; the worktree stays. A ticket comment gives the reason. |
| `status:dropped` | Dropped | Abandoned, and closed as "not planned". A ticket comment gives the reason. |
| (closed, completed) | Done | Merged or fixed. Remove the status label when you close it. |

Change the label when the status changes, and keep only one `status:` label on a ticket.

## Tickets

| Kind | Title | Labels |
|---|---|---|
| Mega-refactor item | `Item <id>: <name>`, for example `Item 007: JSON save slots` | `mega-refactor`, `item`, `type:<type>`, `status:<s>` |
| Branch of an item | `Item <id><letter>: <goal>`, for example `Item 190a: Rush Jet goes through Rush` | `mega-refactor`, `branch`, `status:<s>` |
| Fix branch of an item (`mega-refactor-<id>-fix-<slug>`) | `Item <id>-fix: <goal>` | `mega-refactor`, `branch`, `status:<s>` |
| Bug | the bug in one line | `bug`, `area:<engine/core/content/build>`, `verified:<yes/no/question>`, `gameplay-change` when the fix changes how the game plays (`bugs.md`) |
| Other work | what it does, in one line | `enhancement`, `documentation` or no label |

Two more labels can go on any kind of ticket (owner, 2026-11-30):

- `performance`: the ticket is about frame time, GC, memory or load cost. These matter most on weak hardware.
- `priority:<p>`, one per ticket, so that the owner can rank tickets at a glance. A grouped ticket takes the highest
  priority of its rows, and its body gives each row its own priority.

| Label | Meaning |
|---|---|
| `priority:critical` | Lag or a hitch that players on weak hardware surely feel. Fix first. |
| `priority:high` | Likely felt on weak hardware, or a bug that players can see. |
| `priority:medium` | A real cost or bug, but small or only in some rooms. |
| `priority:low` | A rare case or a minor cost. |
| `priority:nitpick` | A clean-up with no felt effect expected. |

### Items and IDs

- An item is one feature or change. It can need more than one branch. Each item has a 3-digit ID (`001`, `002`, ...).
  Never reuse an ID; a dropped item keeps its ID. `000` is reserved.
- **A new item is a ticket only.** Create it only when the owner asks for it or approves it ("Ask before you
  create a ticket"). It gets its ID from the helper, never by hand:
  `utils/github_board/run.sh new-item --name "<name>" --type <type> [--depends 190] [--goal "..."] [--status planned]`.
  It creates the ticket with the placeholder title `Item ???: <name>`, then gives it one more than the highest item
  ID among the tickets with a lower number (plus one for each placeholder among them) and renames it. GitHub never
  gives two tickets the same number, so parallel sessions cannot take the same ID. If a run stops after the ticket
  exists, finish it with `run.sh new-item --resume <ticket number>`; a placeholder left behind holds an ID, so do not
  delete it. `--dry-run` prints the next ID without creating a ticket.
- **Item ticket body:** a bulleted list with the type and "Depends on", then the problem, the goal and the branches. When an owner
  decision changes the goal or the scope (for example the merge target, `git.md`), edit the goal.
- When an item is too big or too vague, propose a split to the owner. Only after the owner approves it, split it into
  new items and drop the old one with a comment that names the new IDs.
- The `Item <id>` prefix keeps the item IDs that the docs, the branch names and the commits use. The GitHub number
  (`#42`) is only the link. In docs and commits, refer to an item by its ID (`after 016`), and add the number where a
  link helps (`016` (#57)).
- **Pack small follow-ups into one item** (owner, 2026-12-01, item `193`). When small follow-ups come up together
  (for example the follow-ups of one branch: a tweak to a fight, an art pass, an atlas repack), propose one item
  with one ticket, one branch and one pull request for all of them, not one each. This keeps the board and the
  pull requests few. Propose to split off only a part that is large, or that needs a decision the others do not wait
  for. Create the tickets only after the owner approves.
- **A branch ticket is a sub-issue of its item ticket.** Create it only when the owner asks for it or approves it:
  when the branch starts, or earlier when the branch is planned ahead (`status:planned` or `status:blocked`). One
  branch does all the work of a ticket unless the owner approves a split. A merged branch closes its ticket; the item
  ticket closes as completed when its last branch merges and the item needs no more.
- **List each branch in its ticket** (owner, 2026-12-02). When you create a branch, add its name to the description of
  the ticket it works on (the branch ticket, or the bug or other ticket), as a bullet under a last section
  `## Branches`. Do this before the first push, so that a branch with no pull request yet is still found from its
  ticket. When a branch is dropped or deleted unmerged, strike its bullet through (`- ~~name~~ (dropped)`) and keep
  it, so that a branch kept locally can still be found.
- **Lists in ticket and pull request bodies are bulleted lists** (owner, 2026-12-02): one item per bullet, not a
  comma-separated line.
- **Dropped:** close the branch or item ticket as not planned with `status:dropped`, close its pull request, and give
  the reason in a ticket comment. Move unfinished work of a dropped branch into the item ticket's goal, or into a new
  ticket when the owner approves one.

### Other ticket rules

- **Ask before you create a ticket** (owner, 2026-12-10, branch `078p`: three branch tickets #516-#518 were created
  without asking). Claude creates no ticket (item, branch, bug, sub-issue or other), and splits no work into new
  tickets or branches, unless the owner asks for it or approves it in the session. This holds for every rule in the
  docs that says to create, file, make or split a ticket. When a ticket would help (an idea or a bug outside the
  branch scope, a split, a follow-up), ask the owner: the proposed title and a recommendation. Keep working while
  you wait. Until the owner approves, the idea goes in `temp/<task>/notes.md`.
- **One parent issue per kind of bug, one sub-issue per stage** (owner, 2026-12-01). A bug kind that shows up in
  many stages (for example visible background switches, #425) has one parent issue. Each sub-issue covers one whole
  stage and fixes every case of that kind there. A new case goes into its stage's sub-issue as a comment; propose a
  new sub-issue only for a stage that has none yet.

## Commands (REST only)

GitHub GraphQL is blocked in cloud sessions, so `gh issue create` and `gh pr create` fail there. Use `gh api` with the
REST routes in every setup, so that one set of commands works everywhere:

```bash
R=repos/JohnLavender474/Megaman-Maverick
jq -n --arg t '...' --rawfile b body.md '{title: $t, body: $b, labels: ["bug", "area:core"]}' |
  gh api $R/issues --input -                                         # a new item: use run.sh new-item
echo '{"labels": ["status:active"]}' | gh api $R/issues/<n>/labels --input -   # add a label
gh api $R/issues/<n>/labels/status:planned -X DELETE                 # remove a label
gh api $R/issues/<n>/sub_issues -X POST -F sub_issue_id=<id of the branch ticket, not its number>
gh api $R/issues/<n> -X PATCH -f state=closed -f state_reason=completed   # or not_planned
gh api $R/pulls -f title='190a: ...' -f head=<branch> -f base=master -F draft=true -F body=@pr.md
```

- **Send a body file and labels as JSON** (2026-11-30, tickets #403 and #404). `-f body=@file` sends the path as the
  text, and `-f 'labels[]=...'` next to `-F body=@file` attached no labels. Build the request with `jq --rawfile` and
  `--input -` as above, then check the created ticket: its body starts with the text, and it has its labels.

## Pull requests

- Each branch, including `fix/` and docs branches, gets a pull request to its merge target (`master`, or the item's
  parent branch, `git.md`). Open it as a draft as soon as the branch has its first push; the CI run of the push is the
  automated check where Gradle cannot run. To wait for the CI result, run
  `utils/github_board/run.sh ci-wait <pr|sha>` in the background (`git.md`, "No waiters"). It exits 0 when all runs
  pass, 1 when a run fails, and 3 on timeout.
- The first line of the body links the ticket: `Closes #<branch or bug ticket>`. A pull request of an item that has
  no branch ticket uses `Part of #<item ticket>`. GitHub closes the ticket only when the pull request merges into
  `master`; for a merge into a parent branch, close the ticket in the same step.
- The rest of the body follows the template in `.github/pull_request_template.md`, and nothing more (owner,
  2026-12-12: the owner reads no PR descriptions, only copies the play-test commands). Four parts:

  | Part | Holds |
  |---|---|
  | Summary | 2-3 sentences: what the pull request does. No list of new tests, files or classes; the owner reads the code. |
  | `## Notes` | Only on request: something specific the owner asked to have in the description. Otherwise the section does not exist. |
  | Test maps | The path of each test map, in its own line (below). Left out when there is no test map. |
  | `## Play test` | One command per check, each followed by what to look at (`gameplay.md`). No worktree `cd`. Left out when the pull request has no play test. |

  **Test map paths** (owner, 2026-12-24, PR #602). When the pull request adds, changes or is play-tested in a test
  map, the description lists the path of each such map from the repo root, each in its own inline code span on its
  own line, for example `assets/tiled_maps/tmx/RefactorTest209.tmx`. The owner opens the maps in Tiled, and finding
  a map's name and path by hand is slow.

  Review findings, process notes, the CI result and the reasons for a design go in a PR comment or in
  `temp/<branch>/`, not in the body. Update the body when the play checks change.

  Example:

  ````markdown
  Closes #391

  A falling `LavaDrop` is now destroyed 1 s after it leaves the camera view, and a hanging drop gets the standard
  event cull. Before, a drop that fell into a pit updated for the rest of the session.

  ## Play test

  - `./run-game-debug.sh --level FIX_TEST_LAVA_DROP_CULL --room ground --debugShapes`: a drop over the
    floor hangs, falls and splats as before.
  - `./run-game-debug.sh --level FIX_TEST_LAVA_DROP_CULL --room pit --debugShapes --logTags MegaGameEntity`:
    a drop that falls into the pit logs `onDestroy()` about 1 s after it leaves the view.
  ````
- **Test debt.** Test debt is a test that the branch still owes: a rule of behavior with no test yet, or an
  existing test that the branch broke (`gameplay.md`, "Iterate fast; test when the design is final"). While the
  branch has test debt:
  - the body has a `Test debt:` line right after the summary, with one bullet per open item, so that the debt
    shows on GitHub and not only in `temp/<branch>/test-debt.md`;
  - the pull request stays a draft, also when a play-test round is handed over.

  When the last item is paid, delete the `Test debt:` line. The pull request is marked ready only when its body has
  no `Test debt:` line. If a round adds debt to a ready pull request, add the line again and convert the pull request
  back to a draft (`gh pr ready <n> --undo` on the laptop; in a cloud session, ask the owner to convert it).

  ```markdown
  Test debt:

  - the fireball is not spawned inside a wall;
  - `MechaDragonPhaseTest` broke: the phase 2 health threshold changed.
  ```
- When the work is ready for the owner, and the body has no `Test debt:` line, do the review before the play test
  (`gameplay.md`), mark the pull request ready for review (`POST .../pulls/<n>/ccr/ready_for_review` in cloud sessions; the workflow then sets its tickets
  to `status:review`), and give the link with the play checks. The owner reviews the diff in the pull request at
  the same time as the play test (owner, 2026-11-28).
- **Review rounds.** The owner comments on the pull request. Read the comments with
  `gh api $R/pulls/<n>/comments`, `.../issues/<n>/comments` and `.../pulls/<n>/reviews` (threads in cloud sessions:
  `GET .../pulls/<n>/ccr/review_threads`). Fix them in new commits on the branch and push: the pull request keeps the
  history. Reply to each thread with what was done. Do not resolve a thread that the owner has not answered; the
  owner resolves it. A fix that changes code that a play check runs means the owner runs that check again: say which
  checks.
- While the review is open, give the pull request link again at the end of each message that reports changes, fixes
  or a review result, so that the owner does not have to scroll back for it.
- Review comments from Claude itself go in the pull request only when the owner asks for them.

## Merge

1. **Approval.** The owner's report that the play test passed with no other request, remark or question is the
   approval to merge (owner, 2026-11-06); an approving review is also the approval. Do not ask "may I merge?". Do not
   merge when the owner reports a problem, asks for a change or asks a question, while a review thread is open,
   while the branch has unpushed fixes, or while the pull request is a draft or its body has a `Test debt:` line. A
   passed play test while the line is there is not an approval: pay the debt first, then ask for the approval. The approval covers only the branch that the owner tested. Merge one branch
   at a time.
2. **Compare with the target.** If the target changed since the branch last took it in, run
   `git diff --stat <branch>...master`. `master` is protected (owner, 2026-12-02): a pull request merges only when
   it is up to date with `master` and the CI checks `gradle`, `utils-pytest` and `utils-node` pass. So merge `master`
   into the branch in its worktree, push, and wait for CI. If the new changes touch the same files or systems as the
   branch, also run the automated checks locally and tell the owner the result.
3. **Conflicts and risks.** Before the merge, look at the other active branches again (`git.md`, "Parallel branches").
   - Simple conflicts (the right result is clear from the two sides and keeps the behavior of both: imports,
     independent hunks next to each other, a list that both sides added to, docs): resolve them, and run the automated
     checks again.
   - Stop, do not merge, and tell the owner the files, the branches and the risk, with options and a recommendation,
     when a conflict is substantial (both sides change the same logic, the result needs a design choice, or it can
     change gameplay), when the checks fail after the resolution, or when another active branch can conflict with
     this merge or depends on behavior that it changes.
4. **Squash merge** (owner, 2026-11-30): every pull request merges as one squash commit, also when the owner merges
   it on the GitHub page ("Squash and merge"). The one exception is the merge of an item's parent branch into
   `master`, which uses a merge commit (`git.md`, "Parent branches"). Rebase merge is off. Merge with the pull request's squash merge, not
   a local `git merge --squash`, so that GitHub records the pull request as merged and closes its ticket:
   `gh api $R/pulls/<n>/merge -X PUT -f merge_method=squash -f commit_title='<branch goal> (#<n>)' -F commit_message=@msg.txt`.
   The commit message lists the main changes. `-F` reads the file; `-f` sends the path as the message.
5. **Update the main checkout** and nothing more:
   `git fetch --depth=50 origin master && git merge --ff-only origin/master` (no depth in a full clone). Do not run
   the build or the tests on `master` (owner, 2026-12-02, #436). Do not wait for the CI run of the `master` push, and
   do not keep the session or the worktree for it: the owner checks the CI of `master` by hand (owner, 2026-12-17).
6. **`.git-blame-ignore-revs`:** if the branch has a mechanical commit that the file lists (for example a rename),
   replace its branch SHA with the SHA of the squash commit, in a separate commit on `master`. Branch SHAs do not
   exist on `master` after a squash.
7. **Tickets:** check that the branch ticket is closed. If the item needs no more branches, close the item ticket as
   completed and remove its status label.
8. **Clean up:** right after the squash merge, with no wait for CI on `master` (owner, 2026-12-17). The session is
   then ready to be settled. `git worktree remove .worktrees/<branch>`, then `git branch -D <branch>` (after a squash,
   git does not see the branch as merged, so `-d` refuses). GitHub deletes the remote branch at the merge. If
   an empty folder stays behind (Gradle can leave an empty `.gradle` folder), remove it with
   `rmdir .worktrees/<branch>/.gradle .worktrees/<branch>`; `rmdir` removes only empty folders.

- **Stacked pull requests.** When a pull request merges and another pull request has its branch as the base,
  retarget that pull request to `master` (`gh api $R/pulls/<n> -X PATCH -f base=master`), merge `master` into its
  branch, and push. After a squash, the old base commits are not on `master`, so without the `master` merge the pull
  request shows the base's changes again or has conflicts.
