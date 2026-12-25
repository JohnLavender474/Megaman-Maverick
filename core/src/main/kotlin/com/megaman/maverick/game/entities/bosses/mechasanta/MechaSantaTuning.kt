package com.megaman.maverick.game.entities.bosses.mechasanta

class LobTuning(
    val tellDur: Float,
    val count: Int,
    val gap: Float,
    val airTime: Float
)

class HarnessTuning(
    val hoverDur: Float,
    val lob: LobTuning,
    val runTellDur: Float,
    val runSpeed: Float,
    val noseTellDur: Float,
    val noseShotsMin: Int,
    val noseShotsMax: Int,
    val noseShotGap: Float,
    val noseShotSpeed: Float,
    val chargeTellDur: Float,
    val chargeWarnDur: Float,
    val chargeSpeed: Float
) {

    companion object {
        val NORMAL = HarnessTuning(
            hoverDur = 1.2f,
            lob = LobTuning(tellDur = 0.55f, count = 2, gap = 0.9f, airTime = 1.3f),
            runTellDur = 0.6f, runSpeed = 8f,
            noseTellDur = 0.7f, noseShotsMin = 1, noseShotsMax = 2, noseShotGap = 0.75f, noseShotSpeed = 4.5f,
            chargeTellDur = 0.7f, chargeWarnDur = 1f, chargeSpeed = 11f
        )
        val HARD = HarnessTuning(
            hoverDur = 0.9f,
            lob = LobTuning(tellDur = 0.45f, count = 3, gap = 0.85f, airTime = 1.25f),
            runTellDur = 0.6f, runSpeed = 9.5f,
            noseTellDur = 0.6f, noseShotsMin = 2, noseShotsMax = 3, noseShotGap = 0.7f, noseShotSpeed = 5f,
            chargeTellDur = 0.6f, chargeWarnDur = 0.8f, chargeSpeed = 13f
        )

        fun of(hard: Boolean) = if (hard) HARD else NORMAL
    }
}

class RocketTuning(
    val hoverDur: Float,
    val lob: LobTuning,
    val barrageTellDur: Float,
    val barrageSpeed: Float,
    val goldSparks: Int,
    val stampedeTellDur: Float,
    val stampedeSpeed: Float,
    val stampedeGap: Float,
    val diveAimDur: Float,
    val diveSpeed: Float,
    val diveRestDur: Float
) {

    companion object {
        val NORMAL = RocketTuning(
            hoverDur = 0.9f,
            lob = LobTuning(tellDur = 0.45f, count = 3, gap = 0.85f, airTime = 1.25f),
            barrageTellDur = 0.6f, barrageSpeed = 10f, goldSparks = 4,
            stampedeTellDur = 1.25f, stampedeSpeed = 10f, stampedeGap = 1.4f,
            diveAimDur = 0.8f, diveSpeed = 13f, diveRestDur = 1.1f
        )
        val HARD = RocketTuning(
            hoverDur = 0.65f,
            lob = LobTuning(tellDur = 0.4f, count = 4, gap = 0.8f, airTime = 1.2f),
            barrageTellDur = 0.6f, barrageSpeed = 11f, goldSparks = 6,
            stampedeTellDur = 0.9f, stampedeSpeed = 12f, stampedeGap = 1.2f,
            diveAimDur = 0.7f, diveSpeed = 15f, diveRestDur = 0.85f
        )

        fun of(hard: Boolean) = if (hard) HARD else NORMAL
    }
}
