package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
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
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.VelocityAlteration
import com.megaman.maverick.game.utils.VelocityAlterationType
import com.megaman.maverick.game.weather.STORM_PUSH_SPEED
import com.megaman.maverick.game.weather.ShelterField
import com.megaman.maverick.game.weather.ShelterSeeker
import com.megaman.maverick.game.weather.StormCycle
import com.megaman.maverick.game.weather.StormLookTime
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.weather.StormQuads
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.weather.StormRoomRects
import com.megaman.maverick.game.weather.StormSheet
import com.megaman.maverick.game.weather.StormSheetLayer
import com.megaman.maverick.game.weather.StormSheetLayout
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
        private const val PLAYER_THIN_DUST_RADIUS = 22f
        private const val MET_THIN_DUST_RADIUS = 19f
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
        private val sheetRegions = Array<Array<TextureRegion>>()
    }

    private enum class StormLayer(val sheetLayer: StormSheetLayer? = null) {
        CALM_DUST,
        VEIL(StormSheetLayer.VEIL),
        BACK_STRIPS(StormSheetLayer.BACK_STRIPS),
        SHINE(StormSheetLayer.SHINE),
        FRONT_STRIPS(StormSheetLayer.FRONT_STRIPS),
        FRONT(StormSheetLayer.FRONT),
        DEBRIS
    }

    private inner class StormLayerSprite(priority: DrawingPriority, private val layer: StormLayer) :
        GameSprite(priority, hidden = true) {

        private val drawEntry = "storm.draw." + layer.name.lowercase()

        override fun draw(drawer: Batch) {
            if (layer == StormLayer.VEIL) layOutSheets()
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

            val sheetLayer = layer.sheetLayer ?: return
            for (i in quads.start(sheetLayer) until quads.end(sheetLayer)) drawQuad(
                drawer = drawer,
                index = i
            )
        }

        private fun drawQuad(drawer: Batch, index: Int) {
            val region = sheetRegions[quads.sheetOrdinal(index)][quads.frame(index)]
            val sheet = quads.sheetOrdinal(index)
            val width = quads.width(index)
            val height = quads.height(index)
            val fillsWithSheet = sheet == StormSheet.VEIL_DARK.ordinal
            val worldLeft = StormRoomRects.worldLeft(
                windLeft = quads.left(index),
                width = width,
                wind = wind
            )
            val scale = StormRoomMap.GAME_PX_PER_NES_PX
            drawer.draw(
                region.texture,
                worldLeft * scale,
                -(quads.top(index) + height) * scale,
                width * scale,
                height * scale,
                region.regionX + quads.sheetX(index),
                region.regionY + quads.sheetY(index),
                if (fillsWithSheet) region.regionWidth else width,
                if (fillsWithSheet) region.regionHeight else height,
                wind == Facing.RIGHT,
                false
            )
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
    private val roomRects = StormRoomRects()
    private val sheetLayout = StormSheetLayout()
    private val quads = StormQuads()
    private val debrisView = GameRectangle()
    private lateinit var debris: SandstormDebris
    private lateinit var calmDust: SandstormCalmDust
    private var calmDustOn = false
    private val calmDustView = GameRectangle()
    private val tailView = GameRectangle()
    private val drawView = GameRectangle()
    private var sunlightEnabled = true
    private var soundsPlaying = false
    private var loopPlaying = false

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
        if (sheetRegions.isEmpty) loadSheetRegions()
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

    private fun loadSheetRegions() {
        val atlas = services.assets.getTextureAtlas(TextureAsset.STORM_SHEETS.source)
        StormSheet.entries.forEach { sheet ->
            val regions = Array<TextureRegion>()
            for (frame in 0 until sheet.frames) {
                val name = sheet.regionOf(frame)
                regions.add(atlas.findRegion(name) ?: throw IllegalStateException("The storm atlas has no region $name"))
            }
            sheetRegions.add(regions)
        }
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
        roomMap.build(shelterField, bounds, wind)
        roomRects.build(
            map = roomMap,
            field = shelterField
        )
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
        val formulaX = if (wind == Facing.RIGHT) StormSheetLayout.VIEW_WIDTH - viewX else viewX
        return formulaX >= StormSheetLayout.veilTailAt(lookTime.tailTime) - StormSheetLayout.RAMP / 2f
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
        if (!lookTime.visible) hideLayers()
    }

    private fun hideLayers() {
        veilSprite.hidden = true
        backStripsSprite.hidden = true
        shineSprite.hidden = true
        frontStripsSprite.hidden = true
        frontSprite.hidden = true
    }

    // TODO: the layers are fixed to an upright view, so a turned camera shows them unturned; no storm room turns the
    //  camera (item 078i, #480)
    private fun layOutSheets() {
        if (!lookTime.visible) return
        val diagnostics = services.diagnostics
        diagnostics?.beginEntry("storm.refresh")
        gatherThinDust()
        gatherDustFreeColumns()
        services.gameCamera.toGameRectangle(drawView)
        val viewLeft = floor(drawView.getX() / StormRoomMap.GAME_PX_PER_NES_PX).toInt()
        sheetLayout.layOut(
            time = lookTime,
            room = roomRects,
            wind = wind,
            viewLeft = StormRoomRects.windLeft(
                worldLeft = viewLeft,
                worldRight = viewLeft + StormSheetLayout.VIEW_WIDTH,
                wind = wind
            ),
            viewTop = -ceil(drawView.getMaxY() / StormRoomMap.GAME_PX_PER_NES_PX).toInt(),
            sunlightEnabled = sunlightEnabled,
            quads = quads
        )
        veilSprite.hidden = quads.isEmpty(StormSheetLayer.VEIL)
        backStripsSprite.hidden = quads.isEmpty(StormSheetLayer.BACK_STRIPS)
        shineSprite.hidden = quads.isEmpty(StormSheetLayer.SHINE)
        frontStripsSprite.hidden = quads.isEmpty(StormSheetLayer.FRONT_STRIPS)
        frontSprite.hidden = quads.isEmpty(StormSheetLayer.FRONT)
        diagnostics?.count(
            name = "storm.quads",
            value = quads.size
        )
        diagnostics?.endEntry()
    }

    private fun gatherThinDust() {
        val gaps = sheetLayout.actorGaps
        gaps.clear()
        val players = services.players
        players.forEach { player ->
            if (!players.isLive(player)) return@forEach
            val center = player.body.getCenter()
            gaps.addPlayer(
                x = windX(center.x),
                y = -center.y / StormRoomMap.GAME_PX_PER_NES_PX,
                radius = PLAYER_THIN_DUST_RADIUS
            )
        }
        val mets = MegaGameEntities.getOfTag(Met.TAG).orderedItems()
        for (i in 0 until mets.size) {
            val center = (mets[i] as IBodyEntity).body.getCenter()
            gaps.addMet(
                x = windX(center.x),
                y = -center.y / StormRoomMap.GAME_PX_PER_NES_PX,
                radius = MET_THIN_DUST_RADIUS
            )
        }
    }

    private fun windX(worldX: Float): Float {
        val x = worldX / StormRoomMap.GAME_PX_PER_NES_PX
        return if (wind == Facing.RIGHT) -x else x
    }

    private fun gatherDustFreeColumns() {
        val columns = sheetLayout.dustFreeColumns
        columns.clear()
        val tornadoes = MegaGameEntities.getOfTag(SandTornado.TAG).orderedItems()
        for (i in 0 until tornadoes.size) {
            val column = (tornadoes[i] as SandTornado).activeColumn ?: continue
            val worldLeft = floor(column.getX() / StormRoomMap.GAME_PX_PER_NES_PX).toInt()
            val worldRight = ceil(column.getMaxX() / StormRoomMap.GAME_PX_PER_NES_PX).toInt()
            val left = StormRoomRects.windLeft(
                worldLeft = worldLeft,
                worldRight = worldRight,
                wind = wind
            )
            columns.add(
                left = left,
                top = -ceil(column.getMaxY() / StormRoomMap.GAME_PX_PER_NES_PX).toInt(),
                right = left + worldRight - worldLeft,
                bottom = -floor(column.getY() / StormRoomMap.GAME_PX_PER_NES_PX).toInt()
            )
        }
    }

    override fun getType() = EntityType.SPECIAL
}
