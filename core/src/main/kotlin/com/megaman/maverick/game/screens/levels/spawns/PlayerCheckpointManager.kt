package com.megaman.maverick.game.screens.levels.spawns

import com.badlogic.gdx.graphics.Camera
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.toGameRectangle
import com.maverick.game.engine.common.interfaces.Resettable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.utils.extensions.toProps

class PlayerCheckpointManager(
    private val camera: Camera,
    private val onChangeSpawn: ((RectangleMapObject?, RectangleMapObject?) -> Unit)? = null
) : Runnable, Resettable {

    var currentSpawn: RectangleMapObject? = null
        private set

    val currentSpawnProps: Properties?
        get() = currentSpawn?.let get@{
            val props = it.toProps()
            props.put(ConstKeys.BOUNDS, currentSpawn?.rectangle?.toGameRectangle())
            return@get props
        }

    private val spawns = Array<RectangleMapObject>()

    private val reusableArray = Array<RectangleMapObject>()
    private val cameraBounds = GameRectangle()

    fun set(spawns: Array<RectangleMapObject>) {
        this.spawns.addAll(spawns)
        currentSpawn = popFirstSpawn()
    }

    fun startAt(spawn: RectangleMapObject) {
        // TODO: use checkpoint ranks for direct room starts when item 036 changes checkpoint activation.
        val startOrder = launchOrder(spawn)
        val iter = spawns.iterator()
        while (iter.hasNext()) {
            val other = iter.next()
            if (other == spawn || launchOrder(other) < startOrder) iter.remove()
        }
        currentSpawn = spawn
    }

    /** Uses string order ("10" sorts before "2"). Maps can preserve the order when renaming checkpoints. */
    private fun launchOrder(spawn: RectangleMapObject) =
        spawn.properties.get(ConstKeys.CHECKPOINT_LAUNCH_ORDER, spawn.name, String::class.java)

    private fun popFirstSpawn(): RectangleMapObject {
        reusableArray.clear()
        reusableArray.addAll(spawns)
        reusableArray.sort { o1, o2 -> o1.name.compareTo(o2.name) }

        val spawn = reusableArray[0]
        spawns.removeValue(spawn, false)
        return spawn
    }

    private fun popIfInCamera(): RectangleMapObject? {
        val iter = spawns.iterator()
        while (iter.hasNext()) {
            val spawn = iter.next()
            if (shouldPop(spawn)) {
                iter.remove()
                return spawn
            }
        }
        return null
    }

    private fun shouldPop(spawn: RectangleMapObject) =
        camera.toGameRectangle(cameraBounds).overlaps(spawn.rectangle.toGameRectangle())

    override fun run() {
        if (spawns.isEmpty) return

        val new = popIfInCamera()
        if (new != null && new != currentSpawn) {
            val old = currentSpawn
            onChangeSpawn?.invoke(new, old)
            currentSpawn = new
        }
    }

    override fun reset() {
        spawns.clear()
        currentSpawn = null
    }

    fun remove(name: String) {
        val iter = spawns.iterator()
        while (iter.hasNext()) {
            val spawn = iter.next()
            if (spawn.name == name) iter.remove()
        }
    }
}
