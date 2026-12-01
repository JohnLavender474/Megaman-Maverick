# TODO: mega-refactor-188b-dragon-fight

## Tasks

- Play test (checks 1 to 3 of the contract) and the CI result of the PR (Gradle could not run in the cloud).
- The owner can repack `MechaDragon.tps` and `Bosses1.tps` with TexturePacker on a laptop (`Basic`): `Bosses1` then
  drops the old, unused `MechaDragon/...` regions.

## Backlog candidates

- The ground half of the fight (land, stand, breath, takeoff) and its art, removed from this branch on 2026-11-30
  (`NOTES.md` "Decisions"): a later item if the owner wants it, with the lessons of the play test (the drips came
  from thin air, the chomp neck looked stretched, the breath looked weird).
- The aim mix of the volley (item `077` style), the high-lane charge with a tell and a panic phase: built and
  reverted with the ground half.
- Remove or repack the unused art: the ground strips and the flame puff in the `MechaDragon` atlas, the
  `frames/Bosses1/MechaDragon/` copies, the old regions in `Bosses1`.
- A strict NES palette pass on the dragon (open question of `188a`).

## Bug candidates

- `LavaDrop` has no cull: a drop that falls into a pit falls for ever (a `LavaDropSupplier` over a pit).
