package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.stepped
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.MegaUtilMethods
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.world.body.getCenter

class FallingLeaf(services: MegaServices) : MegaGameEntity(services), ICullableEntity, ISpritesEntity, IAnimatedEntity {

    companion object {
        const val TAG = "FallingLeaf"

        private const val DEFAULT_MIN_TRAJECTORY_X = -0.75f
        private const val DEFAULT_MAX_TRAJECTORY_X = -3f
        private const val DEFAULT_MIN_TRAJECTORY_Y = -0.25f
        private const val DEFAULT_MAX_TRAJECTORY_Y = -3f
        private const val DEFAULT_MIN_ELAPSE_DURATION = 0.5f
        private const val DEFAULT_MAX_ELAPSE_DURATION = 2f

        private const val MAX_TTL = 3f
        private const val TRANS_DUR = 0.5f
        private const val FADE_OUT_TIME = 1f
        private const val MIN_Y_OFFSET = 20f
        private const val PREWARM_STEP = 1f / 60f

        internal const val LIFETIME = MAX_TTL + FADE_OUT_TIME

        private var region: TextureRegion? = null

        internal fun maxAllowedSpawned(services: MegaServices) = services.settings.performance.fps.floorDiv(3)
    }

    private val spawnPosition = Vector2()
    private val currentPosition = Vector2()

    private val prevTrajectory = Vector2()
    private val currentTrajectory = Vector2()
    private val minTrajectory = Vector2()
    private val maxTrajectory = Vector2()

    private val maxTtlTimer = Timer(MAX_TTL)

    private val transTimer = Timer(TRANS_DUR)
    private val elapseTimer = Timer()

    private val fadeTimer = Timer(FADE_OUT_TIME)
    private var fading = false

    private var minElapseDuration = DEFAULT_MIN_ELAPSE_DURATION
    private var maxElapseDuration = DEFAULT_MAX_ELAPSE_DURATION

