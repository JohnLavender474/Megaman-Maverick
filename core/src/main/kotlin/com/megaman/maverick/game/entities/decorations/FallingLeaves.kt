package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.toGameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.utils.misc.CullBoundsType

class FallingLeaves(services: MegaServices) : MegaGameEntity(services), ICullableEntity {

    companion object {
        const val TAG = "FallingLeaves"

        private const val MIN_SPAWN_DELAY = 0.75f
        private const val MAX_SPAWN_DELAY = 1.5f

        private const val CAM_SCAN_BUFFER_X = 5f

        private const val PREWARM_AGES_CAPACITY = 16
    }

    private val bounds = GameRectangle()
    private var spawnRoom: String? = null
    private val spawnTimer = Timer()
    private val prewarmAges = FloatArray(PREWARM_AGES_CAPACITY)
    private var prewarmed = false
    private val otherBounds = GameRectangle()
    private val cullOnBody = getGameCameraCullingLogic(services.gameCamera, { bounds })
    private val cullOnOther = getGameCameraCullingLogic(services.gameCamera, { otherBounds })

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        addComponent(CullablesComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        this.bounds.set(bounds)

        val time = services.random.nextFloat(MIN_SPAWN_DELAY, MAX_SPAWN_DELAY)
        spawnTimer.resetDuration(time)

        val cullBoundsType = when {
            spawnProps.containsKey(ConstKeys.KEY) -> {
                val key = spawnProps.get(ConstKeys.KEY, String::class)
                try {
                    CullBoundsType.valueOf(key!!.uppercase())
                } catch (e: Exception) {
                    throw Exception("Exception in tag=$TAG mapObjectId=$mapObjectId key=$key", e)
                }
            }
            else -> CullBoundsType.BODY
        }
        when (cullBoundsType) {
            CullBoundsType.BODY -> {
                cullOnBody.reset()
                putCullable(ConstKeys.CULL_OUT_OF_BOUNDS, cullOnBody)
            }
            CullBoundsType.OTHER -> {
                spawnProps.get(ConstKeys.OTHER, RectangleMapObject::class)!!.rectangle.toGameRectangle(otherBounds)
                cullOnOther.reset()
                putCullable(ConstKeys.CULL_OUT_OF_BOUNDS, cullOnOther)
            }
        }

        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)
        prewarmed = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun spawnLeaf(age: Float) {
        val x = services.random.nextFloat(bounds.getX(), bounds.getMaxX())
        val y = bounds.getMaxY()

        val leaf = MegaEntityFactory.fetch(FallingLeaf::class)!!
        leaf.spawn(props(ConstKeys.X pairTo x, ConstKeys.Y pairTo y, ConstKeys.AGE pairTo age))

        GameLogger.debug(TAG, "spawnLeaf(): x=$x, y=$y, age=$age")
    }

    private fun prewarm() {
        val budget = prewarmBudget(
            cap = FallingLeaf.maxAllowedSpawned(services),
            live = MegaGameEntities.getOfTag(FallingLeaf.TAG).size,
            activeEmitters = countActiveFallingLeaves()
        )
        val count = prewarmAges(
            fillTime = FallingLeaf.LIFETIME,
            budget = budget,
            minDelay = MIN_SPAWN_DELAY,
            maxDelay = MAX_SPAWN_DELAY,
            random = services.random,
            out = prewarmAges
        )
        for (index in 0 until count) spawnLeaf(age = prewarmAges[index])
    }

    private fun countActiveFallingLeaves(): Int {
        var count = 0
        val emitters = MegaGameEntities.getOfTag(TAG).orderedItems()
        for (index in 0 until emitters.size) {
            val emitter = emitters[index]
            if (emitter is FallingLeaves && emitter.isActive()) count++
        }
        return count
    }

    private fun isActive() =
        shouldSpawnLeaf() && (spawnRoom == null || services.levelState.currentRoom?.name == spawnRoom)

    private fun shouldSpawnLeaf(): Boolean {
        val minX = bounds.getX() - CAM_SCAN_BUFFER_X * ConstVals.PPM
        val maxX = bounds.getMaxX() + CAM_SCAN_BUFFER_X * ConstVals.PPM

        val camBounds = services.gameCamera.getRotatedBounds()

        return (minX >= camBounds.getX() && minX <= camBounds.getMaxX()) ||
            (maxX >= camBounds.getX() && maxX <= camBounds.getMaxX()) ||
            (camBounds.getX() >= minX && camBounds.getMaxX() <= maxX)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        spawnTimer.update(delta)
        if (!isActive()) return@UpdatablesComponent

        if (!prewarmed) {
            prewarmed = true
            prewarm()
        }

        if (spawnTimer.isFinished()) {
            spawnLeaf(age = 0f)

            val duration = services.random.nextFloat(MIN_SPAWN_DELAY, MAX_SPAWN_DELAY)
            spawnTimer.resetDuration(duration)
        }
    })

    override fun getType() = EntityType.DECORATION
}
