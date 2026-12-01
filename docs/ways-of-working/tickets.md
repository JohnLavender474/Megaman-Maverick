# Tickets, the board and pull requests

Read this file before you create, change or close a ticket, open a pull request, or merge. It applies to every task.

2026-11-28, owner: all work on Maverick is tracked as GitHub issues ("tickets") in this repo, shown on one GitHub
project board linked to the repo. Each change is reviewed in a pull request linked to its ticket. The local index
`docs/mega-refactor/ITEMS.md`, the bug files in `docs/issues/` and Diffity are retired. The old files stay in git
history; `docs/issues/README.md` maps each old bug file to its ticket.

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
| `status:blocked` | Blocked | It waits for other tickets. The ticket body or the branch `process-log.md` names them. |
| `status:active` | In progress | A branch exists and work is in progress. |
| `status:review` | In review | The pull request is open for the owner's review and play test. |
| `status:tentative` | In review | Implemented, but not merged. The owner holds it until a design decision. |
| `status:dropped` | Dropped | Abandoned, and closed as "not planned". The ticket gives the reason. |
| (closed, completed) | Done | Merged or fixed. Remove the status label when you close it. |

Change the label when the status changes, and keep only one `status:` label on a ticket.

## Tickets

| Kind | Title | Labels |
|---|---|---|
| Mega-refactor item | `Item <id>: <name>`, for example `Item 007: JSON save slots` | `mega-refactor`, `item`, `type:<type>`, the objective IDs (`O1` ...), `status:<s>` |
| Branch of an item | `Item <id><letter>: <goal>`, for example `Item 190a: Rush Jet goes through Rush` | `mega-refactor`, `branch`, `status:<s>` |
| Bug | the bug in one line | `bug`, `area:<engine/core/content/build>`, `verified:<yes/no/question>`, `gameplay-change` when the fix changes how the game plays |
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

- **Pack small follow-ups into one item** (owner, 2026-12-01, item `193`). When small follow-ups come up together
  (for example the backlog candidates of one branch: a tweak to a fight, an art pass, an atlas repack), make one item
  with one ticket, one branch and one pull request for all of them, not one each. This keeps the board and the
  pull requests few. Split only a part that is large, or that needs a decision the others do not wait for.
- **A new item gets its ID from the helper, never by hand:**
  `utils/github_board/run.sh new-item --name "<name>" --type <type> --objectives O4,O9 [--depends 190] [--goal "..."] [--status planned] --folder <repo root>`.
  It creates the ticket with the placeholder title `Item ???: <name>`, then gives it one more than the highest item
  ID among the tickets with a lower number (plus one for each placeholder among them), renames it, and with
  `--folder` copies the item template with the ID and the ticket filled in. GitHub never gives two tickets the same
  number, so parallel sessions cannot take the same ID. If a run stops after the ticket exists, finish it with
  `run.sh new-item --resume <ticket number> --folder <repo root>`; a placeholder left behind holds an ID, so do not
  delete it. `--dry-run` prints the next ID without creating a ticket.
