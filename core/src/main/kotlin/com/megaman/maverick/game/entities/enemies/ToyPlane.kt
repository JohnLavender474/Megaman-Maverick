package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.motion.SineWave
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.projectiles.ToyPlaneBomb
import com.megaman.maverick.game.entities.utils.DrawableShapesComponentBuilder
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs

class ToyPlane(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "ToyPlane"

        private const val SPEED = 4.5f
        private const val SINE_AMPLITUDE = 0.375f
        private const val SINE_FREQUENCY = 4f

        private const val DROP_REACH_X = 0.5f
        private const val DROP_DURATION = 0.3f
        private const val RELEASE_TIME = 0.1f
        private const val BOMB_OFFSET_Y = -0.5f

        private const val WIDTH = 1.25f
        private const val HEIGHT = 0.75f

        private val animDefs = orderedMapOf(
            "fly" pairTo AnimationDef(1, 2, 0.075f, true),
            "drop" pairTo AnimationDef(1, 2, 0.1f, false)
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    override var facing = Facing.RIGHT

    private val sineWave = SineWave(
        position = Vector2(),
        speed = 0f,
        amplitude = 0f,
        frequency = 0f
    )
    private val dropTimer = Timer(DROP_DURATION).addRunnable(TimeMarkedRunnable(RELEASE_TIME) { releaseBomb() })
    private var bombUsed = false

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
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        val center = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.CENTER)
        body.setCenter(center)
        FacingUtils.setFacingOf(this)
        sineWave.set(
            origin = center,
            speed = SPEED * movementScalar * facing.value * ConstVals.PPM,
            amplitude = SINE_AMPLITUDE * ConstVals.PPM,
            frequency = SINE_FREQUENCY
        )
        dropTimer.setToEnd()
        bombUsed = false
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            sineWave.update(delta)
            body.setCenter(sineWave.position)
            if (!bombUsed && isAbovePlayer()) {
                bombUsed = true
                dropTimer.reset()
            }
            if (!dropTimer.isFinished()) dropTimer.update(delta)
        }
    }

    private fun isAbovePlayer(): Boolean {
        val target = targetPlayer.body
        return body.getY() >= target.getMaxY() &&
            abs(target.getCenter().x - body.getCenter().x) <= DROP_REACH_X * ConstVals.PPM
    }

    private fun releaseBomb() {
        GameLogger.debug(TAG, "releaseBomb()")
        MegaEntityFactory.fetch(ToyPlaneBomb::class)!!.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo body.getCenter().add(0f, BOMB_OFFSET_Y * ConstVals.PPM)
            )
        )
        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.WHOOSH_SOUND, false)
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(WIDTH * ConstVals.PPM, HEIGHT * ConstVals.PPM)
        body.drawingColor = Color.GRAY
        addComponent(DrawableShapesComponentBuilder().addDebug { body.getBounds() }.build())
        return BodyComponentCreator.create(
            entity = this,
            body = body,
            bodyFixtureDefs = BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(2f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.hidden = damageBlink
            sprite.setFlip(isFacing(Facing.LEFT), false)
            sprite.setCenter(body.getCenter())
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { if (dropTimer.isFinished()) "fly" else "drop" }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(
                        animDefs = animDefs,
                        animations = animations,
                        regions = regions
                    )
                }
                .build()
        )
        .build()
}
