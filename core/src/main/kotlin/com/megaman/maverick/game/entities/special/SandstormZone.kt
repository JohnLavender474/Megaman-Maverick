package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.pixels.PixelBuffer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.players.forEach
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IBody
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.decorations.Tumbleweed
import com.megaman.maverick.game.entities.enemies.Met
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.VelocityAlteration
import com.megaman.maverick.game.utils.VelocityAlterationType
import com.megaman.maverick.game.weather.STORM_PUSH_SPEED
import com.megaman.maverick.game.weather.ShelterField
import com.megaman.maverick.game.weather.ShelterSeeker
import com.megaman.maverick.game.weather.StormCycle
import com.megaman.maverick.game.weather.StormFrame
import com.megaman.maverick.game.weather.StormLayerFill
import com.megaman.maverick.game.weather.StormLookTime
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.weather.StormSkyStep
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getBody
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.setReceiver
import com.megaman.maverick.game.world.push.PushHazard
import com.megaman.maverick.game.world.push.PushKind
import com.megaman.maverick.game.world.push.setFullPushSpeedX
import com.megaman.maverick.game.world.push.setPushHazardPhase
import com.megaman.maverick.game.world.push.setPushKind
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * A storm over the rooms that its map object lists in `room`: one object for an area, spawned with
 * `spawn_type=spawn_now`, so that the storm lives through the transitions between its rooms (as [Darkness]).
 * Through a transition between two of its rooms it runs on: the cycle, the look, the debris and the sounds update, so a
 * gust keeps blowing and can end with its tail during the pan, and a telegraph goes on into its gust. A calm that runs
 * out during a transition waits at its end and starts the telegraph at the first update after the transition.
 * Outside its rooms it is dormant: calm, nothing drawn, no sound. It wakes in one of its rooms at the end of a
 * transition or at player ready, at the start of its cycle. At the begin of a transition to a room that it does not
 * list, a storm that shows (a telegraph, a gust or a tail) fades out: the push and the cycle stop at once, the look
 * plays its tail ([StormLookTime.TAIL_DURATION]) and clears, and then the zone goes dormant; coming back into its
 * rooms during the fade wakes it at the start of its cycle. A storm that does not show goes dormant at once. A level
 * reset (the end of a death) or a room change with no transition makes it dormant at once. From its spawn and from a
 * level reset until player ready it stays dormant: the respawn sets the room with no transition while the player beams
 * in, and an awake storm would push the body that waits on the ground (also a storm whose `phase` offset starts in a
 * gust).
 *
 * In its storm area ([inStormArea]) it always draws the calm dust ([SandstormCalmDust]) over the whole view, also while
 * dormant and also where a room reaches past its bounds; the push stays inside its bounds.
 *
 * A room object can set `storm_gust` (float, seconds) to override the gust length in that room. The zone reads it at
 * the start of each storm (the telegraph), so a storm that blows through a transition keeps the length it started
 * with.
 */
class SandstormZone(services: MegaServices) : MegaGameEntity(services), IBodyEntity, IEventListener, PushHazard {

    companion object {
        const val TAG = "SandstormZone"
        const val ROOM_GUST_KEY = "storm_gust"
        const val SUNLIGHT_KEY = "sunlight"
        private const val CALM_DURATION = 3f
        private const val TELEGRAPH_DURATION = 1.5f
        private const val GUST_DURATION = 2.5f
        private const val RAMP_DURATION = 0.3f
        private const val TELEGRAPH_PUSH_SCALE = 0.5f
        private const val HIT_SHAKE_DURATION = 0.4f
        private const val HIT_SHAKE_INTERVAL = 0.04f
        private const val HIT_SHAKE_X = 2f * StormRoomMap.GAME_PX_PER_NES_PX / ConstVals.PPM
        private const val HIT_SHAKE_Y = 1f * StormRoomMap.GAME_PX_PER_NES_PX / ConstVals.PPM
        private const val PUSH_VIEW_BUFFER = 2f * ConstVals.PPM
        private const val PLAYER_DUST_INNER = 14f
        private const val PLAYER_DUST_OUTER = 30f
        private const val PLAYER_DUST_CAP = 0.25f
        private const val MET_DUST_INNER = 13f
        private const val MET_DUST_OUTER = 26f
        private const val MET_DUST_CAP = 0.10f
        private const val FULL_PUSH_ABOVE_EXPOSED = 0.75f
        private const val PARTIAL_SHELTER_SCALE = 0.5f
        private const val CHIP_FRAMES = 4
        private const val CHIPS_REGION = "Debris/Chips"
        val CALM_DUST_PRIORITY = DrawingPriority(
            section = DrawingSection.BACKGROUND,
            value = -13
        )
        val VEIL_PRIORITY = DrawingPriority(DrawingSection.BACKGROUND, -10)
        val BACK_STRIPS_PRIORITY = DrawingPriority(DrawingSection.PLAYGROUND, -21)
        val SHINE_PRIORITY = DrawingPriority(DrawingSection.PLAYGROUND, -20)
        val FRONT_STRIPS_PRIORITY = DrawingPriority(DrawingSection.FOREGROUND, 20)
        val DEBRIS_PRIORITY = DrawingPriority(DrawingSection.FOREGROUND, 25)
        val FRONT_PRIORITY = DrawingPriority(DrawingSection.FOREGROUND, 30)
        private val chipFrames = Array<TextureRegion>()
    }

