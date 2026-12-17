package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.toGameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.RainDrop.RainDropType
import com.megaman.maverick.game.entities.decorations.Splash.SplashType
import com.megaman.maverick.game.entities.state.inPlay
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.world.body.*

class RainDrop(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IEventListener {

    companion object {
        const val TAG = "RainDrop"
        private const val SPLASH_DUR = 0.3f
        private const val DEFAULT_DEATH_Y_OFFSET = -20f
        private val regions = ObjectMap<String, TextureRegion>()
    }

    internal enum class RainDropType { BLUE, PURPLE }

    override val eventKeyMask = objectSetOf<Any>(
        EventType.LEVEL_RESET, EventType.GATE_INIT_OPENING, EventType.BEGIN_ROOM_TRANS
    )

    private lateinit var type: RainDropType

    private val ignoreIds = ObjectSet<Int>()

    private val splashTimer = Timer(SPLASH_DUR)
    private var splashed = false

    private var deathY = 0f

    private var destroyOnRoomChange = false

    private var prewarmed = false
    private val prewarmPath = GameRectangle()
    private val blockBounds = GameRectangle()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.DECORATIONS_1.source)
            RainDropType.entries.forEach { type ->
                val key = type.name.lowercase()
                regions.put(key, atlas.findRegion("$TAG/$key"))
            }
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = when {
            spawnProps.containsKey(ConstKeys.BOUNDS) ->
                spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
            else -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        }
        body.setCenter(spawn)

        if (spawnProps.containsKey(ConstKeys.IGNORE)) {
            val ignoreIds = spawnProps.get(ConstKeys.IGNORE) as ObjectSet<Int>
            this.ignoreIds.addAll(ignoreIds)
        }

        val type= spawnProps.get(ConstKeys.TYPE)
        this.type = if (type is String) RainDropType.valueOf(type.uppercase()) else type as RainDropType

        val trajectory = when {
            spawnProps.containsKey(ConstKeys.TRAJECTORY) -> spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!
            else -> {
                val velX = spawnProps.getOrDefault("${ConstKeys.VELOCITY}_${ConstKeys.X}", 0f, Float::class)
                val velY = spawnProps.getOrDefault("${ConstKeys.VELOCITY}_${ConstKeys.Y}", 0f, Float::class)
                GameObjectPools.fetch(Vector2::class).set(velX, velY).scl(ConstVals.PPM.toFloat())
            }
        }
        body.physics.velocity.set(trajectory)

        body.physics.gravityOn = true

        splashTimer.setToEnd()
        splashed = false

        deathY = spawnProps.getOrDefault(
            "${ConstKeys.DEATH}_${ConstKeys.Y}",
            body.getY() + DEFAULT_DEATH_Y_OFFSET * ConstVals.PPM,
            Float::class
        )

        services.events.addListener(this)

        destroyOnRoomChange = spawnProps.getOrDefault(
            "${ConstKeys.DESTROY}_${ConstKeys.ON}_${ConstKeys.ROOM}_${ConstKeys.CHANGE}",
            false,
            Boolean::class
        )

        val age = spawnProps.getOrDefault(ConstKeys.AGE, 0f, Float::class)
        prewarmed = age > 0f
        if (prewarmed) moveByAge(age)
    }

    /**
     * Moves a prewarmed drop along its straight path for [age] seconds, and destroys it with no splash when it is
     * below its death y, outside the current room, or when a block on its path would have stopped it.
     */
    private fun moveByAge(age: Float) {
        val startX = body.getX()
        val startY = body.getY()
        body.translate(body.physics.velocity.x * age, body.physics.velocity.y * age)
        prewarmPath.set(
            minOf(startX, body.getX()),
            minOf(startY, body.getY()),
            body.getWidth() + kotlin.math.abs(body.getX() - startX),
            body.getHeight() + kotlin.math.abs(body.getY() - startY)
        )

        val center = body.getCenter()
        if (body.getY() <= deathY ||
            services.levelState.isOutsideCurrentRoom(center.x, center.y) ||
            pathCrossesBlock()
        ) destroy()
    }

    private fun pathCrossesBlock(): Boolean {
        val blocks = MegaGameEntities.getOfType(EntityType.BLOCK).orderedItems()
        for (index in 0 until blocks.size) {
            val block = blocks[index] as? Block ?: continue
            if (!stopsThisDrop(block)) continue
            if (block.blockFixture.getShape().getBoundingRectangle(blockBounds).overlaps(prewarmPath)) return true
        }
        return false
    }

    private fun stopsThisDrop(block: Block): Boolean {
        if (!block.blockFixture.isActive() || block.blockFixture.hasFixtureLabel(FixtureLabel.NO_BODY_TOUCHIE))
            return false
        val id = block.mapObjectId
        return id == null || !ignoreIds.contains(id)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        ignoreIds.clear()

        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        if (event.key.equalsAny(EventType.LEVEL_RESET, EventType.GATE_INIT_OPENING)) destroy()
        if (destroyOnRoomChange && event.key == EventType.BEGIN_ROOM_TRANS) destroy()
    }

    private fun splash() {
        GameLogger.debug(TAG, "splash()")

        destroy()

        val splashType = when (type) {
            RainDropType.BLUE -> SplashType.BLUE_RAIN
            RainDropType.PURPLE -> SplashType.PURPLE_RAIN
        }

        val splash = MegaEntityFactory.fetch(Splash::class)!!
        splash.spawn(
            props(
                ConstKeys.SOUND pairTo false,
                ConstKeys.TYPE pairTo splashType,
                ConstKeys.POSITION pairTo body.getPositionPoint(Position.BOTTOM_CENTER)
            )
        )
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({
        if (body.getBounds().getY() <= deathY) {
            GameLogger.debug(TAG, "update(): destroy: body below death y")
            destroy()
        }
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(0.1f * ConstVals.PPM, 0.5f * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle(body))
        bodyFixture.setReceiver(Receivers.HIT_BY_BLOCK, ProcessState.BEGIN) { block, _ ->
            val id = block.mapObjectId
            if (id != null && ignoreIds.contains(id)) return@setReceiver
            if (prewarmed && block.spawnOrder > spawnOrder && embeddedIn(block)) destroy() else splash()
        }
        bodyFixture.setReceiver(Receivers.HIT_BY_BODY) receiver@{ it, state ->
            val mapObjId = it.mapObjectId
            if (state == ProcessState.BEGIN &&
                (mapObjId == null || !ignoreIds.contains(mapObjId)) &&
                it.inPlay &&
                !it.isAny(RainFall::class, RainDrop::class)
            ) splash()
        }
        body.addFixture(bodyFixture)

        return BodyComponentCreator.create(this, body)
    }

    /**
     * A prewarmed drop inside a block that spawned after it would have splashed on it earlier. A block that was live
     * at the drop's spawn is covered by the path check, so its contacts always splash.
     */
    private fun embeddedIn(block: Block) =
        body.getMaxY() < block.blockFixture.getShape().getBoundingRectangle(blockBounds).getMaxY()

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.FOREGROUND, 1))
        sprite.setSize(ConstVals.PPM.toFloat())
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            val region = regions[type.name.lowercase()]
            sprite.setRegion(region)

            val position = Position.BOTTOM_CENTER
            sprite.setPosition(body.getPositionPoint(position), position)

            sprite.setOriginCenter()
            sprite.rotation = body.physics.velocity.angleDeg() + 90f
        }
        return component
    }

    override fun getType() = EntityType.DECORATION
}

