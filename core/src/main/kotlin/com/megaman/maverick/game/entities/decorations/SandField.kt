package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.players.isPlayer
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.grains.GrainField
import com.megaman.maverick.game.grains.GrainFlightDef
import com.megaman.maverick.game.grains.GrainGrid
import com.megaman.maverick.game.grains.GrainKickDef
import com.megaman.maverick.game.grains.GrainPileBuilder
import com.megaman.maverick.game.grains.GrainPileDef
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getBody
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.setReceiver
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import java.util.Random
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The loose sand of one room, grain by grain ([GrainField]), with no damage and no blocking: a player walks through
 * it. Its map object is a rect, the grid of the field, aligned to 8 NES px; a grain that leaves the rect is gone. Each
 * `pile*` object property refers to a rect (in a layer with no builder, such as `sand_piles`) whose width is the
 * footprint of a pile and whose height the most that it rises; its `ground` property refers to the block under it,
 * whose top must be its bottom edge. A pile can set `seed` (default: its object id), `mounds`, `lean` and `roughness`
 * ([GrainPileBuilder]).
 *
 * The feet and the body of a player that run, slide or land through the sand kick the grains they overlap. Kicked
 * grains fly, hit the blocks that the field has touched, and settle and stack again. The field is built again from
 * its seeds at each spawn: after it leaves the camera view and comes back, or at a room or level reset.
 *
 * Flying grains drift with the storm push that reaches the field's body. The body spans the piles, so its one push
 * value is the push at the piles; the storm does not wear the settled grains.
 */
