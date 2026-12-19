package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.Starkner
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerState
import com.megaman.maverick.game.utils.misc.NesPixelGrid
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The constellation link between two star-stage [Starkner]s: a flickering, harmless warning line first, then a beam
 * that hurts, then a harmless flicker out when the stars drift apart. A star that dies releases its beams at once.
 */
class StarknerBeam(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity,
    IDamagerEntity, IHazard, IOwnable<IGameEntity> {

    companion object {
        const val TAG = "StarknerBeam"
        const val LINK_DISTANCE = 5f
        const val BREAK_DISTANCE = 5.125f
        const val WARN_TIME = 0.5f
        const val BREAK_TIME = 0.3f
        const val DAMAGE = 2
        private const val FRAMES = 8
        private const val WARNING_COLOR = 3
        private const val CELL = 16f
        private val BREAK_FLICKER = booleanArrayOf(true, true, false, true, false, false, true, false, false, false)
        private val frames = Array<TextureRegion>()
    }

    enum class StarknerBeamStage { WARN, BEAM, BREAK }

    override var owner: IGameEntity? = null

    var stage = StarknerBeamStage.WARN
        private set
    var firstStar: Starkner? = null
        private set
    var secondStar: Starkner? = null
        private set

    private val stageTimer = Timer()
    private var updates = 0
    private val line = GameLine()
    private val lineBounds = GameRectangle()
    private lateinit var damagerFixture: Fixture
    private val layout = StarknerBeamLayout()
    private var layoutStale = true

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (frames.isEmpty) services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
            .findRegion(TAG)
            .splitAndFlatten(FRAMES, 1, frames)
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        val first = spawnProps.get(ConstKeys.OWNER, Starkner::class)!!
        val second = spawnProps.get(ConstKeys.OTHER, Starkner::class)!!
        owner = first
        firstStar = first
        secondStar = second
        first.beams.add(this)
        second.beams.add(this)
        stage = StarknerBeamStage.WARN
        stageTimer.resetDuration(WARN_TIME)
        updates = 0
        layoutStale = true
        updateLine()
    }

    override fun onDestroy() {
        super.onDestroy()
        unlinkFromStars()
    }

    override fun getDamageToMegaman() = DAMAGE

    /** Takes this beam off both stars and destroys it with no flicker; [Starkner] calls it when a star dies. */
    fun release() {
        GameLogger.debug(TAG, "release(): stage=$stage")
        unlinkFromStars()
        damagerFixture.setActive(false)
        destroy()
    }

    private fun unlinkFromStars() {
        firstStar?.beams?.removeValue(this, true)
        secondStar?.beams?.removeValue(this, true)
        firstStar = null
        secondStar = null
        owner = null
    }

    private fun update(delta: Float) {
        val first = firstStar
        val second = secondStar
        if (first == null || second == null) return
        if (!first.canLinkInConstellation || !second.canLinkInConstellation) {
            release()
            return
        }
        updates++
        layoutStale = true
        val apart = first.body.getCenter().dst(second.body.getCenter()) > BREAK_DISTANCE * ConstVals.PPM
        stageTimer.update(delta)
        when (stage) {
            StarknerBeamStage.WARN -> when {
                apart -> release()
                stageTimer.isFinished() -> stage = StarknerBeamStage.BEAM
            }
            StarknerBeamStage.BEAM -> if (apart) {
                stage = StarknerBeamStage.BREAK
                stageTimer.resetDuration(BREAK_TIME)
            }
            StarknerBeamStage.BREAK -> if (stageTimer.isFinished()) release()
        }
        updateLine()
    }

    /**
     * Sets the damager line between the star centers and the body to its bounds. The update calls it too: the world
     * skips an abstract body off the camera, so a body left at stale bounds would never run its `preProcess`.
     */
    private fun updateLine() {
        val first = firstStar
        val second = secondStar
        damagerFixture.setActive(first != null && second != null && stage == StarknerBeamStage.BEAM)
        if (first == null || second == null) return
        line.set(first.body.getCenter(), second.body.getCenter())
        body.set(line.getBoundingRectangle(lineBounds))
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()

        damagerFixture = Fixture(body, FixtureType.DAMAGER, line)
        damagerFixture.attachedToBody = false
        damagerFixture.drawingColor = Color.RED
        body.addFixture(damagerFixture)
        debugShapes.add { if (damagerFixture.isActive()) damagerFixture else null }

        body.preProcess.put(ConstKeys.DEFAULT) { updateLine() }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
        for (i in 0 until StarknerBeamLayout.MAX_PIECES) builder
            .sprite("${TAG}_$i", GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 3)))
            .preProcess { _, sprite -> drawPiece(i, sprite) }
        return builder.build()
    }

    private fun drawPiece(index: Int, sprite: GameSprite) {
        val first = firstStar
        val second = secondStar
        sprite.hidden = first == null || second == null || !piecesShown()
        if (sprite.hidden || first == null || second == null) return
        if (layoutStale) {
            val a = first.body.getCenter()
            val b = second.body.getCenter()
            layoutStarknerBeam(
                fromX = a.x,
                fromY = a.y,
                toX = b.x,
                toY = b.y,
                out = layout
            )
            layoutStale = false
        }
        if (index >= layout.count) {
            sprite.hidden = true
            return
        }
        val color = when {
            stage == StarknerBeamStage.WARN -> WARNING_COLOR
            layout.firstHalf[index] -> starColor(first.state)
            else -> starColor(second.state)
        }
        sprite.setRegion(frames[color * 2 + if (layout.diagonal[index]) 1 else 0])
        sprite.setSize(CELL * NesPixelGrid.PIXEL)
        sprite.setPosition(layout.x[index], layout.y[index])
        sprite.setOriginCenter()
        sprite.rotation = layout.rotation[index]
        sprite.setFlip(layout.flipX[index], layout.flipY[index])
    }

    private fun piecesShown() = when (stage) {
        StarknerBeamStage.WARN -> updates % 2 == 0
        StarknerBeamStage.BEAM -> true
        StarknerBeamStage.BREAK -> BREAK_FLICKER[
            min(MathUtils.floor(stageTimer.time / BREAK_TIME * BREAK_FLICKER.size), BREAK_FLICKER.size - 1)
        ]
    }

    private fun starColor(state: StarknerState) = when (state) {
        StarknerState.YELLOW -> 1
        StarknerState.RED -> 2
        else -> 0
    }

    override fun getType() = EntityType.HAZARD
}

