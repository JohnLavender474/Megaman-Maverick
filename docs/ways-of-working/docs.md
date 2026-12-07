# Docs in the repo

Read this file before you write or change a package `README.md`, an `AGENTS.md` or another doc in the repo.

- **Agent instruction files** are named `AGENTS.md`, and they say "agent", not the name of one agent product. The
  root `AGENTS.md` holds only the repo layout and where to find the docs. A rule goes in the doc of its topic, and a
  trap of one piece of code goes in a short comment at that code (`docs/CODE_STYLE.md`, "Comments").
- **Package READMEs.** A package can have a `README.md` next to its source files that explains and illustrates its
  design. Use `core/src/main/kotlin/com/megaman/maverick/game/fights/README.md` as the model. Most packages have no
  README. Fill them in lazily: do not write READMEs for old packages as a task of their own.
  - **Write one** when you add a new package or a new design that a reader cannot see from one file: several types
    that work together, a life cycle, an order that matters, or rules a change must keep.
  - **Also write one** when a branch makes a large change to an old package, if the design is not clear from the
    code.
  - **Skip it** for a package of similar classes (for example `entities/enemies/`), a single class, or a design that
    the code already shows.
  - **Contents:** the purpose and why the design is as it is; the current status (for example which parts are not
    moved yet); the parts and how they connect; the life cycle or the order in a frame; how to change the package;
    the rules a change must keep. Leave out what each class or function does line by line: that belongs in the code.
  - **Stay generic:** show the design with a hypothetical example, and name only the core types that define it. Do
    not list the current steps, entries, counts or call sites, because they drift. Point to the file that holds the
    real list.
  - **Diagrams:** Mermaid in `mermaid` code blocks: `flowchart` for parts, `stateDiagram-v2` for a life cycle,
    `sequenceDiagram` for an order in time.
  - **Links:** point to the ticket (`Item <id>` and its number) for the history of the design. Keep in the README the
    design rules that the code must obey.
  - **Keep it true:** a branch that changes the design of a package with a README updates the README in the same
    branch.
