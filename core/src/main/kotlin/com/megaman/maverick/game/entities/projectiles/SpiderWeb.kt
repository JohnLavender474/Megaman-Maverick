package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.GameEntity
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.input
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.locks.lock
import com.maverick.game.engine.locks.unlock
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.factories.EntityFactories
import com.megaman.maverick.game.entities.factories.impl.ExplosionsFactory
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.events.PlayerEventKeys
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.players.deathResetsLevel
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.getSize

class SpiderWeb(services: MegaServices) : AbstractProjectile(services), IAnimatedEntity, IEventListener {

    companion object {
        const val TAG = "SpiderWeb"
        private const val PRESSES_TO_GET_UNSTUCK = 3
        private const val BLINK_WHITE_DUR = 0.3f
        private const val START_SIZE = 0.75f
        private const val SIZE_INCREASE_PER_SECOND = 0.5f
        private val BUTTONS_TO_GET_UNSTUCK = gdxArrayOf(
            MegaControllerButton.UP,
            MegaControllerButton.DOWN,
            MegaControllerButton.LEFT,
            MegaControllerButton.RIGHT,
            MegaControllerButton.A,
            MegaControllerButton.B
        )
        // TODO: all webs share this one set for every player and every spawner, as static state (item 096)
        private val WEBS_STUCK_TO_MEGAMAN = ObjectSet<SpiderWeb>()
        private var blinkWhiteRegion: TextureRegion? = null
        private var grayRegion: TextureRegion? = null
    }

    override val eventKeyMask = objectSetOf<Any>(EventType.PLAYER_JUST_DIED)

    private val blinkWhiteTimer = Timer(BLINK_WHITE_DUR)
    private val trajectory = Vector2()
    private var stuckPlayer: IPlayer? = null
    private var presses = 0

    override fun init(vararg params: Any) {
        if (grayRegion == null || blinkWhiteRegion == null) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
            grayRegion = atlas.findRegion("$TAG/Gray")
            blinkWhiteRegion = atlas.findRegion("$TAG/BlinkWhite")
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        services.events.addListener(this)

        body.setSize(START_SIZE * ConstVals.PPM)
        val spawn = when {
            spawnProps.containsKey(ConstKeys.POSITION) -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
            else -> spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        }
        body.setCenter(spawn)

        trajectory.set(spawnProps.getOrDefault(ConstKeys.TRAJECTORY, Vector2.Zero, Vector2::class))

        owner = spawnProps.get(ConstKeys.OWNER, GameEntity::class)
        stuckPlayer = null
        presses = 0

        blinkWhiteTimer.setToEnd()
    }

    override fun onDestroy() {
        services.events.removeListener(this)
        stuckPlayer?.let { player ->
            explode()
            WEBS_STUCK_TO_MEGAMAN.remove(this)
            stuckPlayer = null
            if (WEBS_STUCK_TO_MEGAMAN.none { it.stuckPlayer == player }) {
                player.unlock(MegaLockGroup.MOVEMENT, MegaLockReason.SPIDER_WEB)
                player.unlock(MegaLockGroup.BEHAVIORS, MegaLockReason.SPIDER_WEB)
                player.body.physics.gravityOn = true
            }
        }
        super.onDestroy()
    }

    override fun onEvent(event: Event) {
        when (event.key) {
            EventType.PLAYER_JUST_DIED -> {
                val slot = event.getProperty(PlayerEventKeys.SLOT, PlayerSlot::class)!!
                if (stuckPlayer?.slot == slot || services.deathResetsLevel(slot)) destroy()
            }
        }
    }

    private fun explode() {
        val explosion = EntityFactories.fetch(EntityType.EXPLOSION, ExplosionsFactory.EXPLOSION)!!
        val props = props(
            ConstKeys.POSITION pairTo body.getCenter(),
            ConstKeys.SOUND pairTo SoundAsset.EXPLOSION_2_SOUND
        )
        explosion.spawn(props)
    }

    private fun stickTo(player: IPlayer) {
        stuckPlayer = player

        body.setCenter(player.body.getCenter())
        trajectory.setZero()

        player.lock(MegaLockGroup.BEHAVIORS, MegaLockReason.SPIDER_WEB)
        player.body.physics.velocity.setZero()
        player.body.physics.gravityOn = false
        player.lock(MegaLockGroup.MOVEMENT, MegaLockReason.SPIDER_WEB)

        WEBS_STUCK_TO_MEGAMAN.add(this)
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        val debugShapes = gdxArrayOf<() -> IDrawableShape?>({ body.getBounds() })
        body.preProcess.put(ConstKeys.DEFAULT) {
            body.physics.velocity.set(trajectory)
            if (stuckPlayer == null) {
                val oldCenter = body.getCenter()
                val sizeIncrease = SIZE_INCREASE_PER_SECOND * services.settings.performance.fixedStep * ConstVals.PPM
                body.setSize(body.getWidth() + sizeIncrease, body.getHeight() + sizeIncrease)
                body.setCenter(oldCenter)
            }
        }
        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))
        return BodyComponentCreator.create(this, body)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({
        blinkWhiteTimer.update(it)
        val player = stuckPlayer
        if (player == null) players.forEachLive {
            if (stuckPlayer == null && it.existenceState.liveAfterUpdate && body.getBounds().overlaps(it.body.getBounds()))
                stickTo(it)
        } else {
            body.setCenter(player.body.getCenter())
            if (BUTTONS_TO_GET_UNSTUCK.any { button -> player.input.isJustReleased(button) }) {
                presses++
                blinkWhiteTimer.reset()
                if (overlapsGameCamera()) requestToPlaySound(SoundAsset.THUMP_SOUND, false)
                if (presses >= PRESSES_TO_GET_UNSTUCK) destroy()
            }
        }
    })

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.FOREGROUND, 5))
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ ->
            val size = body.getSize()
            sprite.setSize(size.x, size.y)
            sprite.setCenter(body.getCenter())
            sprite.setFlip(trajectory.x < 0f, false)
        }
        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { if (blinkWhiteTimer.isFinished()) "gray" else "blink_white" }
        val animations = objectMapOf<String, IAnimation>(
            "gray" pairTo Animation(grayRegion!!),
            "blink_white" pairTo Animation(blinkWhiteRegion!!, 1, 2, 0.1f, true)
        )
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }
}
