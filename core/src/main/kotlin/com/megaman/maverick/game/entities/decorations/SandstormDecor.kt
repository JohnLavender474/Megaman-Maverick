package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.weather.StormPhase
import kotlin.math.roundToInt

class SandstormDecor(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity,
    IEventListener {

    companion object {
        const val TAG = "SandstormDecor"
        private const val REGION_PREFIX = "Decor"
        private const val WINDBREAK_FRAMES = 8
        private const val CALM_FRAME_TIME = 0.18f
        private const val WARNING_FRAME_TIME = 0.10f
        private const val GUST_FRAME_TIME = 0.06f
        private val WINDBREAKS = gdxArrayOf("windbreak_3x3", "windbreak_4x3", "windbreak_5x3", "windbreak_5x2")
        private const val SWAY_FRAMES = 3
        private const val SLOW_SWAY_FRAME_TIME = 0.3f
        private const val GUST_SWAY_FRAME_TIME = 0.2f
        private val SLOW_SWAY = intArrayOf(0, 1)
        private val GUST_SWAY = intArrayOf(0, 1, 2, 1)
        private val SWAYING_DECOR = gdxArrayOf("lee_end", "lee_bloom", "lee_face", "lee_bud")
        private val STILL_DECOR = gdxArrayOf(
            "drift_1x1", "drift_2x1_a", "drift_2x1_b", "drift_2x2_a", "drift_2x2_c", "drift_2x2_d"
        )
        val PRIORITY = DrawingPriority(DrawingSection.PLAYGROUND, -22)
        private val regions = ObjectMap<String, Array<TextureRegion>>()
    }

    override val eventKeyMask: ObjectSet<Any> = objectSetOf(EventType.PUSH_HAZARD_PHASE)

    private val bounds = GameRectangle()
    private val center = Vector2()
    private lateinit var frames: Array<TextureRegion>
    private var isWindbreak = false
    private var windbreakFrame = 0f
    private var zone: SandstormZone? = null

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = TextureAsset.SANDSTORM.source
            for (i in 0 until SWAYING_DECOR.size) {
                val name = SWAYING_DECOR[i]
                val region = services.assets.getTextureRegion(atlas, "$REGION_PREFIX/$name")
                regions.put(name, region.splitAndFlatten(1, SWAY_FRAMES, Array()))
            }
            for (i in 0 until WINDBREAKS.size) {
                val name = WINDBREAKS[i]
                val region = services.assets.getTextureRegion(TextureAsset.WINDBREAKS.source, "$REGION_PREFIX/$name")
                regions.put(name, region.splitAndFlatten(rows = 3, columns = WINDBREAK_FRAMES, out = Array()))
            }
            for (i in 0 until STILL_DECOR.size) {
                val name = STILL_DECOR[i]
                regions.put(name, gdxArrayOf(services.assets.getTextureRegion(atlas, "$REGION_PREFIX/$name")))
            }
        }
        super.init()
        addComponent(defineSpritesComponent())
        addComponent(
            CullablesComponent(
                objectMapOf(
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo getGameCameraCullingLogic(services.gameCamera, { bounds })
                )
            )
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val name = spawnProps.get(ConstKeys.REGION, String::class)
        if (name == null || !regions.containsKey(name)) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.REGION}=$name. Set it to one of: " +
                "${SWAYING_DECOR.joinToString()}, ${STILL_DECOR.joinToString()}, ${WINDBREAKS.joinToString()}."
        )
        frames = regions[name]
        isWindbreak = WINDBREAKS.contains(name, false)
        windbreakFrame = 0f

        val spawnBounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        val tile = ConstVals.PPM.toFloat()
        val width = frames[0].regionWidth.toFloat()
        val height = frames[0].regionHeight.toFloat()
        bounds.set(
            (spawnBounds.getX() / tile).roundToInt() * tile,
            (spawnBounds.getY() / tile).roundToInt() * tile,
            width,
            height
        )
        bounds.getCenter(center)

        val sprite = defaultSprite
        sprite.setSize(width, height)
        sprite.setPosition(bounds.getX(), bounds.getY())
        sprite.setRegion(frames[0])

        zone = null
        val zones = MegaGameEntities.getOfTag(SandstormZone.TAG).orderedItems()
        for (i in 0 until zones.size) {
            val candidate = zones[i] as SandstormZone
            if (candidate.covers(center)) zone = candidate
        }
        services.events.addListener(this)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
        zone = null
    }

    override fun onEvent(event: Event) {
        if (event.key != EventType.PUSH_HAZARD_PHASE) return
        val eventZone = event.getProperty(ConstKeys.SOURCE)
        if (eventZone is SandstormZone && eventZone.covers(center)) zone = eventZone
    }

    /**
     * The lee and drift art is drawn for a wind that blows left, so a zone whose wind blows right mirrors it. A
     * windbreak is not mirrored: it plays its frames backwards ([flapFrame]).
     */
    private fun mirrored(): Boolean {
        if (isWindbreak) return false
        val stormZone = zone
        return stormZone != null && stormZone.existenceState.liveNow && stormZone.covers(center) &&
            stormZone.windVelocityX > 0f
    }

    private fun swayFrame(): Int {
        if (frames.size == 1) return 0
        val stormZone = zone
        if (stormZone == null || !stormZone.existenceState.liveNow || !stormZone.covers(center)) return 0

        val phase = stormZone.phase
        val time = stormZone.timeInPhase
        return when {
            phase == StormPhase.GUST -> GUST_SWAY[(time / GUST_SWAY_FRAME_TIME).toInt() % GUST_SWAY.size]
            phase == StormPhase.TELEGRAPH || stormZone.inGustTail ->
                SLOW_SWAY[(time / SLOW_SWAY_FRAME_TIME).toInt() % SLOW_SWAY.size]
            else -> 0
        }
    }

    private fun flapFrame(delta: Float): Int {
        val storm = zone?.takeIf { it.existenceState.liveNow && it.covers(center) }
        val row = when {
            storm == null -> 0
            storm.phase == StormPhase.GUST -> 2
            storm.phase == StormPhase.TELEGRAPH || storm.inGustTail -> 1
            else -> 0
        }
        val frameTime = when (row) {
            2 -> GUST_FRAME_TIME
            1 -> WARNING_FRAME_TIME
            else -> CALM_FRAME_TIME
        }
        val step = (delta / frameTime) % WINDBREAK_FRAMES
        val advance = if (storm != null && storm.windVelocityX > 0f) -step else step
        windbreakFrame = (windbreakFrame + advance + WINDBREAK_FRAMES) % WINDBREAK_FRAMES
        return row * WINDBREAK_FRAMES + windbreakFrame.toInt()
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(GameSprite(PRIORITY.copy()))
        .preProcess { delta, sprite ->
            val frame = if (isWindbreak) flapFrame(delta) else swayFrame()
            sprite.setRegion(frames[frame])
            sprite.setFlip(mirrored(), false)
        }
        .build()

    override fun getType() = EntityType.DECORATION
}
