# 193: MechaDragon follow-ups: aim mix and panic, NES palette, Bosses1 repack

- Ticket: #426
- Type: feature
- Objectives: `O4`
- Depends on: `188`
- Related: `077`, `188`
- Branches: `mega-refactor-193a-dragon-follow-ups` (#429)

## Goal

One item for the small follow-ups of 188b: the volley aim mix, a high-lane charge with a tell and a panic phase; a strict NES palette pass on the dragon art; a Bosses1 repack that drops the old MechaDragon regions.

## Proposed scope

Not approved. The branch `SCOPE.md` decides the final scope. One branch and one pull request for all three parts
(owner, 2026-12-01).

- Fight: the volley aim mix (item `077` style), a high-lane charge with a tell, and a panic phase. `188b` built and
  reverted them with the ground half; its `NOTES.md` and history hold that work.
- Art: a strict NES palette pass on the `MechaDragon` art (open question of `188a`).
- Atlas: repack `Bosses1` so that it drops the old, unused `MechaDragon/...` regions (`188b` did not repack it: its
  frames folder had drifted).

## Owner's input

- 2026-12-01, on the `188b` backlog candidates (aim mix and panic, NES palette, `Bosses1` repack chosen; the ground
  half not chosen): "Let's do all of these in a single issue/PR instead of split apart."

## Decisions

- 2026-12-01 (owner): merge target: the one branch squash-merges directly into `master`.
- 2026-12-01 (owner): the panic attack is a charge with fire: the dragon spits fireballs while it charges across,
  "one at a time during this attack instead of a volley".
- 2026-12-01 (owner): a strict NES pass by a Claude Fable 5.2 art agent (confirms Fable for this item): all dragon
  strips to 2 sprite palettes (3 colors per 8x8 area), the fireball to NES colors, with a preview round first.
- 2026-12-01 (owner): the play checks use the live `INFERNO_MAN` room (`--room room8`); no test-map room. The gap of
  `O4-R2` is accepted and goes in the `O4` current state at the merge.

## Open questions

## Sources

- `docs/mega-refactor/items/188-dragon-mini-boss-upgrade/branches/mega-refactor-188b-dragon-fight/docs/` (`TODO.md`,
  `NOTES.md`).