    private var minY = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null) region = services.assets.getTextureRegion(TextureAsset.ENVIRONS_1.source, "Wood/$TAG")
        super.init()
        addComponent(defineCullablesComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addComponent(defineDrawableShapesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val x = spawnProps.get(ConstKeys.X, Float::class)!!
        val y = spawnProps.get(ConstKeys.Y, Float::class)!!
        currentPosition.set(spawnPosition.set(x, y))

        val minYOffset =
            spawnProps.getOrDefault("${ConstKeys.MIN}_${ConstKeys.Y}_${ConstKeys.OFFSET}", MIN_Y_OFFSET, Float::class)
        minY = spawnPosition.y - minYOffset * ConstVals.PPM

        val minTrajX = spawnProps.getOrDefault(
            "${ConstKeys.MIN}_${ConstKeys.TRAJECTORY}_${ConstKeys.X}",
            DEFAULT_MIN_TRAJECTORY_X, Float::class
        )
        val minTrajY = spawnProps.getOrDefault(
            "${ConstKeys.MIN}_${ConstKeys.TRAJECTORY}_${ConstKeys.Y}",
            DEFAULT_MIN_TRAJECTORY_Y, Float::class
        )
        minTrajectory.set(minTrajX, minTrajY)

        val maxX = spawnProps.getOrDefault(
            "${ConstKeys.MAX}_${ConstKeys.TRAJECTORY}_${ConstKeys.X}",
            DEFAULT_MAX_TRAJECTORY_X, Float::class
        )
        val maxY = spawnProps.getOrDefault(
            "${ConstKeys.MAX}_${ConstKeys.TRAJECTORY}_${ConstKeys.Y}",
            DEFAULT_MAX_TRAJECTORY_Y, Float::class
        )
        maxTrajectory.set(maxX, maxY)

        currentTrajectory.set(services.random.nextFloat(minTrajectory.x, maxTrajectory.x), services.random.nextFloat(minTrajectory.y, maxTrajectory.y))
        prevTrajectory.set(currentTrajectory)

        minElapseDuration =
            spawnProps.getOrDefault("${ConstKeys.MIN}_${ConstKeys.ELAPSE}", DEFAULT_MIN_ELAPSE_DURATION, Float::class)
        maxElapseDuration =
            spawnProps.getOrDefault("${ConstKeys.MAX}_${ConstKeys.ELAPSE}", DEFAULT_MAX_ELAPSE_DURATION, Float::class)
        elapseTimer.resetDuration(services.random.nextFloat(minElapseDuration, maxElapseDuration))

        transTimer.setToEnd()

        fadeTimer.reset()
        fading = false

        maxTtlTimer.reset()

        val age = spawnProps.getOrDefault(ConstKeys.AGE, 0f, Float::class)
        if (age > 0f && !advanceByAge(age)) return

        val setOfAllLeaves = MegaGameEntities.getOfTag(TAG)
        GameLogger.debug(
            TAG,
            "onSpawn(): " +
                "setOfAllLeaves.size=${setOfAllLeaves.size}, " +
                "targetPlayer.body.center=${targetPlayer.body.getCenter()}"
        )

        if (setOfAllLeaves.size > maxAllowedSpawned(services)) {
            val iter = setOfAllLeaves.iterator()
            while (iter.hasNext) {
                val leaf = iter.next()
                if (leaf is FallingLeaf && !leaf.isFadingOut()) {
                    leaf.fadeOutToDestroy()
                    break
                }
            }
        }
    }

    // TODO: a reusable dry run, when a second entity needs to replay its update by an age (item 203, #543). Move the
    //  leaf's motion fields into a small pooled state object with a pure step function. The emitter (FallingLeaves)
    //  then replays that state for the age, drops a leaf that dies or leaves the current room, and passes the survivor's
    //  state in the spawn props. onSpawn only applies it: no replay and no destroy() in onSpawn, and no spawn of a leaf
    //  that never shows. A shared helper (state + step + age) can then serve both entities.
    /** Runs the update in fixed steps for [age] seconds; false when the leaf died or left the current room. */
    private fun advanceByAge(age: Float): Boolean {
        var left = age
        while (left > 0f) {
            val step = minOf(PREWARM_STEP, left)
            if (!advance(step)) return false
            left -= step
        }
        if (services.levelState.isOutsideCurrentRoom(currentPosition.x, currentPosition.y)) {
            destroy()
            return false
        }
        return true
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    fun fadeOutToDestroy() {
        GameLogger.debug(TAG, "fadeOutToDestroy()")
        fading = true
        fadeTimer.reset()
    }

    fun isFadingOut() = fading

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                this, objectSetOf(EventType.BEGIN_ROOM_TRANS)
            )
        )
    )

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta -> advance(delta) })

    /** Moves the leaf by [delta]; false when the leaf destroyed itself. */
    private fun advance(delta: Float): Boolean {
        if (!isFadingOut()) {
            maxTtlTimer.update(delta)
            if (maxTtlTimer.isJustFinished()) fadeOutToDestroy()
        }

        if (transTimer.isFinished()) {
            currentPosition.add(
                currentTrajectory.x * delta * ConstVals.PPM,
                currentTrajectory.y * delta * ConstVals.PPM
            )

            elapseTimer.update(delta)
            if (elapseTimer.isFinished()) {
                val duration = services.random.nextFloat(minElapseDuration, maxElapseDuration)
                elapseTimer.resetDuration(duration)

                prevTrajectory.set(currentTrajectory)

                val trajX = services.random.nextFloat(minTrajectory.x, maxTrajectory.x)
                val trajY = services.random.nextFloat(minTrajectory.y, maxTrajectory.y)
                currentTrajectory.set(trajX, trajY)

                transTimer.reset()
            }
        } else {
            transTimer.update(delta)

            val transTraj = MegaUtilMethods.interpolate(prevTrajectory, currentTrajectory, transTimer.getRatio())
            currentPosition.add(
                transTraj.x * ConstVals.PPM * delta,
                transTraj.y * ConstVals.PPM * delta
            )
        }

        if (fading) {
            fadeTimer.update(delta)
            if (fadeTimer.isFinished()) {
                destroy()
                return false
            }
        }

        if (currentPosition.y < minY) {
            destroy()
            return false
        }
        return true
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.BACKGROUND, 1))
        sprite.setSize(4f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setCenter(currentPosition)
            val ratio = fadeTimer.getRatio().stepped(10)
            val alpha = when {
                fading -> 1f - ratio
                else -> 1f
            }
            sprite.setAlpha(alpha)
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animation = Animation(region!!, 1, 10, 0.1f, true)
        val animator = Animator(animation)
        return AnimationsComponent(this, animator)
    }

    private fun defineDrawableShapesComponent(): DrawableShapesComponent {
        val shapes = Array<() -> IDrawableShape?>()
        shapes.add { defaultSprite.boundingRectangle.toGameRectangle() }
        return DrawableShapesComponent(debugShapeSuppliers = shapes, debug = true)
    }

    override fun getType() = EntityType.DECORATION
}
