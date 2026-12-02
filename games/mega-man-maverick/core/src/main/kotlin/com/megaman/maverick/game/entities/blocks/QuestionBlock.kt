package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IActivatable
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.animations.AnimationDef
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.maverick.game.engine.entities.MegaEntityFactory
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.items.MaverickItems
import com.megaman.maverick.game.entities.special.GrowingVine
import com.megaman.maverick.game.entities.special.GrowingVine.GrowingVineState
import com.maverick.game.engine.events.EventType
import com.maverick.game.engine.players.asPlayer
import com.maverick.game.engine.utils.AnimationUtils
import com.maverick.game.engine.utils.GameObjectPools
import com.maverick.game.engine.utils.extensions.getPositionPoint
import com.maverick.game.engine.utils.extensions.toGameRectangle
import com.maverick.game.engine.utils.misc.DirectionPositionMapper
import com.maverick.game.engine.world.body.getBounds
import com.maverick.game.engine.world.body.getCenter
import com.maverick.game.engine.world.body.getEntity
import com.maverick.game.engine.entities.blocks.Block

class QuestionBlock(services: MegaServices) : Block(services), ISpritesEntity, IAnimatedEntity, IActivatable,
    IDirectional, IEventListener {

    companion object {
        const val TAG = "QuestionBlock"

        private const val COIN_CULL_TIME = 0.25f
        private const val COIN_GRAVITY = 22.5f
        private const val COIN_IMPULSE_Y = 5f

        private val animDefs = orderedMapOf(
            "active" pairTo AnimationDef(2, 2, 0.1f, true),
            "inactive" pairTo AnimationDef()
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    enum class QuestionBlockItemType { COIN, GROWING_VINE }

    override val eventKeyMask = objectSetOf<Any>(EventType.PLAYER_DONE_DYIN)
    override lateinit var direction: Direction
    override var on = true

    lateinit var itemType: QuestionBlockItemType
        private set

    private var spawnedItem: MegaGameEntity? = null

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(MaverickTextureAsset.SMB3_BLOCKS.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        super.init()
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_OUT_OF_BOUNDS, false)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        services.events.addListener(this)

        direction =
            Direction.valueOf(spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase())

        on = true

        itemType = QuestionBlockItemType.valueOf(
            spawnProps.getOrDefault(
                "${ConstKeys.ITEM}_${ConstKeys.TYPE}",
                QuestionBlockItemType.COIN.name,
                String::class
            ).uppercase()
        )
        if (itemType == QuestionBlockItemType.GROWING_VINE) putProperty(
            "${ConstKeys.GROW}_${ConstKeys.BOUNDS}",
            spawnProps.get("${ConstKeys.GROW}_${ConstKeys.BOUNDS}", RectangleMapObject::class)!!.rectangle
        )
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        spawnedItem = null
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        GameLogger.debug(TAG, "onEvent(): event=$event")
        if (event.key == EventType.PLAYER_DONE_DYIN) {
            if (spawnedItem?.existenceState?.liveNow == true) spawnedItem!!.destroy()
            spawnedItem = null
            on = true
        }
    }

    override fun hitByHead(processState: ProcessState, headFixture: IFixture) {
        if (processState == ProcessState.END || !on) {
            GameLogger.debug(TAG, "hitByHead(): do not process, return early")
            return
        }

        GameLogger.debug(TAG, "hitByHead(): processState=$processState, headFixture=$headFixture")

        val entity = headFixture.getEntity()
        val player = entity.asPlayer ?: return

        val shouldBeHit = when (direction) {
            Direction.UP -> player.body.physics.velocity.y >= 0f
            Direction.DOWN -> player.body.physics.velocity.y <= 0f
            Direction.LEFT -> player.body.physics.velocity.x <= 0f
            Direction.RIGHT -> player.body.physics.velocity.x >= 0f
        }
        if (shouldBeHit) {
            spawnedItem = spawnItem()
            on = false
        }
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { it.setSize(ConstVals.PPM.toFloat()) })
        .preProcess { _, sprite -> sprite.setCenter(body.getCenter()) }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { if (on) "active" else "inactive" }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(animDefs, animations, regions)
                }
                .build()
        )
        .build()

    private fun spawnItem(): MegaGameEntity {
        when (itemType) {
            QuestionBlockItemType.COIN -> {
                val position = body.getBounds().getPositionPoint(DirectionPositionMapper.getPosition(direction))

                val impulse = GameObjectPools.fetch(Vector2::class)
                    .set(0f, COIN_IMPULSE_Y * ConstVals.PPM)

                val coin = MegaEntityFactory.fetch(MaverickItems.COIN)
                coin.spawn(
                    props(
                        ConstKeys.IMPULSE pairTo impulse,
                        ConstKeys.POSITION pairTo position,
                        ConstKeys.GRAVITY pairTo COIN_GRAVITY,
                        ConstKeys.CULL_TIME pairTo COIN_CULL_TIME,
                        "${ConstKeys.PLAYER}_${ConstKeys.CONTACT}" pairTo false
                    )
                )

                val coins = services.levelState.coins
                services.levelState.coins = coins + 1

                services.audio.playSound(MaverickSoundAsset.SMB3_COIN_SOUND, false)

                return coin
            }
            QuestionBlockItemType.GROWING_VINE -> {
                val growBounds =
                    getProperty("${ConstKeys.GROW}_${ConstKeys.BOUNDS}", Rectangle::class)!!.toGameRectangle()

                val growingVine = MegaEntityFactory.fetch(GrowingVine::class)!!
                growingVine.spawn(
                    props(
                        ConstKeys.UP pairTo true,
                        ConstKeys.BOUNDS pairTo growBounds,
                        ConstKeys.STATE pairTo GrowingVineState.GROWING
                    )
                )

                return growingVine
            }
        }
    }
}
