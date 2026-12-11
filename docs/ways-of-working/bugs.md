# Bugs

Read this file before you file, fix or close a bug. Bugs and behavior questions are tickets with the label `bug`
(owner, 2026-11-28). The title, the labels and the commands are in `tickets.md`.

- **Ticket body:** a list with `verified`, `area`, `gameplay-change`, `found-by` (the branch or session, and the
  date) and the related items, then the sections `Where`, `What happens`, `What should happen`, `How to reproduce`,
  and optional `Notes`.
  - `verified: yes`: confirmed by reading the code or by a test. `verified: no`: found by reading; needs a check in
    the game. `verified: question`: maybe intended; the owner decides. Each value is also a label.
  - `gameplay-change`: the fix changes how the game plays (also a label).
- **Ask before you file a bug** (owner, 2026-12-10; `tickets.md`, "Ask before you create a ticket"). Propose the
  bug ticket to the owner with its title and a recommendation, also from a branch, and keep working. Until the owner
  approves, the bug goes in `temp/<task>/notes.md`.
- **Choose the home of a new bug** (owner, 2026-11-23), and propose it to the owner:
  - **Fold it into an item** when the item rewrites the buggy code anyway, so a separate fix would be thrown away.
    Add the bug (what happens, `file:line`, found by) to the item ticket. Make no bug ticket. The branch that does
    the rewrite names the bug in its pull request ("Fix").
  - **Make a bug ticket and a `fix/<slug>` branch** off `master` when players feel the bug before the item lands, or
    when the fix stands alone. Name a related item in the ticket. The item does not copy the fix: it keeps the fixed
    behavior like all other behavior.
- **A fix branch** follows the pull request template of `tickets.md`: "Fix" says what changes, why, and what must not
  change. A fix that changes gameplay lists its play checks (`gameplay.md`), with a control check for each live level
  that the change can affect. When the scope of a fix grows, update the body and its checks in the same session.
- A branch that must change the buggy behavior of an open bug names the bug ticket in its pull request.
- A merged fix closes its ticket through `Closes #<n>`. A bug closed without a fix (not a bug, or not worth it) is
  closed as not planned, with a comment that gives the reason. The resolution is the closing pull request or commit;
  add a comment when it is not obvious.
