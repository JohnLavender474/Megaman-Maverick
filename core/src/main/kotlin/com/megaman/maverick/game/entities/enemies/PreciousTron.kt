package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.toGameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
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
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.PreciousBlock
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.PreciousGem
import com.megaman.maverick.game.entities.projectiles.PreciousGem.PreciousGemColor
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import java.util.*

// This isn't a "big" enemy, but his size is set to "LARGE" so that he is more powerful against weapons
class PreciousTron(services: MegaServices) : AbstractEnemy(services, size = Size.LARGE), IFreezableEntity,
    IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "PreciousTron"

        private const val APPEAR_DUR = 0.4f
        private const val DISAPPEAR_DUR = 0.4f
        private const val SHOOT_DUR = 1.25f
        private const val SHOOT_DUR_HARD = 0.75f
        private const val STAND_DUR = 0.5f
        private const val STAND_DUR_HARD = 0.35f

        private const val SHOOT_TIME = 0.25f

        private const val GRAVITY = -37.5f
        private const val GROUND_GRAV = -1.5f

        private const val MAX_RAND_POS_CANDIDATES = 3

        private const val GEM_CULL_TIME = 0.5f
        private const val GEM_THROW_SPEED = 10f
        private const val THROW_GEM_OFFSET_X = 2f

        private val GEM_COLORS = PreciousGemColor.entries.toGdxArray()

        private val animDefs = objectMapOf<String, AnimationDef>(
            "frozen" pairTo AnimationDef(),
            "disappear" pairTo AnimationDef(2, 2, 0.1f, false),
            "appear" pairTo AnimationDef(2, 2, 0.1f, false),
            "shoot" pairTo AnimationDef(3, 2, 0.05f, false),
            "stand" pairTo AnimationDef(),
            "fall" pairTo AnimationDef()
        )
        private val regions = ObjectMap<String, TextureRegion>()
        private val STATE_KEYS = PreciousTronState.entries.map { it.name.lowercase() }.toTypedArray()
    }

    private enum class PreciousTronState { APPEAR, STAND, SHOOT, DISAPPEAR, FALL }

    override lateinit var facing: Facing

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(
        this,
        onFrozen = { stateMachine.reset() }
    )

    private lateinit var stateMachine: StateMachine<PreciousTronState>
    private val currentState: PreciousTronState
        get() = stateMachine.getCurrentElement()

    private val timers: ObjectMap<PreciousTronState, Timer> = orderedMapOf(
        PreciousTronState.APPEAR pairTo Timer(APPEAR_DUR),
        PreciousTronState.DISAPPEAR pairTo Timer(DISAPPEAR_DUR),
        PreciousTronState.SHOOT pairTo Timer(SHOOT_DUR).addRunnable(TimeMarkedRunnable(SHOOT_TIME) { throwGem() }),
        PreciousTronState.STAND pairTo Timer(STAND_DUR)
    )

    private val cullBounds = GameRectangle()
    private val cullBoundsSupplier: () -> GameRectangle = { cullBounds }

    private val currentPosition = Vector2()
    private val positions = OwnedArray { Vector2() }
    private val positionQueue = PriorityQueue(Comparator<Vector2> compare@{ o1, o2 ->
        val dist1 = o1.dst2(targetPlayer.body.getCenter())
        val dist2 = o2.dst2(targetPlayer.body.getCenter())
        return@compare dist1.compareTo(dist2)
    })

    private val tempVec2Arr = Array<Vector2>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        super.init()
        addComponent(defineAnimationsComponent())
        stateMachine = buildStateMachine()
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")

        if (spawnProps.containsKey("${ConstKeys.CULL}_${ConstKeys.BOUNDS}")) {
            spawnProps.get(
                "${ConstKeys.CULL}_${ConstKeys.BOUNDS}",
                RectangleMapObject::class
            )!!.rectangle.toGameRectangle(cullBounds)

            spawnProps.put(
                "${ConstKeys.CULL}_${ConstKeys.BOUNDS}_${ConstKeys.SUPPLIER}",
                cullBoundsSupplier
            )
        }

        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(
            ConstKeys.SPAWN,
            RectangleMapObject::class
        )!!.rectangle.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)
        currentPosition.set(spawn)

        val hardMode = services.gameState.getDifficultyMode() == DifficultyMode.HARD

        timers[PreciousTronState.APPEAR].reset()
        timers[PreciousTronState.DISAPPEAR].reset()
        timers[PreciousTronState.SHOOT].resetDuration(if (hardMode) SHOOT_DUR_HARD else SHOOT_DUR)
        timers[PreciousTronState.STAND].resetDuration(if (hardMode) STAND_DUR_HARD else STAND_DUR)

        stateMachine.reset()

        FacingUtils.setFacingOf(this)

        spawnProps.forEach { key, value ->
            if (key.toString().contains(ConstKeys.POSITION)) {
                (value as RectangleMapObject)
                    .rectangle
                    .toGameRectangle()
                    .getPositionPoint(Position.BOTTOM_CENTER, positions.add())
            }
        }

        GameLogger.debug(TAG, "onSpawn(): currentPosition=$currentPosition, positions=${positions.size}")

        frozen = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        positionQueue.clear()
        positions.clear()

        currentPosition.setZero()

        tempVec2Arr.clear()

        frozen = false
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (frozen) return@add

            when (currentState) {
                PreciousTronState.FALL ->
                    if (body.physics.velocity.y <= 0f && body.isSensing(BodySense.FEET_ON_GROUND))
                        stateMachine.next()
                else -> {
                    if (currentState.equalsAny(PreciousTronState.STAND)) FacingUtils.setFacingOf(this)

                    val timer = timers[currentState]
                    timer.update(delta)
                    if (timer.isFinished()) stateMachine.next()
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.setSize(1f * ConstVals.PPM, 2f * ConstVals.PPM)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.5f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        body.preProcess.put(ConstKeys.DEFAULT) {
            body.physics.gravity.y = ConstVals.PPM * when {
                !body.isSensing(BodySense.FEET_ON_GROUND) && currentState == PreciousTronState.FALL -> GRAVITY
                else -> GROUND_GRAV
            }

            if (currentState.equalsAny(PreciousTronState.APPEAR, PreciousTronState.DISAPPEAR))
                body.physics.velocity.setZero()

            val active = currentState.equalsAny(
                PreciousTronState.STAND, PreciousTronState.FALL, PreciousTronState.SHOOT
            )
            body.forEachFixture { it.setActive(active) }
        }

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { it.setSize(3f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            val position = Position.BOTTOM_CENTER
            sprite.setPosition(body.getPositionPoint(position), position)
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            sprite.hidden = damageBlink
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { if (frozen) "frozen" else STATE_KEYS[currentState.ordinal] }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(animDefs, animations, regions)
                }
                .build()
        )
        .build()

    private fun buildStateMachine() = EnumStateMachineBuilder
        .create<PreciousTronState>()
        .onChangeState(this::onChangeState)
        .initialState(PreciousTronState.APPEAR)
        .transition(PreciousTronState.APPEAR, PreciousTronState.STAND) {
            body.isSensing(BodySense.FEET_ON_GROUND)
        }
        .transition(PreciousTronState.APPEAR, PreciousTronState.FALL) { true }
        .transition(PreciousTronState.FALL, PreciousTronState.STAND) {
            body.physics.velocity.y <= 0f && body.isSensing(BodySense.FEET_ON_GROUND)
        }
        .transition(PreciousTronState.STAND, PreciousTronState.SHOOT) { true }
        .transition(PreciousTronState.SHOOT, PreciousTronState.DISAPPEAR) { true }
        .transition(PreciousTronState.DISAPPEAR, PreciousTronState.APPEAR) { true }
        .build()

    private fun onChangeState(current: PreciousTronState, previous: PreciousTronState) {
        GameLogger.debug(TAG, "onChangeState(): current=$current, previous=$previous")
        timers[previous]?.reset()
        if (current == PreciousTronState.APPEAR) setNextPosition()
    }

    private fun throwGem() {
        FacingUtils.setFacingOf(this)

        GameLogger.debug(TAG, "throwGems(): facing=$facing")

        val spawn = body.getCenter().add(ConstVals.PPM.toFloat() * facing.value, 0.1f * ConstVals.PPM)

        val offset = GameObjectPools.fetch(Vector2::class)
            .set(THROW_GEM_OFFSET_X * facing.value, 0f)

        val target = GameObjectPools.fetch(Vector2::class)
            .set(spawn)
            .add(offset.x * ConstVals.PPM, offset.y * ConstVals.PPM)

        val color = services.random.pick(GEM_COLORS)

        val speed = GEM_THROW_SPEED * ConstVals.PPM

        val gem = MegaEntityFactory.fetch(PreciousGem::class)!!
        gem.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.COLOR pairTo color,
                ConstKeys.SPEED pairTo speed,
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.CULL_TIME pairTo GEM_CULL_TIME,
                "${ConstKeys.FIRST}_${ConstKeys.TARGET}" pairTo target,
                "${ConstKeys.BLOCK}_${ConstKeys.SHATTER}" pairTo true,
                "${ConstKeys.SHIELD}_${ConstKeys.SHATTER}" pairTo objectSetOf(
                    Axe::class,
                    // TODO: this shield shatter set names Megaman only, so it misses X and Protoman (item 030)
                    Megaman::class,
                    PreciousBlock::class
                )
            )
        )

        gem.putProperty(ConstKeys.SPIN, false)
        gem.secondTargetSupplier = { targetPlayer.body.getCenter() }
    }

    private fun setNextPosition() {
        positions.forEach { positionQueue.add(it) }

        GameLogger.debug(TAG, "setNextPosition(): positionQueue=$positionQueue")

        var candidateCount = 0
        val candidates = tempVec2Arr

        while (!positionQueue.isEmpty() && candidateCount < MAX_RAND_POS_CANDIDATES) {
            val candidate = positionQueue.poll()
            candidates.add(candidate)
            candidateCount++
        }

        GameLogger.debug(TAG, "setNextPosition(): candidates=$candidates")

        val nextPosition = services.random.pick(candidates)
        body.setBottomCenterToPoint(nextPosition)
        currentPosition.set(nextPosition)

        GameLogger.debug(TAG, "setNextPosition(): nextPosition=$nextPosition")

        positionQueue.clear()
        candidates.clear()
    }
}
