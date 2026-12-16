package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.weather.StormDebrisDef
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.weather.drawDebrisPiece
import com.megaman.maverick.game.weather.isPastDownwindEdge
import com.megaman.maverick.game.world.push.PushHazard
import com.megaman.maverick.game.world.push.PushHazardPhase
import com.megaman.maverick.game.world.push.PushKind
import kotlin.math.max
import kotlin.math.min

/**
 * A tumbleweed of a sandstorm: decor with no body. While a storm push hazard is active over the center of the camera
 * view, it rolls with that storm's wind; while none is, it slows to rest on the ground ([SETTLE_DURATION]) and stays
 * there. It puffs into dust at a block face. It reads the floors and the faces from the [StormRoomMap] of its spawn;
 * it does not read the shelters.
 */
class Tumbleweed(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity, IEventListener {

    companion object {
        const val TAG = "Tumbleweed"
        val DEF = StormDebrisDef(
            capacity = 4,
            size = 48f,
            frameTime = 0.07f,
            frames = 8,
            minSpeed = 380f,
            maxSpeed = 440f,
            hopHeight = 44f,
            hopTime = 0.3125f,
            reach = 20f,
            stepUp = 16f
        )
        const val SETTLE_DURATION = 0.6f
        const val PUFF_SIZE = 32f
        const val PUFF_FRAME_TIME = 0.06f
        const val PUFF_FRAMES = 4
        const val OFF_VIEW_CULL = 4f * ConstVals.PPM
        private const val WEED_FRAMES = 2
        private const val QUARTER_TURN = 90f
        private const val WEED_REGION = "Debris/Tumbleweed"
        private const val PUFF_REGION = "Debris/DustPuff"
        private val weedFrames = Array<TextureRegion>()
        private val puffFrames = Array<TextureRegion>()
    }

    private inner class TumbleweedSprite : GameSprite(SandstormZone.DEBRIS_PRIORITY.copy()) {

        override fun draw(drawer: Batch) {
            if (hidden) return
            val flip = if (wind == Facing.RIGHT) -1f else 1f
            if (puffing) {
                val frame = puffFrames[min((puffTime / PUFF_FRAME_TIME).toInt(), PUFF_FRAMES - 1)]
                drawDebrisPiece(
                    batch = drawer,
                    region = frame,
                    centerX = centerX,
                    centerY = bottomY + PUFF_SIZE / 2f,
                    size = PUFF_SIZE,
                    scaleX = flip,
                    rotation = 0f
                )
                return
            }
            val pose = (rollTime / DEF.frameTime).toInt() % DEF.frames
            drawDebrisPiece(
                batch = drawer,
                region = weedFrames[pose % 2],
                centerX = centerX,
                centerY = bottomY + DEF.size / 2f,
                size = DEF.size,
                scaleX = flip,
                rotation = flip * QUARTER_TURN * (pose / 2)
            )
        }
    }

    override val eventKeyMask: ObjectSet<Any> = objectSetOf(EventType.PUSH_HAZARD_PHASE)

    private val activeStorms = Array<PushHazard>()
    private var wind = Facing.LEFT
    private var centerX = 0f
    private var bottomY = 0f
    private var speed = 0f
    private var velocityY = 0f
    private var rollTime = 0f
    private var settleTime = 0f
    private var resting = false
    private var puffing = false
    private var puffTime = 0f
    private lateinit var map: StormRoomMap
    private val view = GameRectangle()
    private val viewCenter = Vector2()
    private val cullOnLevelReset = getStandardEventCullingLogic(this, objectSetOf(EventType.LEVEL_RESET))

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (weedFrames.isEmpty) {
            val atlas = TextureAsset.SANDSTORM.source
            services.assets.getTextureRegion(atlas, WEED_REGION).splitAndFlatten(1, WEED_FRAMES, weedFrames)
            services.assets.getTextureRegion(atlas, PUFF_REGION).splitAndFlatten(1, PUFF_FRAMES, puffFrames)
        }
        super.init()
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
        addComponent(SpritesComponent(TAG pairTo TumbleweedSprite()))
        addComponent(CullablesComponent(objectMapOf(ConstKeys.CULL_EVENTS pairTo cullOnLevelReset)))
    }

    /** The spawn's `source` is the storm that blows now: the tumbleweed spawns after that storm's ACTIVE event. */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        map = spawnProps.get(ConstKeys.GRID, StormRoomMap::class)!!
        val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        centerX = position.x
        bottomY = position.y
        wind = spawnProps.get(ConstKeys.DIRECTION, Facing::class)!!
        activeStorms.clear()
        activeStorms.add(spawnProps.get(ConstKeys.SOURCE, PushHazard::class)!!)
        speed = services.random.nextFloat(DEF.minSpeed, DEF.maxSpeed)
        velocityY = DEF.hopSpeed
        rollTime = 0f
        settleTime = 0f
        resting = false
        puffing = false
        cullOnLevelReset.reset()
        services.events.addListener(this)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
        activeStorms.clear()
    }

    override fun onEvent(event: Event) {
        if (event.key != EventType.PUSH_HAZARD_PHASE) return
        val hazard = event.getProperty(ConstKeys.SOURCE, PushHazard::class)!!
        if (hazard.pushKind != PushKind.STORM) return
        if (event.getProperty(ConstKeys.PHASE, PushHazardPhase::class)!! != PushHazardPhase.ACTIVE) {
            activeStorms.removeValue(hazard, true)
            return
        }
        if (!activeStorms.contains(hazard, true)) activeStorms.add(hazard)
        wind = event.getProperty(ConstKeys.DIRECTION, Facing::class)!!
    }

    private fun isStormActiveOnScreen(): Boolean {
        view.getCenter(viewCenter)
        for (i in 0 until activeStorms.size) if (activeStorms[i].covers(viewCenter)) return true
        return false
    }

    private fun update(delta: Float) {
        services.gameCamera.toGameRectangle(view)
        if (puffing) {
            puffTime += delta
            if (puffTime >= PUFF_FRAMES * PUFF_FRAME_TIME) destroy()
            return
        }
        if (isStormActiveOnScreen()) {
            settleTime = 0f
            if (resting) {
                resting = false
                velocityY = DEF.hopSpeed
            }
        } else settleTime += delta
        if (!resting) roll(delta)
        if (!puffing && isOutOfView()) destroy()
    }

    private fun roll(delta: Float) {
        val scale = max(0f, 1f - settleTime / SETTLE_DURATION)
        rollTime += delta * scale
        val nextX = centerX + wind.value * speed * scale * delta
        if (scale > 0f && map.isBlockAtWorld(nextX + wind.value * DEF.reach, bottomY + DEF.stepUp)) {
            puffing = true
            puffTime = 0f
            return
        }
        centerX = nextX
        velocityY -= DEF.gravity * delta
        bottomY += velocityY * delta
        val ground = map.floorTopBelow(centerX, bottomY + DEF.stepUp, view.getHeight())
        if (ground.isNaN() || bottomY > ground) return
        bottomY = ground
        velocityY = DEF.hopSpeed * scale
        resting = scale == 0f
    }

    private fun isOutOfView(): Boolean {
        val half = DEF.size / 2f
        return isPastDownwindEdge(centerX, half, view, wind) || bottomY < view.getY() ||
            centerX + half < view.getX() - OFF_VIEW_CULL || centerX - half > view.getMaxX() + OFF_VIEW_CULL ||
            bottomY > view.getMaxY() + OFF_VIEW_CULL
    }

    override fun getType() = EntityType.DECORATION
}
