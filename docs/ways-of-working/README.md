# Ways of working

The owner's preferences for the approach to a task, as opposed to how the code looks. One file per topic. Read the
files that match your task before you start it, and give them to each subagent that does such a task. `git.md` applies
to every task.

| File | Read it before you |
|---|---|
| [`git.md`](git.md) | commit, start a branch, run Gradle or stop a process; branch names, parent branches (every task) |
| [`reports.md`](reports.md) | report work to the owner (every task) |
| [`tickets.md`](tickets.md) | create, change or close a ticket, open a pull request, or merge (every task) |
| [`bugs.md`](bugs.md) | file, fix or close a bug |
| [`planning.md`](planning.md) | plan an item or branch (scan, brief, plan, sessions), or choose between a stopgap and the real fix |
| [`gameplay.md`](gameplay.md) | write play checks, do the review before the play test, or change gameplay that the owner play-tests in rounds |
| [`levels.md`](levels.md) | draft or edit a level or a test map, or an entity that reads places from its room |
| [`art.md`](art.md) | draw, fix, convert or credit art: sprites, tiles, backgrounds; make a sound |
| [`assets.md`](assets.md) | add or change frames, atlases or other asset files |
| [`temp-files.md`](temp-files.md) | write working notes, a plan, a helper script, a generator or a draft |
| [`docs.md`](docs.md) | write or change a package `README.md`, an `AGENTS.md` or another doc in the repo |
| [`subagents.md`](subagents.md) | hand a task to a subagent or choose its model |
| [`claude-web.md`](claude-web.md) | work in Claude on the web or mobile (no laptop): briefs, tools missing in the cloud |

How Kotlin code looks and is shaped is in `docs/CODE_STYLE.md`.

The committed docs of a change are its ticket and its pull request (`tickets.md`). Working notes go in `temp/<task>/`
(`temp-files.md`).

## Add a rule

Put a new owner preference in the file of its topic, with the date and the branch or session where it came from.
When no file fits, add a new file and a row in the table above. Each file starts with one line that says when to
read it.
