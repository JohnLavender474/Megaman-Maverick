package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.*
import com.maverick.game.engine.entities.contracts.IMotionEntity
import com.maverick.game.engine.entities.contracts.IParentEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.motion.MotionComponent
import com.maverick.game.engine.motion.MotionComponent.MotionDefinition
import com.maverick.game.engine.motion.Pendulum
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.assets.TextureAsset
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.PicketJoe
import com.megaman.maverick.game.entities.enemies.SniperJoe_OLD
import com.maverick.game.engine.entities.factories.EntityFactories
import com.megaman.maverick.game.entities.factories.impl.EnemiesFactory
import com.maverick.game.engine.events.EventType
import com.maverick.game.engine.utils.GameObjectPools
import com.maverick.game.engine.utils.extensions.getCenter
import com.maverick.game.engine.utils.extensions.getMotionValue
import com.maverick.game.engine.world.body.getCenter
import com.maverick.game.engine.world.body.getPositionPoint
import kotlin.math.PI
import com.maverick.game.engine.entities.blocks.Block

class SwingingPlatform(services: MegaServices) : Block(services), IParentEntity<MegaGameEntity>, ISpritesEntity, IMotionEntity,
    IEventListener {

    companion object {
        const val TAG = "SwingingPlatform"

        private const val BODY_WIDTH = 5f
        private const val BODY_HEIGHT = 1f

        private const val DEFAULT_LENGTH = 4f

        private const val PENDULUM_GRAVITY = 5f

        private const val TIME_TO_SPAWN_ENEMY = 0.25f

        private const val RING_COUNT = 10

        private val regions = ObjectMap<String, TextureRegion>()
    }

    override val eventKeyMask = objectSetOf<Any>(EventType.LEVEL_RESET)
    override var children = Array<MegaGameEntity>()

    private val copyProps = Properties()
    private val anchor = Vector2()
    private lateinit var pendulum: Pendulum
    private lateinit var pendulumDefinition: MotionDefinition
    private val target = Vector2()
    private var hasTarget = false

    private val timeToSpawnEnemyTimer = Timer(TIME_TO_SPAWN_ENEMY)
    private var enemyToSpawn: String? = null

    override fun init(vararg params: Any) {
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PLATFORMS_1.source)
            regions.put(ConstKeys.PLATFORM, atlas.findRegion("$TAG/${ConstKeys.PLATFORM}"))
            regions.put(ConstKeys.RING, atlas.findRegion("$TAG/${ConstKeys.RING}"))
        }
        super.init()
        addComponent(MotionComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())

        pendulum = Pendulum(
            length = DEFAULT_LENGTH * ConstVals.PPM,
            gravity = PENDULUM_GRAVITY * ConstVals.PPM,
            anchor = anchor,
            targetFPS = 1 / 60f,
            random = services.random,
            defaultAngle = PI.toFloat() / 1.5f
        )
        pendulumDefinition = MotionDefinition(
            motion = pendulum,
            function = { value, _ ->
                target.set(value)
                hasTarget = true
            }
        )

        body.preProcess.put(ConstKeys.TARGET) {
            if (hasTarget) body.physics.velocity.set(target)
                .sub(body.getPositionPoint(Position.TOP_CENTER))
                .scl(1f / services.settings.performance.fixedStep)
        }

        val line = GameLine()
        addDebugShapeSupplier {
            val value = pendulum.getMotionValue()
            if (value == null) return@addDebugShapeSupplier null
            line.set(pendulum.anchor, value)
        }

        val circle1 = GameCircle()
        circle1.setRadius(ConstVals.PPM / 4f)
        addDebugShapeSupplier { circle1.setCenter(pendulum.anchor) }

        val circle2 = GameCircle()
        circle2.setRadius(ConstVals.PPM / 4f)
        addDebugShapeSupplier {
            val value = pendulum.getMotionValue()
            if (value == null) return@addDebugShapeSupplier null
            circle2.setCenter(value)
        }
    }

    override fun onSpawn(spawnProps: Properties) {
        copyProps.clear()
        copyProps.putAll(spawnProps)

        copyProps.put(ConstKeys.CULL_OUT_OF_BOUNDS, false)

        val center = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        val bounds = GameObjectPools.fetch(GameRectangle::class)
            .setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
            .setCenter(center)
        copyProps.put(ConstKeys.BOUNDS, bounds)

        super.onSpawn(copyProps)

        setPendulum(bounds)
        copyProps.clear()

        // spawn the enemy onto the platform after the timer has finished so that the platform position has
        // been properly updated
        enemyToSpawn = when {
            spawnProps.containsKey(ConstKeys.ENEMY_SPAWN) -> spawnProps.get(ConstKeys.ENEMY_SPAWN, String::class)!!
            else -> null
        }

        services.events.addListener(this)
    }

    override fun onDestroy() {
        super.onDestroy()

        clearMotionDefinitions()

        children.forEach { it.destroy() }
        children.clear()

        enemyToSpawn = null

        hasTarget = false

        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        GameLogger.debug(TAG, "onEvent(): event=$event")
        timeToSpawnEnemyTimer.reset()
    }

    private fun setPendulum(bounds: GameRectangle) {
        bounds.getCenter(anchor).add(0f, DEFAULT_LENGTH * ConstVals.PPM)
        pendulum.reset()
        putMotionDefinition(ConstKeys.PENDULUM, pendulumDefinition)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (enemyToSpawn != null) {
            timeToSpawnEnemyTimer.update(delta)

            if (timeToSpawnEnemyTimer.isJustFinished()) when (enemyToSpawn) {
                PicketJoe.TAG -> {
                    val picketJoe = EntityFactories.fetch(EntityType.ENEMY, EnemiesFactory.PICKET_JOE)!!
                    picketJoe.spawn(
                        props(
                            ConstKeys.POSITION pairTo body.getPositionPoint(Position.TOP_CENTER),
                            ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
                        )
                    )

                    children.add(picketJoe)
                }

                SniperJoe_OLD.TAG -> {
                    val sniperJoe = EntityFactories.fetch(EntityType.ENEMY, EnemiesFactory.SNIPER_JOE)!!
                    sniperJoe.spawn(
                        props(
                            ConstKeys.POSITION pairTo body.getPositionPoint(Position.TOP_CENTER),
                            ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
                        )
                    )

                    children.add(sniperJoe)
                }
            }
        }

        val iter = children.iterator()
        while (iter.hasNext()) {
            val child = iter.next()
            if (!child.existenceState.liveAfterUpdate) iter.remove()
        }
    })

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            ConstKeys.PLATFORM,
            GameSprite(regions[ConstKeys.PLATFORM], DrawingPriority(DrawingSection.PLAYGROUND, 8))
                .also { sprite -> sprite.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM) }
        )
        .preProcess { _, sprite -> sprite.setCenter(body.getCenter()) }
        .also { builder ->
            for (i in 0..RING_COUNT) {
                val ring = GameSprite(regions[ConstKeys.RING], DrawingPriority(DrawingSection.BACKGROUND, 0))
                ring.setSize(0.5f * ConstVals.PPM)

                val key = "${ConstKeys.RING}_$i"
                builder.sprite(key, ring).preProcess { _, sprite ->
                    val distance = (i.toFloat() / RING_COUNT.toFloat()) * pendulum.length
                    val center = pendulum.getPointFromAnchor(distance, GameObjectPools.fetch(Vector2::class))
                    sprite.setPosition(center, Position.BOTTOM_CENTER)
                }
            }
        }
        .build()
}
