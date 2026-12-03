# Planning and design choices

Read this file before you plan an item or a branch, or choose between a stopgap and the real fix.

- **Get it right the first time; no stopgaps at the start.** When a plan needs a seam (a clock, a renderer, an
  asset path, a split of update and draw), build the real seam that the later items also use. Do not plan a test-only
  fake or a workaround that a later item must replace. When the real seam belongs to another item, make that item
  (or its first step) a prerequisite, and change the order. Do not start with a stopgap. A test double that stands in for
  hardware the test cannot have (for example no GPU) is not a stopgap. It is one only when the real production
  structure it hides is wrong (2026-11-23, item `006` scan: the owner rejected a fake `Graphics` that item `010` would
  replace).
- **The plan step** (owner, 2026-12-02, #436: the ticket and the pull request are the only committed docs). Before you
  change code:
  1. **Scan.** Read the ticket and the code that the change touches: the classes, call sites, events and data, how
     they connect, and their problems. Look at the other active branches for overlap (`git.md`).
  2. **Brief.** Ask the owner the decisions once, before the code. The brief has these parts, in this order:
     - Goal: one or two sentences, then what the player sees change, or "nothing visible".
     - Before and after: a diagram of the parts that change (for example the senders, the events and the listeners),
       as a short text drawing in a code block.
     - Code sketch: the new or changed API at its first real caller, before and after, in a few short code blocks.
     - Decisions: 2 to 4 questions, each with options and a recommendation, or "nothing to decide".
     - Risks: up to 3 points.
     - Play checks: the commands (`gameplay.md`), for the play test, not for the planning.

     Give the brief in the chat, and ask the decisions with `AskUserQuestion` (owner, 2026-12-02, #441: a page for a
     brief that is text, decisions and code sketches is a nuisance). Make a visual page (global `CLAUDE.md`, "Visual
     pages") only for a part that needs a picture that a short text drawing cannot show, for example an architecture
     or flow diagram with many parts, or art. The page holds only that picture, in `temp/<branch>/`, and the brief
     gives its link. In Claude on the web, see `claude-web.md`. No scan inventories or `file:line` lists in the brief.
  3. **Plan.** Write the ordered steps, each with its own check, in `temp/<branch>/plan.md`. It needs no approval.
     Show the step titles in a short list and start.

  The ticket goal names the change. The change keeps all other behavior; the play checks and the tests show both.
  The owner's answers go in the pull request ("Fix", the why). When the scope must change during the work, update
  the brief, mark what changed, and ask the owner the new decision. Specs and plans never go in the repo, also when a
  skill (for example `superpowers:writing-plans`) gives a path under `docs/`.
- **An optimization needs no proof of a slowdown on the owner's laptop.** The game must play well on weak hardware.
  Measure before and after (for example with `--diagnostics`) to show the gain and to choose between options, not to
  decide whether the work is necessary.
- **X6 sources: ideas and facts only.** `~/IdeaProjects/mmx-demake-tools/` (its `docs/engine.md`, `docs/enemies/`,
  `docs/stages/`) and `~/mmx-data/x6/` describe how Mega Man X6 works. Do not copy code from
  `~/IdeaProjects/mmx-reference/`, and do not commit game data from `~/mmx-data/`. When a change uses an idea from
  X6, name the source (file and section) in the pull request.
- **Sessions and token use** (owner accepted the recommendation, 2026-11-19: context length costs the most tokens).
  - One session per phase: planning (scan to the owner's answers and the plan), implementation, review and play test
    (with the pull request review rounds), and merge. At the end of a phase, bring `temp/<branch>/notes.md` and
    `plan.md` up to date, tell the owner to start a new session (`/clear`), and give a one-line prompt to continue,
    for example `Continue 079a: implementation, from plan step 1.` A phase that grows very long can end early the
    same way.
  - Give an implementation subagent a group of plan steps that touch the same files (about 3 to 5 steps), not the
    whole branch. Check the result of each group before you dispatch the next group to a new subagent.
