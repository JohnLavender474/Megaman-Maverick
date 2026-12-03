package com.megaman.maverick.game.entities.state

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.components.IGameComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IBody
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.setEntity
import kotlin.math.exp

class LavaSinkComponent : IGameComponent {

    companion object {
        const val ENTRY_KEEP_X = 0.3f
        const val ENTRY_KEEP_Y = 0.2f
        const val DRAG_X = 6f
        const val SINK_SPEED = 0.75f
        const val SINK_EASE = 6f
        const val SUNK_DEPTH = 0.25f
        const val MAX_SINK_TIME = 3f
    }

    var sinking = false
        private set

    private var surfaceY = 0f
    private var time = 0f
    private var sunk = false

    fun touch(surfaceY: Float, velocity: Vector2) {
        if (sinking) {
            if (surfaceY > this.surfaceY) this.surfaceY = surfaceY
            return
        }
        sinking = true
        this.surfaceY = surfaceY
        velocity.x *= ENTRY_KEEP_X
        velocity.y *= ENTRY_KEEP_Y
    }

    fun stepAndCheckSunk(body: IBody, delta: Float): Boolean {
        if (!sinking || sunk) return false
        time += delta
        val physics = body.physics
        val velocity = physics.velocity
        if (physics.gravityOn) velocity.mulAdd(physics.gravity, -delta)
        velocity.x *= exp(-DRAG_X * delta)
        velocity.y += (-SINK_SPEED * ConstVals.PPM - velocity.y) * (1f - exp(-SINK_EASE * delta))
        sunk = body.getBounds().getMaxY() < surfaceY - SUNK_DEPTH * ConstVals.PPM || time >= MAX_SINK_TIME
        return sunk
    }

    override fun reset() {
        sinking = false
        surfaceY = 0f
        time = 0f
        sunk = false
    }
}

private object LavaSinkStepKey

fun <T> T.addLavaSink(body: Body) where T : MegaGameEntity, T : IBodyEntity {
    val sink = LavaSinkComponent()
    addComponent(sink)
    val listenerFixture = Fixture(body, FixtureType.LAVA_LISTENER, GameRectangle())
    listenerFixture.setEntity(this)
    body.addFixture(listenerFixture)
    body.preProcess.put(LavaSinkStepKey) {
        (listenerFixture.rawShape as GameRectangle).set(body)
        if (sink.stepAndCheckSunk(body, services.settings.performance.fixedStep)) destroy()
    }
}