    private enum class StormLayer { CALM_DUST, VEIL, BACK_STRIPS, SHINE, FRONT_STRIPS, FRONT, DEBRIS }

    private inner class StormLayerSprite(priority: DrawingPriority, private val layer: StormLayer) :
        GameSprite(priority, hidden = true) {

        private val drawEntry = "storm.draw." + layer.name.lowercase()

        override fun draw(drawer: Batch) {
            if (layer == StormLayer.VEIL) refreshLayers()
            if (hidden) return
            val diagnostics = services.diagnostics
            diagnostics?.beginEntry(drawEntry)
            drawLayer(drawer)
            diagnostics?.endEntry()
        }

        private fun drawLayer(drawer: Batch) {
            if (layer == StormLayer.DEBRIS) {
                debris.draw(drawer)
                return
            }
            if (layer == StormLayer.CALM_DUST) {
                if (!calmDustOn) return
                services.gameCamera.toGameRectangle(drawView)
                calmDust.draw(
                    batch = drawer,
                    view = drawView
                )
                return
            }

            services.gameCamera.toGameRectangle(drawView)
            val scaleX = drawView.getWidth() / StormLayerFill.WIDTH
            val scaleY = drawView.getHeight() / StormLayerFill.HEIGHT
            when (layer) {
                StormLayer.VEIL -> drawWholeView(
                    drawer = drawer,
                    buffer = services.stormLayers.veil
                )
                StormLayer.SHINE -> drawShine(
                    drawer = drawer,
                    buffer = services.stormLayers.shine,
                    scaleX = scaleX,
                    scaleY = scaleY
                )
                StormLayer.FRONT -> drawWholeView(
                    drawer = drawer,
                    buffer = services.stormLayers.front
                )
                StormLayer.BACK_STRIPS -> drawWholeView(
                    drawer = drawer,
                    buffer = services.stormLayers.backStrips
                )
                StormLayer.FRONT_STRIPS -> drawWholeView(
                    drawer = drawer,
                    buffer = services.stormLayers.frontStrips
                )
                StormLayer.DEBRIS, StormLayer.CALM_DUST -> Unit
            }
        }

        /**
         * The picture is one frame old. A shift by whole NES pixels puts it where the camera was then, so that the dust
         * stays on the blocks; the wrap of the texture mirrors the dust into the edge that the shift leaves open.
         */
        private fun drawWholeView(drawer: Batch, buffer: PixelBuffer) {
            val fillAhead = services.stormLayers.fillAhead
            val left = -fillAhead.shiftRight / StormLayerFill.WIDTH.toFloat()
            val top = fillAhead.shiftUp / StormLayerFill.HEIGHT.toFloat()
            drawer.draw(
                buffer.region.texture, drawView.getX(), drawView.getY(), drawView.getWidth(), drawView.getHeight(),
                left, top + 1f, left + 1f, top
            )
        }

        private fun drawShine(drawer: Batch, buffer: PixelBuffer, scaleX: Float, scaleY: Float) {
            val fillAhead = services.stormLayers.fillAhead
            val width = buffer.width * scaleX
            val height = buffer.height * scaleY
            val left = drawView.getX() + (StormLayerFill.SHINE_X + fillAhead.shiftRight) * scaleX
            val top = drawView.getMaxY() - (StormLayerFill.SHINE_Y - fillAhead.shiftUp) * scaleY
            drawer.draw(buffer.region, left, top - height, width, height)
        }
    }

    override val eventKeyMask = objectSetOf<Any>(
        EventType.LEVEL_RESET,
        EventType.PLAYER_READY,
        EventType.BEGIN_ROOM_TRANS,
        EventType.SET_TO_ROOM_NO_TRANS,
        EventType.END_ROOM_TRANS
    )

