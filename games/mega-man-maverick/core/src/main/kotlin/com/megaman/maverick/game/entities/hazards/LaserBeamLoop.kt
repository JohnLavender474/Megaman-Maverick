package com.megaman.maverick.game.entities.hazards

import com.maverick.game.engine.audio.SoundRequest
import com.maverick.game.engine.common.interfaces.Updatable
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.megaman.maverick.game.audio.ProximityGain
import com.megaman.maverick.game.audio.SoundHandle
import kotlin.math.min

class LaserBeamLoop private constructor(private val services: MegaServices) : Updatable {

    companion object {
        const val KEY = "LaserBeamLoop"
        const val NEAR_TILES = 2f
        const val FAR_TILES = 16f
        const val FADE_SECONDS = 0.5f

        fun of(services: MegaServices): LaserBeamLoop {
            var loop = services.updatables.get(KEY)
            if (loop == null) {
                loop = LaserBeamLoop(services)
                services.updatables.put(KEY, loop)
            }
            check(loop is LaserBeamLoop) { "$KEY: the updatable under this key is a ${loop::class.simpleName}" }
            return loop
        }
    }

    private val handle = SoundHandle()

    private val request = SoundRequest(MaverickSoundAsset.LASER_LOOP_SOUND, loop = true, allowOverlap = true)
    private val gainByDistance = ProximityGain(NEAR_TILES, FAR_TILES)
    private var nearestDistance = Float.MAX_VALUE

    fun report(distance: Float) {
        nearestDistance = min(nearestDistance, distance)
    }

    override fun update(delta: Float) {
        if (services.clock.paused) return
        val target = gainByDistance.gainAt(nearestDistance)
        nearestDistance = Float.MAX_VALUE
        if (target == 0f && !handle.active) return
        if (target > 0f && !handle.active) services.audio.playSound(request, handle)
        services.audio.setTargetGain(handle, target, FADE_SECONDS)
    }
}
