# Mega refactor

Read this file before you do any work on the mega refactor.

## Goal

Change `engine/` and `core/` so that the game reaches the objectives in
`objectives/README.md`. The effort includes refactors and also new behavior. A branch keeps all
behavior that its contract does not name as an intended change. Each branch writes its own
contract in the "Contract" part of its `docs/SCOPE.md` (branches planned before 2026-11-19 keep a
separate `docs/CONTRACT.md`; read "the contract" as that file for them).

Performance is also a goal. The game must play well on weak hardware, not only on the owner's
laptop. So an optimization does not need proof of a slowdown on the owner's machine before it is
worth doing. Measure before and after (for example with `--diagnostics`) to show the gain and
to choose between options, but not to decide whether the work is necessary.

## Inspiration: the X6 decomp

Some ideas for the refactor come from the Mega Man X6 (PS1) decomp effort:

- `~/IdeaProjects/mmx-demake-tools/`: the tools and docs. `docs/engine.md` describes how the X6
  engine works (camera, spawning, damage, game state). `docs/enemies/` and `docs/stages/` hold
  per-object and per-stage notes.
- `~/mmx-data/x6/`: the data that the tools and their Claude sessions write (dumps, extracted
  files, reverse-engineering notes in `re/`).

Rules:

- Use these sources for ideas and facts only. Do not copy code from
  `~/IdeaProjects/mmx-reference/`, and do not commit any game data from `~/mmx-data/` to this
  repo.
- When a branch uses an idea from X6, name the source (file and section) in the item `NOTES.md`
  or the branch `docs/NOTES.md`.

## Files

| Path | Purpose | Who changes it |
|------|---------|----------------|
| `CLAUDE.md` | This file. Rules for the effort. | `master` only |
| (GitHub) | The tickets and the project board replace the old `ITEMS.md` index: one ticket per item, per open branch and per bug, with its status label (`docs/ways-of-working/tickets.md`). | any session |
| `ROADMAP.md` | The recommended order of the work: stages and parallel tracks. Advice, not a rule. | `master` only |
| `process-log.md` | One entry for each merged or dropped branch, and for each docs change to the setup. | `master` only |
| `objectives/README.md` | The index of objectives and the always-on rules. | `master` only |
| `objectives/O*.md` | One objective: problems, goal, rules, current state, redo risk, items. | `master` only |
| `_templates/objective/` | The file to copy for a new objective. | `master` only |
| `_templates/item/` | The files to copy for a new item. | `master` only |
| `_templates/branch/` | The files to copy for a new branch folder. | `master` only |
| `items/<id>-<slug>/ITEM.md` | The item: goal, proposed scope, owner's input, open questions. | `master` only |
| `items/<id>-<slug>/NOTES.md` | Research for the item. | `master` only |
| `items/<id>-<slug>/branches/<branch>/` | The docs of one branch: `SCOPE.md` (scope and contract), `PLAN.md`, `NOTES.md`, `TODO.md`, `BRIEF.src.html` and `process-log.md`. | `master` before the branch exists, then that branch only |

## Sessions and token use

Context length costs the most tokens: each request reads the whole conversation again (owner
accepted the recommendation, 2026-11-19, from a usage scan of 2026-10-19 to 2026-11-19). So:

- **One session per phase.** The phases of a branch are: planning (scan to the owner's answers
  and the plan), implementation, review and play test (with the pull request review rounds), and merge. At
  the end of a phase, bring the branch docs and the status block of the branch `process-log.md`
  up to date. Then tell the owner to start a new session (`/clear`), and give a one-line prompt
  to continue, for example `Continue 079a: implementation, from PLAN.md step 1.` The new session
  reads this file and the branch folder, not the old conversation. A phase that grows very long
  (for example many review rounds) can also end early in the same way.
- **Implementation subagents take a group of steps.** Give one subagent a group of plan steps
  that touch the same files (about 3 to 5 steps), not the whole branch. The main session checks
  the result of each group before it dispatches the next group to a new subagent.

## Objectives

An objective is a larger result that items serve. Its rules say what must stay true in the code
for the objective to stay possible.

- Each item has at least one objective, in the `Objectives:` line of `ITEM.md` and as labels on its ticket.
  The first ID is the main objective. If no objective fits, ask the owner.
- A branch reads `objectives/README.md` and the file of each objective that its item links. It does
  not read the other objective files.
- Always-on rules apply to every branch. The other rules of an objective apply to its linked items.
- A rule with `after <item>` waits for that item. Until the item merges, a branch may repeat the
  current pattern, and the check says `waiting`. A new kind of violation is still a `conflict`.
