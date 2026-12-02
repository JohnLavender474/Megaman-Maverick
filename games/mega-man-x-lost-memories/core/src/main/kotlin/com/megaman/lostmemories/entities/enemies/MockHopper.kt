package com.megaman.lostmemories.entities.enemies

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.world.body.*

class MockHopper(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "MockHopper"
        private const val STAND_DUR = 1f
        private const val MIN_AIR_DUR = 0.2f
        private const val HOP_X = 4f
        private const val HOP_Y = 12f
        private const val GROUND_GRAVITY = -0.15f
        private const val AIR_GRAVITY = -30f
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class MockHopperState { STAND, HOP }

    override lateinit var facing: Facing

    private lateinit var state: MockHopperState
    private val standTimer = Timer(STAND_DUR)
    private val airTimer = Timer(MIN_AIR_DUR)

    override fun init(vararg params: Any) {
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            // TODO: temporary art reused from Enemies1/CanonHopper/stand (item 185)
            regions.put("stand", atlas.findRegion("CanonHopper/stand"))
            // TODO: temporary art reused from Enemies1/CanonHopper/hop (item 185)
            regions.put("hop", atlas.findRegion("CanonHopper/hop"))
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)
        body.physics.velocity.setZero()
        state = MockHopperState.STAND
        standTimer.reset()
        airTimer.reset()
        faceTarget()
    }

    private fun faceTarget() {
        facing = if (targetPlayer.body.getX() < body.getX()) Facing.LEFT else Facing.RIGHT
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            when (state) {
                MockHopperState.STAND -> {
                    faceTarget()
                    body.physics.velocity.x = 0f
                    standTimer.update(delta)
                    if (standTimer.isFinished() && body.isSensing(BodySense.FEET_ON_GROUND)) {
                        body.physics.velocity.x = HOP_X * ConstVals.PPM * facing.value * movementScalar
                        body.physics.velocity.y = HOP_Y * ConstVals.PPM
                        state = MockHopperState.HOP
                        airTimer.reset()
                    }
                }

                MockHopperState.HOP -> {
                    airTimer.update(delta)
                    if (airTimer.isFinished() && body.isSensing(BodySense.FEET_ON_GROUND) &&
                        body.physics.velocity.y <= 0f
                    ) {
                        body.physics.velocity.x = 0f
                        state = MockHopperState.STAND
                        standTimer.reset()
                    }
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(ConstVals.PPM.toFloat())
        body.physics.applyFrictionX = false

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle(body))
        body.addFixture(bodyFixture)

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.75f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)

        val headFixture =
            Fixture(body, FixtureType.HEAD, GameRectangle().setSize(0.75f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        headFixture.offsetFromBodyAttachment.y = body.getHeight() / 2f
        body.addFixture(headFixture)

        body.preProcess.put(ConstKeys.DEFAULT) {
            if (body.isSensing(BodySense.HEAD_TOUCHING_BLOCK) && body.physics.velocity.y > 0f)
                body.physics.velocity.y = 0f
            val grounded = body.isSensing(BodySense.FEET_ON_GROUND)
            body.physics.gravity.y = ConstVals.PPM * (if (grounded) GROUND_GRAVITY else AIR_GRAVITY)
        }

        return BodyComponentCreator.create(
            this, body, BodyFixtureDef.of(FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ ->
            sprite.setPosition(body.getPositionPoint(Position.BOTTOM_CENTER), Position.BOTTOM_CENTER)
            sprite.setFlip(isFacing(Facing.LEFT), false)
            sprite.hidden = damageBlink
        }
        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { if (state == MockHopperState.HOP) "hop" else "stand" }
        val animations = objectMapOf<String, IAnimation>(
            "stand" pairTo Animation(regions["stand"]),
            "hop" pairTo Animation(regions["hop"])
        )
        return AnimationsComponent(this, Animator(keySupplier, animations))
    }
}
