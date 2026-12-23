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
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.state.EnumStateMachineBuilder
import com.maverick.game.engine.state.StateMachine
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.damage.DamageNegotiation
import com.megaman.maverick.game.damage.IDamageNegotiator
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.explosions.ChargedShotExplosion
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.explosions.IceShard
import com.megaman.maverick.game.entities.explosions.SpreadExplosion
import com.megaman.maverick.game.entities.hazards.MagmaFlame
import com.megaman.maverick.game.entities.hazards.SmallIceCube
import com.megaman.maverick.game.entities.projectiles.*
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import kotlin.math.sign
import kotlin.reflect.KClass

class Cactus(services: MegaServices) : AbstractEnemy(services), IAnimatedEntity, IFreezableEntity, IFaceable {

    companion object {
        const val TAG = "Cactus"

        private const val TURN_DUR = 0.3f
        private const val FLASH_DUR = 1f
        private const val FACING_DUR = 1f

        private const val NEEDLES = 5
        private const val NEEDLE_GRAV = -15.0f
        private const val NEEDLE_IMPULSE = 10f
        private const val NEEDLE_Y_OFFSET = 0.1f

        private const val SHED_NEEDLE_INTERVAL_BIG = 0.5f
        private const val SHED_NEEDLE_INTERVAL_SMALL = 0.75f
        private const val SHED_NEEDLE_GRAV = -15f
        private const val SHED_NEEDLE_KICK_X = 1f
        private const val SHED_NEEDLE_KICK_Y = 3f
        private const val SHED_NEEDLE_X_SPREAD = 0.3f
        private const val SHED_NEEDLE_TOP_OFFSET = 0.25f

        private const val SQUINT_PREFIX = "squint_"
        private const val FROZEN_KEY = "frozen"

        private const val SCANNER_RADIUS = 8f

        private val angles = gdxArrayOf(80f, 45f, 0f, 315f, 280f)
        private val xOffsets = gdxArrayOf(-0.2f, -0.1f, 0f, 0.1f, 0.2f)

        private val damagers = objectMapOf<KClass<out IDamagerEntity>, DamageNegotiation>(
            Bullet::class pairTo dmgNeg(10),
            ProtoBuster::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            PlayerSabreSlash::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            ArigockBall::class pairTo dmgNeg(10),
            CactusMissile::class pairTo dmgNeg(10),
            LampeonBullet::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            MagmaFlame::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            MagmaWave::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            ChargedShot::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            ChargedShotExplosion::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            SmallGreenMissile::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            Explosion::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            Spiky::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            SpreadExplosion::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            MoonScythe::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            Fireball::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            SmallGreenMissile::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            SmallIceCube::class pairTo dmgNeg(5),
            SlashWave::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            PreciousGem::class pairTo dmgNeg(15),
            Axe::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            ReactorShot::class pairTo dmgNeg(ConstVals.MAX_HEALTH)
        )

        private val animDefs = orderedMapOf(
            "idle" pairTo AnimationDef(),
            "turn_left" pairTo AnimationDef(3, 1, 0.1f, false),
            "turn_right" pairTo AnimationDef(3, 1, 0.1f, false),
            "left" pairTo AnimationDef(1, 2, gdxArrayOf(1f, 0.15f), true),
            "right" pairTo AnimationDef(1, 2, gdxArrayOf(1f, 0.15f), true),
            "flash_left" pairTo AnimationDef(1, 3, 0.05f, true),
            "flash_right" pairTo AnimationDef(1, 3, 0.05f, true),
            FROZEN_KEY pairTo AnimationDef()
        )
        private val regions = ObjectMap<String, TextureRegion>()

        private val ANIMATION_KEYS = CactusType.entries.map { type ->
            CactusState.entries.map { state ->
                Facing.entries.map { facing ->
                    arrayOf(
                        buildAnimationKey(
                            type = type,
                            state = state,
                            facing = facing,
                            exposedToStorm = false
                        ),
                        buildAnimationKey(
                            type = type,
                            state = state,
                            facing = facing,
                            exposedToStorm = true
                        )
                    )
                }.toTypedArray()
            }.toTypedArray()
        }.toTypedArray()

        private fun animationKey(type: CactusType, state: CactusState, facing: Facing, exposedToStorm: Boolean) =
            ANIMATION_KEYS[type.ordinal][state.ordinal][facing.ordinal][if (exposedToStorm) 1 else 0]

        private fun buildAnimationKey(
            type: CactusType,
            state: CactusState,
            facing: Facing,
            exposedToStorm: Boolean
        ): String {
            val part1 = type.name.lowercase()
            val part2 = when (state) {
                CactusState.IDLE -> "idle"
                CactusState.TURN -> "turn_${facing.opposite().name.lowercase()}"
                CactusState.FLASH -> "flash_${facing.name.lowercase()}"
                CactusState.FROZEN -> FROZEN_KEY
                else -> facing.name.lowercase()
            }
            val squint = exposedToStorm && part2 != FROZEN_KEY
            return if (squint) "$part1/$SQUINT_PREFIX$part2" else "$part1/$part2"
        }
    }

