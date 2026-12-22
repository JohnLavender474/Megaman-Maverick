# Subagents and models

Read this file before you hand a task to a subagent or choose its model.

The model for each kind of work (owner, 2026-12-21). This table is the source of truth for the model of a subagent.
Each row names models of more than one provider; use the named model or its equivalent in the provider you work in.

| Kind of work | Model |
|---|---|
| Artwork: sprites, tiles, backgrounds | Fable, Astra or equivalent |
| High-impact or large code changes | Opus, Sol or equivalent |
| Quick, smaller implementations | Sonnet, Terra or equivalent |
| Very small changes with no impact, for example grammar or wording cleanup | Haiku, Luna or equivalent |

When a task spans several rows, use the model of the highest-impact row. Small fixes and work whose detail must stay
in the main context stay with the main agent.

- **A brief for a play-test round asks for a playable change only.** While the owner still judges a design in rounds,
  the brief carries the limits of `gameplay.md` ("Iterate fast; test when the design is final"): no new tests, no
  mutation checks, no measurement sweeps, no GIFs unless the owner asked for them. The agent makes the change, checks
  that it compiles, commits and reports; broken or missing tests go in the test debt. (Owner, 2026-12-22, branch
  `077j`: an agent spent almost 1.5 hours on proof of a design that one play test could reject.)