- **Conflict:** ask the owner as a decision in the brief (see "Planning"). The owner chooses one of these: change
  the scope, accept the gap, or change the rule. An accepted gap gets a row in the objective's
  current state and a `TODO` comment at the code.
- A conflict between two objectives goes to the owner, and the decision goes in both files. No
  objective wins by default.
- A branch does not edit `objectives/`. A change to a rule needs the owner's approval.
- A technical recommendation in an objective cites its sources, or it is marked as inference.

## Items and IDs

- An item is one feature or change. It can need more than one branch.
- Each item has a 3-digit ID (`001`, `002`, ...) and a short kebab-case slug. The folder is
  `items/<id>-<slug>/`, for example `items/016-narrow-services/`.
- A new item gets the next free ID from the helper `utils/github_board/run.sh new-item` (see "New item"), never a number picked by hand. Never reuse an ID. A dropped item keeps its ID and folder.
- `000` is reserved for the bug list (see "Bugs").
- When an item is too big or too vague, split it into new items and set the old item to
  `dropped` with a pointer to the new IDs.
- In docs and commit messages, refer to an item by its ID, for example "after `016`".

## Branch names

- Each branch belongs to one item. Its ID is the item ID plus a letter: `001a`, `001b`, ...
- The branch name is `mega-refactor-<id><letter>-<slug>`, for example
  `mega-refactor-001a-package-rename`.
- The branch folder has the same name as the branch:
  `items/001-maverick-engine/branches/mega-refactor-001a-package-rename/`.
- A fix cut from an item's parent branch is named `mega-refactor-<id>-fix-<slug>`, for example
  `mega-refactor-051-fix-scroll-room-scope`. It has no letter. It merges back into the parent branch, as a branch of the item does
  (owner decision, 2026-10-31).

## Tickets and statuses

Every item and every branch that is not merged or dropped has a ticket on the Maverick board. The titles, labels,
status labels and commands are in `docs/ways-of-working/tickets.md`; read it before you create or change a ticket.

- Item ticket: `Item <id>: <name>`, with the labels `mega-refactor`, `item`, `type:<type>`, its objective IDs and
  `status:<s>`. Its body gives "Depends on" (the items that must be done first) and links `ITEM.md`.
- Branch ticket: `Item <id><letter>: <goal>`, a sub-issue of the item ticket, with `mega-refactor`, `branch` and
  `status:<s>`. A fix branch of an item (`mega-refactor-<id>-fix-<slug>`) is a branch ticket `Item <id>-fix: <goal>`.
- `ITEM.md` has a `Ticket: #<n>` line in place of a status line, and each branch `process-log.md` status block has a
  `Ticket: #<n>` line. The status itself lives only on the ticket.
- Started and finished dates are the dates GitHub records when a branch ticket opens and closes, and when its pull
  request merges.

Item statuses: `idea`, `planned`, `active` (at least one branch exists), `done` (all branches that the item needs
merged; the ticket is closed as completed) and `dropped` (closed as not planned; `ITEM.md` gives the reason).

Branch statuses: `planned`, `blocked` (`process-log.md` names what it waits for), `active`, `review` (the pull
request is ready for the owner), `tentative` (implemented, but the owner holds it until a design decision;
`process-log.md` gives the reason and the worktree stays), `merged` (the ticket is closed as completed) and `dropped`
(closed as not planned).

## Decisions and open questions

Do not put decisions in a ticket. An owner decision goes in the "Decisions" section of the
`ITEM.md` it affects, with the date. A decision that affects several items goes in each of them.
An open question goes in "Open questions" of the `ITEM.md`. Once a branch exists, decisions about
that branch's work go in its `docs/NOTES.md` under "Decisions".

## Rules

### New item

Do these steps in a docs-only commit directly on `master`:

1. Run `utils/github_board/run.sh new-item ... --folder <repo root>` from the main checkout (see
   `docs/ways-of-working/tickets.md`). It creates the item ticket with the next free ID and copies `_templates/item/`
   to `items/<id>-<slug>/`, with the ID, the ticket, the type, the objectives and the goal filled in.
2. Fill in the rest of `ITEM.md`.
3. Add a row to the "Items" table of each linked objective.

### Prepare a branch folder ahead of time

It is good to create a branch folder on `master` before the branch exists, for example to hold
research, a draft `SCOPE.md` or the split of an item into branches. Do it in a docs-only commit
on `master`:

1. Copy `_templates/branch/` to `items/<id>-<slug>/branches/<branch>/`. Replace `<branch>` in the
   files.