class RainFall(services: MegaServices) : MegaGameEntity(services), ICullableEntity {

    companion object {
        const val TAG = "RainFall"

        private const val VELOCITY = 16f

        private const val DEFAULT_ANGLE = 180f

        private const val MAX_DELAY_DUR = 0.1f
        private const val MIN_DELAY_DUR = 0.025f

        private const val MAX_RAIN_DROPS = 30

        private const val SPAWN_AREA_BUFFER_WIDTH = 5f
        private const val SPAWN_AREA_BUFFER_HEIGHT = 25f

        private const val PREWARM_AGES_CAPACITY = 64
    }

    private lateinit var rainDropType: RainDropType

    private val rainSpawners = Array<GameRectangle>()
    private val rainSpawnArea = GameRectangle().setSize(
        (ConstVals.VIEW_WIDTH + SPAWN_AREA_BUFFER_WIDTH) * ConstVals.PPM,
        (ConstVals.VIEW_HEIGHT + SPAWN_AREA_BUFFER_HEIGHT) * ConstVals.PPM
    )
    private lateinit var rainSpawnDelay: Timer

    private val rainFallBounds = GameRectangle()
    private var rainFallAngle = DEFAULT_ANGLE

    private val ignoreHitIds = ObjectSet<Int>()

    private var deathY = 0f

    private val prewarmAges = FloatArray(PREWARM_AGES_CAPACITY)
    private var prewarmed = false

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineCullablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        rainDropType = RainDropType.valueOf(
            spawnProps.getOrDefault(ConstKeys.TYPE, RainDropType.BLUE.name, String::class).uppercase()
        )

