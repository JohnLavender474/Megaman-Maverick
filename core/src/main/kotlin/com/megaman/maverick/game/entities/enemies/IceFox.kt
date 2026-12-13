package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.extensions.toGdxArray
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Loop
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFireEntity
import com.megaman.maverick.game.entities.contracts.IFreezerEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.projectiles.IceBomb
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*

class IceFox(services: MegaServices) : AbstractEnemy(services), IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "IceFox"
        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.LAB)

        private const val STAND_DUR = 1.5f

        private const val SHOOT_DUR = 2f
        private const val SHOOT_DUR_HARD = 3f
        private const val SHOTS = 3
        private const val SHOTS_HARD = 6
        private const val SHOOT_DELAY = 0.5f
        private const val SHOOT_OFFSET_X = 1f
        private const val SHOOT_OFFSET_Y = 0.75f
        private const val SHOOT_X_VEL = 8f
        private const val SHOOT_Y_VEL = 5f

        private val animDefs = orderedMapOf(
            "stand" pairTo AnimationDef(2, 1, gdxArrayOf(1f, 0.5f), false),
            "shoot" pairTo AnimationDef()
        )
        private val regions = ObjectMap<String, TextureRegion>()

        private val ANIMATION_KEYS = SpriteSkin.entries.map { skin ->
            IceFoxState.entries.map { state ->
                skin.regionName(
                    tag = TAG,
                    key = state.name.lowercase()
                )
            }.toTypedArray()
        }.toTypedArray()

        private fun animationKey(skin: SpriteSkin, state: IceFoxState) = ANIMATION_KEYS[skin.ordinal][state.ordinal]
    }

    private enum class IceFoxState { STAND, SHOOT }

    override lateinit var facing: Facing

    private val loop = Loop(IceFoxState.entries.toGdxArray())
    private val currentState: IceFoxState
        get() = loop.getCurrent()

    private lateinit var timers: ObjectMap<IceFoxState, Timer>
    private var shots = SHOTS
    private var skin = SpriteSkin.DEFAULT

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            SKINS.forEach { skin ->
                animDefs.keys().forEach { key ->
                    val name = skin.regionName(TAG, key)
                    regions.put(name, atlas.findRegion(name))
                }
            }
        }
        super.init()
        addComponent(defineAnimationsComponent())
        timers = defineTimers()
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        skin = SpriteSkin.of(TAG, spawnProps, SKINS)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)

        FacingUtils.setFacingOf(this)

        loop.reset()

        timers[IceFoxState.STAND]!!.reset()
        timers[IceFoxState.SHOOT]!!.resetDuration(if (services.gameState.hardMode) SHOOT_DUR_HARD else SHOOT_DUR)
        shots = if (services.gameState.getDifficultyMode() == DifficultyMode.HARD) SHOTS_HARD else SHOTS
    }

    private fun defineTimers() = orderedMapOf(
        IceFoxState.STAND pairTo Timer(STAND_DUR),
        IceFoxState.SHOOT pairTo Timer(SHOOT_DUR).also { timer ->
            for (i in 1..maxOf(SHOTS, SHOTS_HARD)) {
                val time = i * SHOOT_DELAY
                val runnable = TimeMarkedRunnable(time) { if (i <= shots) shoot() }
                timer.addRunnable(runnable)
            }
        }
    )

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    override fun editDamageFrom(damager: IDamagerEntity, baseDamage: Int) = when (damager) {
        is IFireEntity -> ConstVals.MAX_HEALTH
        is IFreezerEntity -> 1
        else -> baseDamage
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (services.gameCamera.rotating) return@add

            val timer = timers[currentState]
            timer.update(delta)
            if (timer.isFinished()) {
                loop.next()
                timer.reset()
            }

            if (currentState == IceFoxState.STAND) FacingUtils.setFacingOf(this)
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(1.5f * ConstVals.PPM, ConstVals.PPM.toFloat())
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(3f * ConstVals.PPM, 2f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.hidden = damageBlink
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            val position = Position.BOTTOM_CENTER
            sprite.setPosition(body.getPositionPoint(position), position)
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    animationKey(
                        skin = skin,
                        state = currentState
                    )
                }
                .applyToAnimations { animations ->
                    SKINS.forEach { skin ->
                        animDefs.forEach { entry ->
                            val key = skin.regionName(TAG, entry.key)
                            val (rows, columns, durations, loop) = entry.value
                            animations.put(key, Animation(regions[key], rows, columns, durations, loop))
                        }
                    }
                }
                .build()
        )
        .build()

    private fun shoot() {
        GameLogger.debug(TAG, "shoot()")

        val spawn = body.getCenter()
            .add(SHOOT_OFFSET_X * facing.value * ConstVals.PPM, SHOOT_OFFSET_Y * ConstVals.PPM)

        val impulse = GameObjectPools.fetch(Vector2::class)
            .set(SHOOT_X_VEL * facing.value, SHOOT_Y_VEL)
            .scl(ConstVals.PPM.toFloat())

        val bomb = MegaEntityFactory.fetch(IceBomb::class)!!
        bomb.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.IMPULSE pairTo impulse,
                ConstKeys.COLOR pairTo skin.name
            )
        )

        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.CHILL_SHOOT_SOUND, false)
    }
}