2. Create the branch ticket as a sub-issue of the item ticket, with `status:planned` or `status:blocked`.
3. Set the status block in the branch `process-log.md` to `planned` or `blocked`, with its `Ticket:` line, and add an
   entry that says no branch exists yet.

A draft `SCOPE.md` written ahead of time still goes through the brief (see "Planning").

### Item start: merge target

Before the first branch of an item starts, offer the user a choice and give a recommendation:

- **Directly into `master`:** each branch squash-merges into `master` (see "Branch merge"). Recommend this for a small
  item, or for an item whose branches are each safe to ship alone.
- **Into a parent branch:** each branch squash-merges into the item's parent branch, and the parent merges into
  `master` when the item (or an agreed set of its branches) is done (see "Parent branches"). Recommend this for a major
  item: many files, an intermediate state that must not ship, or branches that only make sense together.

Write the user's choice in the "Decisions" section of the `ITEM.md`.

### Branch start

Do these steps in a docs-only commit directly on `master`:

1. If the branch folder does not exist yet, create it as in "Prepare a branch folder ahead of
   time".
2. Set the branch ticket to `status:active`. If this is the item's first branch, set the item ticket to
   `status:active`.
3. In `ITEM.md`, list the branch under "Branches".

After the first push of the branch, open its draft pull request with `Closes #<branch ticket>` (see
`docs/ways-of-working/tickets.md`).

Then create the branch from `master` in its own worktree (see "Worktrees"). If the item uses a parent branch, create
the branch from the parent branch instead.

### Planning

Do these steps in this order, before you change code. The owner approves once, at the brief
(step 3).

`SCOPE.md` and `PLAN.md` are Claude's working record, for later sessions and for the merge
checks. The owner does not have to read them. The owner reads the brief and answers its
questions.

**Small branch.** A branch that changes at most about 5 production files and has at most 1
decision for the owner is small. A small branch skips the HTML brief and `PLAN.md`: give the
brief parts (goal, decision, risks) as a short terminal message and ask the decision with
`AskUserQuestion`, and put the ordered steps in a "Steps" part of `SCOPE.md`. If the branch grows
past the limit, write the brief and `PLAN.md` as usual.

1. **Scan.** Read the code that the branch will touch. Find the classes, call sites, events and
   data involved, how they connect, and their problems. Read the item `NOTES.md`. Read
   `objectives/README.md` and the file of each objective that the item links. Read the folders
   of the other active branches for overlap.
2. **Draft `docs/SCOPE.md`.** One file with two parts:
   - Scope: what the scan found and what the branch will and will not change. In
     "Objective check", list the always-on rules and the rules of the linked objectives that the
     branch can affect, each with `helps`, `no effect`, `waiting` or `conflict`.
   - Contract: the behavior that the branch changes on purpose, the behavior that it must not
     change, and how to check them, for example the levels to play through and what to look for.
     Only include what the scope can affect.
3. **Brief.** In Claude on the web or mobile, follow `docs/ways-of-working/claude-web.md` instead of the rest of
   this step (no HTML page; the brief goes in the chat or a simple doc). Otherwise load the `visual-explainer` skill. Write `docs/BRIEF.src.html` from the template
   `_templates/branch/docs/BRIEF.src.html`. Render it into `temp/<branch>/`, not into the branch
   folder:
   `node <visual-explainer skill folder>/kit/render.mjs docs/BRIEF.src.html -o <repo>/temp/<branch>/BRIEF.html`.
   Fix each `✗` that the render lists, and render again. Then publish
   `temp/<branch>/BRIEF.html` as a private Artifact page. Commit only `BRIEF.src.html`. A branch
   folder that already has a `BRIEF.html` from the old template keeps it. Write the link in the status block of the branch
   `process-log.md`. Then ask the decisions with `AskUserQuestion`. The brief fits on about one
   screen and has these parts, in this order:
   - **Goal:** one or two sentences. Then what the player sees change, or "nothing visible".
   - **Before and after:** a Mermaid diagram of the parts that change, for example the senders,
     the events and the listeners.
   - **Code sketch:** the new or changed API at its first real caller, before and after, in a
     few short code blocks. Not the full diff.
   - **Decisions:** 2 to 4 questions, each with options and a recommendation. An objective
     `conflict` is a decision. If nothing needs a decision, say so.
   - **Risks:** up to 3 points.
   - **Play checks:** the commands, as in "Test maps". The owner uses them at the play test, not
     at planning.
   - **Details:** a link to `SCOPE.md` on the branch folder.

   Do not put scan inventories, `file:line` references or the objective table in the brief. They
   stay in `SCOPE.md`. When the owner answers, write the answers in `SCOPE.md` (also in its
   contract part if they change it), and set it to `approved` with the date.