        spawnProps.forEach { key, value ->
            if (key.toString().contains(ConstKeys.SPAWN) && value is RectangleMapObject) {
                val rainSpawner = value.rectangle.toGameRectangle(GameRectangle())
                GameLogger.debug(TAG, "onSpawn(): adding rain spawner $rainSpawner")
                rainSpawners.add(rainSpawner)
            } else if (key.toString().contains(ConstKeys.IGNORE) && value is RectangleMapObject) {
                val id = value.properties.get(ConstKeys.ID, Int::class.java)
                ignoreHitIds.add(id)
            }
        }

        rainFallAngle = spawnProps.getOrDefault(ConstKeys.ANGLE, DEFAULT_ANGLE, Float::class)

        rainSpawnDelay = Timer(services.random.nextFloat(MIN_DELAY_DUR, MAX_DELAY_DUR))

        rainFallBounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        deathY = spawnProps.getOrDefault("${ConstKeys.DEATH}_${ConstKeys.Y}", rainFallBounds.getY(), Float::class)
        prewarmed = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        ignoreHitIds.clear()
        rainSpawners.clear()
    }

    private fun spawnRainDrops() {
        GameLogger.debug(TAG, "spawnRainDrops()")

        rainSpawnArea.setCenter(targetPlayer.body.getCenter())

        rainSpawners.forEach { rainSpawner ->
            if (!rainSpawner.overlaps(rainSpawnArea)) return@forEach
            spawnRainDrop(rainSpawner = rainSpawner, age = 0f)
        }
    }

    private fun spawnRainDrop(rainSpawner: GameRectangle, age: Float) {
        val spawn = GameObjectPools.fetch(Vector2::class)
            .setX(services.random.nextFloat(rainSpawner.getX(), rainSpawner.getMaxX()))
            .setY(rainSpawner.getPositionPoint(Position.TOP_CENTER).y)

        val rainDrop = MegaEntityFactory.fetch(RainDrop::class)!!
        rainDrop.spawn(
            props(
                ConstKeys.AGE pairTo age,
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.TYPE pairTo rainDropType,
                ConstKeys.IGNORE pairTo ignoreHitIds,
                ConstKeys.TRAJECTORY pairTo trajectory(),
                "${ConstKeys.DEATH}_${ConstKeys.Y}" pairTo deathY,
            )
        )
    }

    private fun trajectory() = GameObjectPools.fetch(Vector2::class)
        .set(0f, VELOCITY * ConstVals.PPM)
        .rotateDeg(rainFallAngle)

    /**
     * Centers the area on the player clamped into the current room: on a room transition the emitter spawns while the
     * player is still in the doorway of the previous room.
     */
    private fun prewarm() {
        val center = targetPlayer.body.getCenter()
        val room = services.levelState.currentRoom?.rectangle
        if (room != null) center.set(
            MathUtils.clamp(center.x, room.x, room.x + room.width),
            MathUtils.clamp(center.y, room.y, room.y + room.height)
        )
        rainSpawnArea.setCenter(center)

        var spawnersInArea = 0
        for (index in 0 until rainSpawners.size) if (rainSpawners[index].overlaps(rainSpawnArea)) spawnersInArea++

        val budget = prewarmBudget(
            cap = MAX_RAIN_DROPS,
            live = MegaGameEntities.getOfTag(RainDrop.TAG).size,
            activeEmitters = spawnersInArea
        )
        val fallSpeed = kotlin.math.abs(trajectory().y)
        for (index in 0 until rainSpawners.size) {
            val rainSpawner = rainSpawners[index]
            if (!rainSpawner.overlaps(rainSpawnArea)) continue

            val fillTime = (rainSpawner.getMaxY() - deathY) / fallSpeed
            val count = prewarmAges(
                fillTime = fillTime,
                budget = budget,
                minDelay = MIN_DELAY_DUR,
                maxDelay = MAX_DELAY_DUR,
                random = services.random,
                out = prewarmAges
            )
            for (ageIndex in 0 until count) spawnRainDrop(rainSpawner = rainSpawner, age = prewarmAges[ageIndex])
        }
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (!prewarmed) {
            prewarmed = true
            prewarm()
            return@UpdatablesComponent
        }

        val canSpawn = MegaGameEntities.getOfTag(RainDrop.TAG).size < MAX_RAIN_DROPS

        rainSpawnDelay.update(delta)
        if (canSpawn && rainSpawnDelay.isFinished()) {
            spawnRainDrops()

            val duration = services.random.nextFloat(MIN_DELAY_DUR, MAX_DELAY_DUR)
            rainSpawnDelay.resetDuration(duration)
        }
    })

    private fun defineCullablesComponent(): CullablesComponent {
        val cullOutOfBounds = getGameCameraCullingLogic(services.gameCamera, { rainFallBounds })
        return CullablesComponent(objectMapOf(ConstKeys.CULL_OUT_OF_BOUNDS pairTo cullOutOfBounds))
    }

    override fun getType() = EntityType.DECORATION
}


