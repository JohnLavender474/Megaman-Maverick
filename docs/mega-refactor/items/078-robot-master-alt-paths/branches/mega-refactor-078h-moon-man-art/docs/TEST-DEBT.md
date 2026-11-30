# Test debt: mega-refactor-078h-moon-man-art

Rules of the `MoonHead` fight (rounds 6 and 7) that the final pass turns into tests (`docs/ways-of-working/gameplay.md`).

All rules are covered by tests (2026-11-30): `core/src/test/kotlin/com/megaman/maverick/game/entities/bosses/MoonHeadTest.kt` (with `MoonHeadRig.kt`) and `core/src/test/kotlin/com/megaman/maverick/game/entities/decorations/FallingPieceTest.kt`.

Open for the owner: the line "The volley keeps its shot count (3 normal, 5 hard)" gave the wrong numbers. The volley launches 2 shots (normal) and 4 (hard) at every `Performance` fixed step, and the code before round 5 also launched 2 and 4 (3 normal only at `VERY_LOW`). So the count is kept, and the test checks 2 and 4. If the volley must launch 3 and 5, that is a code change.
