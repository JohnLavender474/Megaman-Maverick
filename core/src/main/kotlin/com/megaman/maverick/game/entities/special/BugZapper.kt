package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.decorations.PUMPWORKS_WHEEL_PRIORITY
import com.megaman.maverick.game.entities.enemies.Mosquito
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getRoomListCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getRotatedBounds

/**
 * A light strip on a wall that zaps the mosquitoes of its own swarm. Its map object is the rect of its art: 2x1 tiles
 * for a lying strip, 1x2 for an upright one. `count` is the size of the swarm.
 *
 * `spawn_room` lists each room from which the light shows, so that it does not pop in after a pan. The swarm lives
 * only while the player is in the room that holds the light, and is whole again at each entry.
 */
class BugZapper(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IAnimatedEntity, IAudioEntity,
    ICullableEntity, IEventListener {

    companion object {
        const val TAG = "BugZapper"
        const val DEFAULT_COUNT = 4
        const val FIRST_ZAP_MIN_GAP = 2.5f
        const val FIRST_ZAP_MAX_GAP = 4.5f
        const val ZAP_MIN_GAP = 3.5f
        const val ZAP_MAX_GAP = 7f
        const val RETURN_MIN_DELAY = 6f
        const val RETURN_MAX_DELAY = 9f
        private const val LYING = "lying"
        private const val LYING_ZAP = "lying_zap"
        private const val UPRIGHT = "upright"
        private const val UPRIGHT_ZAP = "upright_zap"
        private const val ZAP_FRAMES = 3
        private const val ZAP_FRAME_TIME = 0.1f
        private const val LONG_SIDE = 2f * ConstVals.PPM
        private const val SHORT_SIDE = 1f * ConstVals.PPM
        private const val SWARM_SIDE_REACH = 0.6f
        private const val SWARM_HEIGHT_REACH = 1.05f
        private const val SWARM_DROP = 0.35f
        private const val TUBE_REACH = 0.6f
        private const val RETURN_BLINK_TIME = 0.5f
        private val REGION_NAMES = gdxArrayOf(LYING, LYING_ZAP, UPRIGHT, UPRIGHT_ZAP)
        private val regions = ObjectMap<String, TextureRegion>()
    }

    override val eventKeyMask = objectSetOf<Any>(EventType.BEGIN_ROOM_TRANS, EventType.SET_TO_ROOM_NO_TRANS)

    private val bounds = GameRectangle()
    private val center = Vector2()
    private val rooms = ObjectSet<String>()
    private val mosquitoes = Array<Mosquito>()
    private val zapClock = ZapClock(
        firstMin = FIRST_ZAP_MIN_GAP,
        firstMax = FIRST_ZAP_MAX_GAP,
        min = ZAP_MIN_GAP,
        max = ZAP_MAX_GAP
    )
    private val returns = MosquitoReturns(
        minDelay = RETURN_MIN_DELAY,
        maxDelay = RETURN_MAX_DELAY
    )
    private val flashTimer = Timer(ZAP_FRAMES * ZAP_FRAME_TIME)
    private var lured: Mosquito? = null
    private var upright = false
    private var count = DEFAULT_COUNT

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) REGION_NAMES.forEach { name ->
            val region = services.assets.getTextureRegion(
                atlas = TextureAsset.PUMPWORKS.source,
                region = "$TAG/$name"
            )
            regions.put(name, region)
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addComponent(UpdatablesComponent(::update))
        addComponent(
            CullablesComponent(
                objectMapOf(
                    ConstKeys.CULL_EVENTS pairTo getRoomListCullingLogic(
                        entity = this,
                        rooms = rooms
                    )
                )
            )
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val roomNames = spawnProps.get(SpawnType.SPAWN_ROOM, String::class) ?: throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has no ${SpawnType.SPAWN_ROOM}. Set ${ConstKeys.SPAWN_TYPE}=" +
                "${SpawnType.SPAWN_ROOM} and list in ${SpawnType.SPAWN_ROOM} the rooms from which the light shows, " +
                "separated by commas."
        )
        rooms.clear()
        roomNames.split(",").forEach { room -> if (room.isNotBlank()) rooms.add(room.trim()) }

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        bounds.getCenter(center)
        upright = readUpright()

        count = spawnProps.getOrDefault(ConstKeys.COUNT, DEFAULT_COUNT, Int::class)
        if (count < 1) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.COUNT}=$count. Set it to 1 or more."
        )

        defaultSprite.setBounds(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight())
        flashTimer.setToEnd()
        services.events.addListener(this)
        services.levelState.currentRoom?.let { room -> enterRoom(room) }
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
        removeSwarm()
    }

    override fun onEvent(event: Event) {
        event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)?.let { room -> enterRoom(room) }
    }

    /** Called by each mosquito as it is destroyed, whatever the reason. */
    fun onMosquitoGone(mosquito: Mosquito) {
        mosquitoes.removeValue(mosquito, true)
        if (lured === mosquito) lured = null
    }

    private fun readUpright(): Boolean {
        val width = bounds.getWidth()
        val height = bounds.getHeight()
        return when {
            width == LONG_SIDE && height == SHORT_SIDE -> false
            width == SHORT_SIDE && height == LONG_SIDE -> true
            else -> throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) is ${width}x$height. Make it ${LONG_SIDE.toInt()}x${SHORT_SIDE.toInt()} for " +
                    "a lying light or ${SHORT_SIDE.toInt()}x${LONG_SIDE.toInt()} for an upright one."
            )
        }
    }

    private fun enterRoom(room: RectangleMapObject) {
        removeSwarm()
        if (!room.rectangle.contains(center)) return
        zapClock.reset(services.random)
        for (i in 0 until count) spawnMosquito(blinkTime = 0f)
    }

    private fun removeSwarm() {
        for (i in 0 until mosquitoes.size) mosquitoes[i].destroy()
        mosquitoes.clear()
        returns.clear()
        lured = null
    }

    private fun spawnMosquito(blinkTime: Float) {
        val swarmCenter = GameObjectPools.fetch(Vector2::class)
            .set(center)
            .sub(0f, SWARM_DROP * ConstVals.PPM)
        val reach = GameObjectPools.fetch(Vector2::class).set(
            bounds.getWidth() / 2f + SWARM_SIDE_REACH * ConstVals.PPM,
            SWARM_HEIGHT_REACH * ConstVals.PPM
        )
        val mosquito = MegaEntityFactory.fetch(Mosquito::class)!!
        val spawned = mosquito.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.CENTER pairTo swarmCenter,
                ConstKeys.RADIUS pairTo reach,
                ConstKeys.SPAWN_BLINK pairTo blinkTime
            )
        )
        if (spawned) mosquitoes.add(mosquito)
    }

    private fun update(delta: Float) {
        flashTimer.update(delta)

        val returning = returns.update(delta)
        for (i in 0 until returning) spawnMosquito(blinkTime = RETURN_BLINK_TIME)

        val target = lured
        if (target != null) {
            if (target.isInTube()) zap(target)
            return
        }

        if (services.levelState.roomTransition || !isOnScreen()) return
        val zapIsDue = zapClock.update(
            delta = delta,
            random = services.random
        )
        if (zapIsDue) lureOne()
    }

    private fun isOnScreen() = services.gameCamera.getRotatedBounds().overlaps(bounds)

    private fun lureOne() {
        if (mosquitoes.isEmpty) return
        val first = services.random.nextInt(0, mosquitoes.size - 1)
        for (i in 0 until mosquitoes.size) {
            val mosquito = mosquitoes[(first + i) % mosquitoes.size]
            if (!mosquito.isFlying) continue
            val along = services.random.nextFloat(-TUBE_REACH, TUBE_REACH) * ConstVals.PPM
            val point = GameObjectPools.fetch(Vector2::class).set(center)
            if (upright) point.y += along else point.x += along
            mosquito.lure(point)
            lured = mosquito
            return
        }
    }

    private fun zap(mosquito: Mosquito) {
        GameLogger.debug(TAG, "zap(): mosquito=$mosquito")
        lured = null
        mosquito.zap()
        returns.addZapped(services.random)
        flashTimer.reset()
        if (isOnScreen()) requestToPlaySound(SoundAsset.BUG_ZAP_SOUND, false)
    }

    private fun defineSpritesComponent() = SpritesComponent(
        GameSprite(
            DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = PUMPWORKS_WHEEL_PRIORITY
            )
        )
    )

    private fun defineAnimationsComponent() = AnimationsComponent(
        entity = this,
        animator = AnimatorBuilder()
            .setKeySupplier {
                when {
                    flashTimer.isFinished() -> if (upright) UPRIGHT else LYING
                    upright -> UPRIGHT_ZAP
                    else -> LYING_ZAP
                }
            }
            .addAnimation(
                key = LYING,
                animation = Animation(regions[LYING])
            )
            .addAnimation(
                key = LYING_ZAP,
                animation = zapAnimation(LYING_ZAP)
            )
            .addAnimation(
                key = UPRIGHT,
                animation = Animation(regions[UPRIGHT])
            )
            .addAnimation(
                key = UPRIGHT_ZAP,
                animation = zapAnimation(UPRIGHT_ZAP)
            )
            .build()
    )

    private fun zapAnimation(key: String) = Animation(
        region = regions[key],
        rows = 1,
        columns = ZAP_FRAMES,
        frameDuration = ZAP_FRAME_TIME,
        loop = false
    )

    override fun getType() = EntityType.SPECIAL
}
