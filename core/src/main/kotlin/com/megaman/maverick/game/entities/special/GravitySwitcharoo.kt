package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IActivatable
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.SmoothOscillationTimer
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.*
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.players.forEach
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.bosses.InfernoMan
import com.megaman.maverick.game.entities.decorations.GravitySwitchAura
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.onGravityDeviceSwitch
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.getBounds

class GravitySwitcharoo(services: MegaServices) : Switch(services), IBodyEntity, ISpritesEntity, IAnimatedEntity,
    ICullableEntity, IAudioEntity, IDirectional, IActivatable {

    companion object {
        const val TAG = "GravitySwitcharoo"

        private const val ACTIVE_DELAY_DUR = 1f

        private const val BODY_SIZE = 2f

        private const val ARROW_SPRITE_SIZE = 2f
        private const val ARROW_ALPHA = 1f

        private const val AURA_SPRITE_SIZE = 3f
        private const val AURA_MIN_ALPHA = 0.25f
        private const val AURA_MAX_ALPHA = 0.5f
        private const val AURA_BLINK_DUR = 0.2f

        // The entities (besides Mega Man) that can trigger a gravity switch
        private val TRIGGER_ENTITY_TAGS = gdxArrayOf<String>(InfernoMan.TAG)

        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.LAB)
        private val regions = ObjectMap<String, TextureRegion>()
        private val ARROW_KEYS = SpriteSkin.entries.map {
            it.regionName(
                tag = TAG,
                key = ConstKeys.ARROW
            )
        }.toTypedArray()
        private val DEACTIVATED_KEYS = SpriteSkin.entries.map {
            it.regionName(
                tag = TAG,
                key = ConstKeys.DEACTIVATED
            )
        }.toTypedArray()
    }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }

    override var on: Boolean
        get() = activeDelayTimer.isFinished()
        set(value) {
            if (value) activeDelayTimer.setToEnd() else activeDelayTimer.reset()
        }

    private val activeDelayTimer = Timer(ACTIVE_DELAY_DUR)
    private var hasActiveDelay = false

    private val triggerArea = GameCircle().setRadius(BODY_SIZE * ConstVals.PPM / 2f)
    private val triggerEntities = ObjectSet<IBodyEntity>()

    private val auraBlink =
        SmoothOscillationTimer(duration = AURA_BLINK_DUR, start = AURA_MIN_ALPHA, end = AURA_MAX_ALPHA)

    private lateinit var spawnRoom: String

    private var skin = SpriteSkin.DEFAULT

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.SPECIALS_1.source)
            SKINS.forEach { entry ->
                gdxArrayOf(ConstKeys.ARROW, ConstKeys.AURA, ConstKeys.DEACTIVATED).forEach {
                    val name = entry.regionName(TAG, it)
                    regions.put(name, atlas.findRegion(name))
                }
            }
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineCullablesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        skin = SpriteSkin.of(TAG, spawnProps, SKINS)
        sprites[ConstKeys.AURA].setRegion(regions[skin.regionName(TAG, ConstKeys.AURA)])

        val center = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(center)

        direction =
            Direction.valueOf(spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase())

        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!

        auraBlink.reset()

        on = true

        hasActiveDelay = spawnProps.getOrDefault(
            "${ConstKeys.HAS}_${ConstKeys.ACTIVE}_${ConstKeys.DELAY}", false, Boolean::class
        )

        if (hasActiveDelay) activeDelayTimer.reset() else activeDelayTimer.setToEnd()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        triggerEntities.clear()
    }

    private fun isTriggerEntityInBounds(): Boolean {
        if (players.anyLive {
                !triggerEntities.contains(it as IBodyEntity) && it.body.getBounds().overlaps(triggerArea)
            }
        ) return true

        return TRIGGER_ENTITY_TAGS.any predicate@{ tag ->
            val entities = MegaGameEntities.getOfTag(tag)
            return@predicate entities.any { entity ->
                entity is IBodyEntity &&
                    !triggerEntities.contains(entity) &&
                    entity.body.getBounds().overlaps(triggerArea)
            }
        }
    }

    override fun shouldBeginSwitchToDown(delta: Float) = on &&
        direction != services.gravity.direction && isTriggerEntityInBounds() &&
        triggerArea.overlaps(services.gameCamera.getRotatedBounds())

    override fun shouldBeginSwitchToUp(delta: Float) = direction != services.gravity.direction

    override fun shouldFinishSwitchToDown(delta: Float) = true

    override fun shouldFinishSwitchToUp(delta: Float) = true

    override fun onFinishSwitchToDown() {
        GameLogger.debug(TAG, "onFinishSwitchToDown(): direction=$direction")

        players.forEach { if (it.body.getBounds().overlaps(triggerArea)) triggerEntities.add(it as IBodyEntity) }

        TRIGGER_ENTITY_TAGS.forEach { tag ->
            val entities = MegaGameEntities.getOfTag(tag)
            entities.forEach { entity ->
                if (entity is IBodyEntity && entity.body.getBounds().overlaps(triggerArea))
                    triggerEntities.add(entity)
            }
        }

        services.gravity.set(direction)
        players.forEach { it.onGravityDeviceSwitch() }

        requestToPlaySound(SoundAsset.LIFT_OFF_SOUND, false)

        val aura = MegaEntityFactory.fetch(GravitySwitchAura::class)!!
        aura.spawn(props(ConstKeys.POSITION pairTo body.getCenter(), ConstKeys.COLOR pairTo skin.name))
    }

    override fun defineUpdatablesComponent(component: UpdatablesComponent) {
        super.defineUpdatablesComponent(component)
        component.put(ConstKeys.TRIGGER) update@{ delta ->
            triggerArea.setCenter(body.getCenter())

            if (services.gameCamera.rotating) {
                if (hasActiveDelay) on = false
                return@update
            }

            val iter = triggerEntities.iterator()
            while (iter.hasNext) {
                val entity = iter.next()
                if (!entity.existenceState.liveAfterUpdate) {
                    iter.remove()
                    continue
                }
                if (!entity.body.getBounds().overlaps(triggerArea)) iter.remove()
            }

            activeDelayTimer.update(delta)
        }
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_SIZE * ConstVals.PPM)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                this, objectSetOf(EventType.END_ROOM_TRANS, EventType.SET_TO_ROOM_NO_TRANS), cull@{ event ->
                    val room = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)!!.name
                    return@cull room != spawnRoom
                }
            )
        )
    )

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            ConstKeys.ARROW, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, -2)).also {
                it.setSize(ARROW_SPRITE_SIZE * ConstVals.PPM)
                it.setAlpha(ARROW_ALPHA)
            }
        )
        .preProcess { _, sprite ->
            sprite.setCenter(body.getCenter())
            sprite.setOriginCenter()
            sprite.rotation = direction.getOpposite().rotation
        }
        .sprite(
            ConstKeys.AURA,
            GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, -1))
                .also { it.setSize(AURA_SPRITE_SIZE * ConstVals.PPM) }
        )
        .preProcess { delta, sprite ->
            sprite.setCenter(body.getCenter())
            auraBlink.update(if (services.gravity.direction == direction) delta / 2f else delta)
            val alpha = auraBlink.getValue()
            sprite.setAlpha(alpha)
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(ConstKeys.ARROW)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    if (!on || services.gameCamera.rotating || services.gravity.direction == direction)
                        DEACTIVATED_KEYS[skin.ordinal]
                    else ARROW_KEYS[skin.ordinal]
                }
                .applyToAnimations { animations ->
                    SKINS.forEach { entry ->
                        val arrow = ARROW_KEYS[entry.ordinal]
                        animations.put(arrow, Animation(regions[arrow], 3, 1, 0.1f, true))
                        val deactivated = DEACTIVATED_KEYS[entry.ordinal]
                        animations.put(deactivated, Animation(regions[deactivated]))
                    }
                }
                .build()
        )
        .build()
}