4. **`docs/PLAN.md`.** Write the ordered steps to do the work. Give each step its own check. It
   needs no approval. Show the step titles to the owner in a short list, and start the work.

Specs and plans for a `mega-refactor-` branch go in the branch folder, not in
`docs/superpowers/`. This also applies when a skill (for example `superpowers:writing-plans`)
gives a different default path.

If the scope must change during the work, update `docs/SCOPE.md` (both parts). Update
the brief, mark what changed, render it, publish it again to the same link, and ask the owner the new
decision. Then update `docs/PLAN.md` to match. A change to `docs/PLAN.md` alone does not need
approval, but write the reason in the process log.

### During the branch

- **A deferred decision gets a `TODO` at the code** (owner decision, 2026-11-10). When the owner or the scope
  decides to leave something for later (a type to widen for a later caller, a value to move to its own home, a gap
  that another item closes), put one concise `TODO` comment at each place in the code that the later work must
  change. It names the later work and its item, for example
  `// TODO: widen the player type when an enemy clone calls this (item 121)`. One line where possible. Do this
  without being asked; it is the exception to "no code comments", next to the accepted edge cases.
- Write code only when other production code calls it. A test alone is not a caller. Do not add
  a type, function, helper, overload or field because a design, a spec or a later branch may need
  it. Until a real caller exists, describe it in the docs (`SCOPE.md`, the item `NOTES.md`), or
  leave a `TODO` comment at the place where it will be needed. At the scope and plan steps, list
  each new API with its first caller in the branch; drop any API that has none. (Lessons from
  `029a`: `ComponentKey` and `nearestTo` were added with no caller and later removed.)
- An interface with only one implementation is advisable to avoid, but it is not forbidden. Use the concrete
  type by default, and say in the plan or the review when an interface has one implementation. An interface
  with one implementation is a good choice when it narrows a dependency: the caller needs one small part of a
  larger type, and the interface names only that part (owner decision, 2026-11-24, `178b`: the pathfinding
  search applies its result through a one-method interface, not through the whole `PathfindingComponent`).
  Name the interface for its job, not after the class that implements it.
- Keep concerns separate. Put new state and new API on the type that owns the concern, not on the
  type that is easiest to reach. For example, the body (`Body`, `IBody`) is the physics and world
  state of an entity. Draw state, such as a draw offset or a link to the body whose offset a sprite
  uses, goes on the draw side (`SpritesComponent`, `GameSprite`, the sprites system), not on the
  body (owner decision, 2026-11-09, `134b` D1). When a design puts state of one concern on a type
  of another concern, name it as a decision in the brief.
- On the branch, write docs only inside the branch folder. Do not edit `ITEM.md`,
  the item `NOTES.md` or other top-level files on the branch. Then two active branches cannot
  conflict in the docs.
- Keep the status block at the top of the branch `process-log.md` up to date.
- Add a dated entry to the branch `process-log.md` for each work session.
- Put other docs (design notes, decisions, TODO lists) in the branch `docs/`.
- Tickets are not files, so a branch may change its own ticket and its item's ticket (status label, a comment) at
  any time.
- If you find a new idea that is out of scope, write it in the branch `docs/TODO.md` under
  "Backlog candidates". If you find a bug, write it under "Bug candidates".
- A very small quality-of-life change that is out of scope (for example a run script option or a
  docs line) may go into the current branch, with no new scope approval. It must not change
  gameplay. Write each one in the branch process log. Anything larger, or anything that changes
  gameplay, is a backlog candidate or a bug candidate as above.
- **Do not launch the game** (the run scripts, `maverick-desktop:run`, `lost-memories-desktop:run`
  or a JAR) during a branch, also not as a short smoke launch (owner decision, 2026-11-06). The
  game windows distract the owner from other work. To check that the code compiles, use Gradle
  (`./gradlew maverick-desktop:jar lost-memories-desktop:jar` and the tests).
  To check that a level or a room loads, use the review before the play test. Launch the game only
  when the owner asks for it. This rule also applies to subagents: put it in their briefs.
