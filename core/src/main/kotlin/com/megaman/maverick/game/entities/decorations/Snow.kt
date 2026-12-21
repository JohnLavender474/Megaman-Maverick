package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.swapped
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.motion.SineWave
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter

class Snow(services: MegaServices) : MegaGameEntity(services), ISpritesEntity {

    companion object {
        const val TAG = "Snow"
        private const val FADE_DUR = 0.5f
        private const val PLAYGROUND_SIZE = 0.125f
        private const val BACKGROUND_SIZE = 0.0625f
        internal const val MAX_SPAWNED_ALLOWED = 25
        private const val ROTATION_PER_SECOND = 1f
        private const val ROTATION_ENABLED = false
        private var region: TextureRegion? = null
    }

    private val sinePosition = Vector2()
    private val sine = SineWave(sinePosition, 0f, 0f, 0f)

    private val fadeTimer = Timer(FADE_DUR)

    private var minFrequency = 0f
    private var maxFrequency = 0f

    private var driftEachFrame = 0f
    private var accumulatedDrift = 0f

    private var minY = 0f

    private var background = false
    private var fadingOut = false

    private val position = Vector2()
    private val out = Vector2()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null) region = services.assets.getTextureRegion(TextureAsset.DECORATIONS_1.source, TAG)
        super.init()
        addComponent(defineSpritesComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn()=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn =
            if (spawnProps.containsKey(ConstKeys.POSITION)) spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
            else spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        position.set(spawn)

        background = spawnProps.getOrDefault(ConstKeys.BACKGROUND, false, Boolean::class)

        minFrequency = spawnProps.get("${ConstKeys.MIN}_${ConstKeys.FREQUENCY}", Float::class)!!
        maxFrequency = spawnProps.get("${ConstKeys.MAX}_${ConstKeys.FREQUENCY}", Float::class)!!

        val minAmplitude = spawnProps.get("${ConstKeys.MIN}_${ConstKeys.AMPLITUDE}", Float::class)!!
        val maxAmplitude = spawnProps.get("${ConstKeys.MAX}_${ConstKeys.AMPLITUDE}", Float::class)!!

        val speed = spawnProps.get(ConstKeys.SPEED, Float::class)!!
        val amplitude = services.random.nextFloat(minAmplitude, maxAmplitude)
        val frequency = services.random.nextFloat(minFrequency, maxFrequency)
        sine.set(GameObjectPools.fetch(Vector2::class).set(spawn).swapped(), speed, amplitude, frequency)

        driftEachFrame = spawnProps.getOrDefault(ConstKeys.DRIFT, 0f, Float::class)
        accumulatedDrift = 0f

        minY = spawnProps.get("${ConstKeys.MIN}_${ConstKeys.Y}", Float::class)!!

        fadingOut = false
        fadeTimer.reset()

        val age = spawnProps.getOrDefault(ConstKeys.AGE, 0f, Float::class)
        if (age > 0f) {
            sine.update(age)
            accumulatedDrift = driftEachFrame * age
            updatePosition()
            if (position.y < minY || services.levelState.isOutsideCurrentRoom(position.x, position.y)) {
                destroy()
                return
            }
        }

        val setOfAllSnow = MegaGameEntities.getOfTag(TAG)

        GameLogger.debug(
            TAG,
            "onSpawn(): " +
                "setOfAllSnowSize=${setOfAllSnow.size}, " +
                "megamanPos=${targetPlayer.body.getCenter()}"
        )

        if (setOfAllSnow.size > MAX_SPAWNED_ALLOWED) {
            val iter = setOfAllSnow.iterator()
            while (iter.hasNext) {
                val snow = iter.next()
                if (snow is Snow && !snow.isFadingOut()) {
                    snow.fadeOutToDestroy()
                    break
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        val size = MegaGameEntities.getOfTag(TAG).size
        GameLogger.debug(
            TAG,
            "onDestroy(): snowAmount=$size"
        )
    }

    fun isFadingOut() = fadingOut

    fun fadeOutToDestroy() {
        GameLogger.debug(TAG, "fadeOutToDestroy()")
        if (isFadingOut()) {
            GameLogger.debug(TAG, "fadeOutToDestroy(): already fading out, doing nothing")
            return
        }
        fadingOut = true
        fadeTimer.reset()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (fadingOut) {
            fadeTimer.update(delta)
            if (fadeTimer.isFinished()) {
                GameLogger.debug(TAG, "update(): faded out, now destroying")
                destroy()
                return@UpdatablesComponent
            }
        }

        sine.update(delta)

        accumulatedDrift += driftEachFrame * delta
        updatePosition()

        if (position.y < minY) destroy()
    })

    private fun updatePosition() {
        position.set(sine.getMotionValue(out).swapped()).add(accumulatedDrift, 0f)
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(GameSprite(region!!))
        .preProcess { delta, sprite ->
            val size = if (background) BACKGROUND_SIZE else PLAYGROUND_SIZE
            sprite.setSize(size * ConstVals.PPM)
            sprite.setCenter(position)

            val ratio = (fadeTimer.getRatio() / 10) * 10
            val alpha = if (fadingOut) 1f - ratio else 1f
            sprite.setAlpha(alpha)

            sprite.priority.section = if (background) DrawingSection.BACKGROUND else DrawingSection.PLAYGROUND
            sprite.priority.value = if (background) 0 else 15

            sprite.setOriginCenter()
            if (ROTATION_ENABLED) sprite.rotation += ROTATION_PER_SECOND * 360f * delta
            else sprite.rotation = 0f
        }.build()

    override fun getType() = EntityType.DECORATION
}
