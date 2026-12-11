package com.megaman.maverick.game.entities.hazards

import com.maverick.game.engine.common.interfaces.Updatable
import com.megaman.maverick.game.MegaServices
import kotlin.math.min

/**
 * One steam cycle for every [PipePuff] and [com.megaman.maverick.game.entities.decorations.SteamValve], so that all
 * the valves and puffs of a level move in lockstep. It runs on game time: it stops while the game is paused and
 * during a room transition.
 */
class SteamClock private constructor(private val services: MegaServices) : Updatable {

    companion object {
        const val KEY = "SteamClock"
        const val VALVE_FRAMES = 3

        const val REST_DUR = 1.16f
        const val VALVE_TURN_DUR = 0.24f
        const val PRIMED_DUR = 0.1f
        const val PUFF_DUR = 0.3f
        const val PUFF_GAP_DUR = 0.5f
        const val PUFFS = 3

        const val PUFFS_START = REST_DUR + VALVE_TURN_DUR + PRIMED_DUR
        const val CYCLE_DUR = PUFFS_START + PUFFS * PUFF_DUR + (PUFFS - 1) * PUFF_GAP_DUR

        const val START_TIME = PUFFS_START - 0.5f

        /** The first user to join makes the clock and starts it at [START_TIME]; each [join] needs one [leave]. */
        fun join(services: MegaServices): SteamClock {
            var clock = services.updatables.get(KEY)
            if (clock == null) {
                clock = SteamClock(services)
                services.updatables.put(KEY, clock)
            }
            check(clock is SteamClock) { "$KEY: the updatable under this key is a ${clock::class.simpleName}" }
            if (clock.users == 0) clock.time = START_TIME
            clock.users++
            return clock
        }
    }

    private var users = 0

    var time = START_TIME
        private set

    val puffing: Boolean
        get() {
            if (time < PUFFS_START) return false
            val sincePuffsStart = time - PUFFS_START
            val puffIndex = (sincePuffsStart / (PUFF_DUR + PUFF_GAP_DUR)).toInt()
            return puffIndex < PUFFS && sincePuffsStart - puffIndex * (PUFF_DUR + PUFF_GAP_DUR) < PUFF_DUR
        }

    /** 0 is the resting wheel (also the end of the quarter turn); 1 and 2 are the in-between frames of the turn. */
    val valveFrame: Int
        get() {
            if (time < REST_DUR || time >= REST_DUR + VALVE_TURN_DUR) return 0
            val frameDur = VALVE_TURN_DUR / (VALVE_FRAMES - 1)
            return min(1 + ((time - REST_DUR) / frameDur).toInt(), VALVE_FRAMES - 1)
        }

    fun leave() {
        check(users > 0) { "$KEY: leave() without a join()" }
        users--
        if (users == 0) services.updatables.remove(KEY)
    }

    override fun update(delta: Float) {
        if (services.clock.paused || services.levelState.roomTransition) return
        time = (time + delta) % CYCLE_DUR
    }
}
