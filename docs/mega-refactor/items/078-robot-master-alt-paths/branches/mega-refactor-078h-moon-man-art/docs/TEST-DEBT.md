# Test debt: mega-refactor-078h-moon-man-art

Rules of the `MoonHead` fight (rounds 6 and 7) that the final pass turns into tests (`docs/ways-of-working/gameplay.md`).

All rules are covered by tests (2026-11-30): `core/src/test/kotlin/com/megaman/maverick/game/entities/bosses/MoonHeadTest.kt` (with `MoonHeadRig.kt`) and `core/src/test/kotlin/com/megaman/maverick/game/entities/decorations/FallingPieceTest.kt`.

Volley count (owner, 2026-11-30): keep 2 shots (normal) and 4 (hard), as before round 5; the test checks 2 and 4. The earlier line "3 normal, 5 hard" had the wrong numbers.

Added in the review before merge (2026-11-30), with tests in `MoonHeadTest`: phase 2 waits until the wake sweep ends; the slam asteroids are destroyed at the defeat.
