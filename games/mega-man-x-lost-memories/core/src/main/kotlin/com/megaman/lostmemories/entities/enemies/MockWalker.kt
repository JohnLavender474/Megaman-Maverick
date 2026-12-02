package com.megaman.lostmemories.entities.enemies

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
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

class MockWalker(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "MockWalker"
        private const val WALK_SPEED = 3f
        private const val GROUND_GRAVITY = -0.15f
        private const val AIR_GRAVITY = -22.5f
        private const val TURN_COOLDOWN = 0.25f
        private var region: TextureRegion? = null
    }

    override lateinit var facing: Facing

    private lateinit var ledgeFixture: Fixture
    private var ledgeHasBlock = false
    private val turnCooldown = Timer(TURN_COOLDOWN)

    override fun init(vararg params: Any) {
        // TODO: temporary art reused from Enemies1/Met/Run (item 185)
        if (region == null) region = services.assets.getTextureRegion(TextureAsset.ENEMIES_1.source, "Met/Run")
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)
        body.physics.velocity.setZero()
        facing = if (targetPlayer.body.getX() < body.getX()) Facing.LEFT else Facing.RIGHT
        ledgeHasBlock = true
        turnCooldown.setToEnd()
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            turnCooldown.update(delta)
            body.physics.velocity.x = WALK_SPEED * ConstVals.PPM * facing.value * movementScalar
        }
    }

    // TODO: on a floor of 1 tile both ledges are open, so the walker turns at each cooldown end; mock content only (item 185)
    private fun shouldTurn(): Boolean {
        if (!turnCooldown.isFinished() || !body.isSensing(BodySense.FEET_ON_GROUND)) return false
        val wallAhead = (isFacing(Facing.LEFT) && body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_LEFT)) ||
            (isFacing(Facing.RIGHT) && body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_RIGHT))
        return wallAhead || !ledgeHasBlock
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

        val leftFixture =
            Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM, 0.5f * ConstVals.PPM))
        leftFixture.offsetFromBodyAttachment.x = -body.getWidth() / 2f
        leftFixture.putProperty(ConstKeys.SIDE, ConstKeys.LEFT)
        body.addFixture(leftFixture)

        val rightFixture =
            Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM, 0.5f * ConstVals.PPM))
        rightFixture.offsetFromBodyAttachment.x = body.getWidth() / 2f
        rightFixture.putProperty(ConstKeys.SIDE, ConstKeys.RIGHT)
        body.addFixture(rightFixture)

        ledgeFixture = Fixture(body, FixtureType.CONSUMER, GameRectangle().setSize(0.1f * ConstVals.PPM))
        ledgeFixture.offsetFromBodyAttachment.y = -0.6f * ConstVals.PPM
        ledgeFixture.setReceiver(Receivers.FILTER) { fixture -> fixture.getType() == FixtureType.BLOCK }
        ledgeFixture.setReceiver(Receivers.CONSUMER) { _, fixture ->
            if (fixture.getType() == FixtureType.BLOCK) ledgeHasBlock = true
        }
        body.addFixture(ledgeFixture)

        body.preProcess.put(ConstKeys.DEFAULT) {
            ledgeHasBlock = false
            ledgeFixture.offsetFromBodyAttachment.x = 0.6f * ConstVals.PPM * facing.value
            val grounded = body.isSensing(BodySense.FEET_ON_GROUND)
            body.physics.gravity.y = ConstVals.PPM * (if (grounded) GROUND_GRAVITY else AIR_GRAVITY)
        }

        body.postProcess.put(ConstKeys.DEFAULT) {
            if (shouldTurn()) {
                swapFacing()
                turnCooldown.reset()
            }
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
        val animation = Animation(region!!, 1, 2, 0.125f, loop = true)
        return AnimationsComponent(this, Animator(animation))
    }
}
