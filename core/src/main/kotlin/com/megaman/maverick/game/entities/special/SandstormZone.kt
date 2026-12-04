package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.pixels.PixelBuffer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.events.Event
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
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.Met
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.utils.VelocityAlteration
import com.megaman.maverick.game.utils.VelocityAlterationType
import com.megaman.maverick.game.weather.STORM_PUSH_SPEED
import com.megaman.maverick.game.weather.ShelterField
import com.megaman.maverick.game.weather.StormActorCaps
import com.megaman.maverick.game.weather.StormCycle
import com.megaman.maverick.game.weather.StormLayerFill
import com.megaman.maverick.game.weather.StormLookTime
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getBody
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.setReceiver
import com.megaman.maverick.game.world.push.PushKind
import com.megaman.maverick.game.world.push.setPushKind
import kotlin.math.floor
import kotlin.math.min

class SandstormZone(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ICullableEntity {

    companion object {
        const val TAG = "SandstormZone"
        private const val CALM_DURATION = 3f
        private const val TELEGRAPH_DURATION = 1.5f
        private const val GUST_DURATION = 2.5f
        private const val RAMP_DURATION = 0.3f
        private const val HIT_SHAKE_DURATION = 0.4f
        private const val HIT_SHAKE_INTERVAL = 0.04f
        private const val HIT_SHAKE_X = 2f * StormRoomMap.GAME_PX_PER_NES_PX / ConstVals.PPM
        private const val HIT_SHAKE_Y = 1f * StormRoomMap.GAME_PX_PER_NES_PX / ConstVals.PPM
        private const val MAX_DUST_CAPPED_ACTORS = 16
        private const val PLAYER_DUST_INNER = 14f
        private const val PLAYER_DUST_OUTER = 30f
        private const val PLAYER_DUST_CAP = 0.25f
        private const val MET_DUST_INNER = 13f
        private const val MET_DUST_OUTER = 26f
        private const val MET_DUST_CAP = 0.10f
        private const val FULL_PUSH_ABOVE_EXPOSED = 0.75f
        private const val PARTIAL_SHELTER_SCALE = 0.5f
    }

    private enum class StormLayer { VEIL, SHINE, FRONT }

    private inner class StormLayerSprite(priority: DrawingPriority, private val layer: StormLayer) :
        GameSprite(priority, hidden = true) {

        override fun draw(drawer: Batch) {
            if (layer == StormLayer.VEIL) refreshLayers()
            if (hidden) return

            services.gameCamera.toGameRectangle(drawView)
            val scaleX = drawView.getWidth() / StormLayerFill.WIDTH
            val scaleY = drawView.getHeight() / StormLayerFill.HEIGHT
            when (layer) {
                StormLayer.VEIL -> drawBuffer(drawer, services.stormLayers.veil, 0, 0, scaleX, scaleY)
                StormLayer.SHINE -> drawBuffer(
                    drawer, services.stormLayers.shine, StormLayerFill.SHINE_X, StormLayerFill.SHINE_Y, scaleX, scaleY
                )
                StormLayer.FRONT -> drawBuffer(drawer, services.stormLayers.front, 0, 0, scaleX, scaleY)
            }
        }

        private fun drawBuffer(drawer: Batch, buffer: PixelBuffer, x: Int, y: Int, scaleX: Float, scaleY: Float) {
            val width = buffer.width * scaleX
            val height = buffer.height * scaleY
            val left = drawView.getX() + x * scaleX
            drawer.draw(buffer.region, left, drawView.getMaxY() - y * scaleY - height, width, height)
        }
    }

    private val bounds = GameRectangle()
    private val cycle = StormCycle()
    val shelterField = ShelterField()
    val phase: StormPhase
        get() = cycle.phase
    val windVelocityX: Float
        get() = wind.value * push

    private var wind = Facing.LEFT
    private var push = 0f
    private val pushAlteration = VelocityAlteration(
        actionX = VelocityAlterationType.TRANSLATE,
        actionY = VelocityAlterationType.TRANSLATE
    )
    private lateinit var pushFixture: Fixture

    private val bodyBounds = GameRectangle()
    private val bodyCenter = Vector2()

    private val onPhaseChange: (StormPhase) -> Unit = { phase ->
        submitPhaseEvent(phase)
        if (phase == StormPhase.GUST) submitHitShake()
    }

    private val lookTime = StormLookTime()
    private val roomMap = StormRoomMap()
    private val actorCaps = StormActorCaps(MAX_DUST_CAPPED_ACTORS)
    private val fillView = GameRectangle()
    private val drawView = GameRectangle()
    private var fillDue = false
    private var skipFillThisFrame = false

    private lateinit var veilSprite: StormLayerSprite
    private lateinit var shineSprite: StormLayerSprite
    private lateinit var frontSprite: StormLayerSprite

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
        addComponent(CullablesComponent(objectMapOf(ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(this))))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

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
        push = spawnProps.getOrDefault(ConstKeys.PUSH, STORM_PUSH_SPEED, Float::class) * ConstVals.PPM
        cycle.reset(
            calm = spawnProps.getOrDefault(ConstKeys.CALM, CALM_DURATION, Float::class),
            telegraph = spawnProps.getOrDefault(ConstKeys.TELEGRAPH, TELEGRAPH_DURATION, Float::class),
            gust = spawnProps.getOrDefault(ConstKeys.GUST, GUST_DURATION, Float::class),
            offset = spawnProps.getOrDefault(ConstKeys.PHASE, 0f, Float::class)
        )
        shelterField.load(services.levelState.tiledMapLoadResult!!.map, bounds, wind)
        roomMap.build(shelterField, bounds, wind)
        lookTime.reset()
        fillDue = false
        skipFillThisFrame = false
        hideLayers()

        submitPhaseEvent(cycle.phase)
    }

    fun contains(point: Vector2) = bounds.contains(point)

    private fun pushVelocityX(body: IBody): Float {
        if (cycle.phase != StormPhase.GUST) return 0f

        body.getBounds(bodyBounds)
        if (!bounds.contains(bodyBounds.getCenter(bodyCenter))) return 0f

        val tornadoes = MegaGameEntities.getOfTag(SandTornado.TAG).orderedItems()
        for (i in 0 until tornadoes.size) if ((tornadoes[i] as SandTornado).holdsBody(body)) return 0f

        val ramp = min(cycle.timeInPhase / RAMP_DURATION, 1f)
        return windVelocityX * ramp * shelterScale(bodyBounds)
    }

    private fun shelterScale(bodyBounds: GameRectangle): Float {
        val exposed = shelterField.exposedFraction(bodyBounds)
        return when {
            exposed < ShelterField.SHELTERED_BELOW -> 0f
            exposed <= FULL_PUSH_ABOVE_EXPOSED -> PARTIAL_SHELTER_SCALE
            else -> 1f
        }
    }

    private fun submitPhaseEvent(phase: StormPhase) {
        GameLogger.debug(TAG, "submitPhaseEvent(): phase=$phase")
        services.events.submitEvent(
            Event(
                EventType.STORM_PHASE,
                props(ConstKeys.ENTITY pairTo this, ConstKeys.PHASE pairTo phase, ConstKeys.DIRECTION pairTo wind)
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
        pushFixture.setPushKind(PushKind.STORM)
        pushFixture.setReceiver(Receivers.VELOCITY_ALTERATION) { fixture, delta, _ ->
            pushAlteration.forceX = pushVelocityX(fixture.getBody()) * delta
            pushAlteration.forceY = 0f
            pushAlteration
        }
        body.addFixture(pushFixture)
        return BodyComponentCreator.create(this, body, doUpdate = { true })
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (!services.levelState.roomTransition) cycle.update(delta, onPhaseChange)
        updateLook()
    })

    private fun defineSpritesComponent(): SpritesComponent {
        veilSprite = StormLayerSprite(DrawingPriority(DrawingSection.BACKGROUND, -10), StormLayer.VEIL)
        shineSprite = StormLayerSprite(DrawingPriority(DrawingSection.PLAYGROUND, -20), StormLayer.SHINE)
        frontSprite = StormLayerSprite(DrawingPriority(DrawingSection.FOREGROUND, 30), StormLayer.FRONT)
        return SpritesComponent(
            StormLayer.VEIL pairTo veilSprite, StormLayer.SHINE pairTo shineSprite, StormLayer.FRONT pairTo frontSprite
        )
    }

    private fun updateLook() {
        lookTime.update(cycle.phase, cycle.timeInPhase, cycle.telegraph, cycle.gust)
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
        shineSprite.hidden = true
        frontSprite.hidden = true
    }

    // TODO: the layers are fixed to an upright view, so a turned camera shows them unturned; no storm room turns the
    //  camera (item 078i, #480)
    private fun refreshLayers() {
        if (!fillDue) return
        fillDue = false

        services.gameCamera.toGameRectangle(fillView)
        val viewLeft = floor(fillView.getX() / StormRoomMap.GAME_PX_PER_NES_PX).toInt()
        val viewTop = floor(fillView.getMaxY() / StormRoomMap.GAME_PX_PER_NES_PX).toInt()
        gatherDustCappedActors(viewLeft, viewTop)

        // TODO: all zones share one set of buffers, so with 2 live zones in view the last fill wins; a storm room has
        //  one zone (item 078i, #480)
        val layers = services.stormLayers
        val fill = layers.fill
        val diagnostics = services.diagnostics
        diagnostics?.beginEntry("storm.fill")
        fill.fill(
            lookTime, roomMap, viewLeft, viewTop, actorCaps,
            layers.veil.rgbaPixels, layers.shine.rgbaPixels, layers.front.rgbaPixels
        )
        diagnostics?.endEntry()

        diagnostics?.beginEntry("storm.upload")
        if (fill.veilVisible) {
            layers.veil.upload()
            layers.shine.upload()
        }
        if (fill.frontVisible) layers.front.upload()
        diagnostics?.endEntry()

        veilSprite.hidden = !fill.veilVisible
        shineSprite.hidden = !fill.veilVisible
        frontSprite.hidden = !fill.frontVisible
    }

    private fun gatherDustCappedActors(viewLeft: Int, viewTop: Int) {
        actorCaps.clear()
        val players = services.players
        players.forEach { player ->
            if (players.isLive(player)) addDustCappedActor(
                player.body.getCenter(), viewLeft, viewTop, PLAYER_DUST_INNER, PLAYER_DUST_OUTER, PLAYER_DUST_CAP
            )
        }
        val mets = MegaGameEntities.getOfTag(Met.TAG).orderedItems()
        for (i in 0 until mets.size) addDustCappedActor(
            (mets[i] as IBodyEntity).body.getCenter(), viewLeft, viewTop, MET_DUST_INNER, MET_DUST_OUTER, MET_DUST_CAP
        )
    }

    private fun addDustCappedActor(
        center: Vector2,
        viewLeft: Int,
        viewTop: Int,
        inner: Float,
        outer: Float,
        cap: Float
    ) {
        val x = center.x / StormRoomMap.GAME_PX_PER_NES_PX - viewLeft
        val y = viewTop - center.y / StormRoomMap.GAME_PX_PER_NES_PX
        actorCaps.add(x, y, inner, outer, cap)
    }

    override fun getType() = EntityType.SPECIAL
}
