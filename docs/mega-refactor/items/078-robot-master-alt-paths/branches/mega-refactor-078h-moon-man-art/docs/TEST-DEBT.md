# Test debt: mega-refactor-078h-moon-man-art

Rules of the `MoonHead` fight (rounds 6 and 7) that the final pass turns into tests (`docs/ways-of-working/gameplay.md`).

- The head wakes with the full 10-frame sweep and holds the angry face 0.6 s (0.4 s in phase 2 and hard mode), then picks its attack. No tell frames.
- The second attack of a chain starts 0.3 s after the first ends, on the angry face.
- Player above the head center: spread. Player 5 tiles or more to the side: volley. Player 3 tiles or less to the side: slam. Else spread. 30% of the choices are random.
- No attack 3 times in a row. In a chain, the second attack differs from the first.
- One attack per wake at more than 15 HP; 2 at 15 HP or less, and from the start in hard mode.
- At 15 HP or less, every frame and every defeat piece uses the `_p2` regions; the `dark` disc does not change.
- The spread launches 3 asteroids from the mouth at -25, 0 and +25 degrees around the player direction.
- The slam drops until a block, then shakes the camera, stuns each grounded player for 0.5 s and drops 3 (hard: 4) blinking asteroids, each from a different `fall_spawn_*` object.
- `MoonHead` throws at spawn when it has fewer than 4 `fall_spawn_*` references.
- After a volley or a spread the head charges. On slam impact it crumbles at once, and a slam ends the chain.
- The `BODY`, `DAMAGER` and `DAMAGEABLE` circles have the radius of the drawn disc, 1.25 tiles.
- The volley keeps its shot count (3 normal, 5 hard).
- The head can be hit in every state except `DELAY`, `DARK` and `CRUMBLE`.
- On defeat: 0.25 s crack, then 8 pieces with no gravity that blink and live 5 s, and 5 non-damaging explosions.
- Two asteroids of the `MoonHead` do not explode each other (the spread launches 3 from one point); other asteroids still do.
- A `MOON_HEAD_*` piece is destroyed at `BEGIN_ROOM_TRANS` and after 1 s with its body out of the camera; the other `FallingPieceDef`s are not culled.
