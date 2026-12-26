package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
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
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.utils.DrawableShapesComponentBuilder
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs

class JackInTheBox(services: MegaServices) : AbstractEnemy(services), IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "JackInTheBox"

        private const val WIDTH = 1.25f
        private const val CLOSED_HEIGHT = 1.125f
        private const val OPEN_HEIGHT = 2.75f

        private const val TRIGGER_X = 4f
        private const val TRIGGER_Y = 3f

        private const val BULLET_DAMAGE = 10

        private val animDefs = orderedMapOf(
            "closed" pairTo AnimationDef(),
            "shake" pairTo AnimationDef(1, 2, 0.075f, true),
            "open" pairTo AnimationDef(1, 3, 0.1f, false),
            "bob" pairTo AnimationDef(1, 4, 0.125f, true)
        )
        private const val CLOSING = "closing"
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class JackInTheBoxState(val duration: Float, val animation: String, val opened: Boolean) {
        CLOSED(1.5f, "closed", false),
        SHAKING(0.5f, "shake", false),
        OPENING(0.3f, "open", true),
        OPEN(2f, "bob", true),
        CLOSING(0.3f, JackInTheBox.CLOSING, true)
    }

    override var facing = Facing.RIGHT

    val open: Boolean
        get() = state.opened

    private var state = JackInTheBoxState.CLOSED
    private val stateTimer = Timer(JackInTheBoxState.CLOSED.duration)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) AnimationUtils.loadRegions(
            tag = TAG,
            atlas = services.assets.getTextureAtlas(TextureAsset.CHRISTMAS_1.source),
            keys = animDefs.keys(),
            regions = regions
        )
        super.init()
        addComponent(defineAnimationsComponent())
        damageOverrides.put(Bullet::class, dmgNeg(BULLET_DAMAGE))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        setState(JackInTheBoxState.CLOSED)
        stateTimer.setToEnd()
        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        body.setBottomCenterToPoint(bounds.getPositionPoint(Position.BOTTOM_CENTER))
        FacingUtils.setFacingOf(this)
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            stateTimer.update(delta)
            if (!stateTimer.isFinished()) return@add
            when (state) {
                JackInTheBoxState.CLOSED -> {
                    FacingUtils.setFacingOf(this)
                    if (isPlayerNear()) setState(JackInTheBoxState.SHAKING)
                }
                JackInTheBoxState.SHAKING -> {
                    setState(JackInTheBoxState.OPENING)
                    if (overlapsGameCamera()) requestToPlaySound(SoundAsset.JACK_BOX_SOUND, false)
                }
                JackInTheBoxState.OPENING -> setState(JackInTheBoxState.OPEN)
                JackInTheBoxState.OPEN -> setState(JackInTheBoxState.CLOSING)
                JackInTheBoxState.CLOSING -> setState(JackInTheBoxState.CLOSED)
            }
        }
    }

    private fun setState(next: JackInTheBoxState) {
        GameLogger.debug(TAG, "setState(): state=$state, next=$next")
        state = next
        stateTimer.resetDuration(next.duration)
        val bottomCenter = body.getPositionPoint(Position.BOTTOM_CENTER)
        val height = if (next.opened) OPEN_HEIGHT else CLOSED_HEIGHT
        body.setSize(WIDTH * ConstVals.PPM, height * ConstVals.PPM)
        body.setBottomCenterToPoint(bottomCenter)
        body.forEachFixture { fixture ->
            ((fixture as Fixture).rawShape as GameRectangle).setSize(WIDTH * ConstVals.PPM, height * ConstVals.PPM)
            when (fixture.getType()) {
                FixtureType.SHIELD -> fixture.setActive(!next.opened)
                FixtureType.DAMAGER, FixtureType.DAMAGEABLE -> fixture.setActive(next.opened)
            }
        }
    }

    private fun isPlayerNear(): Boolean {
        val center = body.getCenter()
        val target = targetPlayer.body.getCenter()
        return abs(target.x - center.x) <= TRIGGER_X * ConstVals.PPM &&
            abs(target.y - center.y) <= TRIGGER_Y * ConstVals.PPM
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(WIDTH * ConstVals.PPM, CLOSED_HEIGHT * ConstVals.PPM)
        body.drawingColor = Color.GRAY
        addComponent(DrawableShapesComponentBuilder().addDebug { body.getBounds() }.build())
        val component = BodyComponentCreator.create(
            entity = this,
            body = body,
            bodyFixtureDefs = BodyFixtureDef.of(
                FixtureType.BODY, FixtureType.SHIELD, FixtureType.DAMAGER, FixtureType.DAMAGEABLE
            )
        )
        body.fixtures.get(FixtureType.SHIELD).first().putProperty(ConstKeys.DIRECTION, Direction.UP)
        return component
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(2f * ConstVals.PPM, 3f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.hidden = damageBlink
            sprite.setFlip(isFacing(Facing.LEFT), false)
            sprite.setPosition(body.getPositionPoint(Position.BOTTOM_CENTER), Position.BOTTOM_CENTER)
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { state.animation }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(
                        animDefs = animDefs,
                        animations = animations,
                        regions = regions
                    )
                    animations.put(CLOSING, animations.get("open").reversed())
                }
                .build()
        )
        .build()
}
