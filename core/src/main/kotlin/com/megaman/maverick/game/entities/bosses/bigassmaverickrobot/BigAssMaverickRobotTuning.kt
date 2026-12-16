package com.megaman.maverick.game.entities.bosses.bigassmaverickrobot

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf

/**
 * The fight values of the intro boss. There is one row per difficulty and phase: [NORMAL], [NORMAL_PHASE_2], [HARD]
 * and [HARD_PHASE_2]. The boss reads the row again at each new attack and volley, so a row only affects its own fight
 * state. All durations are in seconds, all speeds in tiles per second.
 *
 * HOW THE BOSS PICKS A HAND ATTACK
 *
 * When no attack runs, the boss waits [attackWait] and then picks an attack. The first hand attack of each health
 * phase is always a slam, so each phase shows the shock waves early. Each later pick is random. [punchWeight],
 * [slamWeight] and [clapWeight] are tickets in a lottery, not percentages or seconds:
 *
 *     chance of an attack = its weight / (punchWeight + slamWeight + clapWeight)
 *
 * With punch 2, slam 2, clap 1 there are 5 tickets: punch 40%, slam 40%, clap 20%. Only the ratio counts: 4/4/2 is
 * the same as 2/2/1. A weight of 0 turns the attack off. Weights are whole numbers. Each pick is independent, so the
 * same attack can come several times in a row.
 *
 * The clap needs two free hands. A hand that a player stands on is not free; then the clap has no tickets and the
 * pick is between punch and slam only.
 *
 * HOW TO TUNE
 *
 * The slam is the attack that makes the shock waves.
 *
 * - More slams or claps in place of punches: raise [slamWeight] or [clapWeight], or lower [punchWeight].
 *   Example: 1/2/2 gives punch 20%, slam 40%, clap 40%.
 * - All three attacks more often: lower [attackWait]. The wait starts when the last attack ends, so the time from
 *   one attack to the next is the attack itself plus [attackWait]. [windUpDur], [lockDur] and [restDur] make each
 *   attack shorter or longer.
 * - More shock waves from each slam: set [shockWavePairs] to 2. A second pair then starts while the hand rests
 *   (higher values add nothing). [restDur] must be long enough for the second pair to start.
 * - Shock waves that travel further: raise [waveLife].
 * - A slower tell before a clap: raise [clapBumpDur], the time of one of the two fist bumps in the center of the room.
 *   The fists do not move toward the player until both bumps are done.
 * - Track the player longer during clap alignment: raise [clapTrackingDur]. The hands stop tracking before the
 *   lock flash. [clapLockDur] and [clapSpeed] control the remaining time to dodge.
 *
 * [schedule] is the order of the hand motions: ORBIT is the circle, HOVER is the idle drift. The list repeats, and
 * the fight starts with the first entry of the phase 1 row.
 *
 * The orb volley has its own timer and does not use the weights. It pauses during a clap, so more claps also mean
 * fewer volleys.
 *
 * BigAssMaverickRobotPartsTest holds the values of each row: update it with each change here.
 */