- The `Item <id>` prefix keeps the item IDs that the docs, the branch names and the commits use. The GitHub number
  (`#42`) is only the link. In docs and commits, refer to an item by its ID (`after 016`), and add the number where a
  link helps (`016` (#57)).
- **A branch ticket is a sub-issue of its item ticket.** Create it when the branch folder is prepared or the branch
  starts, whichever is first. A merged branch closes its ticket; the item ticket closes when its last branch merges and
  the item needs no more.
- **Item ticket body:** one line with the type, the objectives (the first is the main one) and "Depends on", a link
  to `ITEM.md`, and the goal. Long-form docs stay in the repo: `ITEM.md`, `NOTES.md` and the branch folder. Decisions
  and open questions still go in `ITEM.md` (see `docs/mega-refactor/CLAUDE.md`).
- **Bug ticket body:** a list with `verified`, `area`, `gameplay-change`, `found-by` and the related items, then the
  sections `Where`, `What happens`, `What should happen`, `How to reproduce`, and optional `Notes`. The resolution is
  the closing pull request or commit; add a comment when it is not obvious.
- **One parent issue per kind of bug, one sub-issue per stage** (owner, 2026-12-01). A bug kind that shows up in
  many stages (for example visible background switches, #425) has one parent issue. Each sub-issue covers one whole
  stage and fixes every case of that kind there. A new case goes into its stage's sub-issue as a comment; make a new
  sub-issue only for a stage that has none yet.
- **A ticket is not a branch-only file**, so a branch can file a ticket at once, also a bug it finds or a backlog idea.
  A new mega-refactor item still needs its folder on `master` (see "New item" in `docs/mega-refactor/CLAUDE.md`).
- The rules for the content of a bug (when to fold it into an item, when to fix it alone) are in
  `docs/issues/README.md`.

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
  parent branch). Open it as a draft as soon as the branch has its first push; the CI run of the push is the
  automated check where Gradle cannot run. To wait for the CI result, run
  `utils/github_board/run.sh ci-wait <pr|sha>` in the background, not a hand-written loop. It exits 0 when all runs
  pass, 1 when a run fails, and 3 on timeout.
- The first line of the body links the ticket: `Closes #<branch or bug ticket>`. A pull request of an item that has
  no branch ticket (a docs-only draft scope, say) uses `Part of #<item ticket>`. GitHub closes the ticket only when
  the pull request merges into `master`; for a merge into a parent branch, close the ticket in the same step.
- The rest of the body follows the template below, and nothing more (owner, 2026-11-30: PR bodies were long reports).
  Keep it very concise: a few lines per section, one line per play check. Decisions, review findings and process
  notes go in the branch docs (`SCOPE.md`, `NOTES.md`, `process-log.md`) or in a PR comment, not in the body.
  Update the body when the fix, the tests or the play checks change.

  | Section | Holds |
  |---|---|
  | `## Problem` | What is wrong or missing, as the player or the developer sees it. |
  | `## Fix` | What the branch changed to solve it. |
  | `## Tests` | An overview of what the automated tests cover (the new or changed test classes), and the CI result. |
  | `## Play checks` | One command per check, each followed by what it covers. No worktree `cd`. A branch with no play check says so and why. Each `--room` holds a player spawn: check the TMX by script first (`docs/ways-of-working/gameplay.md`; owner accepted the recommendation, 2026-11-30, PR #413). |

  Example:

  ````markdown
  Closes #391

  ## Problem

  A `LavaDrop` that falls past all blocks (into a pit) never splats and is never culled: it falls and updates for the
  rest of the session.

  ## Fix

  - A falling drop is destroyed 1 s after it leaves the camera view. A drop above the view counts as in view, so it
    still falls into it.
  - A hanging drop gets the standard event cull, the same as its `LavaDropSupplier`.

  ## Tests

  - `LavaDropCullTest`: in view, out of view, above the view, a hanging drop off camera, the cull removed on respawn.
  - CI: pass.

  ## Play checks

  - `./run-mega-man-maverick-debug.sh --level FIX_TEST_LAVA_DROP_CULL --room ground --debugShapes`: a drop over the
    floor hangs, falls and splats as before; the supplier keeps its rate.
  - `./run-mega-man-maverick-debug.sh --level FIX_TEST_LAVA_DROP_CULL --room pit --debugShapes --logTags MegaGameEntity`:
    a drop that falls into the pit logs `onDestroy()` about 1 s after it leaves the view.
  ````
- When the work is ready for the owner, mark the pull request ready for review (`POST .../pulls/<n>/ccr/ready_for_review`
  in cloud sessions; the workflow then sets its tickets to `status:review`), and give the link with the play checks.
- **Review rounds.** The owner comments on the pull request. Read the comments with
  `gh api $R/pulls/<n>/comments`, `.../issues/<n>/comments` and `.../pulls/<n>/reviews` (threads in cloud sessions:
  `GET .../pulls/<n>/ccr/review_threads`). Fix them in new commits on the branch and push: the pull request keeps the
  history. Reply to each thread with what was done. Do not resolve a thread that the owner has not answered; the
  owner resolves it. Write each round in the branch process log: the number of threads and what was done (fixed,
  answered, decided by the owner, dismissed). A fix that changes code that a play check runs means the owner runs
  that check again: say which checks.
- While the review is open, give the pull request link again at the end of each message that reports changes, fixes
  or a review result, so that the owner does not have to scroll back for it.
- Review comments from Claude itself go in the pull request only when the owner asks for them.

## Merge

- The merge rules of `docs/mega-refactor/CLAUDE.md` ("Branch merge") hold for every branch. The approval is the
  owner's report that the play test passed with no other request, or an approving review; do not merge while a
  review thread is open.
- **Prefer the squash merge** (owner, 2026-11-30): every pull request merges as one squash commit, also when the
  owner merges it on the GitHub page ("Squash and merge"). The one exception is the merge of an item's parent branch
  into `master`, which uses a merge commit (see "Parent branches" in `docs/mega-refactor/CLAUDE.md`).
- Merge with the pull request's squash merge, not a local `git merge --squash`, so that GitHub records the pull
  request as merged and closes its ticket:
  `gh api $R/pulls/<n>/merge -X PUT -f merge_method=squash -f commit_title='<branch goal> (#<n>)' -f commit_message=@msg.txt`.
  The commit message lists the main changes, as before. Then update the main checkout:
  `git fetch --depth=50 origin master && git merge --ff-only origin/master` (no depth in a full clone).
- **Stacked pull requests.** When a pull request merges and another pull request has its branch as the base,
  retarget that pull request to `master` (`gh api $R/pulls/<n> -X PATCH -f base=master`), merge `master` into its
  branch, and push. After a squash, the old base commits are not on `master`, so without the `master` merge the pull
  request shows the base's changes again or has conflicts.
