package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.Triangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IDrawableShapesEntity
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
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.blocks.CrackMasks
import com.megaman.maverick.game.entities.blocks.CrackableBlock
import com.megaman.maverick.game.entities.blocks.DrillableBlock
import com.megaman.maverick.game.entities.blocks.DrillableBlockCrackKind
import com.megaman.maverick.game.entities.blocks.WallCrack
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.projectiles.Rock
import com.megaman.maverick.game.entities.projectiles.Rock.RockSize
import com.megaman.maverick.game.entities.utils.TickFrames
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getBoundingRectangle
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

class DrillTankXT(services: MegaServices) : AbstractEnemy(services), IAnimatedEntity, IDrawableShapesEntity, IFaceable {

    companion object {
        const val TAG = "DrillTankXT"

        private const val AWAKEN_RADIUS = 6f
        private const val AWAKEN_DUR = 0.25f

        private const val THRUST_DUR = 0.25f
        private const val GRIND_DUR = 0.5f
        private const val PULL_BACK_DUR = 0.25f
        private const val DRILL_DUR = THRUST_DUR + GRIND_DUR + PULL_BACK_DUR
        private const val MAX_THRUST_ART_PX = 16
        private const val GRIND_SHAKE_DUR = 0.05f
        private const val DRILL_ROCKS = 4
        private const val DRILL_OFFSET_X = 1f
        private const val DRILL_OFFSET_Y = -0.35f
        private const val DRILL_ROCK_MIN_X_IMPULSE = -2f
        private const val DRILL_ROCK_MAX_X_IMPULSE = 8f
        private const val DRILL_ROCK_MIN_Y_IMPULSE = 4f
        private const val DRILL_ROCK_MAX_Y_IMPULSE = 12f
        private const val DRILL_COLUMN_CELLS = 2
        private const val DRILLED_CELL_SHAKE = 0.0625f * ConstVals.PPM
        private const val DRILLED_CELL_SHAKE_DUR = 0.05f
        private const val UPPER_CELL_SHAKE = 0.0625f * ConstVals.PPM
        private const val UPPER_CELL_SHAKE_DUR = 0.1f

        private const val DIE_DUR = 1f
        private const val DIE_EXPLOSIONS = 4

        private const val MOVE_SPEED = 2f
        private const val MOVE_PAUSE_ON_SWAP_FACING = 0.5f

        private const val GRAVITY = 22.5f
        private const val GROUND_GRAVITY = 1.5f

        private const val BODY_SPRITE_WIDTH = 3f * ConstVals.PPM
        private const val BODY_SPRITE_HEIGHT = 2f * ConstVals.PPM
        private const val BODY_ART_WIDTH = 48
        private const val BODY_ART_HEIGHT = 32

        private const val DRILL_SPRITE_KEY = "drill_spin"
        private const val DRILL_SPRITE_PRIORITY_VALUE = -1
        private const val DRILL_ART_WIDTH = 41
        private const val DRILL_ART_HEIGHT = 11
        private const val DRILL_SPIN_FRAMES = 3
        private const val DRILL_SPIN_MOVE_FRAME_DUR = 0.1f
        private const val DRILL_SPIN_GRIND_FRAME_DUR = 0.05f

        private const val SEE_THROUGH_SPRITE_KEY = "see_through"

        private const val HOUSING_SPRITE_KEY = "drill_housing"
        private const val HOUSING_ART_WIDTH = 7
        private const val HOUSING_ART_HEIGHT = 11
        private const val HOUSING_FRAMES = 7
        private const val HOUSING_ART_X = 18

        private const val DRILL_HOT_SPRITE_KEY = "drill_spin_hot"
        private const val DRILL_WARM_LEVEL = 0
        private const val DRILL_HOT_LEVEL = 1
        private const val DRILL_HOT_LEVELS = 2
        private const val DRILL_WARM_DUR = 0.1f

        private const val CONE_LENGTH = 1.5625f * ConstVals.PPM
        private const val CONE_HEIGHT = 0.6875f * ConstVals.PPM
        private const val CONE_TIP_Y = 0.34375f * ConstVals.PPM

        private const val EFFECT_ART_WIDTH = 16
        private const val EFFECT_ART_HEIGHT = 24

        private const val SPARKS_SPRITE_KEY = "grind_sparks"
        private const val SPARKS_SPRITE_PRIORITY_VALUE = 1
        private const val SPARKS_FRAMES = 10
        private const val SPARKS_LOOP_START = 5
        private const val SPARKS_FRAME_DUR = 0.05f

        private const val GRIT_SPRITE_KEY = "grit_puff"
        private const val GRIT_SPRITE_PRIORITY_VALUE = 2
        private const val GRIT_FRAMES = 5
        private const val GRIT_FRAME_DUR = DRILL_DUR / DRILL_ROCKS / GRIT_FRAMES

        private val animDefs = orderedMapOf(
            "sleep" pairTo AnimationDef(),
            "surprised" pairTo AnimationDef(),
            "move" pairTo AnimationDef(3, 1, 0.1f, true),
            "drill" pairTo AnimationDef(),
            "die" pairTo AnimationDef()
        )
        private val regionKeys = gdxArrayOf(
            "sleep", "surprised", "move", "die", DRILL_SPRITE_KEY, DRILL_HOT_SPRITE_KEY, SPARKS_SPRITE_KEY,
            GRIT_SPRITE_KEY, HOUSING_SPRITE_KEY
        )
        private val regions = ObjectMap<String, TextureRegion>()
        private val STATE_KEYS = DrillTankXTState.entries.map { it.name.lowercase() }.toTypedArray()
        private val drillSpinFrames = Array<TextureRegion>()
        private val drillHotFrames = Array<TextureRegion>()
        private val sparksFrames = Array<TextureRegion>()
        private val gritFrames = Array<TextureRegion>()
        private val housingFrames = Array<TextureRegion>()
    }

