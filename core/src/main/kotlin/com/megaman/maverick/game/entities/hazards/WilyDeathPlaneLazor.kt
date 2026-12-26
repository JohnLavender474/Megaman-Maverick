package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.interfaces.IActivatable
import com.maverick.game.engine.common.interfaces.UpdateFunction
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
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
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType

/**
 * Each art column of the beam ends on the ground under it; neighbouring columns with the same foot form one strip,
 * with its own segments, impact blast and damager. Columns past [MAX_STRIPS] strips join the last strip.
 */
class WilyDeathPlaneLazor(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity,
    IHazard, IDamagerEntity, IOwnable<WilyFinalBoss>, IActivatable {

    companion object {
        const val TAG = "WilyDeathPlaneLazor"

        private const val ART_PX = 2

        private const val BEAM_FRAME_ART_WIDTH = 32
        private const val BEAM_FRAME_ART_HEIGHT = 16
        private const val BEAM_FRAME_DUR = 0.05f
        private const val BEAM_FIRST_COLUMN = 8
        private const val BEAM_LAST_COLUMN = 23

        private const val IMPACT_FRAME_ART_WIDTH = 64
        private const val IMPACT_FRAME_ART_HEIGHT = 32
        private const val IMPACT_BEAM_COLUMN_OFFSET = (IMPACT_FRAME_ART_WIDTH - BEAM_FRAME_ART_WIDTH) / 2

        private const val MAX_STRIPS = 3
        private const val MAX_LENGTH = 12f

        private val beamFrames = Array<TextureRegion>()

        /** Frame i holds the beam column of beam frame i, so the impact plays on the beam's frame index. */
        private val impactFrames = Array<TextureRegion>()

        /** Decorative and harmless; same frame layout and pairing as [impactFrames], drawn in front of them. */
        private val sparkFrames = Array<TextureRegion>()
    }

    private class Strip {
        var firstColumn = 0
        var lastColumn = 0
        var footY = 0f
        var hitsGround = false
    }

    override var owner: WilyFinalBoss? = null
    override var on = false

    private val grounds = OwnedArray { GameRectangle() }
    private val strips = OwnedArray { Strip() }

    private var beamFrame = 0
    private val beamFrameTimer = Timer(BEAM_FRAME_DUR)

    private var beamCenterX = 0f
    private var beamTopY = 0f

    private val damagers = Array<Fixture>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (beamFrames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.HAZARDS_2.source)
            atlas.findRegion("$TAG/beam")
                .split(BEAM_FRAME_ART_WIDTH, BEAM_FRAME_ART_HEIGHT)[0]
                .forEach { beamFrames.add(it) }
            atlas.findRegion("$TAG/impact")
                .split(IMPACT_FRAME_ART_WIDTH, IMPACT_FRAME_ART_HEIGHT)[0]
                .forEach { impactFrames.add(it) }
            atlas.findRegion("$TAG/sparks")
                .split(IMPACT_FRAME_ART_WIDTH, IMPACT_FRAME_ART_HEIGHT)[0]
                .forEach { sparkFrames.add(it) }
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        owner = spawnProps.get(ConstKeys.OWNER, WilyFinalBoss::class)!!

        grounds.clear()
        val groundRects = spawnProps.get(ConstKeys.GROUND) as Array<*>
        for (i in 0 until groundRects.size) grounds.add().set(groundRects[i] as GameRectangle)
        strips.clear()
        beamFrame = 0
        beamFrameTimer.reset()

        on = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        owner = null
    }

    /** Puts the beam's top center at ([x], [topY]) and ends each art column on the ground under it. */
    fun aim(x: Float, topY: Float) {
        beamCenterX = x
        beamTopY = topY
        val noGroundFootY = topY - MAX_LENGTH * ConstVals.PPM
        strips.clear()
        var lowestFootY = topY
        for (column in BEAM_FIRST_COLUMN..BEAM_LAST_COLUMN) {
            val footY = footYUnder(
                x = columnCenterX(column),
                topY = topY,
                noGroundFootY = noGroundFootY
            )
            lowestFootY = minOf(lowestFootY, footY)

            if (!strips.isEmpty) {
                val last = strips[strips.size - 1]
                if (last.footY == footY || strips.size == MAX_STRIPS) {
                    last.lastColumn = column
                    last.footY = maxOf(last.footY, footY)
                    continue
                }
            }

            val strip = strips.add()
            strip.firstColumn = column
            strip.lastColumn = column
            strip.footY = footY
            strip.hitsGround = footY > noGroundFootY
        }

        body.setSize(
            width = BEAM_FRAME_ART_WIDTH * ART_PX.toFloat(),
            height = topY - lowestFootY
        )
        body.setTopCenterToPoint(
            x = x,
            y = topY
        )

        for (i in 0 until strips.size) {
            val strip = strips[i]
            (damagers[i].rawShape as GameRectangle).set(
                x = columnLeftX(strip.firstColumn),
                y = strip.footY,
                width = (strip.lastColumn - strip.firstColumn + 1) * ART_PX.toFloat(),
                height = topY - strip.footY
            )
        }
    }

    private fun footYUnder(x: Float, topY: Float, noGroundFootY: Float): Float {
        var footY = noGroundFootY
        grounds.forEach { ground ->
            val groundTop = ground.getMaxY()
            if (x < ground.getX() || x > ground.getMaxX() || groundTop > topY || groundTop <= footY) return@forEach
            footY = groundTop
        }
        return footY
    }

    private fun columnLeftX(column: Int) = beamCenterX + (column - BEAM_FRAME_ART_WIDTH / 2) * ART_PX.toFloat()

    private fun columnCenterX(column: Int) = columnLeftX(column) + ART_PX / 2f

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        beamFrameTimer.update(delta)
        if (beamFrameTimer.isFinished()) {
            beamFrame = (beamFrame + 1) % beamFrames.size
            beamFrameTimer.reset()
        }
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(
            width = BEAM_FRAME_ART_WIDTH * ART_PX.toFloat(),
            height = MAX_LENGTH * ConstVals.PPM
        )

        val debugShapes = Array<() -> IDrawableShape?>()
        for (i in 0 until MAX_STRIPS) {
            val damager = Fixture(
                body = body,
                type = FixtureType.DAMAGER,
                rawShape = GameRectangle(),
                attachedToBody = false
            )
            body.addFixture(damager)
            damagers.add(damager)
            debugShapes.add { if (damager.isActive()) damager else null }
        }

        body.preProcess.put(ConstKeys.DEFAULT) {
            for (i in 0 until MAX_STRIPS) damagers[i].setActive(on && i < strips.size)
        }

        addComponent(DrawableShapesComponent(
            debugShapeSuppliers = debugShapes,
            debug = true
        ))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprites = OrderedMap<Any, GameSprite>()
        val preProcessFuncs = OrderedMap<Any, UpdateFunction<GameSprite>>()

        val segmentHeight = BEAM_FRAME_ART_HEIGHT * ART_PX.toFloat()
        val segments = MathUtils.ceil(MAX_LENGTH * ConstVals.PPM / segmentHeight)
        for (s in 0 until MAX_STRIPS) {
            for (i in 0 until segments) {
                val sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = 4
                ))
                val region = TextureRegion()
                val key = "beam_${s}_$i"
                sprites.put(key, sprite)
                preProcessFuncs.put(key) { _, _ ->
                    placeSegment(
                        sprite = sprite,
                        region = region,
                        stripIndex = s,
                        index = i,
                        height = segmentHeight
                    )
                }
            }

            val impact = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 5
            ))
            val impactRegion = TextureRegion()
            val key = "impact_$s"
            sprites.put(key, impact)
            preProcessFuncs.put(key) { _, _ ->
                placeImpact(
                    sprite = impact,
                    region = impactRegion,
                    frames = impactFrames,
                    stripIndex = s
                )
            }

            val sparks = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 6
            ))
            val sparksRegion = TextureRegion()
            val sparksKey = "sparks_$s"
            sprites.put(sparksKey, sparks)
            preProcessFuncs.put(sparksKey) { _, _ ->
                placeImpact(
                    sprite = sparks,
                    region = sparksRegion,
                    frames = sparkFrames,
                    stripIndex = s
                )
            }
        }

        return SpritesComponent(sprites = sprites, preProcessFuncs = preProcessFuncs)
    }

    private fun placeSegment(sprite: GameSprite, region: TextureRegion, stripIndex: Int, index: Int, height: Float) {
        sprite.hidden = !on || stripIndex >= strips.size
        if (sprite.hidden) return

        val strip = strips[stripIndex]
        val bottom = strip.footY + index * height
        val visibleRows = ((beamTopY - bottom) / ART_PX).toInt().coerceAtMost(BEAM_FRAME_ART_HEIGHT)
        sprite.hidden = visibleRows <= 0
        if (sprite.hidden) return

        val columns = strip.lastColumn - strip.firstColumn + 1
        region.setRegion(
            beamFrames[beamFrame], strip.firstColumn, BEAM_FRAME_ART_HEIGHT - visibleRows, columns, visibleRows
        )
        sprite.setRegion(region)
        sprite.setSize(columns * ART_PX.toFloat(), visibleRows * ART_PX.toFloat())
        sprite.setPosition(columnLeftX(strip.firstColumn), bottom)
    }

    private fun placeImpact(sprite: GameSprite, region: TextureRegion, frames: Array<TextureRegion>, stripIndex: Int) {
        sprite.hidden = !on || stripIndex >= strips.size || !strips[stripIndex].hitsGround
        if (sprite.hidden) return

        val strip = strips[stripIndex]
        val firstColumn = if (stripIndex == 0) 0 else strip.firstColumn + IMPACT_BEAM_COLUMN_OFFSET
        val lastColumn =
            if (stripIndex == strips.size - 1) IMPACT_FRAME_ART_WIDTH - 1
            else strip.lastColumn + IMPACT_BEAM_COLUMN_OFFSET
        val columns = lastColumn - firstColumn + 1
        region.setRegion(frames[beamFrame], firstColumn, 0, columns, IMPACT_FRAME_ART_HEIGHT)
        sprite.setRegion(region)
        sprite.setSize(columns * ART_PX.toFloat(), IMPACT_FRAME_ART_HEIGHT * ART_PX.toFloat())
        sprite.setPosition(beamCenterX + (firstColumn - IMPACT_FRAME_ART_WIDTH / 2) * ART_PX.toFloat(), strip.footY)
    }

    override fun getType() = EntityType.HAZARD
}