class BigAssMaverickRobotTuning(
    val attackWait: Float,
    val punchWeight: Int,
    val slamWeight: Int,
    val clapWeight: Int,
    val windUpDur: Float,
    val launchMinSpeed: Float,
    val launchMaxSpeed: Float,
    val lockDur: Float,
    val restDur: Float,
    val shockWavePairs: Int,
    val waveLife: Float,
    val clapSpeed: Float,
    val clapTrackingDur: Float,
    val clapBumpDur: Float,
    val clapLockDur: Float,
    val orbAims: Array<OrbAim>,
    val orbGap: Float,
    val volleyDur: Float,
    val volleyDelay: Float,
    val orbMinHold: Float,
    val orbMaxHold: Float,
    val orbMinSpeed: Float,
    val orbMaxSpeed: Float,
    val orbitSpeedScale: Float,
    val hoverTimeScale: Float,
    val hoverAmplitudeScale: Float,
    val partnerScale: Float,
    val schedule: Array<MotionMode>
) {

    fun totalWeight(freeHands: Int) = when {
        freeHands <= 0 -> 0
        freeHands == 1 -> punchWeight + slamWeight
        else -> punchWeight + slamWeight + clapWeight
    }

    fun attackFor(roll: Int, freeHands: Int): HandAttack? {
        if (totalWeight(freeHands) <= 0) return null
        return when {
            roll < punchWeight -> HandAttack.PUNCH
            roll < punchWeight + slamWeight -> HandAttack.SLAM
            freeHands >= 2 -> HandAttack.PINCER_CLAP
            else -> HandAttack.SLAM
        }
    }

    companion object {
        const val ATTACK_WAIT = 2f
        const val ATTACK_WAIT_PHASE_2 = 1.5f
        const val ATTACK_WAIT_HARD = 1.5f
        const val ATTACK_WAIT_HARD_PHASE_2 = 1f
        const val WIND_UP_DUR = 0.75f
        const val WIND_UP_DUR_PHASE_2 = 0.6f
        const val WIND_UP_DUR_HARD = 0.55f
        const val WIND_UP_DUR_HARD_PHASE_2 = 0.45f
        const val LAUNCH_MIN_SPEED = 6f
        const val LAUNCH_MAX_SPEED = 9f
        const val LAUNCH_MIN_SPEED_HARD = 8f
        const val LAUNCH_MAX_SPEED_HARD = 12f
        const val LOCK_DUR = 0.5f
        const val LOCK_DUR_PHASE_2 = 0.45f
        const val LOCK_DUR_HARD = 0.4f
        const val LOCK_DUR_HARD_PHASE_2 = 0.35f
        const val REST_DUR = 1.2f
        const val REST_DUR_PHASE_2 = 1f
        const val REST_DUR_HARD = 0.9f
        const val REST_DUR_HARD_PHASE_2 = 0.7f
        const val CLAP_SPEED = 12f
        const val CLAP_SPEED_HARD = 14f
        private const val CLAP_TRACKING_DUR = 0.55f
        private const val CLAP_TRACKING_DUR_HARD = 0.9f
        const val CLAP_BUMP_DUR = 0.55f
        const val CLAP_BUMP_DUR_HARD = 0.45f
        const val CLAP_LOCK_DUR = 0.6f
        const val CLAP_LOCK_DUR_HARD = 0.45f
        const val WAVE_LIFE = 0.5f
        const val WAVE_LIFE_PHASE_2 = 0.6f
        const val WAVE_LIFE_HARD = 0.6f
        const val WAVE_LIFE_HARD_PHASE_2 = 0.8f
        const val ORB_GAP = 1f
        const val ORB_GAP_PHASE_2 = 0.9f
        const val ORB_GAP_HARD = 0.6f
        const val ORB_GAP_HARD_PHASE_2 = 0.4f
        const val VOLLEY_DUR = 4f
        const val VOLLEY_DELAY = 3f
        const val VOLLEY_DUR_PHASE_2 = 3f
        const val VOLLEY_DELAY_PHASE_2 = 2f
        const val VOLLEY_DUR_HARD = 2f
        const val VOLLEY_DELAY_HARD = 2f
        const val VOLLEY_DUR_HARD_PHASE_2 = 2f
        const val VOLLEY_DELAY_HARD_PHASE_2 = 1.5f
        const val ORB_MIN_HOLD = 0.25f
        const val ORB_MAX_HOLD = 1f
        const val ORB_HOLD_PHASE_2 = 0.5f
        const val ORB_MIN_HOLD_HARD = 0.1f
        const val ORB_MAX_HOLD_HARD = 0.5f
        const val ORB_HOLD_HARD_PHASE_2 = 0.25f
        const val ORB_MIN_SPEED = 6f
        const val ORB_MAX_SPEED = 10f
        const val ORB_MIN_SPEED_HARD = 8f
        const val ORB_MAX_SPEED_HARD = 12f
        const val PHASE_2_ORBIT_SPEED_SCALE = 1.2f
        const val PHASE_2_HOVER_TIME_SCALE = 1.4f
        const val PHASE_2_HOVER_AMPLITUDE_SCALE = 1.3f
        const val PHASE_2_PARTNER_SCALE = 1.25f

        private val SCHEDULE = gdxArrayOf(MotionMode.HOVER, MotionMode.ORBIT, MotionMode.ORBIT)
        private val SCHEDULE_PHASE_2 = gdxArrayOf(MotionMode.ORBIT, MotionMode.HOVER, MotionMode.HOVER)

        val NORMAL = BigAssMaverickRobotTuning(
            attackWait = ATTACK_WAIT, punchWeight = 1, slamWeight = 2, clapWeight = 0,
            windUpDur = WIND_UP_DUR, launchMinSpeed = LAUNCH_MIN_SPEED, launchMaxSpeed = LAUNCH_MAX_SPEED,
            lockDur = LOCK_DUR, restDur = REST_DUR, shockWavePairs = 1, waveLife = WAVE_LIFE, clapSpeed = CLAP_SPEED,
            clapTrackingDur = CLAP_TRACKING_DUR, clapBumpDur = CLAP_BUMP_DUR, clapLockDur = CLAP_LOCK_DUR,
            orbAims = gdxArrayOf(OrbAim.CURRENT, OrbAim.LEAD), orbGap = ORB_GAP, volleyDur = VOLLEY_DUR,
            volleyDelay = VOLLEY_DELAY, orbMinHold = ORB_MIN_HOLD, orbMaxHold = ORB_MAX_HOLD,
            orbMinSpeed = ORB_MIN_SPEED, orbMaxSpeed = ORB_MAX_SPEED, orbitSpeedScale = 1f, hoverTimeScale = 1f,
            hoverAmplitudeScale = 1f, partnerScale = 1f, schedule = SCHEDULE
        )
        val NORMAL_PHASE_2 = BigAssMaverickRobotTuning(
            attackWait = ATTACK_WAIT_PHASE_2, punchWeight = 1, slamWeight = 4,
            clapWeight = 3, windUpDur = WIND_UP_DUR_PHASE_2, launchMinSpeed = LAUNCH_MIN_SPEED,
            launchMaxSpeed = LAUNCH_MAX_SPEED, lockDur = LOCK_DUR_PHASE_2, restDur = REST_DUR_PHASE_2,
            shockWavePairs = 1, waveLife = WAVE_LIFE_PHASE_2, clapSpeed = CLAP_SPEED,
            clapTrackingDur = CLAP_TRACKING_DUR, clapBumpDur = CLAP_BUMP_DUR, clapLockDur = CLAP_LOCK_DUR,
            orbAims = gdxArrayOf(OrbAim.LEAD, OrbAim.CURRENT, OrbAim.NEAR), orbGap = ORB_GAP_PHASE_2,
            volleyDur = VOLLEY_DUR_PHASE_2, volleyDelay = VOLLEY_DELAY_PHASE_2, orbMinHold = ORB_HOLD_PHASE_2,
            orbMaxHold = ORB_HOLD_PHASE_2, orbMinSpeed = ORB_MIN_SPEED, orbMaxSpeed = ORB_MAX_SPEED,
            orbitSpeedScale = PHASE_2_ORBIT_SPEED_SCALE, hoverTimeScale = PHASE_2_HOVER_TIME_SCALE,
            hoverAmplitudeScale = PHASE_2_HOVER_AMPLITUDE_SCALE, partnerScale = PHASE_2_PARTNER_SCALE,
            schedule = SCHEDULE_PHASE_2
        )
        val HARD = BigAssMaverickRobotTuning(
            attackWait = ATTACK_WAIT_HARD, punchWeight = 1, slamWeight = 2, clapWeight = 0,
            windUpDur = WIND_UP_DUR_HARD, launchMinSpeed = LAUNCH_MIN_SPEED_HARD,
            launchMaxSpeed = LAUNCH_MAX_SPEED_HARD, lockDur = LOCK_DUR_HARD, restDur = REST_DUR_HARD,
            shockWavePairs = 1, waveLife = WAVE_LIFE_HARD, clapSpeed = CLAP_SPEED_HARD,
            clapTrackingDur = CLAP_TRACKING_DUR_HARD, clapBumpDur = CLAP_BUMP_DUR_HARD,
            clapLockDur = CLAP_LOCK_DUR_HARD,
            orbAims = gdxArrayOf(OrbAim.LEAD, OrbAim.CURRENT, OrbAim.NEAR), orbGap = ORB_GAP_HARD,
            volleyDur = VOLLEY_DUR_HARD, volleyDelay = VOLLEY_DELAY_HARD, orbMinHold = ORB_MIN_HOLD_HARD,
            orbMaxHold = ORB_MAX_HOLD_HARD, orbMinSpeed = ORB_MIN_SPEED_HARD, orbMaxSpeed = ORB_MAX_SPEED_HARD,
            orbitSpeedScale = 1f, hoverTimeScale = 1f, hoverAmplitudeScale = 1f, partnerScale = 1f,
            schedule = SCHEDULE
        )
        val HARD_PHASE_2 = BigAssMaverickRobotTuning(
            attackWait = ATTACK_WAIT_HARD_PHASE_2, punchWeight = 1, slamWeight = 4,
            clapWeight = 3, windUpDur = WIND_UP_DUR_HARD_PHASE_2, launchMinSpeed = LAUNCH_MIN_SPEED_HARD,
            launchMaxSpeed = LAUNCH_MAX_SPEED_HARD, lockDur = LOCK_DUR_HARD_PHASE_2, restDur = REST_DUR_HARD_PHASE_2,
            shockWavePairs = 2, waveLife = WAVE_LIFE_HARD_PHASE_2, clapSpeed = CLAP_SPEED_HARD,
            clapTrackingDur = CLAP_TRACKING_DUR_HARD, clapBumpDur = CLAP_BUMP_DUR_HARD,
            clapLockDur = CLAP_LOCK_DUR_HARD,
            orbAims = gdxArrayOf(OrbAim.LEAD, OrbAim.CURRENT, OrbAim.NEAR, OrbAim.WIDE),
            orbGap = ORB_GAP_HARD_PHASE_2, volleyDur = VOLLEY_DUR_HARD_PHASE_2,
            volleyDelay = VOLLEY_DELAY_HARD_PHASE_2, orbMinHold = ORB_HOLD_HARD_PHASE_2,
            orbMaxHold = ORB_HOLD_HARD_PHASE_2, orbMinSpeed = ORB_MIN_SPEED_HARD, orbMaxSpeed = ORB_MAX_SPEED_HARD,
            orbitSpeedScale = PHASE_2_ORBIT_SPEED_SCALE, hoverTimeScale = PHASE_2_HOVER_TIME_SCALE,
            hoverAmplitudeScale = PHASE_2_HOVER_AMPLITUDE_SCALE, partnerScale = PHASE_2_PARTNER_SCALE,
            schedule = SCHEDULE_PHASE_2
        )

        fun of(hard: Boolean, phase: Int) = when {
            hard && phase >= 2 -> HARD_PHASE_2
            hard -> HARD
            phase >= 2 -> NORMAL_PHASE_2
            else -> NORMAL
        }
    }
}