    private enum class DrillTankXTState { SLEEP, SURPRISED, MOVE, DRILL, DIE }

    override lateinit var facing: Facing

    private lateinit var state: DrillTankXTState
    private val stateTimers = orderedMapOf(
        DrillTankXTState.SURPRISED pairTo Timer(AWAKEN_DUR),
        DrillTankXTState.DRILL pairTo Timer(DRILL_DUR).also { timer ->
            val offset = DRILL_DUR / DRILL_ROCKS
            for (i in 0 until DRILL_ROCKS) {
                val time = i * offset
                val runnable = TimeMarkedRunnable(time) { spawnRock(i % 2 == 0) }
                timer.addRunnable(runnable)
            }
            timer.addRunnable(TimeMarkedRunnable(THRUST_DUR) { startGrind() })
            timer.addRunnable(TimeMarkedRunnable(THRUST_DUR + GRIND_DUR) { endGrind() })
        },
        DrillTankXTState.DIE pairTo Timer(DIE_DUR).also { timer ->
            val offset = DIE_DUR / DIE_EXPLOSIONS
            for (i in 0 until DIE_EXPLOSIONS) {
                val time = i * offset
                val runnable = TimeMarkedRunnable(time) { spawnExplosion() }
                timer.addRunnable(runnable)
            }
        }
    )

    private val movePauseOnSwapFacing = Timer(MOVE_PAUSE_ON_SWAP_FACING)

    private val awakenArea = GameCircle().setRadius(AWAKEN_RADIUS * ConstVals.PPM)

    private lateinit var drillTipFixture: Fixture
    private val drillCone = Triangle()
    private val drillBlocks = ObjectSet<Block>()
    private val canDrillBlock: Boolean
        get() = !drillBlocks.isEmpty && body.isSensing(BodySense.FEET_ON_GROUND)

