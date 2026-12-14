package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IMotionEntity
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.motion.MotionComponent
import com.maverick.game.engine.motion.MotionComponent.MotionDefinition
import com.maverick.game.engine.motion.SineWave
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter

class Adamski(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IAnimatedEntity, IMotionEntity {

    companion object {
        const val TAG = "Adamski"

        private const val SPEED = 4f
        private const val FREQUENCY = 3f
        private const val AMPLITUDE = 0.025f

        private var purpleRegion: TextureRegion? = null
        private var blueRegion: TextureRegion? = null
        private var orangeRegion: TextureRegion? = null

        private const val TYPE_COUNT = 3
        private val TYPE_KEYS = kotlin.Array(TYPE_COUNT) { it.toString() }
    }

    private var type = 0

    private val sinePosition = Vector2()
    private val sineWave = SineWave(sinePosition, 0f, 0f, 0f)
    private val sineDefinition = MotionDefinition(sineWave, { _, position -> body.setCenter(position) })

    override fun init(vararg params: Any) {
        if (purpleRegion == null || blueRegion == null || orangeRegion == null) {
            purpleRegion = services.assets.getTextureRegion(TextureAsset.ENEMIES_2.source, "$TAG/Purple")
            blueRegion = services.assets.getTextureRegion(TextureAsset.ENEMIES_2.source, "$TAG/Blue")
            orangeRegion = services.assets.getTextureRegion(TextureAsset.ENEMIES_2.source, "$TAG/Orange")
        }
        super.init()
        addComponent(MotionComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "Spawning Adamski with props = $spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(spawn)

        type = spawnProps.getOrDefault(ConstKeys.TYPE, 0, Int::class)
        if (type !in 0 until TYPE_COUNT) throw IllegalArgumentException(
            "$TAG has no animation for type $type. Use a type from 0 to ${TYPE_COUNT - 1}."
        )

        val left = spawnProps.getOrDefault(ConstKeys.LEFT, targetPlayer.body.getX() <= body.getX(), Boolean::class)
        val flip = spawnProps.getOrDefault(ConstKeys.FLIP, false, Boolean::class)
        sineWave.set(
            body.getCenter(),
            (if (left) -SPEED else SPEED) * ConstVals.PPM,
            AMPLITUDE * ConstVals.PPM * if (flip) -1f else 1f,
            FREQUENCY
        )
        putMotionDefinition("sineWave", sineDefinition)

        requestToPlaySound(SoundAsset.ALARM_SOUND, false)
    }

    override fun onDestroy() {
        super.onDestroy()
        GameLogger.debug(TAG, "Adamski destroyed at position = ${body.getCenter()}")
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat())

        val debugShapes = Array<() -> IDrawableShape?>()

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle().set(body))
        body.addFixture(bodyFixture)
        debugShapes.add { bodyFixture }

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameRectangle().set(body))
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture }

        val damageableFixture = Fixture(body, FixtureType.DAMAGEABLE, GameRectangle().set(body))
        body.addFixture(damageableFixture)
        debugShapes.add { damageableFixture }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ ->
            sprite.hidden = damageBlink

            sprite.setCenter(body.getCenter())

            sprite.setOriginCenter()
            sprite.rotation = targetPlayer.direction.rotation
        }
        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { TYPE_KEYS[type] }
        val animations = objectMapOf<String, IAnimation>(
            "0" pairTo Animation(purpleRegion!!, 1, 2, 0.1f, true),
            "1" pairTo Animation(blueRegion!!, 1, 2, 0.1f, true),
            "2" pairTo Animation(orangeRegion!!, 1, 2, 0.1f, true)
        )
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }

}
