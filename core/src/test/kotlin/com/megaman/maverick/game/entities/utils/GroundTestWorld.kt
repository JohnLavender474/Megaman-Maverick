package com.megaman.maverick.game.entities.utils

import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.BodyLabel
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.addBodyLabel
import com.megaman.maverick.game.world.body.setEntity

class GroundTestOwner(services: MegaServices, x: Float, y: Float) : MegaGameEntity(services), IBodyEntity {

    init {
        val ppm = ConstVals.PPM.toFloat()
        addComponent(BodyComponent(Body(BodyType.DYNAMIC, x * ppm, y * ppm, ppm, ppm)))
    }

    override fun getType() = EntityType.ENEMY
}

class GroundTestBlock(services: MegaServices, body: Body) : MegaGameEntity(services), IBodyEntity {

    init {
        addComponent(BodyComponent(body))
    }

    override fun getType() = EntityType.BLOCK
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

    /** A [block] with the BLOCK fixture that a cling face needs; [type] adds a second fixture over the whole wall. */
    fun wall(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        label: BodyLabel? = null,
        type: FixtureType? = null
    ): Fixture {
        val body = block(
            x = x,
            y = y,
            width = width,
            height = height,
            label = label
        )
        val entity = GroundTestBlock(
            services = services,
            body = body
        )
        if (type != null) addFixture(
            entity = entity,
            type = type
        )
        return addFixture(
            entity = entity,
            type = FixtureType.BLOCK
        )
    }

    private fun addFixture(entity: GroundTestBlock, type: FixtureType): Fixture {
        val body = entity.body
        val fixture = Fixture(
            body = body,
            type = type,
            rawShape = GameRectangle().setSize(body.getWidth(), body.getHeight())
        )
        fixture.setEntity(entity)
        body.addFixture(fixture)
        container.addFixture(fixture)
        return fixture
    }

    fun death(x: Float, y: Float, width: Float, height: Float, active: Boolean = true): Fixture {
        val body = Body(BodyType.ABSTRACT, x * ppm, y * ppm, width * ppm, height * ppm)
        val fixture = Fixture(body, FixtureType.DEATH, GameRectangle().setSize(width * ppm, height * ppm), active = active)
        body.addFixture(fixture)
        container.addFixture(fixture)
        return fixture
    }
}