    private var drillSpinTime = 0f
    private var drilledBlock: Block? = null
    private var drillFaceX = 0f
    private var isDrillGrinding = false
    private var grindFloorY = 0f
    private val grindCracks = Array<WallCrack>()
    private val drilledCells = Array<DrillableBlock>()
    private val drilledCellCracks = Array<WallCrack>()
    private val seeThroughSprites = Array<GameSprite>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            AnimationUtils.loadRegions(
                tag = TAG,
                atlas = atlas,
                keys = regionKeys,
                regions = regions
            )
            regions.put("drill", TextureRegion(regions["move"], 0, 0, BODY_ART_WIDTH, BODY_ART_HEIGHT))
            regions[DRILL_SPRITE_KEY].splitAndFlatten(
                rows = DRILL_SPIN_FRAMES,
                columns = 1,
                out = drillSpinFrames
            )
            regions[DRILL_HOT_SPRITE_KEY].splitAndFlatten(
                rows = DRILL_HOT_LEVELS * DRILL_SPIN_FRAMES,
                columns = 1,
                out = drillHotFrames
            )
            regions[SPARKS_SPRITE_KEY].splitAndFlatten(
                rows = SPARKS_FRAMES,
                columns = 1,
                out = sparksFrames
            )
            regions[GRIT_SPRITE_KEY].splitAndFlatten(
                rows = GRIT_FRAMES,
                columns = 1,
                out = gritFrames
            )
            regions[HOUSING_SPRITE_KEY].splitAndFlatten(
                rows = HOUSING_FRAMES,
                columns = 1,
                out = housingFrames
            )
        }
        super.init()
        addComponent(defineAnimationsComponent())
        addDebugShapeSupplier { awakenArea }
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)

        setState(DrillTankXTState.SLEEP)
        stateTimers.values().forEach { it.reset() }
        drilledBlock = null
        isDrillGrinding = false
        grindCracks.clear()
        drilledCells.clear()
        drilledCellCracks.clear()

        FacingUtils.setFacingOf(this)
        movePauseOnSwapFacing.setToEnd()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        drillBlocks.clear()
        endGrind()
        drilledBlock = null
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            val stateTimer = stateTimers[state]
            if (stateTimer != null) {
                stateTimer.update(delta)
                if (stateTimer.isFinished()) onFinishStateTimer(stateTimer)
            }

            movePauseOnSwapFacing.update(delta)
            drillSpinTime += delta

            when (state) {
                DrillTankXTState.SLEEP -> {
                    body.physics.velocity.setZero()

                    awakenArea.setCenter(body.getCenter())

                    if (players.anyLive { player -> player.body.getBounds().overlaps(awakenArea) }) {
                        setState(DrillTankXTState.SURPRISED)
                        GameLogger.debug(TAG, "update(): SLEEP -> SURPRISED")
                    }
                }
                DrillTankXTState.MOVE -> {
                    if (movePauseOnSwapFacing.isFinished())
                        body.physics.velocity.x = MOVE_SPEED * ConstVals.PPM * facing.value
                    else body.physics.velocity.x = 0f

                    if (canDrillBlock) {
                        startDrill()
                        drillBlocks.clear()
                        setState(DrillTankXTState.DRILL)
                        GameLogger.debug(TAG, "update(): MOVE -> DRILL")
                    }
                }
                DrillTankXTState.SURPRISED, DrillTankXTState.DRILL, DrillTankXTState.DIE ->
                    body.physics.velocity.setZero()
            }

            if (isDrillGrinding) {
                for (index in 0 until grindCracks.size) grindCracks[index].grow(grindTime())
                for (index in 0 until drilledCells.size) {
                    if (isStillDrilled(index)) shakeCell(drilledCells[index])
                }
            }
            updateDrillCone()
        }
    }

    private fun setState(state: DrillTankXTState) {
        this.state = state
        drillSpinTime = 0f
    }

    private fun startDrill() {
        val tip = drillTipFixture.getShape().getBoundingRectangle().getCenter()
        var block: Block? = null
        for (candidate in drillBlocks) {
            if (block == null || candidate.body.getBounds().contains(tip)) block = candidate
        }
        drilledBlock = block
        drillFaceX = if (isFacing(Facing.LEFT)) block!!.body.getMaxX() else block!!.body.getX()
        GameLogger.debug(TAG, "startDrill(): block=$block, faceX=$drillFaceX")
    }

    private fun startGrind() {
        isDrillGrinding = true
        grindFloorY = body.getY()
        val block = drilledBlock
        val drilledFromLeft = isFacing(Facing.RIGHT)
        if (block is DrillableBlock) drillCellColumn(drilledFromLeft)
        else if (block is CrackableBlock && block.existenceState.liveNow) {
            val crack = block.drill(
                faceX = drillFaceX,
                floorY = grindFloorY,
                drilledFromLeft = drilledFromLeft
            )
            if (crack != null) grindCracks.add(crack)
        }
        for (index in 0 until grindCracks.size) grindCracks[index].grow(0f)
        GameLogger.debug(TAG, "startGrind(): block=$block, cracks=${grindCracks.size}")
    }

    private fun drillCellColumn(drilledFromLeft: Boolean) {
        val x = drillFaceX + facing.value * 0.5f * ConstVals.PPM
        for (row in 0 until DRILL_COLUMN_CELLS) {
            val cell = drillableBlockAt(
                x = x,
                y = grindFloorY + (row + 0.5f) * ConstVals.PPM
            )
            if (cell == null) continue
            val kind = if (row == 0) DrillableBlockCrackKind.DRILL else DrillableBlockCrackKind.VIBRATION
            val crack = cell.drill(
                drilledFromLeft = drilledFromLeft,
                kind = kind
            )
            grindCracks.add(crack)
            drilledCells.add(cell)
            drilledCellCracks.add(crack)
            shakeCell(cell)
        }
    }

    private fun shakeCell(cell: DrillableBlock) {
        val isDrilledCell = cell.crackKind == DrillableBlockCrackKind.DRILL
        val amplitude = if (isDrilledCell) DRILLED_CELL_SHAKE else UPPER_CELL_SHAKE
        val period = if (isDrilledCell) DRILLED_CELL_SHAKE_DUR else UPPER_CELL_SHAKE_DUR
        cell.drawShakeX = if ((grindTime() / period).toInt() % 2 == 0) amplitude else 0f
    }

    private fun drillableBlockAt(x: Float, y: Float): DrillableBlock? {
        val blocks = MegaGameEntities.getOfTag(DrillableBlock.TAG).orderedItems()
        for (index in 0 until blocks.size) {
            val block = blocks[index]
            if (block !is DrillableBlock || !block.existenceState.liveNow) continue
            val containsPoint = block.body.getBounds().contains(
                x = x,
                y = y
            )
            if (containsPoint) return block
        }
        return null
    }

    private fun endGrind() {
        isDrillGrinding = false
        for (index in 0 until grindCracks.size) grindCracks[index].stopGrowing()
        grindCracks.clear()
        for (index in 0 until drilledCells.size) if (isStillDrilled(index)) drilledCells[index].endDrillBout()
        drilledCells.clear()
        drilledCellCracks.clear()
    }

    /**
     * A culled cell is freed to the pool and can spawn again as another cell, so the instance in `drilledCells` is the
     * drilled cell only while it still holds the crack of the bout.
     */
    private fun isStillDrilled(index: Int) = drilledCells[index].crack === drilledCellCracks[index]

    private fun drilledBlockBroken(): Boolean {
        val block = drilledBlock
        return block is DrillableBlock && block.broken
    }

    private fun faceCrack(): WallCrack? {
        if (state != DrillTankXTState.DRILL) return null
        val drilledFromLeft = isFacing(Facing.RIGHT)
        return when (val block = drilledBlock) {
            is CrackableBlock -> block.crackAt(
                faceX = drillFaceX,
                floorY = body.getY(),
                drilledFromLeft = drilledFromLeft
            )
            is DrillableBlock -> {
                val crack = block.crack
                if (block.broken || crack == null || block.crackKind != DrillableBlockCrackKind.DRILL ||
                    crack.drilledFromLeft != drilledFromLeft
                ) null else crack
            }
            else -> null
        }
    }

    private fun grindTime() = stateTimers[DrillTankXTState.DRILL]!!.time - THRUST_DUR

    private fun thrustArtPixels(): Int {
        if (state != DrillTankXTState.DRILL) return 0
        val time = stateTimers[DrillTankXTState.DRILL]!!.time
        return when {
            time < THRUST_DUR -> (MAX_THRUST_ART_PX * time / THRUST_DUR).toInt()
            time < THRUST_DUR + GRIND_DUR -> MAX_THRUST_ART_PX - ((time - THRUST_DUR) / GRIND_SHAKE_DUR).toInt() % 2
            else -> ceil(MAX_THRUST_ART_PX * (DRILL_DUR - time) / PULL_BACK_DUR).toInt().coerceIn(0, MAX_THRUST_ART_PX)
        }
    }

    private fun drillTipX(): Float {
        val thrust = thrustArtPixels() * TickFrames.SCALE
        return if (isFacing(Facing.LEFT)) body.getMaxX() - BODY_SPRITE_WIDTH - thrust
        else body.getX() + BODY_SPRITE_WIDTH + thrust
    }

    private fun updateDrillCone() {
        val tipX = drillTipX()
        val baseX = tipX - facing.value * CONE_LENGTH
        val y = body.getY()
        drillCone.setVertices(
            ax = tipX,
            ay = y + CONE_TIP_Y,
            bx = baseX,
            by = y + CONE_HEIGHT,
            cx = baseX,
            cy = y
        )
    }

    private fun drillHeatLevel(): Int? {
        if (isDrillGrinding) return if (grindTime() < DRILL_WARM_DUR) DRILL_WARM_LEVEL else DRILL_HOT_LEVEL
        if (state != DrillTankXTState.DRILL) return null
        val pullBackTime = grindTime() - GRIND_DUR
        return if (pullBackTime >= 0f && pullBackTime < DRILL_WARM_DUR) DRILL_WARM_LEVEL else null
    }

    private fun drillClipArtPx(tipX: Float): Int {
        if (state != DrillTankXTState.DRILL || drilledBlockBroken()) return 0
        val pastFace = if (isFacing(Facing.LEFT)) drillFaceX - tipX else tipX - drillFaceX
        return ceil(pastFace / TickFrames.SCALE).toInt().coerceIn(0, DRILL_ART_WIDTH)
    }

    private fun drillFrame(): TextureRegion {
        val heatLevel = drillHeatLevel()
        return if (heatLevel == null) drillSpinFrames[drillSpinFrame()]
        else drillHotFrames[DRILL_SPIN_FRAMES * heatLevel + drillSpinFrame()]
    }

    private fun drillSpinFrame() = when (state) {
        DrillTankXTState.MOVE -> (drillSpinTime / DRILL_SPIN_MOVE_FRAME_DUR).toInt() % DRILL_SPIN_FRAMES
        DrillTankXTState.DRILL -> (drillSpinTime / DRILL_SPIN_GRIND_FRAME_DUR).toInt() % DRILL_SPIN_FRAMES
        else -> 0
    }

    private fun onFinishStateTimer(timer: Timer) {
        GameLogger.debug(TAG, "onFinishStateTimer(): state=$state")

        if (state != DrillTankXTState.DIE) timer.reset()

        when (state) {
            DrillTankXTState.SURPRISED -> {
                FacingUtils.setFacingOf(this)
                setState(DrillTankXTState.MOVE)
                GameLogger.debug(TAG, "onFinshStateTimer(): go to MOVE state")
            }
            DrillTankXTState.DRILL -> {
                swapFacing()
                drillBlocks.clear()
                drilledBlock = null
                setState(DrillTankXTState.MOVE)
                GameLogger.debug(TAG, "onFinshStateTimer(): go to MOVE state")
            }
            DrillTankXTState.DIE -> destroy()
            else -> {}
        }
    }

    override fun swapFacing() {
        GameLogger.debug(TAG, "swapFacing()")
        super.swapFacing()
        movePauseOnSwapFacing.reset()
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.setSize(1.75f * ConstVals.PPM, 1.5f * ConstVals.PPM)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        drillTipFixture = Fixture(body, FixtureType.CONSUMER, GameRectangle().setSize(0.1f * ConstVals.PPM))
        drillTipFixture.setReceiver(Receivers.FILTER) { fixture ->
            fixture.getType() == FixtureType.BLOCK && fixture.getEntity() is Block
        }
        drillTipFixture.setReceiver(Receivers.CONSUMER) { processState, fixture ->
            val block = fixture.getEntity() as Block
            if (processState == ProcessState.BEGIN) drillBlocks.add(block)
            else if (processState == ProcessState.END) drillBlocks.remove(block)
        }
        body.addFixture(drillTipFixture)
        debugShapes.add { drillTipFixture.getShape() }

        val drillDamagerFixture = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = drillCone
        )
        drillDamagerFixture.attachedToBody = false
        body.addFixture(drillDamagerFixture)
        debugShapes.add { drillDamagerFixture }

        val drillShieldFixture = Fixture(
            body = body,
            type = FixtureType.SHIELD,
            rawShape = drillCone
        )
        drillShieldFixture.attachedToBody = false
        body.addFixture(drillShieldFixture)
        debugShapes.add { drillShieldFixture }

        val feetFixture = Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        val leftConsumerFixture = Fixture(
            body, FixtureType.CONSUMER, GameRectangle().setSize(
                0.1f * ConstVals.PPM, 0.1f * ConstVals.PPM
            )
        )
        leftConsumerFixture.offsetFromBodyAttachment.set(
            (-0.25f * ConstVals.PPM) - (body.getWidth() / 2f),
            -body.getHeight() / 2f
        )
        leftConsumerFixture.setReceiver(Receivers.FILTER) { fixture ->
            fixture.getType().equalsAny(FixtureType.BLOCK, FixtureType.DEATH)
        }
        leftConsumerFixture.setReceiver(Receivers.CONSUMER) { _, fixture ->
            when (fixture.getType()) {
                FixtureType.BLOCK -> leftConsumerFixture.putProperty(ConstKeys.BLOCK, true)
                FixtureType.DEATH -> leftConsumerFixture.putProperty(ConstKeys.DEATH, true)
            }
        }
        body.addFixture(leftConsumerFixture)
        debugShapes.add { leftConsumerFixture }

        val rightConsumerFixture = Fixture(
            body, FixtureType.CONSUMER, GameRectangle().setSize(
                0.1f * ConstVals.PPM, 0.1f * ConstVals.PPM
            )
        )
        rightConsumerFixture.offsetFromBodyAttachment.set(
            (0.25f * ConstVals.PPM) + (body.getWidth() / 2f),
            -body.getHeight() / 2f
        )
        rightConsumerFixture.setReceiver(Receivers.FILTER) { fixture ->
            fixture.getType().equalsAny(FixtureType.BLOCK, FixtureType.DEATH)
        }
        rightConsumerFixture.setReceiver(Receivers.CONSUMER) { _, fixture ->
            when (fixture.getType()) {
                FixtureType.BLOCK -> rightConsumerFixture.putProperty(ConstKeys.BLOCK, true)
                FixtureType.DEATH -> rightConsumerFixture.putProperty(ConstKeys.DEATH, true)
            }
        }
        body.addFixture(rightConsumerFixture)
        debugShapes.add { rightConsumerFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val active = state != DrillTankXTState.DIE
            body.forEachFixture { fixture ->
                fixture.setActive(active)
                fixture.putProperty("${ConstKeys.ROCK}_${ConstKeys.IGNORE}", true)
            }

            drillTipFixture.offsetFromBodyAttachment.x =
                facing.value * ((body.getWidth() / 2f) + (DRILL_OFFSET_X * ConstVals.PPM))
            drillTipFixture.offsetFromBodyAttachment.y = DRILL_OFFSET_Y * ConstVals.PPM

            updateDrillCone()

            leftConsumerFixture.putProperty(ConstKeys.BLOCK, false)
            leftConsumerFixture.putProperty(ConstKeys.DEATH, false)
            rightConsumerFixture.putProperty(ConstKeys.BLOCK, false)
            rightConsumerFixture.putProperty(ConstKeys.DEATH, false)
            body.holdSpeedIntoGround()
        }

        body.postProcess.put(ConstKeys.DEFAULT) {
            val gravity = if (body.isSensing(BodySense.FEET_ON_GROUND)) GROUND_GRAVITY else GRAVITY
            body.physics.gravity.y = -gravity * ConstVals.PPM

            if (state == DrillTankXTState.MOVE) {
                if (isFacing(Facing.LEFT)) {
                    if (leftConsumerFixture.getProperty(ConstKeys.BLOCK, Boolean::class) != true ||
                        leftConsumerFixture.getProperty(ConstKeys.DEATH, Boolean::class) == true
                    ) swapFacing()
                } else if (isFacing(Facing.RIGHT)) {
                    if (rightConsumerFixture.getProperty(ConstKeys.BLOCK, Boolean::class) != true ||
                        rightConsumerFixture.getProperty(ConstKeys.DEATH, Boolean::class) == true
                    ) swapFacing()
                }
            }

            val drillBlockIter = drillBlocks.iterator()
            while (drillBlockIter.hasNext) {
                val drillBlock = drillBlockIter.next()
                if (!drillBlock.existenceState.liveNow ||
                    !drillTipFixture.getShape().overlaps(drillBlock.body.getBounds())
                ) drillBlockIter.remove()
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE, FixtureType.SHIELD)
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            key = TAG,
            sprite = GameSprite().also { sprite -> sprite.setSize(BODY_SPRITE_WIDTH, BODY_SPRITE_HEIGHT) }
        )
        .preProcess { _, sprite ->
            val position = if (isFacing(Facing.LEFT)) Position.BOTTOM_RIGHT else Position.BOTTOM_LEFT
            sprite.setPosition(body.getPositionPoint(position), position)
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            sprite.hidden = damageBlink
        }
        .sprite(
            key = DRILL_SPRITE_KEY,
            sprite = GameSprite(
                DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = DRILL_SPRITE_PRIORITY_VALUE
                )
            )
        )
        .preProcess { _, sprite -> placeDrillSprite(sprite) }
        .sprite(
            key = HOUSING_SPRITE_KEY,
            sprite = GameSprite()
        )
        .preProcess { _, sprite -> placeHousingSprite(sprite) }
        .sprite(
            key = seeThroughSpriteKey(0),
            sprite = addSeeThroughSprite()
        )
        .preProcess { _, _ -> placeSeeThroughSprites() }
        .sprite(
            key = SPARKS_SPRITE_KEY,
            sprite = GameSprite(
                DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = SPARKS_SPRITE_PRIORITY_VALUE
                )
            )
        )
        .preProcess { _, sprite ->
            placeEffectSprite(
                sprite = sprite,
                frame = if (isDrillGrinding) sparksFrames[sparksFrame()] else null
            )
        }
        .sprite(
            key = GRIT_SPRITE_KEY,
            sprite = GameSprite(
                DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = GRIT_SPRITE_PRIORITY_VALUE
                )
            )
        )
        .preProcess { _, sprite ->
            placeEffectSprite(
                sprite = sprite,
                frame = if (isDrillGrinding) gritFrames[gritFrame()] else null
            )
        }
        .build()

    private fun placeDrillSprite(sprite: GameSprite) {
        val facingLeft = isFacing(Facing.LEFT)
        val tipX = drillTipX()
        val clipArtPx = drillClipArtPx(tipX)
        val visibleArtPx = DRILL_ART_WIDTH - clipArtPx
        sprite.setRegion(drillFrame(), clipArtPx, 0, visibleArtPx, DRILL_ART_HEIGHT)
        sprite.setSize(visibleArtPx * TickFrames.SCALE, DRILL_ART_HEIGHT * TickFrames.SCALE)
        val x = if (facingLeft) tipX + clipArtPx * TickFrames.SCALE else tipX - DRILL_ART_WIDTH * TickFrames.SCALE
        sprite.setPosition(x, body.getY())
        sprite.setFlip(!facingLeft, false)
        sprite.hidden = damageBlink || visibleArtPx == 0
    }

    private fun placeSeeThroughSprites() {
        var used = 0
        val crack = if (damageBlink) null else faceCrack()
        if (crack != null) {
            val tipX = drillTipX()
            val frame = drillFrame()
            val stage = crack.stage
            val crackFrame = crack.shownFrame()
            val rowOffset = ((body.getY() - crack.floorY) / TickFrames.SCALE).roundToInt()
            for (drillRow in 0 until DRILL_ART_HEIGHT) {
                val crackRow = CrackMasks.ART_SIZE - DRILL_ART_HEIGHT - rowOffset + drillRow
                var depth = 0
                while (depth < CrackMasks.ART_SIZE) {
                    val isSeeThrough = seeThroughAt(
                        stage = stage,
                        crackFrame = crackFrame,
                        crackRow = crackRow,
                        depth = depth,
                        tipX = tipX
                    )
                    if (!isSeeThrough) {
                        depth++
                        continue
                    }
                    val firstDepth = depth
                    while (
                        depth < CrackMasks.ART_SIZE &&
                        seeThroughAt(
                            stage = stage,
                            crackFrame = crackFrame,
                            crackRow = crackRow,
                            depth = depth,
                            tipX = tipX
                        )
                    ) depth++
                    if (used == seeThroughSprites.size) sprites.put(seeThroughSpriteKey(used), addSeeThroughSprite())
                    placeSeeThroughSprite(
                        sprite = seeThroughSprites[used],
                        frame = frame,
                        drillRow = drillRow,
                        firstDepth = firstDepth,
                        lastDepth = depth - 1,
                        tipX = tipX
                    )
                    used++
                }
            }
        }
        for (index in used until seeThroughSprites.size) seeThroughSprites[index].hidden = true
    }

    private fun seeThroughAt(stage: Int, crackFrame: Int, crackRow: Int, depth: Int, tipX: Float) =
        CrackMasks.isOpen(
            stage = stage,
            frame = crackFrame,
            row = crackRow,
            depth = depth
        ) && drillArtColumnAt(
            depth = depth,
            tipX = tipX
        ) in 0 until DRILL_ART_WIDTH

    private fun drillArtColumnAt(depth: Int, tipX: Float): Int {
        val pixelCenterX = drillFaceX + facing.value * (depth + 0.5f) * TickFrames.SCALE
        return floor(-facing.value * (pixelCenterX - tipX) / TickFrames.SCALE).toInt()
    }

    private fun placeSeeThroughSprite(
        sprite: GameSprite, frame: TextureRegion, drillRow: Int, firstDepth: Int, lastDepth: Int, tipX: Float
    ) {
        val facingLeft = isFacing(Facing.LEFT)
        val columns = lastDepth - firstDepth + 1
        val firstArtColumn = drillArtColumnAt(
            depth = lastDepth,
            tipX = tipX
        )
        sprite.setRegion(frame, firstArtColumn, drillRow, columns, 1)
        sprite.setSize(columns * TickFrames.SCALE, TickFrames.SCALE)
        val block = drilledBlock
        val shakeX = if (block is DrillableBlock) block.drawShakeX else 0f
        val x = shakeX + if (facingLeft) drillFaceX - (lastDepth + 1) * TickFrames.SCALE
        else drillFaceX + firstDepth * TickFrames.SCALE
        sprite.setPosition(x, body.getY() + (DRILL_ART_HEIGHT - 1 - drillRow) * TickFrames.SCALE)
        sprite.setFlip(!facingLeft, false)
        sprite.hidden = false
    }

    private fun addSeeThroughSprite(): GameSprite {
        val sprite = GameSprite(
            DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = DRILL_SPRITE_PRIORITY_VALUE
            )
        )
        sprite.hidden = true
        seeThroughSprites.add(sprite)
        return sprite
    }

    private fun seeThroughSpriteKey(index: Int) = "${SEE_THROUGH_SPRITE_KEY}_$index"

    private fun sparksFrame(): Int {
        val frame = (grindTime() / SPARKS_FRAME_DUR).toInt().coerceAtLeast(0)
        return if (frame < SPARKS_FRAMES) frame
        else SPARKS_LOOP_START + (frame - SPARKS_LOOP_START) % (SPARKS_FRAMES - SPARKS_LOOP_START)
    }

    private fun gritFrame() = (grindTime() / GRIT_FRAME_DUR).toInt().coerceAtLeast(0) % GRIT_FRAMES

    private fun placeHousingSprite(sprite: GameSprite) {
        val thrust = thrustArtPixels()
        sprite.hidden = thrust == 0 || damageBlink
        if (sprite.hidden) return
        sprite.setRegion(housingFrames[min(thrust, HOUSING_FRAMES) - 1])
        sprite.setSize(HOUSING_ART_WIDTH * TickFrames.SCALE, HOUSING_ART_HEIGHT * TickFrames.SCALE)
        val x = if (isFacing(Facing.LEFT)) body.getMaxX() - BODY_SPRITE_WIDTH + HOUSING_ART_X * TickFrames.SCALE
        else body.getX() + BODY_SPRITE_WIDTH - (HOUSING_ART_X + HOUSING_ART_WIDTH) * TickFrames.SCALE
        sprite.setPosition(x, body.getY())
        sprite.setFlip(isFacing(Facing.RIGHT), false)
    }

    private fun placeEffectSprite(sprite: GameSprite, frame: TextureRegion?) {
        sprite.hidden = frame == null
        if (frame == null) return
        sprite.setRegion(frame)
        sprite.setSize(EFFECT_ART_WIDTH * TickFrames.SCALE, EFFECT_ART_HEIGHT * TickFrames.SCALE)
        val facingLeft = isFacing(Facing.LEFT)
        val x = if (facingLeft) drillFaceX else drillFaceX - EFFECT_ART_WIDTH * TickFrames.SCALE
        sprite.setPosition(x, grindFloorY)
        sprite.setFlip(facingLeft, false)
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { STATE_KEYS[state.ordinal] }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(animDefs, animations, regions)
                }
                .build()
        )
        .build()

    private fun spawnRock(big: Boolean) {
        val drillTip = drillTipFixture.getShape().getBoundingRectangle()

        val position = drillTip.getCenter().add(0.5f * ConstVals.PPM * -facing.value, 0f)

        val impulse = GameObjectPools.fetch(Vector2::class)
            .setX(-facing.value * services.random.nextFloat(DRILL_ROCK_MIN_X_IMPULSE, DRILL_ROCK_MAX_X_IMPULSE))
            .setY(services.random.nextFloat(DRILL_ROCK_MIN_Y_IMPULSE, DRILL_ROCK_MAX_Y_IMPULSE))
            .scl(ConstVals.PPM.toFloat())

        GameLogger.debug(
            TAG,
            "spawnRock(): big=$big, rockRosition=$position, rockImpulse=$impulse, body.center=${body.getCenter()}"
        )

        val rockSize = if (big) RockSize.BIG else RockSize.SMALL

        val rock = MegaEntityFactory.fetch(Rock::class)!!
        rock.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.SIZE pairTo rockSize,
                ConstKeys.IMPULSE pairTo impulse,
                ConstKeys.POSITION pairTo position
            )
        )
    }

    private fun spawnExplosion() {
        val position = services.random.pick(Position.entries)

        val spawn = body.getCenter().add(
            (position.x - 1) * 0.75f * ConstVals.PPM, (position.y - 1) * 0.75f * ConstVals.PPM
        )

        GameLogger.debug(TAG, "spawnExplosion(): position=$position, spawn=$spawn")

        val explosion = MegaEntityFactory.fetch(Explosion::class)!!
        explosion.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.SOUND pairTo SoundAsset.EXPLOSION_2_SOUND,
            )
        )
    }
}
