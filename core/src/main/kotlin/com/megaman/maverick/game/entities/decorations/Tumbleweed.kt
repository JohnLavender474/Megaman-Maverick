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
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.special.QuickSand
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.weather.DebrisPieces
import com.megaman.maverick.game.weather.StormDebrisDef
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.weather.drawDebrisPiece
import com.megaman.maverick.game.weather.fly
import com.megaman.maverick.game.weather.isPastDownwindEdge
import com.megaman.maverick.game.world.push.PushHazard
import com.megaman.maverick.game.world.push.PushHazardPhase
import com.megaman.maverick.game.world.push.PushKind
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * A tumbleweed of a sandstorm: decor with no body. While a storm push hazard is active over the center of the camera
 * view, it rolls with that storm's wind; while none is, it rolls on and slows to rest on the ground
 * ([SETTLE_DURATION]) and stays there. At a block face, and where it touches a [QuickSand], it breaks apart: [BREAK_PIECES] pieces cut from its frame bounce back against the wind, turn
 * in quarter turns, fall through the terrain and blink, in front of a large slow dust puff that lasts [BREAK_DURATION].
 * Each piece is removed when it leaves the view below or at a side, and the tumbleweed when the puff is over and no
 * piece is left. It reads the floors and the faces from the [StormRoomMap] of its spawn; it does not read the shelters.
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
        const val SETTLE_DURATION = 2f
        private const val SETTLE_EASE_POWER = 3f
        private const val QUICK_SAND_DEPTH = 2f
        const val PUFF_FRAMES = 4
        const val BREAK_PUFF_SIZE = 48f
        const val BREAK_PUFF_FRAME_TIME = 0.18f
        const val BREAK_PIECES = 6
        const val PIECE_SIZE = 24f
        const val PIECE_MIN_SPEED_X = 90f
        const val PIECE_MAX_SPEED_X = 220f
        const val PIECE_MIN_SPEED_Y = 140f
        const val PIECE_MAX_SPEED_Y = 300f
        const val PIECE_GRAVITY = 900f
        const val PIECE_SPIN_FRAME_TIME = 0.1f
        const val PIECE_BLINK_DELAY = 0.3f
        const val PIECE_BLINK_TIME = 0.066f
        const val BREAK_DURATION = PUFF_FRAMES * BREAK_PUFF_FRAME_TIME
        const val OFF_VIEW_CULL = 4f * ConstVals.PPM
        private const val WEED_FRAMES = 2
        private const val QUARTER_TURN = 90f
        private const val WEED_REGION = "Debris/Tumbleweed"
        private const val PUFF_REGION = "Debris/DustPuff"
        private val weedFrames = Array<TextureRegion>()
        private val puffFrames = Array<TextureRegion>()
        private val pieceFrames = Array<TextureRegion>()
    }

    private inner class TumbleweedSprite : GameSprite(SandstormZone.DEBRIS_PRIORITY.copy()) {

        override fun draw(drawer: Batch) {
            if (hidden) return
            val flip = if (wind == Facing.RIGHT) -1f else 1f
            if (breaking) {
                drawBreak(
                    drawer = drawer,
                    flip = flip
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

        private fun drawBreak(drawer: Batch, flip: Float) {
            if (breakTime < BREAK_DURATION) {
                drawPuff(
                    drawer = drawer,
                    flip = flip
                )
            }
            if (arePiecesBlinkedOff()) return
            val quarterTurns = (breakTime / PIECE_SPIN_FRAME_TIME).toInt() % 4
            for (i in 0 until pieces.count) {
                drawDebrisPiece(
                    batch = drawer,
                    region = pieceFrames[pieces.variant[i].toInt()],
                    centerX = pieces.x[i],
                    centerY = pieces.y[i],
                    size = PIECE_SIZE,
                    scaleX = flip,
                    rotation = flip * pieceSpinDirection[i] * QUARTER_TURN * quarterTurns
                )
            }
        }

        private fun drawPuff(drawer: Batch, flip: Float) {
            drawDebrisPiece(
                batch = drawer,
                region = puffFrames[min((breakTime / BREAK_PUFF_FRAME_TIME).toInt(), PUFF_FRAMES - 1)],
                centerX = centerX,
                centerY = bottomY + BREAK_PUFF_SIZE / 2f,
                size = BREAK_PUFF_SIZE,
                scaleX = flip,
                rotation = 0f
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
    private var breaking = false
    private var breakTime = 0f
    private val pieces = DebrisPieces(BREAK_PIECES)
    private val pieceSpinDirection = FloatArray(BREAK_PIECES)
    private lateinit var map: StormRoomMap
    private val view = GameRectangle()
    private val sandBounds = GameRectangle()
    private val viewCenter = Vector2()
    private val cullOnLevelReset = getStandardEventCullingLogic(this, objectSetOf(EventType.LEVEL_RESET))

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (weedFrames.isEmpty) {
            val atlas = TextureAsset.SANDSTORM.source
            services.assets.getTextureRegion(atlas, WEED_REGION).splitAndFlatten(1, WEED_FRAMES, weedFrames)
            services.assets.getTextureRegion(atlas, PUFF_REGION).splitAndFlatten(1, PUFF_FRAMES, puffFrames)
            for (i in 0 until WEED_FRAMES) weedFrames[i].splitAndFlatten(2, 2, pieceFrames)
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
        breaking = false
        pieces.clear()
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
        if (breaking) {
            breakTime += delta
            for (i in 0 until pieces.count) {
                pieces.velocityY[i] -= PIECE_GRAVITY * delta
                pieces.fly(
                    i = i,
                    delta = delta
                )
            }
            removePiecesOutOfView()
            if (breakTime >= BREAK_DURATION && pieces.count == 0) destroy()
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
        if (!breaking && isOutOfView()) destroy()
    }

    /** After the storm the speed falls off as a cube, so the tumbleweed loses most of its speed at once and then rolls
     *  slowly to rest; the hop speed falls as the square root of that, so the hops shrink with the speed. */
    private fun roll(delta: Float) {
        val scale = max(0f, 1f - settleTime / SETTLE_DURATION).pow(SETTLE_EASE_POWER)
        rollTime += delta * scale
        val nextX = centerX + wind.value * speed * scale * delta
        if (scale > 0f && map.isBlockAtWorld(nextX + wind.value * DEF.reach, bottomY + DEF.stepUp)) {
            startBreak()
            return
        }
        centerX = nextX
        velocityY -= DEF.gravity * delta
        bottomY += velocityY * delta
        if (isInQuickSand()) {
            startBreak()
            return
        }
        val ground = map.floorTopBelow(centerX, bottomY + DEF.stepUp, view.getHeight())
        if (ground.isNaN() || bottomY > ground) return
        bottomY = ground
        velocityY = DEF.hopSpeed * sqrt(scale)
        resting = scale == 0f
    }

    private fun isInQuickSand(): Boolean {
        val sands = MegaGameEntities.getOfTag(QuickSand.TAG).orderedItems()
        for (i in 0 until sands.size) {
            val sand = sands[i] as QuickSand
            if (sand.body.getBounds(sandBounds).contains(centerX, bottomY - QUICK_SAND_DEPTH)) return true
        }
        return false
    }

    private fun startBreak() {
        breaking = true
        breakTime = 0f
        pieces.clear()
        val flip = if (wind == Facing.RIGHT) -1f else 1f
        for (i in 0 until BREAK_PIECES) {
            val column = i % 2
            val row = (i / 2) % 2
            pieces.add(
                x = centerX + flip * (column - 0.5f) * PIECE_SIZE,
                y = bottomY + DEF.size / 2f + (0.5f - row) * PIECE_SIZE,
                velocityX = -wind.value * services.random.nextFloat(PIECE_MIN_SPEED_X, PIECE_MAX_SPEED_X),
                velocityY = services.random.nextFloat(PIECE_MIN_SPEED_Y, PIECE_MAX_SPEED_Y),
                variant = i.toByte()
            )
            pieceSpinDirection[i] = if (services.random.nextBoolean()) 1f else -1f
        }
    }

    private fun arePiecesBlinkedOff() =
        breakTime >= PIECE_BLINK_DELAY && (breakTime / PIECE_BLINK_TIME).toInt() % 2 == 1

    private fun removePiecesOutOfView() {
        val half = PIECE_SIZE / 2f
        for (i in pieces.count - 1 downTo 0) {
            val x = pieces.x[i]
            val y = pieces.y[i]
            if (y + half >= view.getY() && x + half >= view.getX() && x - half <= view.getMaxX()) continue
            pieceSpinDirection[i] = pieceSpinDirection[pieces.count - 1]
            pieces.remove(i)
        }
    }

    private fun isOutOfView(): Boolean {
        val half = DEF.size / 2f
        return isPastDownwindEdge(centerX, half, view, wind) || bottomY < view.getY() ||
            centerX + half < view.getX() - OFF_VIEW_CULL || centerX - half > view.getMaxX() + OFF_VIEW_CULL ||
            bottomY > view.getMaxY() + OFF_VIEW_CULL
    }

    override fun getType() = EntityType.DECORATION
}