    private val bounds = GameRectangle()
    private val rooms = ObjectSet<String>()
    private var stormOn = false
    private var fading = false
    private var fadeTime = 0f
    private var playerReady = false
    private var calm = 0f
    private var telegraph = 0f
    private var gust = 0f
    private var offset = 0f
    private val cycle = StormCycle()
    val shelterField = ShelterField()
    private val shelterSeeker = ShelterSeeker()
    override val pushKind = PushKind.STORM
    val phase: StormPhase
        get() = cycle.phase
    val windVelocityX: Float
        get() = wind.value * push
    val timeInPhase: Float
        get() = cycle.timeInPhase
    val skyStep: StormSkyStep
        get() = lookTime.skyStep
    val inGustTail: Boolean
        get() = cycle.phase == StormPhase.CALM && lookTime.visible
    val stormVisible: Boolean
        get() = lookTime.visible

    /**
     * True from the begin of a transition into one of the zone's rooms to the end of a transition out of them (a room
     * set with no transition changes it at once), also while the zone is dormant, so that a change of the sky and the
     * calm dust falls where the pan shows rock on the side of the other room. Not the push area: a room can reach past
     * the zone's bounds ([contains]).
     */
    var inStormArea = false
        private set

    private var wind = Facing.LEFT
    private var push = 0f
    private val pushAlteration = VelocityAlteration(
        actionX = VelocityAlterationType.TRANSLATE,
        actionY = VelocityAlterationType.TRANSLATE
    )
    private lateinit var pushFixture: Fixture

    private val bodyBounds = GameRectangle()
    private val bodyCenter = Vector2()
    private val pushView = GameRectangle()
    private val pushRegion = GameRectangle()

    /** The fill reads this copy on another thread, so it takes values only, no entity and no pool scratch. */
    private val takeSnapshot: (StormFrame) -> Unit = { frame ->
        val diagnostics = services.diagnostics
        diagnostics?.beginEntry("storm.gather")
        frame.time.copyFrom(lookTime)
        frame.art = services.stormLayers.stripArt(services.assets)
        frame.sunlightEnabled = sunlightEnabled
        gatherDustCappedActors(frame)
        gatherDustFreeColumns(frame)
        diagnostics?.endEntry()
    }
    private val uploadFrame: (StormFrame) -> Unit = { frame ->
        val diagnostics = services.diagnostics
        val layers = services.stormLayers
        diagnostics?.beginEntry("storm.upload")
        if (frame.veilVisible) {
            diagnostics?.beginEntry("storm.upload.veil")
            layers.veil.upload(frame.pixels.veil)
            diagnostics?.endEntry()
            diagnostics?.beginEntry("storm.upload.backStrips")
            layers.backStrips.upload(frame.pixels.backStrips)
            diagnostics?.endEntry()
            diagnostics?.beginEntry("storm.upload.shine")
            layers.shine.upload(frame.pixels.shine)
            diagnostics?.endEntry()
            diagnostics?.beginEntry("storm.upload.frontStrips")
            layers.frontStrips.upload(frame.pixels.frontStrips)
            diagnostics?.endEntry()
        }
        if (frame.frontVisible) {
            diagnostics?.beginEntry("storm.upload.front")
            layers.front.upload(frame.pixels.front)
            diagnostics?.endEntry()
        }
        diagnostics?.endEntry()
    }

    private val onPhaseChange: (StormPhase) -> Unit = { phase ->
        if (phase == StormPhase.TELEGRAPH) cycle.setGust(gustOfCurrentRoom())
        submitPhaseEvent(phase)
        if (phase == StormPhase.TELEGRAPH) {
            if (anyPlayerInZone()) {
                services.audio.playSound(SoundAsset.STORM_TELEGRAPH_SOUND, false)
                soundsPlaying = true
            }
        } else if (phase == StormPhase.GUST) {
            submitHitShake()
            debris.startGust(cycle.gust)
            if (anyPlayerInZone()) {
                services.audio.playSound(SoundAsset.STORM_GUST_HIT_SOUND, false)
                playLoop()
            }
        } else {
            debris.endGust()
            stopStormSounds()
        }
    }

    private val lookTime = StormLookTime()
    private val roomMap = StormRoomMap()
    private val debrisView = GameRectangle()
    private lateinit var debris: SandstormDebris
    private lateinit var calmDust: SandstormCalmDust
    private var calmDustOn = false
    private val calmDustView = GameRectangle()
    private val fillView = GameRectangle()
    private val tailView = GameRectangle()
    private val drawView = GameRectangle()
    private var sunlightEnabled = true
    private var fillDue = false
    private var soundsPlaying = false
    private var loopPlaying = false
    private var skipFillThisFrame = false

