package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.extensions.overlaps
import com.megaman.maverick.game.utils.extensions.toGameRectangle

class Snowfall(services: MegaServices) : MegaGameEntity(services) {

    companion object {
        const val TAG = "Snowfall"

        private const val MIN_SPAWN_DELAY = 0.5f
        private const val MAX_SPAWN_DELAY = 0.75f

        private const val MIN_FREQUENCY = 0.05f
        private const val MAX_FREQUENCY = 0.15f

        private const val MIN_AMPLITUDE = 0.25f
        private const val MAX_AMPLITUDE = 0.5f

        private const val ABS_DRIFT = 0.1f

        private const val MIN_FALL_SPEED = 3f
        private const val MAX_FALL_SPEED = 4f

        private const val BACKGROUND_SCALAR = 0.5f
        private const val TRIGGER_BOUNDS_SCALAR = 3f

        private const val PREWARM_AGES_CAPACITY = 64
    }

    private val bounds = GameRectangle()
    private val trigger = GameRectangle()

    private val spawnDelay = Timer()
    private val prewarmAges = FloatArray(PREWARM_AGES_CAPACITY)

    private lateinit var spawnRoom: String

    private var background = false
    private var left = false
    private var prewarmed = false

    private var minY = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)

        val triggerWidth = bounds.getWidth() * TRIGGER_BOUNDS_SCALAR
        val triggerHeight = bounds.getHeight() * TRIGGER_BOUNDS_SCALAR
        trigger.setSize(triggerWidth, triggerHeight).setTopCenterToPoint(bounds.getPositionPoint(Position.TOP_CENTER))

        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!
        left = spawnProps.getOrDefault(ConstKeys.LEFT, true, Boolean::class)
        minY = spawnProps
            .get("${ConstKeys.MIN}_${ConstKeys.Y}", RectangleMapObject::class)!!
            .rectangle.toGameRectangle().getY()
        background = spawnProps.getOrDefault(ConstKeys.BACKGROUND, false, Boolean::class)

        resetSpawnDelay()
        prewarmed = false

        spawnProps.forEach { key, value ->
            if (key.toString().contains(ConstKeys.INIT)) {
                val spawn = (value as RectangleMapObject).rectangle.getCenter()
                spawnSnow(spawn)
            }
        }
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (!isActive()) return@UpdatablesComponent

        if (!prewarmed) {
            prewarmed = true
            prewarm()
        }

        spawnDelay.update(delta)
        if (spawnDelay.isFinished()) {
            spawnSnow()
            resetSpawnDelay()
        }
    })

    private fun isActive() =
        services.levelState.currentRoom?.name == spawnRoom && services.gameCamera.overlaps(trigger)

    private fun prewarm() {
        var slowestSpeed = MIN_FALL_SPEED * ConstVals.PPM
        if (background) slowestSpeed *= BACKGROUND_SCALAR
        val fillTime = (bounds.getMaxY() - minY) / slowestSpeed

        val budget = prewarmBudget(
            cap = Snow.MAX_SPAWNED_ALLOWED,
            live = MegaGameEntities.getOfTag(Snow.TAG).size,
            activeEmitters = countActiveSnowfalls()
        )
        val count = prewarmAges(
            fillTime = fillTime,
            budget = budget,
            minDelay = MIN_SPAWN_DELAY,
            maxDelay = MAX_SPAWN_DELAY,
            random = services.random,
            out = prewarmAges
        )
        for (index in 0 until count) spawnSnow(age = prewarmAges[index])
    }

    private fun countActiveSnowfalls(): Int {
        var count = 0
        val snowfalls = MegaGameEntities.getOfTag(TAG).orderedItems()
        for (index in 0 until snowfalls.size) {
            val snowfall = snowfalls[index]
            if (snowfall is Snowfall && snowfall.isActive()) count++
        }
        return count
    }

    private fun spawnSnow(position: Vector2? = null, age: Float = 0f) {
        val spawnPos = position ?: GameObjectPools.fetch(Vector2::class).set(
            services.random.nextFloat(bounds.getX(), bounds.getMaxX()),
            bounds.getMaxY()
        )

        var speed = services.random.nextFloat(-MIN_FALL_SPEED, -MAX_FALL_SPEED) * ConstVals.PPM
        if (background) speed *= BACKGROUND_SCALAR

        var drift = services.random.nextFloat(0f, ABS_DRIFT) * ConstVals.PPM
        if (left) drift *= -1f
        if (background) drift *= BACKGROUND_SCALAR

        var minFreq = MIN_FREQUENCY * ConstVals.PPM
        if (background) minFreq *= BACKGROUND_SCALAR

        var maxFreq = MAX_FREQUENCY * ConstVals.PPM
        if (background) maxFreq *= BACKGROUND_SCALAR

        var minAmpl = MIN_AMPLITUDE * ConstVals.PPM
        if (background) minAmpl *= BACKGROUND_SCALAR

        var maxAmpl = MAX_AMPLITUDE * ConstVals.PPM
        if (background) maxAmpl *= BACKGROUND_SCALAR

        val snow = MegaEntityFactory.fetch(Snow::class)!!
        snow.spawn(
            props(
                ConstKeys.SPEED pairTo speed,
                ConstKeys.DRIFT pairTo drift,
                ConstKeys.AGE pairTo age,
                ConstKeys.POSITION pairTo spawnPos,
                ConstKeys.BACKGROUND pairTo background,
                "${ConstKeys.MIN}_${ConstKeys.Y}" pairTo minY,
                "${ConstKeys.MIN}_${ConstKeys.FREQUENCY}" pairTo minFreq,
                "${ConstKeys.MAX}_${ConstKeys.FREQUENCY}" pairTo maxFreq,
                "${ConstKeys.MIN}_${ConstKeys.AMPLITUDE}" pairTo minAmpl,
                "${ConstKeys.MAX}_${ConstKeys.AMPLITUDE}" pairTo maxAmpl,
            )
        )
    }

    private fun resetSpawnDelay() {
        val random = services.random.nextFloat(MIN_SPAWN_DELAY, MAX_SPAWN_DELAY)
        spawnDelay.resetDuration(random)
    }

    override fun getType() = EntityType.DECORATION
}