- A branch may use a **temporary contract test suite** to prove that a rewrite keeps the old
  behavior. Put a frozen copy of the old code (for example the old `WorldSystem`) in the test
  sources. Run the old and the new code side by side on the same seeded inputs, and assert that
  their outputs are equal (for example the ordered list of contacts and the body positions after
  each step). Rules:
  - Name the suite and its frozen copy so that they are clearly temporary, and list them in the
    branch `docs/PLAN.md` and in the contract.
  - Delete the suite and the frozen copy in the last commit before the merge. They do not go to
    `master`, because the old code no longer exists there.
  - Also write a permanent test suite against the new code for the rules that must stay true
    after the merge (for example a stable contact order). The temporary suite proves "same as
    before"; the permanent suite protects the new code from later changes.
  - The frozen copy is test code, so the rule "write code only when production code calls it"
    does not apply to it.

### Review before the play test

The owner often runs only some of the manual checks, mostly when the list is long. A check that
the owner skips must still be correct. So before you ask the owner to play, do a code review that
makes sure that **every** manual check in the contract will compile, launch and run as written
(owner decision, 2026-11-06).

1. Run the automated checks of the contract first. They must pass.
2. Dispatch the review to one code-review subagent on Sonnet (Agent `model: "sonnet"`; owner
   accepted the recommendation, 2026-11-19). Give it the branch diff, the contract and the rule
   "do not launch the game". Use a second agent only when one agent cannot hold the diff and the
   checks, and write the reason in the branch process log. When item `003` merges with its
   play-check validator, the reviewer runs it in place of the command and level checks below.
3. The review covers the branch diff (bugs, behavior that the contract does not name as a change,
   and the rules of `docs/CODE_STYLE.md`) and each manual check. For each check, it makes sure that:
   - the command is valid: the `--level` is a `name` in the `levels` map of the title of the run script (`MaverickLevels`,
     `LostMemoriesLevels`), the `--room` is a room in
     the live TMX file of that level and has a player spawn inside it, and each other option value
     (for example `--weapons`) is a valid name;
   - the level loads: each layer name has a builder or is skipped on purpose, each spawner `name`
     matches a class `<root>.<packageSuffix>.<name>` under one of the title's `entityPackageRoots`,
     with the `packageSuffix` of the layer's `EntityType`, the required spawn properties
     are present with the correct types, object references point to objects that exist, and the
     rooms have painted `tiles`;
   - the code that the check runs does not throw at start: new or changed entities get through
     `init()` and `onSpawn()` with the spawn properties of the map (the `smokeTest` suites of `core`,
     `maverick-core` and `lost-memories-core` cover only `init()`), and new code on the level start path has no missing asset or bad cast;
   - the check can show what it says: the room holds the entities and the setup that the check
     describes, and the expected result follows from the code.
4. Fix each real finding, run the automated checks again, and review the fixed parts again.
5. Write the result in the branch process log: the agents, the findings and the fixes. Then give
   the owner the list of checks (see "Test maps"), and mark the pull request ready for review (see "Diff review").

### Diff review

The owner reviews the branch diff in its GitHub pull request, at the same time as the play test (owner decision,
2026-11-28; it replaces Diffity, in Claude Code on the laptop and in Claude on the web). The steps are in
"Pull requests" in `docs/ways-of-working/tickets.md`:

1. Commit and push all branch work. Mark the pull request ready for review (the board workflow sets the branch
   ticket to `status:review`), and give the link with the list of checks.
2. When the owner says that the comments are ready, fix them in new commits, push, and reply to each thread.
3. A fix that changes code that a manual check runs means that the owner runs that check again. Say which checks.
   While the review is open, give the pull request link again at the end of each message that reports a set of
   changes, fixes or a review result.
4. Write each round in the branch process log: the number of threads and what was done with them.

### Branch merge

1. Do the checks in the branch contract: the automated checks, the review before the
   play test, and then the user's play test and the pull request review. Write the result in the
   branch process log.
2. **Merge approval.** When the owner reports that the play test passed and adds no other
   request, remark or question, that report is the approval to merge (owner decision,
   2026-11-06). An approving review of the pull request is also the approval. Do not ask "may I merge?". Go on with the merge. When the owner reports a
   problem, asks for a change or asks a question, do not merge: handle it first. Also do not
   merge while the pull request has open review threads or the branch has unpushed fixes. Ask the owner about them first. The approval
   covers only the branch that the owner tested, also when branches run in parallel. Merge only
   one branch at a time. If `master` changed since the branch last took it in, compare the two
   (`git diff --stat <branch>...master`):
   - If `master`'s new changes touch the same files or systems as the branch (for example the
     same classes, the build files, or tests that the branch's changes affect), first merge
     `master` into the branch in its worktree, run the contract's automated checks again, and
     tell the user the result.
   - If they do not (for example docs only, or unrelated code), skip that merge. The build check
     on `master` after the squash (step 9) catches problems.

   **Conflicts and risks.** Before the squash, read the folders of the other active branches
   again (see "Parallel branches").
   - **Simple conflicts:** resolve them yourself and continue the merge. A conflict is simple
     when the right result is clear from the two sides and keeps the behavior of both, for
     example imports, independent hunks next to each other, a list that both sides added to, or
     docs. After you resolve them, run the contract's automated checks again. They must pass.
     Write each resolved file in the branch process log.
   - **Stop and tell the owner, and do not merge,** when:
     - a conflict is substantial: both sides change the same logic, the right result needs a
       design choice, or a resolution can change gameplay;
     - the automated checks fail after you resolve the conflicts;
     - another active branch or in-progress item can conflict with this merge or get unintended
       results from it, for example a branch that changes the same classes or systems, or that
       depends on behavior that this branch changes.

     Tell the owner what you found (the files, the branches and the risk) and give options
     with a recommendation.