/** The pieces of a [StarknerBeam], in game px: the bottom-left corner of each 16 NES px cell, its turn and flips. */
class StarknerBeamLayout {

    companion object {
        const val MAX_PIECES = 16
    }

    var count = 0
    val x = FloatArray(MAX_PIECES)
    val y = FloatArray(MAX_PIECES)
    val rotation = FloatArray(MAX_PIECES)
    val diagonal = BooleanArray(MAX_PIECES)
    val flipX = BooleanArray(MAX_PIECES)
    val flipY = BooleanArray(MAX_PIECES)
    val firstHalf = BooleanArray(MAX_PIECES)
}

private const val STRAIGHT_STEP = 16
private const val DIAGONAL_STEP = 15
private const val HALF_CELL = 8

/**
 * Steps the line between two points (game px) with straight and 45° pieces, Bresenham-style, centered on the line.
 * A straight piece is the horizontal frame, or the horizontal frame turned 90° when the line is more vertical; a 45°
 * piece is the up-right frame flipped to the line's quadrant. Every corner is on the 2 game px grid.
 */
fun layoutStarknerBeam(fromX: Float, fromY: Float, toX: Float, toY: Float, out: StarknerBeamLayout) {
    val ax = MathUtils.round(fromX / NesPixelGrid.PIXEL)
    val ay = MathUtils.round(fromY / NesPixelGrid.PIXEL)
    val dx = MathUtils.round(toX / NesPixelGrid.PIXEL) - ax
    val dy = MathUtils.round(toY / NesPixelGrid.PIXEL) - ay
    val alongX = abs(dx) >= abs(dy)
    val major = max(abs(dx), abs(dy))
    val minor = min(abs(dx), abs(dy))
    val majorSign = if ((if (alongX) dx else dy) >= 0) 1 else -1
    val minorSign = if ((if (alongX) dy else dx) >= 0) 1 else -1
    val diagonals = min(MathUtils.round(minor.toFloat() / DIAGONAL_STEP), major / DIAGONAL_STEP)
    val straights = max(0, MathUtils.round((major - DIAGONAL_STEP * diagonals).toFloat() / STRAIGHT_STEP))
    val total = diagonals + straights
    out.count = min(total, StarknerBeamLayout.MAX_PIECES)
    var along = Math.floorDiv(major - (DIAGONAL_STEP * diagonals + STRAIGHT_STEP * straights), 2)
    var across = Math.floorDiv(minor - DIAGONAL_STEP * diagonals, 2)
    for (i in 0 until out.count) {
        val isDiagonal = (i + 1) * diagonals / total > i * diagonals / total
        val cursorX = ax + if (alongX) majorSign * along else minorSign * across
        val cursorY = ay + if (alongX) minorSign * across else majorSign * along
        val cornerX: Int
        val cornerY: Int
        if (isDiagonal) {
            val signX = if (alongX) majorSign else minorSign
            val signY = if (alongX) minorSign else majorSign
            cornerX = if (signX > 0) cursorX else cursorX - STRAIGHT_STEP
            cornerY = if (signY > 0) cursorY else cursorY - STRAIGHT_STEP
            out.rotation[i] = 0f
            out.flipX[i] = signX < 0
            out.flipY[i] = signY < 0
            along += DIAGONAL_STEP
            across += DIAGONAL_STEP
        } else {
            if (alongX) {
                cornerX = if (majorSign > 0) cursorX else cursorX - STRAIGHT_STEP
                cornerY = cursorY - HALF_CELL
                out.rotation[i] = 0f
            } else {
                cornerX = cursorX - HALF_CELL
                cornerY = if (majorSign > 0) cursorY else cursorY - STRAIGHT_STEP
                out.rotation[i] = 90f
            }
            out.flipX[i] = false
            out.flipY[i] = false
            along += STRAIGHT_STEP
        }
        out.x[i] = cornerX * NesPixelGrid.PIXEL
        out.y[i] = cornerY * NesPixelGrid.PIXEL
        out.diagonal[i] = isDiagonal
        out.firstHalf[i] = i * 2 < total
    }
}
