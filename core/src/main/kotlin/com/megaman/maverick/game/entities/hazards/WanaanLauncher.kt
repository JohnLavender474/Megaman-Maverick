package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.IDrawableShapesEntity
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.AbstractHealthEntity
import com.megaman.maverick.game.entities.contracts.IBossListener
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.enemies.Wanaan
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.*

// implements `IBossListener` to ensure is destroyed after 2nd Reactor Man fight
class WanaanLauncher(services: MegaServices) : AbstractHealthEntity(services), IBodyEntity, IAudioEntity,
    ICullableEntity, IDrawableShapesEntity, IBossListener, IDirectional {

    companion object {
        const val TAG = "WanaanLauncher"
        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.WILY, SpriteSkin.LAB)
        private const val NEW_WANAAN_DELAY = 0.25f
        private const val LAUNCH_DELAY = 1f
        private const val IMPULSE = 16.5f
        private val regions = ObjectMap<String, TextureRegion>()
        private val LAUNCHER_KEYS = SpriteSkin.entries.map {
            it.regionName(
                tag = TAG,
                key = "launcher"
            )
        }.toTypedArray()
        private val BUST_KEYS = SpriteSkin.entries.map {
            it.regionName(
                tag = TAG,
                key = "bust"
            )
        }.toTypedArray()
    }

    override lateinit var direction: Direction

    // wanaan launcher is only damaged by spikes
    override val damageNegotiator = null

    private val newWanaanDelay = Timer(NEW_WANAAN_DELAY)
    private val launchDelay = Timer(LAUNCH_DELAY)
    private val sensor = GameRectangle()
    private var wanaan: Wanaan? = null
    private var skin = SpriteSkin.DEFAULT

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.HAZARDS_1.source)
            SKINS.forEach { skin ->
                gdxArrayOf("launcher", "bust").forEach { key ->
                    val name = skin.regionName(TAG, key)
                    regions.put(name, atlas.findRegion(name))
                }
            }
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineCullablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        skin = SpriteSkin.of(TAG, spawnProps, SKINS)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(spawn)

        sensor.set(spawnProps.get(ConstKeys.SENSOR, RectangleMapObject::class)!!.rectangle)

        this.direction = when {
            spawnProps.containsKey(ConstKeys.DIRECTION) -> {
                var direction = spawnProps.get(ConstKeys.DIRECTION)!!
                if (direction is String) direction = Direction.valueOf(direction.uppercase())
                direction as Direction
            }
            else -> Direction.UP
        }

        wanaan = null
        launchDelay.reset()
        newWanaanDelay.reset()
    }

    override fun onHealthDepleted() {
        GameLogger.debug(TAG, "onHealthDepleted()")

        wanaan?.explodeAndDie()
        wanaan = null

        val explosion = MegaEntityFactory.fetch(Explosion::class)!!
        explosion.spawn(props(ConstKeys.POSITION pairTo body.getCenter()))

        requestToPlaySound(SoundAsset.EXPLOSION_2_SOUND, false)
    }

    override fun onBossDefeated(boss: AbstractBoss) {
        GameLogger.debug(TAG, "onBossDefeated()")
        depleteHealth()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (isHealthDepleted() || services.gameCamera.rotating) return@add

            if (wanaan != null && wanaan!!.comingDown && body.getBounds().contains(wanaan!!.cullPoint)) {
                wanaan!!.destroy()
                wanaan = null
                newWanaanDelay.reset()
            }

            if (wanaan?.existenceState?.liveAfterUpdate == false) {
                wanaan = null
                newWanaanDelay.reset()
            }

            newWanaanDelay.update(delta)

            if (wanaan == null && newWanaanDelay.isFinished() && sensor.overlaps(targetPlayer.body.getBounds())) {
                spawnWanaan()
                launchDelay.reset()
            } else if (wanaan != null) {
                if (wanaan!!.body.physics.velocity.y < 0f) wanaan!!.goingUpward = false

                if (!wanaan!!.frozen) {
                    launchDelay.update(delta)
                    if (launchDelay.isJustFinished()) launchWanaan()
                }
            }
        }
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(2f * ConstVals.PPM, ConstVals.PPM.toFloat())
        addComponent(DrawableShapesComponent(debugShapeSuppliers = gdxArrayOf({ body.getBounds() }), debug = true))
        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.BODY))
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, -1))
        sprite.setSize(2f * ConstVals.PPM, ConstVals.PPM.toFloat())
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            val bust = this.isHealthDepleted()
            val region = regions[if (bust) BUST_KEYS[skin.ordinal] else LAUNCHER_KEYS[skin.ordinal]]
            sprite.setRegion(region)
            sprite.setCenter(body.getCenter())
        }
        return component
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(ConstKeys.CULL_OUT_OF_BOUNDS pairTo getGameCameraCullingLogic(this))
    )

    private fun spawnWanaan() {
        if (wanaan != null) throw IllegalStateException("Wanaan ref must null when spawning a new one")
        GameLogger.debug(TAG, "spawnWanaan()")

        val spawn = when (direction) {
            Direction.UP -> body.getPositionPoint(Position.TOP_CENTER).sub(0f, 0.5f * ConstVals.PPM)
            Direction.DOWN -> body.getPositionPoint(Position.BOTTOM_CENTER).add(0f, 0.5f * ConstVals.PPM)
            Direction.LEFT -> body.getPositionPoint(Position.CENTER_LEFT).add(0.5f * ConstVals.PPM, 0f)
            Direction.RIGHT -> body.getPositionPoint(Position.CENTER_RIGHT).sub(0.5f * ConstVals.PPM, 0f)
        }

        wanaan = MegaEntityFactory.fetch(Wanaan::class)!!
        wanaan!!.spawn(
            props(
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.DIRECTION pairTo direction,
                ConstKeys.COLOR pairTo skin.name,
            )
        )
        wanaan!!.goingUpward = true
    }

    private fun launchWanaan() {
        if (wanaan == null) {
            GameLogger.error(TAG, "launchWanaan(): wanaan ref is null")
            return
        }

        GameLogger.debug(TAG, "launchWanaan()")

        val impulse = GameObjectPools.fetch(Vector2::class)
        when (direction) {
            Direction.UP -> impulse.set(0f, IMPULSE)
            Direction.DOWN -> impulse.set(0f, -IMPULSE)
            Direction.LEFT -> impulse.set(-IMPULSE, 0f)
            Direction.RIGHT -> impulse.set(IMPULSE, 0f)
        }.scl(ConstVals.PPM.toFloat())

        wanaan!!.body.physics.let {
            it.gravityOn = true
            it.velocity.set(impulse)
        }
        wanaan!!.goingUpward = true

        requestToPlaySound(SoundAsset.CHOMP_SOUND, false)
    }

    override fun getType() = EntityType.HAZARD
}
