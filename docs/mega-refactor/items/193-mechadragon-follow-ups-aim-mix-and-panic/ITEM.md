# 193: MechaDragon follow-ups: aim mix and panic, NES palette, Bosses1 repack

- Ticket: #426
- Type: feature
- Objectives: `O4`
- Depends on: `188`
- Related: `077`, `188`
- Branches: none yet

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

## Open questions

## Sources

- `docs/mega-refactor/items/188-dragon-mini-boss-upgrade/branches/mega-refactor-188b-dragon-fight/docs/` (`TODO.md`,
  `NOTES.md`).
