package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.locks.lock
import com.maverick.game.engine.players.forEach
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.MaverickMusicAsset
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.utils.AnimationUtils

class DrWily(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IAnimatedEntity, Updatable, IFaceable,
    IEventListener {

    companion object {
        const val TAG = "DrWily"
        private const val SPRITE_SIZE = 2f
        private const val FLY_UP_SPEED = 12f
        private const val FALL_SPEED = 12f
        private const val BEG_DUR = 5f
        private const val STILL_DUR = 2f
        private val animDefs = orderedMapOf(
            "jump" pairTo AnimationDef(),
            "still" pairTo AnimationDef(),
            "beg" pairTo AnimationDef(2, 1, 0.25f, true),
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class DrWilyState { FLY_UP, FALL, LAND }

    override val eventKeyMask: ObjectSet<Any> = objectSetOf(EventType.PLAYER_DONE_DYIN)
    override lateinit var facing: Facing

    private lateinit var state: DrWilyState

    private val position = Vector2()
    private var target = Vector2()
    private var maxY = 0f

    private val begTimer = Timer(BEG_DUR)
    private val stillTimer = Timer(STILL_DUR)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(MaverickTextureAsset.WILY_FINAL_BOSS.source)
            animDefs.keys().forEach {
                val region = atlas.findRegion("defeated/$it")
                regions.put(it, region)
            }
        }
        super.init()
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        services.events.addListener(this)

        facing = spawnProps.get(ConstKeys.FACING, Facing::class)!!

        val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        this.position.set(position)

        val target = spawnProps.get(ConstKeys.TARGET, Vector2::class)!!
        this.target.set(target)

        val maxY = spawnProps.get(ConstKeys.MAX_Y, Float::class)!!
        this.maxY = maxY

        state = DrWilyState.FLY_UP

        begTimer.reset()
        stillTimer.setToEnd()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        GameLogger.debug(TAG, "onEvent(): event=$event")
        if (event.key == EventType.PLAYER_DONE_DYIN) destroy()
    }

    override fun update(delta: Float) {
        players.forEach { it.lock(MegaLockGroup.DAMAGE, MegaLockReason.WILY_FINAL_BOSS) }

        when (state) {
            DrWilyState.FLY_UP -> {
                position.y += FLY_UP_SPEED * ConstVals.PPM * delta
                if (position.y >= maxY) {
                    position.x = target.x
                    state = DrWilyState.FALL
                    facing = if (targetPlayer.body.getX() > position.x) Facing.RIGHT else Facing.LEFT
                }
            }

            DrWilyState.FALL -> {
                position.y -= FALL_SPEED * ConstVals.PPM * delta
                if (position.y <= target.y) {
                    position.set(target)
                    state = DrWilyState.LAND
                    if (targetPlayer.existenceState.liveAfterUpdate)
                        services.audio.playMusic(MaverickMusicAsset.MM3_ALL_CLEAR_MUSIC, false)
                }
            }

            DrWilyState.LAND -> {
                begTimer.update(delta)
                if (begTimer.isJustFinished()) stillTimer.reset()
                if (begTimer.isFinished()) {
                    stillTimer.update(delta)
                    if (stillTimer.isJustFinished() && targetPlayer.existenceState.liveAfterUpdate)
                        services.events.submitEvent(Event(EventType.GAME_COMPLETE))
                }
            }
        }
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { it.setSize(SPRITE_SIZE * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            sprite.setPosition(position, Position.BOTTOM_CENTER)
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    when (state) {
                        DrWilyState.LAND -> if (begTimer.isFinished()) "still" else "beg"
                        else -> "jump"
                    }
                }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(animDefs, animations, regions)
                }
                .build()
        )
        .build()

    override fun getType() = EntityType.SPECIAL
}
