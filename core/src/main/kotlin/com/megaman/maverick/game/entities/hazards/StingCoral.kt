package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.lights.LightSourceUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import kotlin.math.min

class StingCoral(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAudioEntity,
    ICullableEntity, IDamagerEntity, IHazard {

    companion object {
        const val TAG = "StingCoral"

        private const val CLOSED_DUR_KEY = "closed_dur"

        private const val CLOSED_DUR = 1.6f
        private const val CLOSED_DUR_HARD = 1.3f
        private const val GLOW_DUR = 0.6f
        private const val GLOW_DUR_HARD = 0.5f
        private const val OPEN_DUR = 1.2f
        private const val OPEN_DUR_HARD = 1.4f

        private const val STING_BREADTH = 1.5f
        private const val STING_HEIGHT = 1.75f
        private const val SPRITE_SIZE = 2f

        private const val LIGHT_RADIUS = 2
        private const val LIGHT_HEIGHT_GLOW = 0.5f
        private const val LIGHT_HEIGHT_OPEN = 1f
        private const val RADIANCE_GLOW = 1f
        private const val RADIANCE_OPEN = 1.5f

        private const val REACH_DUR = 0.15f
        private const val RETRACT_DUR = 0.2f

        private val frames = ObjectMap<Strip, Array<TextureRegion>>()
    }

    private enum class StingCoralState { CLOSED, GLOW, OPEN }

    private enum class Strip(val key: String, val frameCount: Int, val frameDur: Float) {
        CLOSED(key = "closed", frameCount = 2, frameDur = 0.4f),
        GLOW(key = "glow", frameCount = 2, frameDur = 0.1f),
        REACH(key = "reach", frameCount = 3, frameDur = 0.05f),
        OPEN(key = "open", frameCount = 6, frameDur = 0.1f),
        RETRACT(key = "retract", frameCount = 4, frameDur = 0.05f)
    }

    private var clock: StingCoralClock? = null
    private var delay = 0f
    private var closedDur: Float? = null
    private var state = StingCoralState.CLOSED

    /** The time since [state] began, and the time until it ends. Both come from the shared clock. */
    private var stateTime = 0f
    private var stateTimeLeft = 0f

    /** False until this spawn has been open once, so that a coral that spawns closed does not draw a retreat. */
    private var openedSinceSpawn = false

    private var direction = Direction.UP
    private val base = Vector2()
    private val outward = Vector2()
    private val stingArea = GameRectangle()

    private val lightSourceKeys = ObjectSet<Int>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (frames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_3.source)
            for (strip in Strip.entries) frames.put(
                strip,
                atlas.findRegion("$TAG/${strip.key}").splitAndFlatten(
                    rows = 1,
                    columns = strip.frameCount,
                    out = Array()
                )
            )
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(defineBodyComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(defineCullablesComponent())
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        direction =
            Direction.valueOf(spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase())
        delay = spawnProps.getOrDefault(ConstKeys.DELAY, 0f, Float::class)
        closedDur = spawnProps.get(CLOSED_DUR_KEY, Float::class)
        LightSourceUtils.loadLightSourceKeysFromProps(lightSourceKeys, spawnProps)

        val basePosition = DirectionPositionMapper.getInvertedPosition(direction)
        base.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(basePosition))
        when (direction) {
            Direction.UP -> outward.set(0f, 1f)
            Direction.DOWN -> outward.set(0f, -1f)
            Direction.LEFT -> outward.set(-1f, 0f)
            Direction.RIGHT -> outward.set(1f, 0f)
        }

        val breadth = STING_BREADTH * ConstVals.PPM
        val height = STING_HEIGHT * ConstVals.PPM
        if (direction.isVertical()) stingArea.setSize(breadth, height) else stingArea.setSize(height, breadth)
        stingArea.positionOnPoint(base, basePosition)
        body.set(stingArea)

        clock = StingCoralClock.join(services)
        readClock()
        openedSinceSpawn = state == StingCoralState.OPEN
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        clock?.leave()
        clock = null
        lightSourceKeys.clear()
    }

    override fun canDamage(damageable: IDamageableEntity) = state == StingCoralState.OPEN

    /** Sets [state], [stateTime] and [stateTimeLeft]. */
    private fun readClock() {
        val hardMode = services.gameState.hardMode
        val closed = closedDur ?: if (hardMode) CLOSED_DUR_HARD else CLOSED_DUR
        val glow = if (hardMode) GLOW_DUR_HARD else GLOW_DUR
        val open = if (hardMode) OPEN_DUR_HARD else OPEN_DUR
        val time = (clock!!.time - delay).mod(closed + glow + open)
        when {
            time < closed -> enterState(
                next = StingCoralState.CLOSED,
                time = time,
                duration = closed
            )

            time < closed + glow -> enterState(
                next = StingCoralState.GLOW,
                time = time - closed,
                duration = glow
            )

            else -> enterState(
                next = StingCoralState.OPEN,
                time = time - closed - glow,
                duration = open
            )
        }
    }

    private fun enterState(next: StingCoralState, time: Float, duration: Float) {
        state = next
        stateTime = time
        stateTimeLeft = duration - time
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({
        val last = state
        readClock()
        if (state == StingCoralState.OPEN && last != state) {
            openedSinceSpawn = true
            if (overlapsGameCamera()) requestToPlaySound(
                source = SoundAsset.STING_CORAL_OPEN_SOUND,
                loop = false,
                allowOverlap = false
            )
        }
        if (state != StingCoralState.CLOSED || isRetracting()) shine()
    })

    private fun isRetracting() = state == StingCoralState.CLOSED && openedSinceSpawn && stateTime < RETRACT_DUR

    /**
     * The frame comes from the shared clock and not from an animator, so that corals in step are drawn in step. The
     * crown is whole in every frame of [StingCoralState.OPEN], the only state that stings: it rises in the last
     * [REACH_DUR] of the glow and sinks in the first [RETRACT_DUR] of the closed time.
     */
    private fun frameNow(): TextureRegion = when (state) {
        StingCoralState.OPEN -> loopFrame(
            strip = Strip.OPEN,
            time = stateTime
        )

        StingCoralState.GLOW -> when {
            stateTimeLeft <= REACH_DUR -> onceFrame(
                strip = Strip.REACH,
                time = REACH_DUR - stateTimeLeft
            )

            else -> loopFrame(
                strip = Strip.GLOW,
                time = stateTime
            )
        }

        StingCoralState.CLOSED -> when {
            isRetracting() -> onceFrame(
                strip = Strip.RETRACT,
                time = stateTime
            )

            else -> loopFrame(
                strip = Strip.CLOSED,
                time = stateTime
            )
        }
    }

    private fun loopFrame(strip: Strip, time: Float) =
        frames[strip][(time / strip.frameDur).toInt() % strip.frameCount]

    private fun onceFrame(strip: Strip, time: Float) =
        frames[strip][min((time / strip.frameDur).toInt(), strip.frameCount - 1)]

    private fun shine() {
        val open = state == StingCoralState.OPEN
        services.lights.add(
            keys = lightSourceKeys,
            center = pointAbove(if (open) LIGHT_HEIGHT_OPEN else LIGHT_HEIGHT_GLOW),
            radius = LIGHT_RADIUS * ConstVals.PPM,
            radiance = if (open) RADIANCE_OPEN else RADIANCE_GLOW
        )
    }

    private fun pointAbove(tiles: Float): Vector2 =
        GameObjectPools.fetch(Vector2::class).set(outward).scl(tiles * ConstVals.PPM).add(base)

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.drawingColor = Color.GRAY

        val damagerFixture = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = stingArea,
            attachedToBody = false
        )
        body.addFixture(damagerFixture)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add {
            damagerFixture.drawingColor = if (state == StingCoralState.OPEN) Color.RED else Color.GRAY
            damagerFixture
        }
        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                entity = this,
                cullEvents = objectSetOf(EventType.BEGIN_ROOM_TRANS, EventType.GATE_INIT_OPENING)
            ),
            ConstKeys.CULL_OUT_OF_BOUNDS pairTo getGameCameraCullingLogic(this)
        )
    )

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
        val component = SpritesComponent(TAG pairTo sprite)
        component.putPreProcess(TAG) { _, _ ->
            sprite.setRegion(frameNow())
            sprite.setOriginCenter()
            sprite.rotation = direction.rotation
            sprite.setCenter(pointAbove(SPRITE_SIZE / 2f))
        }
        return component
    }

    override fun getType() = EntityType.HAZARD
}
