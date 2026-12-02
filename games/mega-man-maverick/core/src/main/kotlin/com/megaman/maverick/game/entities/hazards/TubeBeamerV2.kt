package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.animations.*
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.UpdateFunction
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.ShapeUtils
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setBounds
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.*
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.*
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstKeys.BEAM
import com.megaman.maverick.game.ConstKeys.CAN
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.bosses.ReactorMan
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.ILaserEntity
import com.megaman.maverick.game.entities.contracts.LaserContacts
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.explosions.TubeBeamExplosion
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.utils.extensions.*
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import java.util.*
import kotlin.math.max

class TubeBeamerV2(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ICullableEntity, IAudioEntity,
    ISpritesEntity, IAnimatedEntity, ILaserEntity, IDirectional, IHazard, IDamagerEntity {

    companion object {
        const val TAG = "TubeBeamerV2"

        private const val MAX_LENGTH = 20f
        private const val BODY_SIZE = 1f

        private const val BEAM_DELAY = 1.75f
        private const val BEAM_DELAY_HARD = 1.25f
        private const val BEAM_DUR = 1f

        private const val SPAWN_EXPLOSION_DELAY = 0.2f

        private const val BEAM_HEIGHT = 1f
        private const val BEAM_GROWTH_RATE = 18f
        private const val BEAM_GROWTH_RATE_HARD = 24f

        private const val CHARGE_DUR = 0.8f
        private const val BEAM_FADE_DUR = 0.15f
        private const val COOLDOWN_DUR = 0.3f

        private const val CELL_DUR = 0.05f
        private const val IDLE_CELL_DUR = 0.15f
        private const val NES_PIXELS_PER_TILE = 16f

        private const val BEAM_MID_PRIORITY = 2
        private const val BEAM_START_PRIORITY = 3
        private const val BEAM_END_PRIORITY = 4
        private const val BEAMER_PRIORITY = 5

        private const val BEAMER_IDLE = "beamer_idle"
        private const val BEAMER_CHARGE = "beamer_charge"
        private const val BEAMER_FIRE = "beamer_fire"
        private const val BEAMER_COOLDOWN = "beamer_cooldown"
        private const val CHARGE_SPARKS = "charge_sparks"
        private const val BEAM_START = "beam_start"
        private const val BEAM_MID = "beam_mid"
        private const val BEAM_END = "beam_end"
        private const val BEAM_FADE = "beam_fade"
        private const val BEAM_FADE_START = "beam_fade_start"

        private val regions = ObjectMap<String, TextureRegion>()
    }

    override lateinit var direction: Direction

    val beaming: Boolean
        get() = !beamTimer.isFinished()

    private val rawLine = GameLine()
    private val actualLine = GameLine()
    private val actualClampEnd = Vector2()

    private val contacts = LaserContacts {
        rawLine.getWorldPoints().first
    }

    private val ignoreIds = ObjectSet<Int>()

    // Blocks the beam must stop at, supplied via OBSTACLE-prefixed spawn props. This mirrors the
    // manual obstacle handling in the Laser class and acts as a reliable fallback when physics
    // contact detection intermittently fails to clamp the beam.
    private val obstacles = OwnedArray { GameRectangle() }
    private val hitPoints = Array<Vector2>().apply { repeat(4) { add(Vector2()) } }

    private var spawnRoom: String? = null
    private var spawnCanBeam = true
    private var spawnDelay: Float? = null

    private val beamDelay = Timer()
    private val beamTimer = Timer(BEAM_DUR)

    private val spawnExplosionDelay = Timer(SPAWN_EXPLOSION_DELAY)

    private val beamFadeTimer = Timer(BEAM_FADE_DUR)
    private val cooldownTimer = Timer(COOLDOWN_DUR)
    private var fadeLength = 0f

    var canBeam = true
    var onEndBeam: (() -> Unit)? = null

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val keys = gdxArrayOf(
                BEAMER_IDLE, BEAMER_CHARGE, BEAMER_FIRE, BEAMER_COOLDOWN, CHARGE_SPARKS,
                BEAM_START, BEAM_MID, BEAM_END, BEAM_FADE, BEAM_FADE_START
            )
            for (i in 0 until keys.size) {
                val key = keys[i]
                regions.put(key, services.assets.getTextureRegion(MaverickTextureAsset.TUBE_BEAMER_V2.source, "$TAG/$key"))
            }
        }
        super.init()
        defineDrawableComponents()
        addComponent(AudioComponent())
        addComponent(defineBodyComponent())
        addComponent(defineCullablesComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val rawDir = spawnProps.get(ConstKeys.DIRECTION)
        this.direction = when (rawDir) {
            is Direction -> rawDir
            is String -> Direction.valueOf(rawDir.uppercase())
            else -> throw IllegalStateException("Not a valid direction value: $rawDir")
        }

        val position = DirectionPositionMapper.getPosition(direction)
        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(position)
        body.positionOnPoint(spawn, position)

        rawLine.setFirstLocalPoint(spawn)
        val endPoint = spawn.add(MAX_LENGTH * ConstVals.PPM, direction)
        rawLine.setSecondLocalPoint(endPoint)

        actualClampEnd.set(rawLine.getSecondLocalPoint())

        spawnProps.forEach { key, value ->
            if (key.toString().contains(ConstKeys.IGNORE)) {
                val id = (value as RectangleMapObject).properties.get(ConstKeys.ID, Int::class.java)
                ignoreIds.add(id)
            } else if (key.toString().contains(ConstKeys.OBSTACLE)) {
                obstacles.add().set((value as RectangleMapObject).rectangle)
            }
        }

        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)

        spawnDelay = spawnProps.get(ConstKeys.DELAY, Float::class)
        spawnCanBeam = spawnProps.getOrDefault("${CAN}_${BEAM}", true, Boolean::class)
        resetBeamState()
    }

    private fun resetBeamState() {
        beamDelay.resetDuration(spawnDelay ?: if (services.gameState.hardMode) BEAM_DELAY_HARD else BEAM_DELAY)

        beamTimer.setToEnd()
        spawnExplosionDelay.setToEnd()
        beamFadeTimer.setToEnd()
        cooldownTimer.setToEnd()
        fadeLength = 0f

        canBeam = spawnCanBeam
        onEndBeam = null
    }

    private fun shouldCullOnLevelReset(): Boolean {
        if (spawnRoom == null || services.levelState.currentRoom?.name != spawnRoom) return true
        resetBeamState()
        return false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        ignoreIds.clear()

        obstacles.clear()

        rawLine.reset()
        actualLine.reset()
        actualClampEnd.setZero()
    }

    fun startBeamDelay(delay: Float) {
        canBeam = true
        beamDelay.resetDuration(delay)
    }

    fun stopBeaming() {
        canBeam = false
        onEndBeam = null
        if (!beaming) return
        beamTimer.setToEnd()
        startFadeAndCooldown()
    }

    override fun onBossDefeated(boss: AbstractBoss) = stopBeaming()

    private fun startFadeAndCooldown() {
        fadeLength = actualLine.getLength()
        beamFadeTimer.reset()
        cooldownTimer.reset()
    }

    override fun isLaserIgnoring(entity: IGameEntity): Boolean {
        if (entity is ReactorMan) return true
        val id = entity.mapObjectId
        return id != null && ignoreIds.contains(id)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        when {
            beaming -> {
                beamTimer.update(delta)
                if (beamTimer.isFinished()) {
                    startFadeAndCooldown()
                    beamDelay.reset()
                    onEndBeam?.invoke()
                    return@UpdatablesComponent
                }

                val targetLen = actualClampEnd.dst(actualLine.getFirstLocalPoint())
                when {
                    actualLine.getLength() < targetLen -> {
                        val growthRate = if (services.gameState.hardMode) BEAM_GROWTH_RATE_HARD else BEAM_GROWTH_RATE
                        val growth = growthRate * delta * ConstVals.PPM

                        if (actualLine.getLength() + growth >= targetLen) actualLine.setSecondLocalPoint(actualClampEnd)
                        else {
                            val nextEndPoint = actualLine.getSecondLocalPoint().add(growth, direction)
                            actualLine.setSecondLocalPoint(nextEndPoint)
                        }
                    }

                    else -> {
                        actualLine.setSecondLocalPoint(actualClampEnd)

                        spawnExplosionDelay.update(delta)
                        if (spawnExplosionDelay.isFinished()) {
                            val spawn = actualLine.getWorldPoints().second

                            val explosion = MegaEntityFactory.fetch(TubeBeamExplosion::class)!!
                            explosion.spawn(
                                props(
                                    ConstKeys.OWNER pairTo this,
                                    ConstKeys.POSITION pairTo spawn
                                )
                            )

                            spawnExplosionDelay.reset()
                        }
                    }
                }
            }

            else -> {
                beamFadeTimer.update(delta)
                cooldownTimer.update(delta)
                if (canBeam && !services.levelState.roomTransition) {
                    beamDelay.update(delta)
                    if (beamDelay.isFinished()) startBeaming()
                }
            }
        }
    })

    private fun isCharging() = canBeam && !beaming && beamDelay.duration - beamDelay.time <= CHARGE_DUR

    private fun isFading() = !beaming && !beamFadeTimer.isFinished()

    private fun isCoolingDown() = !beaming && !cooldownTimer.isFinished()

    private fun snapToNesPixel(length: Float): Float {
        val nesPixel = ConstVals.PPM / NES_PIXELS_PER_TILE
        return MathUtils.round(length / nesPixel) * nesPixel
    }

    private fun placeBeamCell(sprite: GameSprite, distanceToCenter: Float) {
        val center = rawLine.getWorldPoints().first.add(distanceToCenter, direction)
        sprite.setCenter(center)
        sprite.setOriginCenter()
        sprite.rotation = direction.rotation + 90f
    }

    private fun startBeaming() {
        val start = rawLine.getFirstLocalPoint()
        actualLine.setLocalPoints(start, start)

        beamTimer.reset()
        spawnExplosionDelay.setToEnd()

        if (services.gameCamera.overlaps(rawLine.getBoundingRectangle()))
            requestToPlaySound(MaverickSoundAsset.TUBE_BEAM_FIRE_SOUND, false)
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_SIZE * ConstVals.PPM)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameRectangle())
        damagerFixture.attachedToBody = false
        body.addFixture(damagerFixture)
        damagerFixture.drawingColor = Color.RED
        debugShapes.add { damagerFixture }

        val laserFixture = Fixture(body, FixtureType.LASER, rawLine)
        laserFixture.putProperty(ConstKeys.DAMAGER, damagerFixture)
        laserFixture.putProperty(ConstKeys.COLLECTION, contacts)
        laserFixture.attachedToBody = false
        body.addFixture(laserFixture)
        laserFixture.drawingColor = Color.YELLOW
        debugShapes.add { laserFixture }

        val updateDamager = {
            damagerFixture.setActive(beaming)
            val damagerBounds = damagerFixture.rawShape as GameRectangle
            when {
                beaming -> {
                    damagerBounds.setSize(actualLine.getLength(), BEAM_HEIGHT * ConstVals.PPM)
                    val origin = actualLine.getCenter()
                    damagerBounds.setCenter(origin)
                    damagerBounds.rotate(direction.rotation + 90f, origin.x, origin.y)
                }
                else -> damagerBounds.set(-100f * ConstVals.PPM, -100f * ConstVals.PPM, 0f, 0f)
            }
        }

        body.preProcess.put(ConstKeys.DEFAULT) {
            contacts.clear()
            updateDamager()
        }
        body.postProcess.put(ConstKeys.DEFAULT) {
            val (lineStart, lineEnd) = rawLine.getWorldPoints()
            actualLine.setFirstLocalPoint(lineStart)

            obstacles.forEach { obstacle ->
                val count = ShapeUtils.intersectRectangleAndLine(obstacle, rawLine, hitPoints)
                for (i in 0 until count) contacts.add(hitPoints[i], null)
            }

            actualClampEnd.set(if (!contacts.isEmpty) contacts.peek().first else lineEnd)
            updateDamager()
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body, doUpdate = { true })
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_ROOM pairTo getStandardEventCullingLogic(
                this,
                objectSetOf(EventType.END_ROOM_TRANS, EventType.LEVEL_RESET),
                predicate@{ event ->
                    if (event.key == EventType.LEVEL_RESET) return@predicate shouldCullOnLevelReset()
                    val room = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)!!.name
                    return@predicate spawnRoom != null && room != spawnRoom
                }
            )
        )
    )

    private fun defineDrawableComponents() {
        val sprites = OrderedMap<Any, GameSprite>()
        val animators = OrderedMap<Any, IAnimator>()
        val updaters = ObjectMap<Any, UpdateFunction<GameSprite>>()

        val tile = ConstVals.PPM.toFloat()

        val beamCellCount = MAX_LENGTH.toInt()
        for (i in 0 until beamCellCount) {
            val key = "${BEAM}_$i"
            val cellRegionKey = if (i == 0) BEAM_START else BEAM_MID
            val fadeRegionKey = if (i == 0) BEAM_FADE_START else BEAM_FADE

            val priority = if (i == 0) BEAM_START_PRIORITY else BEAM_MID_PRIORITY
            val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, priority), hidden = true)
            sprite.setSize(tile)
            sprites.put(key, sprite)

            updaters.put(key) { _, _ ->
                val cellStart = i * tile
                sprite.hidden = when {
                    beaming -> i > 0 && cellStart >= snapToNesPixel(actualLine.getLength())
                    isFading() -> cellStart >= snapToNesPixel(fadeLength)
                    else -> true
                }
                placeBeamCell(sprite, cellStart + tile / 2f)
            }

            val cellAnims = objectMapOf<String, IAnimation>(
                cellRegionKey pairTo Animation(regions[cellRegionKey], 1, 4, CELL_DUR, true),
                fadeRegionKey pairTo Animation(regions[fadeRegionKey], 1, 3, CELL_DUR, false)
            )
            val cellKeySupplier: (String?) -> String? = key@{
                return@key when {
                    beaming -> cellRegionKey
                    isFading() -> fadeRegionKey
                    else -> null
                }
            }
            animators.put(key, Animator(cellKeySupplier, cellAnims))
        }

        val beamEnd = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, BEAM_END_PRIORITY), hidden = true)
        beamEnd.setSize(tile)
        sprites.put(BEAM_END, beamEnd)
        updaters.put(BEAM_END) { _, _ ->
            beamEnd.hidden = !beaming
            val length = snapToNesPixel(actualLine.getLength())
            placeBeamCell(beamEnd, max(length, tile) - tile / 2f)
        }
        val beamEndAnims = objectMapOf<String, IAnimation>(
            BEAM_END pairTo Animation(regions[BEAM_END], 1, 4, CELL_DUR, true)
        )
        val beamEndKeySupplier: (String?) -> String? = key@{
            return@key if (beaming) BEAM_END else null
        }
        animators.put(BEAM_END, Animator(beamEndKeySupplier, beamEndAnims))

        val sparks = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, BEAM_START_PRIORITY), hidden = true)
        sparks.setSize(tile)
        sprites.put(CHARGE_SPARKS, sparks)
        updaters.put(CHARGE_SPARKS) { _, _ ->
            sparks.hidden = !isCharging()
            placeBeamCell(sparks, tile / 2f)
        }
        val sparksAnims = objectMapOf<String, IAnimation>(
            CHARGE_SPARKS pairTo Animation(regions[CHARGE_SPARKS], 1, 16, CELL_DUR, false)
        )
        val sparksKeySupplier: (String?) -> String? = key@{
            return@key if (isCharging()) CHARGE_SPARKS else null
        }
        animators.put(CHARGE_SPARKS, Animator(sparksKeySupplier, sparksAnims))

        val beamer = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, BEAMER_PRIORITY))
        sprites.put(ConstKeys.BEAMER, beamer)
        updaters.put(ConstKeys.BEAMER) { _, _ ->
            beamer.setBounds(body.getBounds())
            beamer.setOriginCenter()
            beamer.rotation = direction.rotation + 90f
        }

        val beamerAnims = objectMapOf<String, IAnimation>(
            BEAMER_IDLE pairTo Animation(regions[BEAMER_IDLE], 1, 4, IDLE_CELL_DUR, true),
            BEAMER_CHARGE pairTo Animation(regions[BEAMER_CHARGE], 1, 16, CELL_DUR, false),
            BEAMER_FIRE pairTo Animation(regions[BEAMER_FIRE], 1, 4, CELL_DUR, true),
            BEAMER_COOLDOWN pairTo Animation(regions[BEAMER_COOLDOWN], 1, 6, CELL_DUR, false)
        )
        val beamerKeySupplier: (String?) -> String? = key@{
            return@key when {
                beaming -> BEAMER_FIRE
                isCharging() -> BEAMER_CHARGE
                isCoolingDown() -> BEAMER_COOLDOWN
                else -> BEAMER_IDLE
            }
        }
        val beamerAnimator = Animator(beamerKeySupplier, beamerAnims)
        animators.put(ConstKeys.BEAMER, beamerAnimator)

        addComponent(SpritesComponent(sprites, updaters))
        addComponent(AnimationsComponent(animators, sprites))
    }

    override fun getType() = EntityType.HAZARD
}