    private lateinit var calmDustSprite: StormLayerSprite
    private lateinit var veilSprite: StormLayerSprite
    private lateinit var shineSprite: StormLayerSprite
    private lateinit var frontSprite: StormLayerSprite
    private lateinit var backStripsSprite: StormLayerSprite
    private lateinit var frontStripsSprite: StormLayerSprite
    private lateinit var debrisSprite: StormLayerSprite

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (chipFrames.isEmpty) {
            val atlas = TextureAsset.SANDSTORM.source
            services.assets.getTextureRegion(atlas, CHIPS_REGION).splitAndFlatten(1, CHIP_FRAMES, chipFrames)
        }
        SandstormCalmDust.loadFrames(services.assets)
        super.init()
        debris = SandstormDebris(
            random = services.random,
            chipFrames = chipFrames,
            tumbleweedCount = { MegaGameEntities.getOfTag(Tumbleweed.TAG).size },
            spawnTumbleweed = { x, floorY -> spawnTumbleweed(x = x, floorY = floorY) }
        )
        calmDust = SandstormCalmDust(services.random)
        addComponent(defineBodyComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawnType = spawnProps.get(ConstKeys.SPAWN_TYPE, String::class)
        if (spawnType != SpawnType.SPAWN_NOW) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.SPAWN_TYPE}=$spawnType. Set it to ${SpawnType.SPAWN_NOW}: the " +
                "zone lives through the level and wakes in the rooms of its ${ConstKeys.ROOM} property."
        )
        val roomNames = spawnProps.get(ConstKeys.ROOM, String::class) ?: throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has no ${ConstKeys.ROOM}. List the rooms of the storm, separated by commas."
        )
        rooms.clear()
        roomNames.split(",").forEach { room -> if (room.isNotBlank()) rooms.add(room.trim()) }

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        body.set(bounds)
        (pushFixture.rawShape as GameRectangle).set(bounds)
        wind = when (val direction = spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.LEFT, String::class)) {
            ConstKeys.LEFT -> Facing.LEFT
            ConstKeys.RIGHT -> Facing.RIGHT
            else -> throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) has ${ConstKeys.DIRECTION}=$direction. " +
                    "Set it to ${ConstKeys.LEFT} or ${ConstKeys.RIGHT}, or remove it for ${ConstKeys.LEFT}."
            )
        }
        sunlightEnabled = spawnProps.getOrDefault(SUNLIGHT_KEY, true, Boolean::class)
        push = spawnProps.getOrDefault(ConstKeys.PUSH, STORM_PUSH_SPEED, Float::class) * ConstVals.PPM
        pushFixture.setFullPushSpeedX(push)
        calm = spawnProps.getOrDefault(ConstKeys.CALM, CALM_DURATION, Float::class)
        if (calm < StormLookTime.TAIL_DURATION) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.CALM}=$calm. Set it to ${StormLookTime.TAIL_DURATION} or more, " +
                "so that the dust of a gust clears before the next telegraph."
        )
        telegraph = spawnProps.getOrDefault(ConstKeys.TELEGRAPH, TELEGRAPH_DURATION, Float::class)
        gust = spawnProps.getOrDefault(ConstKeys.GUST, GUST_DURATION, Float::class)
        offset = spawnProps.getOrDefault(ConstKeys.PHASE, 0f, Float::class)
        cycle.reset(calm = calm, telegraph = telegraph, gust = gust, offset = 0f)
        shelterField.load(services.levelState.tiledMapLoadResult!!.map, bounds, wind)
        services.stormLayers.awaitFill()
        roomMap.build(shelterField, bounds, wind)
        soundsPlaying = false
        loopPlaying = false
        stormOn = false
        fading = false
        playerReady = false
        inStormArea = listsCurrentRoom()
        calmDustOn = false
        clearLook()

        services.events.addListener(this)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
        stopStormSounds()
        stormOn = false
    }

    override fun onEvent(event: Event) {
        when (event.key) {
            EventType.LEVEL_RESET -> {
                playerReady = false
                if (stormOn || fading) goDormant()
            }

            EventType.PLAYER_READY -> {
                playerReady = true
                inStormArea = listsCurrentRoom()
                val room = services.levelState.currentRoom?.name
                if (room != null && rooms.contains(room)) wake() else if (stormOn || fading) goDormant()
            }

            EventType.BEGIN_ROOM_TRANS -> {
                val newRoom = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)?.name
                if (newRoom != null && rooms.contains(newRoom)) inStormArea = true
                if (stormOn && (newRoom == null || !rooms.contains(newRoom))) fadeOut()
            }

            EventType.SET_TO_ROOM_NO_TRANS -> {
                val newRoom = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)?.name
                val inRooms = newRoom != null && rooms.contains(newRoom)
                inStormArea = inRooms
                if (inRooms && !stormOn && playerReady) wake() else if (!inRooms && (stormOn || fading)) goDormant()
            }

            EventType.END_ROOM_TRANS -> {
                val newRoom = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)?.name
                inStormArea = newRoom != null && rooms.contains(newRoom)
                if (!stormOn && playerReady && newRoom != null && rooms.contains(newRoom)) wake()
            }
        }
    }

    /** A storm that comes back during its fade restarts at calm, not at its offset: it was running. */
    private fun wake() {
        GameLogger.debug(TAG, "wake(): id=$mapObjectId, room=${services.levelState.currentRoom?.name}")
        val startAt = if (fading) 0f else offset
        stormOn = true
        fading = false
        cycle.reset(calm = calm, telegraph = telegraph, gust = gustOfCurrentRoom(), offset = startAt)
        clearLook()
        stopStormSounds()
        submitPhaseEvent(cycle.phase)
    }

    private fun goDormant() {
        GameLogger.debug(TAG, "goDormant(): id=$mapObjectId")
        stormOn = false
        fading = false
        stopCycle()
        clearLook()
        stopStormSounds()
    }

    /**
     * The storm leaves its rooms: a storm that shows plays the tail of its look, with no push and no cycle, and then
     * goes dormant; one that does not show goes dormant at once.
     */
    private fun fadeOut() {
        if (!lookTime.visible) {
            goDormant()
            return
        }
        GameLogger.debug(TAG, "fadeOut(): id=$mapObjectId")
        fadeTime = if (cycle.phase == StormPhase.CALM) cycle.timeInPhase else 0f
        stormOn = false
        fading = true
        stopCycle()
        lookTime.startTail()
        debris.endGust()
        stopStormSounds()
    }

    private fun stopCycle() {
        val wasCalm = cycle.phase == StormPhase.CALM
        cycle.reset(calm = calm, telegraph = telegraph, gust = gust, offset = 0f)
        if (!wasCalm) submitPhaseEvent(cycle.phase)
    }

    private fun clearLook() {
        lookTime.reset()
        debris.reset(roomMap, bounds, wind)
        fillDue = false
        skipFillThisFrame = false
        hideLayers()
    }

    private fun gustOfCurrentRoom(): Float {
        val room = services.levelState.currentRoom ?: return gust
        val value = room.properties.get(ROOM_GUST_KEY) ?: return gust
        if (value !is Float) throw IllegalArgumentException(
            "Room ${room.name} has $ROOM_GUST_KEY=$value. Make it a float property: the gust length in seconds."
        )
        return value
    }

    override fun covers(point: Vector2) = bounds.contains(point)

    override fun findNearestCover(bounds: GameRectangle, out: GameRectangle) =
        shelterSeeker.findNearestLee(
            field = shelterField,
            body = bounds,
            out = out
        )

    private fun listsCurrentRoom(): Boolean {
        val room = services.levelState.currentRoom?.name
        return room != null && rooms.contains(room)
    }

    fun isTailPast(worldX: Float): Boolean {
        if (!inGustTail) return false
        services.gameCamera.toGameRectangle(tailView)
        val viewX = (worldX - tailView.getX()) / StormRoomMap.GAME_PX_PER_NES_PX
        val formulaX = if (wind == Facing.RIGHT) StormLayerFill.WIDTH - viewX else viewX
        return formulaX >= StormLayerFill.veilTailAt(lookTime.tailTime) - StormLayerFill.RAMP / 2f
    }

    private fun pushVelocityX(body: IBody): Float {
        val velocityX = pushVelocityXAt(body.getBounds(bodyBounds))
        if (velocityX == 0f) return velocityX

        val tornadoes = MegaGameEntities.getOfTag(SandTornado.TAG).orderedItems()
        for (i in 0 until tornadoes.size) if ((tornadoes[i] as SandTornado).holdsBody(body)) return 0f

        return velocityX
    }

    fun pushVelocityXAt(actorBounds: GameRectangle): Float {
        val phaseScale = when (cycle.phase) {
            StormPhase.CALM -> if (pushesInGustTail()) gustTailPushScale() else return 0f
            StormPhase.TELEGRAPH -> if (lookTime.visible) TELEGRAPH_PUSH_SCALE else return 0f
            StormPhase.GUST ->
                TELEGRAPH_PUSH_SCALE + (1f - TELEGRAPH_PUSH_SCALE) * min(cycle.timeInPhase / RAMP_DURATION, 1f)
        }

        if (!bounds.contains(actorBounds.getCenter(bodyCenter))) return 0f

        return windVelocityX * phaseScale * shelterScale(actorBounds)
    }

    /**
     * False in a fade out of the rooms, where [inGustTail] is true with no push. Reads [lookTime], which the updatable
     * sets right after the cycle, so the tail push ends when the dust clears ([StormLookTime.TAIL_DURATION]).
     */
    private fun pushesInGustTail() = stormOn && inGustTail

    private fun gustTailPushScale() =
        1f - (1f - TELEGRAPH_PUSH_SCALE) * min(cycle.timeInPhase / StormLookTime.TAIL_DURATION, 1f)

    private fun shelterScale(bounds: GameRectangle): Float {
        val exposed = shelterField.exposedFraction(bounds)
        return when {
            exposed < ShelterField.SHELTERED_BELOW -> 0f
            exposed <= FULL_PUSH_ABOVE_EXPOSED -> PARTIAL_SHELTER_SCALE
            else -> 1f
        }
    }

    private fun anyPlayerInZone(): Boolean {
        val players = services.players
        var inZone = false
        players.forEach { player ->
            if (players.isLive(player) && bounds.contains(player.body.getCenter())) inZone = true
        }
        return inZone
    }

    private fun playLoop() {
        services.audio.playSound(SoundAsset.STORM_GUST_LOOP_SOUND, true)
        soundsPlaying = true
        loopPlaying = true
    }

    private fun updateSounds() {
        if (!anyPlayerInZone()) stopStormSounds()
        else if (cycle.phase == StormPhase.GUST && !loopPlaying) playLoop()
    }

    private fun stopStormSounds() {
        if (!soundsPlaying) return
        soundsPlaying = false
        loopPlaying = false
        services.audio.stopSound(SoundAsset.STORM_GUST_LOOP_SOUND)
        services.audio.stopSound(SoundAsset.STORM_GUST_HIT_SOUND)
        services.audio.stopSound(SoundAsset.STORM_TELEGRAPH_SOUND)
    }

    private fun submitPhaseEvent(phase: StormPhase) {
        GameLogger.debug(TAG, "submitPhaseEvent(): phase=$phase")
        services.events.submitEvent(
            Event(
                EventType.PUSH_HAZARD_PHASE,
                props(
                    ConstKeys.SOURCE pairTo this,
                    ConstKeys.PHASE pairTo phase.hazardPhase,
                    ConstKeys.DIRECTION pairTo wind
                )
            )
        )
    }

    private fun submitHitShake() {
        services.events.submitEvent(
            Event(
                EventType.SHAKE_CAM, props(
                    ConstKeys.DURATION pairTo HIT_SHAKE_DURATION,
                    ConstKeys.INTERVAL pairTo HIT_SHAKE_INTERVAL,
                    ConstKeys.X pairTo HIT_SHAKE_X,
                    ConstKeys.Y pairTo HIT_SHAKE_Y
                )
            )
        )
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.collisionOn = false
        body.physics.gravityOn = false
        pushFixture = Fixture(body, FixtureType.FORCE, GameRectangle())
        pushFixture.setPushKind(pushKind)
        pushFixture.setReceiver(Receivers.VELOCITY_ALTERATION) { fixture, delta, _ ->
            pushAlteration.forceX = pushVelocityX(fixture.getBody()) * delta
            pushAlteration.forceY = 0f
            pushAlteration
        }
        body.addFixture(pushFixture)
        return BodyComponentCreator.create(
            entity = this,
            body = body,
            doUpdate = { updatePushRegion() }
        )
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        val diagnostics = services.diagnostics
        diagnostics?.beginEntry("storm.update")
        if (stormOn) {
            diagnostics?.beginEntry("storm.cycle")
            cycle.update(
                delta = delta,
                holdAtCalmEnd = services.levelState.roomTransition,
                onPhaseChange = onPhaseChange
            )
            diagnostics?.endEntry()
            diagnostics?.beginEntry("storm.sounds")
            updateSounds()
            diagnostics?.endEntry()
            diagnostics?.beginEntry("storm.debris.update")
            updateDebris(delta)
            diagnostics?.endEntry()
        }
        if (fading) {
            diagnostics?.beginEntry("storm.debris.update")
            updateDebris(delta)
            diagnostics?.endEntry()
            fadeTime += delta
            if (fadeTime >= StormLookTime.TAIL_DURATION) goDormant()
        }
        diagnostics?.beginEntry("storm.look")
        updateLook()
        diagnostics?.endEntry()
        diagnostics?.beginEntry("storm.calmDust.update")
        updateCalmDust(delta)
        diagnostics?.endEntry()
        diagnostics?.endEntry()
    })

    /**
     * The body and its push fixture are in the world container only while the storm pushes, and only over the camera
     * view plus a buffer. A body that covers the whole zone adds one grid cell per 32 px square to the container in each
     * physics cycle, which costs several ms per frame in a zone of thousands of cells. [pushVelocityXAt] tests the zone
     * bounds itself, so the clip changes no push. This is the body's `doUpdate`, which the world system asks at the
     * start of its frame, so that the body has the phase and the view that its first cycle needs.
     */
    private fun updatePushRegion(): Boolean {
        if (!stormOn || (cycle.phase == StormPhase.CALM && !pushesInGustTail())) return false
        services.gameCamera.toGameRectangle(pushView)
        val left = max(bounds.getX(), pushView.getX() - PUSH_VIEW_BUFFER)
        val bottom = max(bounds.getY(), pushView.getY() - PUSH_VIEW_BUFFER)
        val right = min(bounds.getMaxX(), pushView.getMaxX() + PUSH_VIEW_BUFFER)
        val top = min(bounds.getMaxY(), pushView.getMaxY() + PUSH_VIEW_BUFFER)
        if (right <= left || top <= bottom) return false
        pushRegion.set(left, bottom, right - left, top - bottom)
        body.set(pushRegion)
        (pushFixture.rawShape as GameRectangle).set(pushRegion)
        pushFixture.setPushHazardPhase(cycle.phase.hazardPhase)
        return true
    }

    private fun updateCalmDust(delta: Float) {
        if (!inStormArea) {
            calmDustOn = false
            return
        }
        services.gameCamera.toGameRectangle(calmDustView)
        if (calmDustOn) {
            calmDust.update(
                delta = delta,
                view = calmDustView,
                map = roomMap
            )
            return
        }
        calmDustOn = true
        calmDust.start(
            wind = wind,
            viewWidth = calmDustView.getWidth(),
            viewHeight = calmDustView.getHeight()
        )
    }

    private fun spawnTumbleweed(x: Float, floorY: Float) {
        MegaEntityFactory.fetch(Tumbleweed::class)!!.spawn(
            props(
                ConstKeys.SOURCE pairTo this,
                ConstKeys.GRID pairTo roomMap,
                ConstKeys.POSITION pairTo GameObjectPools.fetch(Vector2::class).set(x, floorY),
                ConstKeys.DIRECTION pairTo wind
            )
        )
    }

    private fun updateDebris(delta: Float) {
        services.gameCamera.toGameRectangle(debrisView)
        debris.update(delta, debrisView, debrisGroundHintY())
    }

    private fun debrisGroundHintY(): Float {
        val player = services.players.firstLive() ?: return Float.NaN
        return player.body.getY()
    }

    private fun defineSpritesComponent(): SpritesComponent {
        calmDustSprite = StormLayerSprite(CALM_DUST_PRIORITY.copy(), StormLayer.CALM_DUST)
        veilSprite = StormLayerSprite(VEIL_PRIORITY.copy(), StormLayer.VEIL)
        backStripsSprite = StormLayerSprite(BACK_STRIPS_PRIORITY.copy(), StormLayer.BACK_STRIPS)
        shineSprite = StormLayerSprite(SHINE_PRIORITY.copy(), StormLayer.SHINE)
        frontStripsSprite = StormLayerSprite(FRONT_STRIPS_PRIORITY.copy(), StormLayer.FRONT_STRIPS)
        debrisSprite = StormLayerSprite(DEBRIS_PRIORITY.copy(), StormLayer.DEBRIS)
        frontSprite = StormLayerSprite(FRONT_PRIORITY.copy(), StormLayer.FRONT)
        debrisSprite.hidden = false
        calmDustSprite.hidden = false
        return SpritesComponent(
            StormLayer.CALM_DUST pairTo calmDustSprite,
            StormLayer.VEIL pairTo veilSprite,
            StormLayer.BACK_STRIPS pairTo backStripsSprite,
            StormLayer.SHINE pairTo shineSprite,
            StormLayer.FRONT_STRIPS pairTo frontStripsSprite,
            StormLayer.DEBRIS pairTo debrisSprite,
            StormLayer.FRONT pairTo frontSprite
        )
    }

    private fun updateLook() {
        if (fading) lookTime.update(StormPhase.CALM, fadeTime, cycle.telegraph, cycle.gust)
        else lookTime.update(cycle.phase, cycle.timeInPhase, cycle.telegraph, cycle.gust)
        if (!lookTime.visible) {
            fillDue = false
            hideLayers()
            return
        }
        val halfRate = services.settings.performance == Performance.LOW
        skipFillThisFrame = halfRate && !skipFillThisFrame
        fillDue = !skipFillThisFrame || veilSprite.hidden
    }

    private fun hideLayers() {
        veilSprite.hidden = true
        backStripsSprite.hidden = true
        shineSprite.hidden = true
        frontStripsSprite.hidden = true
        frontSprite.hidden = true
        services.stormLayers.resetFillAhead(roomMap)
    }

    // TODO: the layers are fixed to an upright view, so a turned camera shows them unturned; no storm room turns the
    //  camera (item 078i, #480)
    private fun refreshLayers() {
        if (!lookTime.visible) return

        val diagnostics = services.diagnostics
        diagnostics?.beginEntry("storm.refresh")
        services.gameCamera.toGameRectangle(fillView)
        val fillAhead = services.stormLayers.fillAhead
        // TODO: all zones share one set of buffers, so with 2 awake zones in view the last fill wins; a zone wakes only
        //  in its own rooms, and no 2 zones list the same room (item 078i, #480)
        fillAhead.refresh(
            map = roomMap,
            viewLeft = floor(fillView.getX() / StormRoomMap.GAME_PX_PER_NES_PX).toInt(),
            viewTop = floor(fillView.getMaxY() / StormRoomMap.GAME_PX_PER_NES_PX).toInt(),
            due = fillDue,
            diagnostics = diagnostics,
            takeSnapshot = takeSnapshot,
            upload = uploadFrame
        )
        fillDue = false

        veilSprite.hidden = !fillAhead.veilVisible
        backStripsSprite.hidden = !fillAhead.veilVisible
        shineSprite.hidden = !fillAhead.veilVisible
        frontStripsSprite.hidden = !fillAhead.veilVisible
        frontSprite.hidden = !fillAhead.frontVisible
        diagnostics?.endEntry()
    }

    private fun gatherDustCappedActors(frame: StormFrame) {
        frame.actors.clear()
        val players = services.players
        players.forEach { player ->
            if (players.isLive(player)) addDustCappedActor(
                frame = frame,
                center = player.body.getCenter(),
                inner = PLAYER_DUST_INNER,
                outer = PLAYER_DUST_OUTER,
                cap = PLAYER_DUST_CAP
            )
        }
        val mets = MegaGameEntities.getOfTag(Met.TAG).orderedItems()
        for (i in 0 until mets.size) addDustCappedActor(
            frame = frame,
            center = (mets[i] as IBodyEntity).body.getCenter(),
            inner = MET_DUST_INNER,
            outer = MET_DUST_OUTER,
            cap = MET_DUST_CAP
        )
    }

    private fun gatherDustFreeColumns(frame: StormFrame) {
        frame.columns.clear()
        val tornadoes = MegaGameEntities.getOfTag(SandTornado.TAG).orderedItems()
        for (i in 0 until tornadoes.size) {
            val column = (tornadoes[i] as SandTornado).activeColumn ?: continue
            frame.columns.add(
                left = floor(column.getX() / StormRoomMap.GAME_PX_PER_NES_PX).toInt() - frame.viewLeft,
                top = frame.viewTop - ceil(column.getMaxY() / StormRoomMap.GAME_PX_PER_NES_PX).toInt(),
                right = ceil(column.getMaxX() / StormRoomMap.GAME_PX_PER_NES_PX).toInt() - frame.viewLeft,
                bottom = frame.viewTop - floor(column.getY() / StormRoomMap.GAME_PX_PER_NES_PX).toInt()
            )
        }
    }

    private fun addDustCappedActor(
        frame: StormFrame,
        center: Vector2,
        inner: Float,
        outer: Float,
        cap: Float
    ) {
        val x = center.x / StormRoomMap.GAME_PX_PER_NES_PX - frame.viewLeft
        val y = frame.viewTop - center.y / StormRoomMap.GAME_PX_PER_NES_PX
        frame.actors.add(
            x = x,
            y = y,
            innerRadius = inner,
            outerRadius = outer,
            cap = cap
        )
    }

    override fun getType() = EntityType.SPECIAL
}
