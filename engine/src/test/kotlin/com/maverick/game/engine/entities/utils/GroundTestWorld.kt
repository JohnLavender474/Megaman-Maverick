package com.maverick.game.engine.entities.utils

import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.testServices
import com.maverick.game.engine.world.body.BodyLabel
import com.maverick.game.engine.world.body.FixtureType
import com.maverick.game.engine.world.body.addBodyLabel

class GroundTestOwner(services: MegaServices, x: Float, y: Float) : MegaGameEntity(services), IBodyEntity {

    init {
        val ppm = ConstVals.PPM.toFloat()
        addComponent(BodyComponent(Body(BodyType.DYNAMIC, x * ppm, y * ppm, ppm, ppm)))
    }

    override fun getType() = EntityType.ENEMY
}

class GroundTestWorld {

    private val ppm = ConstVals.PPM.toFloat()
    val container = SimpleGridWorldContainer(ConstVals.PPM)
    val services: MegaServices = testServices(engine = GameEngine()).also { it.levelState.worldContainer = container }

    fun owner(x: Float, y: Float) = GroundTestOwner(services, x, y)

    fun block(x: Float, y: Float, width: Float, height: Float, label: BodyLabel? = null): Body {
        val body = Body(BodyType.STATIC, x * ppm, y * ppm, width * ppm, height * ppm)
        if (label != null) body.addBodyLabel(label)
        container.addBody(body)
        return body
    }

    fun death(x: Float, y: Float, width: Float, height: Float, active: Boolean = true): Fixture {
        val body = Body(BodyType.ABSTRACT, x * ppm, y * ppm, width * ppm, height * ppm)
        val fixture = Fixture(body, FixtureType.DEATH, GameRectangle().setSize(width * ppm, height * ppm), active = active)
        body.addFixture(fixture)
        container.addFixture(fixture)
        return fixture
    }
}
