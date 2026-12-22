# AGENTS.md

Megaman Maverick is a non-commercial Mega Man fan game, in Kotlin and LibGDX. The game is playable from start to end,
and work continues on its design and its features. A change keeps all behavior that its task does not name as a
change.

## Repo layout

```mermaid
flowchart LR
    Lwjgl3["lwjgl3<br/>desktop launcher"] --> Core["core<br/>game logic and content"]
    Core --> Engine["engine<br/>ECS engine for Mega Man-like games"]
    Core -. reads .-> Assets["assets/"]
```

| Folder | Holds |
|---|---|
| `engine/` | Gradle module `:engine`, package `com.maverick.game.engine`. Mechanisms with no game services. |
| `core/` | Gradle module `:core`, package `com.megaman.maverick.game`. All game logic and content. |
| `lwjgl3/` | Gradle module `:lwjgl3`. The desktop launcher; its launch flags are in `DesktopRunner.DesktopAppArgs`. |
| `assets/` | Sprites and atlases, sounds, music, and the Tiled maps (`assets/tiled_maps/tmx/`). |
| `utils/` | Python tools (each with a `run.sh` and a `run_tests.sh`) and Tiled editor extensions. |
| `docs/` | The code style and the ways of working. |
| `temp/` | Working notes and one-time scripts, one folder per task. Git-ignored. |
| `.agents/skills/` | Shared agent skills: levels, sprites, diagnostics. |

The versions are in `gradle.properties`. The run scripts and the build commands are in `README.md`; the test tasks are
in `engine/README.md` and `core/README.md`.

## Skills

Repository skills are model- and provider-agnostic. Add and edit them under `.agents/skills/<skill-name>/`.
Use relative symlinks for provider discovery paths that need an alias. Each `.claude/skills/<skill-name>` links
to `../../.agents/skills/<skill-name>`, and `.codex/skills` links to `../.agents/skills`. Add the matching Claude
symlink when you add a skill. Codex discovers `.agents/skills/` directly. The links require a checkout with
Git symlink support.

## Docs

Read the docs that match the task before you start it, and give them to each subagent that does such a task.

- `docs/ways-of-working/subagents.md`: the model for each kind of work. It is the source of truth when you choose
  the model of a subagent.
- `docs/CODE_STYLE.md`: read it before you write or review Kotlin code.
- `docs/ways-of-working/README.md`: the index of the process rules (commits, branches, tickets, reports, bugs, art,
  levels, play checks). Its table names the file for each kind of task; some files apply to every task.
- A package `README.md` next to the source files explains the design of that package and the rules a change must
  keep. Read it before you change the package. `engine/README.md` and `core/README.md` give the purpose and the
  boundary of each module.
- `core/src/test/AGENTS.md`: read it before you write or run tests in `core`.
- A comment at a declaration names a trap of that code. Keep it true when you change the code.