3. Squash-merge the pull request (`merge_method=squash`, see "Merge" in `docs/ways-of-working/tickets.md`), with
   one commit named after the branch goal that lists the main changes. Do not carry the branch commits over. Then
   bring the main checkout up to date with `origin/master`. GitHub closes the branch ticket.
4. If the branch has a mechanical commit that `.git-blame-ignore-revs` lists (for example a
   rename), replace its branch SHA in that file with the SHA of the squash commit, in a
   separate commit on `master`. Branch SHAs do not exist on `master` after a squash.
5. On `master`, add an entry to `process-log.md`. Use the entry format in that file.
6. Check that the branch ticket is closed. If the item needs no more branches, close the item ticket as completed
   and remove its status label. In `ROADMAP.md`, remove what the branch finished.
7. Make each "Backlog candidate" from the branch `docs/TODO.md` a new item (see "New item"), unless the branch
   already filed it. File each "Bug candidate" as a bug ticket (see "Bugs").
   On `master`, update "Current state" and "Redo risk" in the file of each objective that the item
   links, and the status in `objectives/README.md` if it changes.
8. Remove the worktree (`git worktree remove .worktrees/<branch>`). Then delete the branch with
   `git branch -D <branch>` (and the remote branch with `git push origin --delete <branch>`): after a squash, git does not see the branch as merged, so `-d`
   refuses. If an empty folder stays behind (Gradle can leave an empty `.gradle` folder in it),
   remove it with `rmdir .worktrees/<branch>/.gradle .worktrees/<branch>`. `rmdir` removes only
   empty folders, so it cannot delete files.
9. On `master`, run the contract's automated checks (at least the build and the tests). If they
   fail, fix `master` at once, before any other merge.

Do not delete the branch folder after the merge. It stays on `master` as history.

### Parent branches

An item that uses a parent branch (see "Item start: merge target") collects its branches there before they reach
`master`.

- **Name and worktree:** `mega-refactor-<id>-master`, for example `mega-refactor-016-master`, in
  `.worktrees/mega-refactor-<id>-master/`. Create it from `master` when the item starts, in the same docs-only commit
  as the first branch start. It has no ticket of its own (the item ticket stands for it); list it under "Branches" in
  `ITEM.md`. It has no branch folder of its own; its history is in the folders of its branches and in `process-log.md`.
- **A branch of the item** starts from the parent and does all of "Planning" and "During the branch" as usual.
- **Merge a branch into the parent:** do "Branch merge" with these changes. The target is the parent: the branch's pull request has the parent as its base, and its squash merge goes into the
  parent. GitHub does not close the ticket on a merge into a parent, so close the branch ticket in the same step. Step 2 compares
  with the parent, not with `master`. Steps 5 to 7 (`process-log.md`, tickets, new items and bugs) still happen on
  `master`, in a docs-only commit. Step 9 runs the automated checks in the parent's worktree.
