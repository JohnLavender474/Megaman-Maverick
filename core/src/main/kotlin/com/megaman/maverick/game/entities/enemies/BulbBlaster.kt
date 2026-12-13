package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IMotionEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.motion.MotionComponent
import com.maverick.game.engine.motion.MotionComponent.MotionDefinition
import com.maverick.game.engine.motion.Trajectory
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IBossListener
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.ILightSource
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.misc.LightSourceBatch
import com.megaman.maverick.game.utils.misc.LightSourceUtils
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter

// implements `IBossListener` to ensure is destroyed after 2nd Desert Man fight
class BulbBlaster(services: MegaServices) : AbstractEnemy(services), IFreezableEntity, ILightSource, IAnimatedEntity, IMotionEntity,
    IBossListener, IEventListener {

    companion object {
        const val TAG = "BulbBlaster"
        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.WILY)
        private const val STATE_DUR = 3f
        private const val RADIUS = 5
        private val WHITESPACE = Regex("\\s+")
        private const val RADIANCE = 2f
        private const val LIGHT = "Light"
        private const val DARK = "Dark"
        private const val FROZEN = "frozen"
        private val regions = ObjectMap<String, TextureRegion>()
        private val FROZEN_KEYS = SpriteSkin.entries.map { "$FROZEN/${it.name}" }.toTypedArray()
        private val LIGHT_KEYS = SpriteSkin.entries.map {
            it.regionName(
                tag = TAG,
                key = LIGHT
            )
        }.toTypedArray()
        private val DARK_KEYS = SpriteSkin.entries.map {
            it.regionName(
                tag = TAG,
                key = DARK
            )
        }.toTypedArray()
    }

    override val eventKeyMask = objectSetOf<Any>(EventType.END_ROOM_TRANS)
    override var invincible = false // bulb blaster can never be damaged

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this)

    override val lightSourceKeys = ObjectSet<Int>()
    override val lightSourceBatch = LightSourceBatch(
        owner = this,
        events = services.events
    )
    override var lightSourceRadius = RADIUS
    override var lightSourceRadiance = RADIANCE
    override val lightSourceCenter: Vector2
        get() = body.getCenter()

    private lateinit var spawnRoom: String
    private val timer = Timer(STATE_DUR)
    private val spawnPosition = Vector2()
    private var trajectoryDefinition: MotionDefinition? = null
    private var light = false
    private var skin = SpriteSkin.DEFAULT

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_2.source)
            SKINS.forEach { skin ->
                gdxArrayOf(LIGHT, DARK).forEach { key ->
                    val name = skin.regionName(TAG, key)
                    regions.put(name, atlas.findRegion(name))
                }
            }
        }
        super.init()
        addComponent(defineAnimationsComponent())
        addComponent(MotionComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_OUT_OF_BOUNDS, false)
        super.onSpawn(spawnProps)

        services.events.addListener(this)

        skin = SpriteSkin.of(TAG, spawnProps, SKINS)

        if (spawnProps.containsKey(ConstKeys.POSITION))
            spawnPosition.set(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        else spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter(spawnPosition)
        body.setCenter(spawnPosition)

        light = spawnProps.getOrDefault(ConstKeys.LIGHT, false, Boolean::class)
        spawnProps.get(ConstKeys.KEYS, String::class)!!
            .replace(WHITESPACE, "")
            .split(",")
            .forEach { lightSourceKeys.add(it.toInt()) }
        timer.reset()

        if (light) LightSourceUtils.sendLightSourceEvent(this)

        if (spawnProps.containsKey(ConstKeys.TRAJECTORY)) {
            val text = spawnProps.get(ConstKeys.TRAJECTORY) as String
            val definition = trajectoryDefinition?.also { (it.motion as Trajectory).set(text) }
                ?: MotionDefinition(
                    motion = Trajectory(text, ConstVals.PPM),
                    function = { _, value -> if (!frozen) body.physics.velocity.set(value) },
                    doUpdate = { !frozen },
                    onReset = { body.setCenter(spawnPosition) }
                ).also { trajectoryDefinition = it }
            putMotionDefinition(ConstKeys.TRAJECTORY, definition)
        }

        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!

        frozen = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        services.events.removeListener(this)

        clearMotionDefinitions()

        light = false
        lightSourceKeys.clear()

        frozen = false
    }

    override fun onEvent(event: Event) {
        when (event.key) {
            EventType.END_ROOM_TRANS -> {
                val room = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)!!.name
                if (room != spawnRoom) destroy()
            }
        }
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add {
            freezeHandler.update(it)

            if (frozen) {
                body.physics.velocity.setZero()
                return@add
            }

            timer.update(it)
            if (timer.isFinished()) {
                light = !light
                timer.reset()
            }

            if (light) LightSourceUtils.sendLightSourceEvent(this)
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(1.5f * ConstVals.PPM)

        val shieldFixture = Fixture(body, FixtureType.SHIELD, GameCircle().setRadius(0.75f * ConstVals.PPM))
        body.addFixture(shieldFixture)

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameCircle().setRadius(0.75f * ConstVals.PPM))
        body.addFixture(damagerFixture)

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.hidden = damageBlink
            sprite.setCenter(body.getCenter())
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = {
            when {
                frozen -> FROZEN_KEYS[skin.ordinal]
                light -> LIGHT_KEYS[skin.ordinal]
                else -> DARK_KEYS[skin.ordinal]
            }
        }
        val animations = objectMapOf<String, IAnimation>()
        SKINS.forEach { skin ->
            val frozenRegionName = skin.regionName(
                tag = TAG,
                key = DARK
            )
            animations.put(FROZEN_KEYS[skin.ordinal], Animation(regions[frozenRegionName]))
            gdxArrayOf(LIGHT, DARK).forEach { key ->
                val name = skin.regionName(TAG, key)
                animations.put(name, Animation(regions[name], 1, 4, 0.1f, true))
            }
        }
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }
}
