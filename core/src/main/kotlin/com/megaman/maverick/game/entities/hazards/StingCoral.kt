package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.lights.LightSourceUtils
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType

class StingCoral(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAnimatedEntity,
    IAudioEntity, ICullableEntity, IDamagerEntity, IHazard {

    companion object {
        const val TAG = "StingCoral"

        private const val CLOSED_DUR_KEY = "closed_dur"

        private const val CLOSED_DUR = 1.6f
        private const val CLOSED_DUR_HARD = 1.3f
        private const val GLOW_DUR = 0.6f
        private const val GLOW_DUR_HARD = 0.5f
        private const val OPEN_DUR = 1.2f
        private const val OPEN_DUR_HARD = 1.4f

        private const val STING_BREADTH = 1.5f
        private const val STING_HEIGHT = 1.75f
        private const val SPRITE_SIZE = 2f

        private const val LIGHT_RADIUS = 2
        private const val LIGHT_HEIGHT_GLOW = 0.5f
        private const val LIGHT_HEIGHT_OPEN = 1f
        private const val RADIANCE_GLOW = 1f
        private const val RADIANCE_OPEN = 1.5f

        private val animDefs = orderedMapOf(
            "closed" pairTo AnimationDef(1, 2, 0.4f, true),
            "glow" pairTo AnimationDef(1, 2, 0.1f, true),
            "open" pairTo AnimationDef(1, 3, 0.1f, true)
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class StingCoralState(val animKey: String) {
        CLOSED("closed"),
        GLOW("glow"),
        OPEN("open")
    }

    private var clock: StingCoralClock? = null
    private var delay = 0f
    private var closedDur: Float? = null
    private var state = StingCoralState.CLOSED

    private var direction = Direction.UP
    private val base = Vector2()
    private val outward = Vector2()
    private val stingArea = GameRectangle()

    private val lightSourceKeys = ObjectSet<Int>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_3.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(defineBodyComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(defineCullablesComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        direction =
            Direction.valueOf(spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase())
        delay = spawnProps.getOrDefault(ConstKeys.DELAY, 0f, Float::class)
        closedDur = spawnProps.get(CLOSED_DUR_KEY, Float::class)
        LightSourceUtils.loadLightSourceKeysFromProps(lightSourceKeys, spawnProps)

        val basePosition = DirectionPositionMapper.getInvertedPosition(direction)
        base.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(basePosition))
        when (direction) {
            Direction.UP -> outward.set(0f, 1f)
            Direction.DOWN -> outward.set(0f, -1f)
            Direction.LEFT -> outward.set(-1f, 0f)
            Direction.RIGHT -> outward.set(1f, 0f)
        }

        val breadth = STING_BREADTH * ConstVals.PPM
        val height = STING_HEIGHT * ConstVals.PPM
        if (direction.isVertical()) stingArea.setSize(breadth, height) else stingArea.setSize(height, breadth)
        stingArea.positionOnPoint(base, basePosition)
        body.set(stingArea)

        clock = StingCoralClock.join(services)
        state = stateNow()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        clock?.leave()
        clock = null
        lightSourceKeys.clear()
    }

    override fun canDamage(damageable: IDamageableEntity) = state == StingCoralState.OPEN

    private fun stateNow(): StingCoralState {
        val hardMode = services.gameState.hardMode
        val closed = closedDur ?: if (hardMode) CLOSED_DUR_HARD else CLOSED_DUR
        val glow = if (hardMode) GLOW_DUR_HARD else GLOW_DUR
        val open = if (hardMode) OPEN_DUR_HARD else OPEN_DUR
        val time = (clock!!.time - delay).mod(closed + glow + open)
        return when {
            time < closed -> StingCoralState.CLOSED
            time < closed + glow -> StingCoralState.GLOW
            else -> StingCoralState.OPEN
        }
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({
        val next = stateNow()
        if (next != state) {
            state = next
            if (state == StingCoralState.OPEN && overlapsGameCamera()) requestToPlaySound(
                source = SoundAsset.BLOOPITY_SOUND,
                loop = false,
                allowOverlap = false
            )
        }
        if (state != StingCoralState.CLOSED) shine()
    })

    private fun shine() {
        val open = state == StingCoralState.OPEN
        services.lights.add(
            keys = lightSourceKeys,
            center = pointAbove(if (open) LIGHT_HEIGHT_OPEN else LIGHT_HEIGHT_GLOW),
            radius = LIGHT_RADIUS * ConstVals.PPM,
            radiance = if (open) RADIANCE_OPEN else RADIANCE_GLOW
        )
    }

    private fun pointAbove(tiles: Float): Vector2 =
        GameObjectPools.fetch(Vector2::class).set(outward).scl(tiles * ConstVals.PPM).add(base)

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.drawingColor = Color.GRAY

        val damagerFixture = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = stingArea,
            attachedToBody = false
        )
        body.addFixture(damagerFixture)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add {
            damagerFixture.drawingColor = if (state == StingCoralState.OPEN) Color.RED else Color.GRAY
            damagerFixture
        }
        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                entity = this,
                cullEvents = objectSetOf(EventType.BEGIN_ROOM_TRANS, EventType.GATE_INIT_OPENING)
            ),
            ConstKeys.CULL_OUT_OF_BOUNDS pairTo getGameCameraCullingLogic(this)
        )
    )

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
        val component = SpritesComponent(TAG pairTo sprite)
        component.putPreProcess(TAG) { _, _ ->
            sprite.setOriginCenter()
            sprite.rotation = direction.rotation
            sprite.setCenter(pointAbove(SPRITE_SIZE / 2f))
        }
        return component
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { state.animKey }
                .applyToAnimations { animations -> AnimationUtils.loadAnimationDefs(animDefs, animations, regions) }
                .build()
        )
        .build()

    override fun getType() = EntityType.HAZARD
}
