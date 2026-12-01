# Test debt: mega-refactor-193a-dragon-follow-ups

The fight rules of this branch, one line per rule. The tests come when the owner calls the moveset final
(`docs/ways-of-working/gameplay.md`, `PLAN.md` step 8). Each test drives the public flow (spawn, damage, update) and
fails on a broken copy of its rule.

| Rule | Setup | Expected |
|---|---|---|
| Aim per ball | Health ≤ 25%, a volley with the player moving | Ball 1 aims at the player's center, ball 2 at the `LEAD` point (1 s), ball 3 within `NEAR` spread; each angle clamped to ±75° around the facing side |
| One ball above 50% | Health > 50%, a volley | 1 `SpitFireball` per volley, aimed at the player's center |
| Panic once | Health drops to ≤ 25% after `INIT` | `panic` turns on once (one roar); more damage does not roar again |
| No panic in `INIT` | Health ≤ 25% while in `INIT` | No panic until `INIT` ends |
| High lane | Charge from either side, 2 charge targets on the other side | The target is the one with the greater y |
| Charge tell | Charge `CONTINUE` wait | Velocity = 0.5 tile/s away from the facing side; a roar at the start of the wait; wait × 0.8 in panic |
| Fire gap | Panic, charge flight | One `SpitFireball` per 0.35 s (0.25 s hard) from the mouth point (2.75, -0.125) tiles × facing |
| No fire outside panic | Health > 25%, charge flight | No `SpitFireball` during the charge |
| Frozen pause | Panic, freeze during the charge flight | No fireball while frozen; the gap timer goes on after the thaw |
| Reset on spawn | Respawn after a panic fight | `panic` is off |
| Animation keys | Charge phases | `BEGIN` `fly`, wait `charging`, flight `charging` (no panic) or `charge_fire` (panic) |
