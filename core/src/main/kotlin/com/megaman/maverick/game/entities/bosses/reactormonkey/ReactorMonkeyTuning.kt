package com.megaman.maverick.game.entities.bosses.reactormonkey

class ReactorMonkeyTuning(
    val throwDelayMin: Float,
    val throwDelayMax: Float,
    val fakeHoldMin: Float,
    val fakeHoldMax: Float,
    val leadTime: Float,
    val skipBounces: Int,
    val juggleBalls: Int
) {

    companion object {

        val NORMAL = ReactorMonkeyTuning(
            throwDelayMin = 2f, throwDelayMax = 2.5f, fakeHoldMin = 0.15f, fakeHoldMax = 0.3f, leadTime = 0.8f,
            skipBounces = 4, juggleBalls = 0
        )
        val NORMAL_PHASE_2 = ReactorMonkeyTuning(
            throwDelayMin = 1.3f, throwDelayMax = 1.8f, fakeHoldMin = 0.15f, fakeHoldMax = 0.25f, leadTime = 0.8f,
            skipBounces = 5, juggleBalls = 2
        )
        val HARD = ReactorMonkeyTuning(
            throwDelayMin = 1.2f, throwDelayMax = 1.5f, fakeHoldMin = 0.1f, fakeHoldMax = 0.25f, leadTime = 1f,
            skipBounces = 4, juggleBalls = 0
        )
        val HARD_PHASE_2 = ReactorMonkeyTuning(
            throwDelayMin = 0.8f, throwDelayMax = 1.1f, fakeHoldMin = 0.1f, fakeHoldMax = 0.2f, leadTime = 1f,
            skipBounces = 5, juggleBalls = 3
        )

        fun of(hardMode: Boolean, phase: Int) = when {
            hardMode && phase >= 2 -> HARD_PHASE_2
            hardMode -> HARD
            phase >= 2 -> NORMAL_PHASE_2
            else -> NORMAL
        }
    }
}