    private enum class CactusState { IDLE, TURN, FACING, FLASH, FROZEN }

    private enum class CactusType { BIG, SMALL }

    override val damageNegotiator: IDamageNegotiator = object : IDamageNegotiator {

        override fun get(damager: IDamagerEntity) = damagers[damager::class]?.get(damager) ?: 0
    }

    override lateinit var facing: Facing

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(
        this,
        onFrozen = {
            stateMachine.reset()
            stateTimers.values().forEach { it.reset() }
        }
    )

    private lateinit var stateMachine: StateMachine<CactusState>
    private val currentState: CactusState
        get() = stateMachine.getCurrentElement()
    private val stateTimers = orderedMapOf(
        CactusState.TURN pairTo Timer(TURN_DUR),
        CactusState.FLASH pairTo Timer(FLASH_DUR),
        CactusState.FACING pairTo Timer(FACING_DUR),
        CactusState.FROZEN pairTo Timer(ConstVals.STANDARD_FROZEN_DUR)
    )

    private lateinit var type: CactusType

    private var exposedToStorm = false
    private val shedNeedleTimer = Timer(SHED_NEEDLE_INTERVAL_BIG)
    private lateinit var pushComponent: PushComponent

    private val scanner = GameCircle().setRadius(SCANNER_RADIUS * ConstVals.PPM).also { it.drawingColor = Color.GRAY }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            CactusType.entries.forEach { type ->
                animKeys().forEach { key ->
                    val fullKey = "${type.name.lowercase()}/$key"
                    regions.put(fullKey, atlas.findRegion("$TAG/$fullKey"))
                }
            }
        }
        super.init()
        stateMachine = buildStateMachine()
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        pushComponent = PushComponent(body, objectMapOf(PushKind.STORM pairTo 0f))
        addComponent(pushComponent)
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val big = spawnProps.getOrDefault(ConstKeys.BIG, true, Boolean::class)
        type = if (big) CactusType.BIG else CactusType.SMALL

        body.setHeight((if (big) 2.5f else 1.5f) * ConstVals.PPM)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)

        stateMachine.reset()
        stateTimers.values().forEach { it.reset() }

        frozen = false

        FacingUtils.setFacingOf(this)

        exposedToStorm = false
        shedNeedleTimer.resetDuration(if (big) SHED_NEEDLE_INTERVAL_BIG else SHED_NEEDLE_INTERVAL_SMALL)
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) =
        damagers.containsKey(damager::class) || super.canBeDamagedBy(damager)

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            scanner.setCenter(body.getCenter())

            if (stateTimers.containsKey(currentState)) {
                val stateTimer = stateTimers[currentState]!!
                stateTimer.update(delta)
                if (stateTimer.isFinished()) {
                    GameLogger.debug(TAG, "update(): currentState=$currentState, state timer is finished")
                    stateMachine.next()
                }
            }

            when (currentState) {
                CactusState.IDLE -> if (isMegamanInScanner()) {
                    GameLogger.debug(TAG, "update(): currentState=$currentState, megaman is in scanner")
                    stateMachine.next()
                }
                CactusState.FACING -> if (!isMegamanInScanner() || shouldTurn()) {
                    GameLogger.debug(TAG, "update(): currentState=$currentState, megaman not in scanner OR should turn")
                    stateMachine.next()
                }
                else -> {}
            }

            updateStorm(delta)
        }
    }

    private fun updateStorm(delta: Float) {
        val pushX = pushComponent.sourceVelocityX(PushKind.STORM)
        exposedToStorm = pushX != 0f
        if (frozen || !pushComponent.isFullPush(PushKind.STORM)) {
            shedNeedleTimer.reset()
            return
        }
        shedNeedleTimer.update(delta)
        if (!shedNeedleTimer.isFinished()) return
        shedNeedle(sign(pushX))
        shedNeedleTimer.reset()
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setWidth(ConstVals.PPM.toFloat())

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }
        debugShapes.add { scanner }

        val frozenFixture = Fixture(body, FixtureType.SHIELD, GameRectangle())
        body.addFixture(frozenFixture)

        body.preProcess.put(ConstKeys.DEFAULT) {
            body.forEachFixture { ((it as Fixture).rawShape as GameRectangle).set(body) }
            frozenFixture.setActive(frozen)
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this, body, BodyFixtureDef.Companion.of(
                FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE
            )
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1))
                .also { sprite -> sprite.setSize(2f * ConstVals.PPM, 3f * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            val position = Position.BOTTOM_CENTER
            sprite.setPosition(body.getPositionPoint(position), position)

            sprite.hidden = damageBlink
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    animationKey(
                        type = type,
                        state = currentState,
                        facing = facing,
                        exposedToStorm = exposedToStorm
                    )
                }
                .applyToAnimations { animations ->
                    animKeys().forEach { key ->
                        val (rows, columns, durations, loop) = animDefs[key.removePrefix(SQUINT_PREFIX)]!!
                        CactusType.entries.forEach { type ->
                            val fullKey = "${type.name.lowercase()}/$key"
                            try {
                                animations.put(fullKey, Animation(regions[fullKey], rows, columns, durations, loop))
                            } catch (e: Exception) {
                                val regionsLog = regions.entries().map map@{ entry ->
                                    val key = entry.key
                                    val defined = entry.value != null
                                    return@map key pairTo defined
                                }
                                throw Exception("Failed to put animation: fullKey=$fullKey, regions=$regionsLog", e)
                            }
                        }
                    }
                }
                .build()
        )
        .build()

    private fun buildStateMachine() = EnumStateMachineBuilder.create<CactusState>()
        .onChangeState(this::onChangeState)
        .initialState(CactusState.IDLE)
        // idle
        .transition(CactusState.IDLE, CactusState.FROZEN) { frozen }
        .transition(CactusState.IDLE, CactusState.IDLE) { !isMegamanInScanner() }
        .transition(CactusState.IDLE, CactusState.TURN) { shouldTurn() }
        .transition(CactusState.IDLE, CactusState.FACING) { true }
        // turn
        .transition(CactusState.TURN, CactusState.FROZEN) { frozen }
        .transition(CactusState.TURN, CactusState.FACING) { true }
        // facing
        .transition(CactusState.FACING, CactusState.FROZEN) { frozen }
        .transition(CactusState.FACING, CactusState.IDLE) { !isMegamanInScanner() }
        .transition(CactusState.FACING, CactusState.TURN) { shouldTurn() }
        .transition(CactusState.FACING, CactusState.FLASH) { true }
        // flash
        .transition(CactusState.FLASH, CactusState.FROZEN) { frozen }
        .transition(CactusState.FLASH, CactusState.IDLE) { !isMegamanInScanner() }
        .transition(CactusState.FLASH, CactusState.TURN) { shouldTurn() }
        .transition(CactusState.FLASH, CactusState.FACING) { true }
        // frozen
        .transition(CactusState.FROZEN, CactusState.IDLE) { !isMegamanInScanner() }
        .transition(CactusState.FROZEN, CactusState.FACING) { true }
        // build
        .build()

    private fun onChangeState(current: CactusState, previous: CactusState) {
        GameLogger.debug(TAG, "onChangeState(): current=$current, previous=$previous")

        stateTimers[current]?.reset()
        if (previous != CactusState.FROZEN) stateTimers[previous]?.reset()

        if (current == CactusState.FACING && previous == CactusState.TURN) {
            GameLogger.debug(TAG, "onChangeState(): swap facing")
            swapFacing()
        }

        if (previous == CactusState.FLASH) {
            GameLogger.debug(TAG, "onChangeState(): spawn needles")
            spawnNeedles()
        } else if (previous == CactusState.FROZEN) {
            IceShard.spawn5(body.getCenter(), SmallIceCube.TAG)
            damageTimer.reset()
        }
    }

    private fun animKeys(): Array<String> {
        val keys = Array<String>()
        animDefs.keys().forEach { key ->
            keys.add(key)
            if (key != FROZEN_KEY) keys.add("$SQUINT_PREFIX$key")
        }
        return keys
    }

    private fun shouldTurn() = facing != FacingUtils.getPreferredFacingFor(this)

    private fun isMegamanInScanner() = players.anyLive { player -> player.body.getBounds().overlaps(scanner) }

    private fun spawnNeedles() {
        val indexStep = when (type) {
            CactusType.BIG -> 1
            CactusType.SMALL -> 2
        }

        for (i in 0 until NEEDLES step indexStep) {
            val xOffset = xOffsets[i]

            val position = body.getCenter().add(xOffset * ConstVals.PPM, NEEDLE_Y_OFFSET * ConstVals.PPM)

            val angle = angles[i]

            val impulse = GameObjectPools.fetch(Vector2::class)
                .set(0f, NEEDLE_IMPULSE * ConstVals.PPM)
                .rotateDeg(angle)

            GameLogger.debug(TAG, "spawnNeedles(): i=$i, position=$position, impulse=$impulse")

            val needle = MegaEntityFactory.fetch(Needle::class)!!
            needle.spawn(
                props(
                    ConstKeys.OWNER pairTo this,
                    ConstKeys.IMPULSE pairTo impulse,
                    ConstKeys.POSITION pairTo position,
                    ConstKeys.GRAVITY pairTo NEEDLE_GRAV * ConstVals.PPM
                )
            )
        }
    }

    private fun shedNeedle(downwind: Float) {
        val position = body.getPositionPoint(Position.TOP_CENTER).add(
            services.random.nextFloat(-SHED_NEEDLE_X_SPREAD, SHED_NEEDLE_X_SPREAD) * ConstVals.PPM,
            -SHED_NEEDLE_TOP_OFFSET * ConstVals.PPM
        )
        val impulse = GameObjectPools.fetch(Vector2::class)
            .set(downwind * SHED_NEEDLE_KICK_X * ConstVals.PPM, SHED_NEEDLE_KICK_Y * ConstVals.PPM)
        GameLogger.debug(TAG, "shedNeedle(): position=$position, impulse=$impulse")
        MegaEntityFactory.fetch(Needle::class)!!.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.IMPULSE pairTo impulse,
                ConstKeys.POSITION pairTo position,
                ConstKeys.GRAVITY pairTo SHED_NEEDLE_GRAV * ConstVals.PPM
            )
        )
    }
}
