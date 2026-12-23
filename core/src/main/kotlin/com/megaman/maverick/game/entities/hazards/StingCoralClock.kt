package com.megaman.maverick.game.entities.hazards

import com.maverick.game.engine.common.interfaces.Updatable
import com.megaman.maverick.game.MegaServices

/**
 * The one time that every [StingCoral] reads, so that corals stay in step also when some of them leave the view and
 * spawn again. It starts at 0 when the first coral joins, and stops while the game is paused.
 */
class StingCoralClock private constructor(private val services: MegaServices) : Updatable {

    companion object {
        const val KEY = "StingCoralClock"

        /** Each [join] needs one [leave]. */
        fun join(services: MegaServices): StingCoralClock {
            var clock = services.updatables.get(KEY) as StingCoralClock?
            if (clock == null) {
                clock = StingCoralClock(services)
                services.updatables.put(KEY, clock)
            }
            clock.users++
            return clock
        }
    }

    private var users = 0

    var time = 0f
        private set

    fun leave() {
        check(users > 0) { "$KEY: leave() without a join()" }
        users--
        if (users == 0) services.updatables.remove(KEY)
    }

    override fun update(delta: Float) {
        if (!services.clock.paused) time += delta
    }
}