- **Keep the parent current:** after a code change reaches `master`, merge `master` into the parent (`git merge
  master` in the parent's worktree) and run the automated checks there. Then merge the parent into each active branch
  of the item that needs the change.
- **Merge the parent into `master`:** when the item, or a set of its branches that the user agrees on, is done:
  1. Merge `master` into the parent and run the automated checks.
  2. The user plays the combined result. Use the manual checks of the merged branches; the user may choose a subset.
     Write the result in `process-log.md`.
  3. Merge approval, conflicts and risks: the same rules as in "Branch merge", step 2. A passed
     play test with no other request is the approval.
  4. Open a pull request from the parent to `master` (`Part of #<item ticket>`), and merge it with
     `merge_method=merge` (a merge commit), with a message that lists the merged branches. Do not squash: each branch keeps its own squash commit on `master`, and the SHAs in
     `.git-blame-ignore-revs` stay valid.
  5. Run the automated checks on `master`, add an entry to `process-log.md`, and update the tickets.
  6. If the item has more branches to come, keep the parent and go on. Otherwise remove its worktree and delete it.
- **Merge order:** a branch of the item never merges directly into `master`. A `fix/` branch or a branch of another
  item still merges into `master` as usual.

### Small ad-hoc changes on `master`

Code changes go through a branch. Avoid direct code changes on `master`. The exception is a
small, ad-hoc cleanup that the owner asks for, for example a fix to a smell in code that a branch
just merged (a wrong name, a misleading message, a missing test). Such a change:

- must be small, must not change gameplay, and must not belong to the work of an active branch;
- is one commit whose message says that it is a direct change to `master`, what it changes, and
  why it did not go through a branch;
- gets an entry in `process-log.md` with the same reason;
- passes the build and the tests on `master` before the commit (step 9 of "Branch merge").

A change to code comments only (for example a `TODO` that points to an item) is not a code change: it needs no build
and no tests (owner decision, 2026-11-23). The other rules above still apply.

Anything larger, or anything that changes gameplay, is a new item or a branch.

### Dropped branch or item

- Branch: close its ticket as not planned with `status:dropped`, and close its pull request. Give the reason in
  the branch `process-log.md`. Add a short entry to `process-log.md`. Move its unfinished work
  back into the item `ITEM.md`.
- Item: close its ticket as not planned with `status:dropped`, and give the reason in `ITEM.md` and in a ticket
  comment.

## Test maps

A manual check is faster and easier to repeat in a small room made for it than in a full stage.
Use targeted test maps for the manual checks in a branch contract where it is practical.

- **One test map per item:** `assets/tiled_maps/tmx/RefactorTest<id>.tmx` (for example
  `RefactorTest029.tmx`), with a `LevelDefinition` `val REFACTOR_TEST_<id>` in `MaverickLevels` (and in
  `MaverickLevels.all`), with type `MaverickLevelTypes.TEST_LEVEL`. Each check gets its own room with a short descriptive room name, so that
  `--level REFACTOR_TEST_<id> --room <name>` goes straight to it. Several branches of the item add
  rooms to the same map.
- **Who builds it:** a subagent builds or edits the map with the `level-builder` skill, as a plan
  step. The map is rough by design; the owner can fix it by hand.
- **Paint the blocks:** every test map and room has a `tiles` tile layer with a tile on each block
  cell (see the `level-builder` skill and `Test1.tmx`). Block objects alone are invisible in the
  game. The tiles agree with the goal: a shaped block gets tiles that follow its edges, and a room
  for a stage look uses that stage's tiles (`docs/ways-of-working/levels.md`). Give this rule to the
  subagent that builds the map, and look at a render of the tiles with the blocks before the
  handover.
- **Each check starts in its own room:** only spawn `0` may sit near the world origin
  (`docs/ways-of-working/levels.md`, "Only spawn `0` near the world origin"). Before the
  handover, check the map with a script for this rule.
- **When:** in the first plan steps of the branch, before the code changes. Do not launch the game
  to check that a new room loads. The review before the play test checks it (see "Review before
  the play test").
- **The owner's play test runs once, after the implementation** (owner decision, 2026-10-23). The
  owner knows the baseline behavior, so the contract does not ask for a baseline play-through of
  the manual checks. Ask for a baseline run only for a check whose current behavior is unclear,
  and say why.
- **Experimental checks come first** (owner decision, 2026-10-30). List the checks of new or changed
  behavior before the control checks, which show that existing behavior did not change. A problem
  in an experimental check leads to a fix, and the fix means the control checks must run again.
- **Simplest setup first** (owner decision, 2026-11-20). Within the experimental checks, and within
  the control checks, order the checks from the simplest launch to the most complex: 1 player before
  2 players, the default mode before `--mode coop` or `--mode pvp`, no extra flags before extra
  flags. A failure in a simple setup is easier to read, and it can make a complex check pointless.
- **Test-only entities:** if no existing entity can trigger a behavior in a small room (for
  example a boss attack), the branch can add a small test entity. Its name starts with `Test`
  (for example `TestStunPulser`), it goes in the package of its `EntityType`, in the module of the game whose test map uses
  it (`maverick-core` for a `RefactorTest<id>.tmx`), with a line in that module's `entity-tags.txt`, and only test maps
  use it. Log it in the branch process log. A test entity must not change any real level.
- **Real levels stay in the contract** where the behavior depends on real level content or on the
  level type (for example a `MARIO_LEVEL` sound), and as one short sanity pass of a real stage.
- **Keep them:** test maps, their rooms and test entities stay on `master` after the merge, so
  later branches and items can use them again. A later branch may add rooms, but does not change
  a room that another contract uses without a note in its process log.
- The contract lists each check with its `--level` and `--room`.
- **Play scripts** (owner decision, 2026-11-20, branch `077g`: re-asking for the checks or searching the docs for
  them was a constant struggle). When you hand the checks to the owner, also write one script per manual check in
  `<worktree>/temp/play/`, named `play-1.sh`, `play-2.sh`, ... in the order of the contract, so `ls -l` lists them in
  order. Each script prints its check number and what to look at, then `cd`s to the worktree and runs the run script
  with the full options; extra arguments pass through. `temp/` is git-ignored, so the scripts are never committed.
  When the contract checks change, rewrite the folder to match. In the handover message, give the folder path.
- When you ask the owner to run checks, give them as a list, not a table, so the commands are easy
  to copy. Before the list, give the absolute path of the worktree that the commands run from, as a
  `cd` command in its own inline code span (for example
  `cd /home/johnlavender/IdeaProjects/Megaman-Maverick/.worktrees/mega-refactor-029a-player-contract`). This also
  applies to checks listed in a draft contract that you show to the owner. Put each full command (from the
  worktree, with `--level` and `--room`) in its own inline code span on its own line, followed by what to look at.
  Example:
  - `./run-mega-man-maverick-alpha.sh --level REFACTOR_TEST_029 --room enemy_aim`: `Met` and `SniperJoe` face
    Megaman on both sides, aim and fire.
- Give a `--room` for every check, also in real levels, so the owner never has to play a level from
  its start. If one level has several checks in different places, list the level once for each,
  each with its own `--room`. `--room` needs a player spawn inside the room. For a boss, give the
  room before the boss room: the room that holds the boss `Gate` (a `game_rooms` object with the
  property `event=boss` is the boss room). If that room has no player spawn, give the nearest room
  before it that has one, and say so. Do not name the boss room in the command or next to it. Find
  the rooms in the live TMX file that the level's `tmxMapSource` names.
- A check that fights a boss adds `--heartTanks all --healthTanks all`, so the owner has the
  most health and can finish the fight (owner decision, 2026-11-10). With either option the game
  does not write the save file. Leave the options out only when the check is about health, heart
  tanks or health tanks.

## Bugs

- Bugs are tickets with the label `bug` (owner decision, 2026-11-28; it replaces the files in `docs/issues/`). The
  rules are in `docs/issues/README.md` and `docs/ways-of-working/tickets.md`.
- A bug that an item rewrites anyway is folded into that item (`ITEM.md`, "Bugs folded in"), with no bug ticket. A bug
  that players feel before the item lands, or whose fix stands alone, gets a bug ticket and a `fix/` branch. The rule
  and the "Folded into items" list are in `docs/issues/README.md` (owner decision 2026-11-23).
- If a branch must change buggy behavior, its contract names the bug (the bug ticket, or the item's folded bug) under
  "Intended changes".
- A `fix/` branch and a direct change on `master` read the always-on rules in
  `objectives/README.md`. They do not need an "Objective check" section. A conflict goes in the
  fix's short contract.

## Worktrees

- The main checkout of the repo always stays on `master`. Docs-only commits to `master` (branch
  start, merge steps, new items) happen there.
- Each `mega-refactor-` branch is checked out in its own worktree in `.worktrees/<branch>/`. The
  `.worktrees/` folder is git-ignored. Git creates it with the first worktree.
- Create the worktree at branch start, from the main checkout:
  - new branch: `git worktree add -b <branch> .worktrees/<branch> master`
  - existing branch: `git worktree add .worktrees/<branch> <branch>`
- Do all branch work (code, branch docs, builds, tests, play tests) inside the worktree. Each
  worktree has its own `build/` folders, so its first build is a full build. To play-test from
  IntelliJ, open the worktree folder as its own project, or run the run scripts from inside it.
- List the worktrees with `git worktree list`.
- After the merge, remove the worktree and the branch as in "Branch merge".
- Parallel branches are validated and approved one by one. See "Branch merge", step 2.

## Parallel branches

- Before a branch starts and before it merges, read the folders of the other active branches
  (the branch tickets with `status:active`, `status:review` or `status:tentative`; through their worktrees, or on
  GitHub in Claude on the web). Look for overlap, for example two branches that change the same
  classes or that plan the same feature. Write each overlap in your branch `docs/NOTES.md`.