class SandField(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, ICullableEntity {

    companion object {
        const val TAG = "SandField"
        const val PILE_PREFIX = "pile"
        const val SEED = "seed"
        const val MOUNDS = "mounds"
        const val LEAN = "lean"
        const val ROUGHNESS = "roughness"
        const val PARTICLE_CAPACITY = 320
        const val SHADES_PER_CHUNK = 3
        const val STORM_GRAIN_SCALE = 1f
        private const val CELL = SandGrainArt.SIZE
        private const val CELLS_PER_TILE = ConstVals.PPM / SandGrainArt.SIZE
        private const val ALIGNMENT = SandGrainArt.SIZE * GrainGrid.CHUNK
        private const val MAX_STEP = 1f / 30f
        private const val GROUND_TOLERANCE = 1f

        val PILE_DEF = GrainPileDef(
            maxMounds = 3,
            minMoundHalfWidth = 0.2f,
            maxMoundHalfWidth = 0.45f,
            minMoundRise = 0.55f,
            maxLean = 0.5f,
            roughness = 0.2f,
            noiseColumns = 6,
            bandRows = 3,
            bandWobble = 1,
            baseRows = 2
        )
        val KICK_DEF = GrainKickDef(
            minSpeed = 1f * CELLS_PER_TILE,
            landingSpeed = 4f * CELLS_PER_TILE,
            carry = 0.6f,
            spread = 1f * CELLS_PER_TILE,
            minLift = 1f * CELLS_PER_TILE,
            maxLift = 3.5f * CELLS_PER_TILE,
            liftPerSpeed = 0.15f,
            landingMinSpeedX = 0.75f * CELLS_PER_TILE,
            landingMaxSpeedX = 3f * CELLS_PER_TILE,
            landingLiftBoost = 1.5f,
            vibrationChance = 0.15f,
            vibrationSpeed = 0.75f * CELLS_PER_TILE
        )
        val FLIGHT_DEF = GrainFlightDef(
            gravity = 20f * CELLS_PER_TILE,
            windPull = 2.5f,
            wallBounce = 0.3f,
            settleStep = 1f / 60f,
            maxSettleTicks = 2
        )
    }

    private inner class SandFieldSprite : GameSprite(SandstormDecor.PRIORITY.copy()) {

        override fun draw(drawer: Batch) {
            if (hidden) return
            val grid = grains.grid
            services.gameCamera.toGameRectangle(view)
            val firstChunkX = chunkIndexAt(
                offset = view.getX() - bounds.getX(),
                chunks = grid.chunksWide
            )
            val lastChunkX = chunkIndexAt(
                offset = view.getMaxX() - bounds.getX(),
                chunks = grid.chunksWide
            )
            val firstChunkY = chunkIndexAt(
                offset = view.getY() - bounds.getY(),
                chunks = grid.chunksHigh
            )
            val lastChunkY = chunkIndexAt(
                offset = view.getMaxY() - bounds.getY(),
                chunks = grid.chunksHigh
            )
            for (chunkY in firstChunkY..lastChunkY) for (chunkX in firstChunkX..lastChunkX) {
                val chunk = chunkY * grid.chunksWide + chunkX
                if (grid.grainsInChunk(chunk) == 0) continue
                val firstX = chunkX * GrainGrid.CHUNK
                val firstY = chunkY * GrainGrid.CHUNK
                for (x in firstX until min(firstX + GrainGrid.CHUNK, grid.width)) drawColumn(
                    drawer = drawer,
                    chunk = chunk,
                    x = x,
                    firstY = firstY,
                    endY = min(firstY + GrainGrid.CHUNK, grid.height)
                )
            }
            val particles = grains.particles
            for (i in 0 until particles.count) {
                val cellX = floor(particles.x[i]).toInt()
                val cellY = floor(particles.y[i]).toInt()
                val shade = particles.shade[i].toInt()
                SandGrainArt.drawGrain(
                    batch = drawer,
                    color = if (grid.isInside(
                            x = cellX,
                            y = cellY
                        )
                    ) grains.shadeWindows.shadeIn(
                        chunk = grid.chunkOf(
                            x = cellX,
                            y = cellY
                        ),
                        shade = shade
                    ) else shade,
                    centerX = bounds.getX() + particles.x[i] * CELL,
                    centerY = bounds.getY() + particles.y[i] * CELL
                )
            }
        }

        private fun drawColumn(drawer: Batch, chunk: Int, x: Int, firstY: Int, endY: Int) {
            val grid = grains.grid
            var runStart = firstY
            var runShade = -1
            for (y in firstY..endY) {
                val cell = if (y < endY) grid.cellAt(
                    x = x,
                    y = y
                ) else GrainGrid.EMPTY
                val shade = if (GrainGrid.isGrain(cell)) grains.shadeWindows.shadeIn(
                    chunk = chunk,
                    shade = GrainGrid.shadeOf(cell)
                ) else -1
                if (shade == runShade) continue
                if (runShade >= 0) SandGrainArt.drawColumnRun(
                    batch = drawer,
                    color = runShade,
                    left = bounds.getX() + x * CELL,
                    bottom = bounds.getY() + runStart * CELL,
                    rows = y - runStart
                )
                runStart = y
                runShade = shade
            }
        }
    }

    private val bounds = GameRectangle()
    private val pileBounds = GameRectangle()
    private val shapeBounds = GameRectangle()
    private val view = GameRectangle()
    private val piles = Array<RectangleMapObject>()
    private val randomSource = Random()
    private val random = SeededRandom(randomSource)
    private val pileBuilder = GrainPileBuilder()
    private val grains = GrainField(
        random = random,
        particleCapacity = PARTICLE_CAPACITY,
        shadesPerChunk = SHADES_PER_CHUNK
    )
    private lateinit var sensorFixture: Fixture
    private lateinit var pushFixture: Fixture
    private lateinit var pushComponent: PushComponent

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        SandGrainArt.loadFrames(services.assets)
        super.init()
        addComponent(defineBodyComponent())
        pushComponent = PushComponent(
            body = body,
            scales = objectMapOf(PushKind.STORM pairTo 0f)
        )
        addComponent(pushComponent)
        addComponent(SpritesComponent(SandFieldSprite()))
        addComponent(UpdatablesComponent({ delta ->
            grains.update(
                delta = min(delta, MAX_STEP),
                windVelocityX = pushComponent.sourceVelocityX(PushKind.STORM) / CELL * STORM_GRAIN_SCALE,
                def = FLIGHT_DEF
            )
        }))
        addComponent(
            CullablesComponent(
                objectMapOf(
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo getGameCameraCullingLogic(
                        camera = services.gameCamera,
                        bounds = { bounds }
                    )
                )
            )
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        checkAlignment()
        grains.reset(
            width = (bounds.getWidth() / CELL).roundToInt(),
            height = (bounds.getHeight() / CELL).roundToInt(),
            shades = SandGrainArt.COLORS
        )

        piles.clear()
        spawnProps.forEach { key, value ->
            if (key.toString().startsWith(PILE_PREFIX) && value is RectangleMapObject) piles.add(value)
        }
        if (piles.isEmpty) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has no pile. Add an object property `${PILE_PREFIX}_1` that refers to the rect " +
                "of a pile."
        )
        pileBounds.set(piles[0].rectangle)
        for (i in 0 until piles.size) {
            val pile = piles[i]
            pileBounds.merge(pile.rectangle)
            addGround(pile)
        }
        for (i in 0 until piles.size) buildPile(piles[i])
        grains.shadeWindows.refresh(grains.grid)
        val seed = spawnProps.getOrDefaultNotNull(
            key = SEED,
            defaultValue = mapObjectId ?: 0,
            type = Int::class
        )
        randomSource.setSeed(seed.toLong())
        GameLogger.debug(TAG, "onSpawn(): grains=${grains.grid.grainCount}")

        body.set(pileBounds)
        (pushFixture.rawShape as GameRectangle).setSize(
            width = pileBounds.getWidth(),
            height = pileBounds.getHeight()
        )
        (sensorFixture.rawShape as GameRectangle).setSize(
            width = bounds.getWidth(),
            height = bounds.getHeight()
        )
        sensorFixture.offsetFromBodyAttachment.set(
            bounds.getX() + bounds.getWidth() / 2f - pileBounds.getX() - pileBounds.getWidth() / 2f,
            bounds.getY() + bounds.getHeight() / 2f - pileBounds.getY() - pileBounds.getHeight() / 2f
        )
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun checkAlignment() {
        val aligned = isAligned(bounds.getX()) && isAligned(bounds.getY()) && isAligned(bounds.getWidth()) &&
            isAligned(bounds.getHeight())
        if (!aligned || bounds.getWidth() <= 0f || bounds.getHeight() <= 0f) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has bounds $bounds. Put its x, y, width and height on multiples of $ALIGNMENT px " +
                "(8 NES px), so that its 8 x 8 shade chunks fall on the NES grid."
        )
    }

    private fun isAligned(value: Float) = abs(value / ALIGNMENT - (value / ALIGNMENT).roundToInt()) < 0.01f

    private fun addGround(pile: RectangleMapObject) {
        val ground = pile.properties.get(ConstKeys.GROUND)
        if (ground !is RectangleMapObject) throw IllegalArgumentException(
            "The pile (id=${pile.properties.get(ConstKeys.ID)}) of $TAG (id=$mapObjectId) has " +
                "${ConstKeys.GROUND}=$ground. Set it to an object property that refers to the block object under the " +
                "pile."
        )
        val rectangle = ground.rectangle
        val pileRectangle = pile.rectangle
        val top = rectangle.y + rectangle.height
        val overlapsX = rectangle.x < pileRectangle.x + pileRectangle.width &&
            rectangle.x + rectangle.width > pileRectangle.x
        if (abs(top - pileRectangle.y) > GROUND_TOLERANCE || !overlapsX) throw IllegalArgumentException(
            "The pile (id=${pile.properties.get(ConstKeys.ID)}) of $TAG (id=$mapObjectId) refers to the " +
                "${ConstKeys.GROUND} block (id=${ground.properties.get(ConstKeys.ID)}) whose top y=$top is not its " +
                "bottom edge y=${pileRectangle.y} under x=${pileRectangle.x} to " +
                "${pileRectangle.x + pileRectangle.width}. Refer to the block under the pile, or move the pile onto " +
                "its top."
        )
        setSolid(rectangle)
    }

    private fun buildPile(pile: RectangleMapObject) {
        val rectangle = pile.rectangle
        val properties = pile.properties
        val left = ((rectangle.x - bounds.getX()) / CELL).roundToInt()
        val bottom = ((rectangle.y - bounds.getY()) / CELL).roundToInt()
        val columns = (rectangle.width / CELL).roundToInt()
        val rows = (rectangle.height / CELL).roundToInt()
        val grid = grains.grid
        if (columns < 1 || rows < 1 || left < 0 || bottom < 0 || left + columns > grid.width ||
            bottom + rows > grid.height
        ) throw IllegalArgumentException(
            "The pile (id=${properties.get(ConstKeys.ID)}) of $TAG (id=$mapObjectId) is at $rectangle. Make it at " +
                "least $CELL x $CELL px, inside the field's bounds $bounds."
        )
        val seed = properties.get(SEED, Int::class.javaObjectType)
            ?: properties.get(ConstKeys.ID, Int::class.javaObjectType)
            ?: throw IllegalArgumentException(
                "A pile of $TAG (id=$mapObjectId) has no `$SEED` and no object id. Give it a `$SEED` int property."
            )
        randomSource.setSeed(seed.toLong())
        pileBuilder.build(
            grid = grid,
            random = random,
            left = left,
            bottom = bottom,
            columns = columns,
            maxRows = rows,
            shades = SandGrainArt.COLORS,
            mounds = properties.get(MOUNDS, Int::class.javaObjectType),
            lean = properties.get(LEAN, Float::class.javaObjectType),
            roughness = properties.get(ROUGHNESS, Float::class.javaObjectType),
            def = PILE_DEF
        )
    }

    private fun setSolid(rectangle: Rectangle) {
        val grid = grains.grid
        val firstX = max(floor((rectangle.x - bounds.getX()) / CELL).toInt(), 0)
        val endX = min(ceil((rectangle.x + rectangle.width - bounds.getX()) / CELL).toInt(), grid.width)
        val firstY = max(floor((rectangle.y - bounds.getY()) / CELL).toInt(), 0)
        val endY = min(ceil((rectangle.y + rectangle.height - bounds.getY()) / CELL).toInt(), grid.height)
        for (y in firstY until endY) for (x in firstX until endX) grid.setSolid(
            x = x,
            y = y
        )
    }

    private fun setSolid(shape: IGameShape2D) {
        val grid = grains.grid
        val box = shape.getBoundingRectangle(shapeBounds)
        val isBox = shape is GameRectangle
        val firstX = max(floor((box.getX() - bounds.getX()) / CELL).toInt(), 0)
        val endX = min(ceil((box.getMaxX() - bounds.getX()) / CELL).toInt(), grid.width)
        val firstY = max(floor((box.getY() - bounds.getY()) / CELL).toInt(), 0)
        val endY = min(ceil((box.getMaxY() - bounds.getY()) / CELL).toInt(), grid.height)
        for (y in firstY until endY) for (x in firstX until endX) {
            val centerX = bounds.getX() + (x + 0.5f) * CELL
            val centerY = bounds.getY() + (y + 0.5f) * CELL
            if (isBox || shape.contains(centerX, centerY)) grid.setSolid(
                x = x,
                y = y
            )
        }
    }

    private fun chunkIndexAt(offset: Float, chunks: Int) =
        floor(offset / (CELL * GrainGrid.CHUNK)).toInt().coerceIn(0, chunks - 1)

    private fun isBlock(fixture: IFixture) = fixture.getType() == FixtureType.BLOCK

    private fun isPlayerKicker(fixture: IFixture): Boolean {
        val type = fixture.getType()
        return (type == FixtureType.FEET || type == FixtureType.BODY) && fixture.getEntity().isPlayer
    }

    private fun kickBy(fixture: IFixture) {
        val box = fixture.getShape().getBoundingRectangle(shapeBounds)
        val velocity = fixture.getBody().physics.velocity
        grains.kick(
            left = (box.getX() - bounds.getX()) / CELL,
            bottom = (box.getY() - bounds.getY()) / CELL,
            right = (box.getMaxX() - bounds.getX()) / CELL,
            top = (box.getMaxY() - bounds.getY()) / CELL,
            velocityX = velocity.x / CELL,
            velocityY = velocity.y / CELL,
            def = KICK_DEF
        )
    }

    /**
     * Trap: a [com.megaman.maverick.game.entities.blocks.Block] is culled out of the camera view, so the end of its
     * contact can mean "culled", not "gone". Its cells stay solid for the life of the field; a block that has not
     * touched the field yet is not in the grid.
     */
    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.collisionOn = false
        body.physics.gravityOn = false
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        sensorFixture = Fixture(
            body = body,
            type = FixtureType.CONSUMER
        )
        sensorFixture.setReceiver(Receivers.FILTER) { fixture -> isBlock(fixture) || isPlayerKicker(fixture) }
        sensorFixture.setReceiver(Receivers.CONSUMER) { state, fixture ->
            when {
                state == ProcessState.END -> Unit
                // TODO: a moving block leaves its cells where it first touched the field; no sand room has one yet
                //  (item 078o)
                isBlock(fixture) -> if (state == ProcessState.BEGIN) setSolid(fixture.getShape())
                else -> kickBy(fixture)
            }
        }
        body.addFixture(sensorFixture)
        pushFixture = Fixture(
            body = body,
            type = FixtureType.BODY
        )
        pushFixture.setReceiver(Receivers.FILTER) { fixture -> fixture.getType() == FixtureType.FORCE }
        body.addFixture(pushFixture)
        return BodyComponentCreator.create(
            entity = this,
            body = body
        )
    }

    override fun getType() = EntityType.DECORATION
}
