package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.MathUtils
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.container.IWorldContainer
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.blocks.AbstractBlock
import com.megaman.maverick.game.world.body.BodyLabel
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBlockFilters
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.hasBodyLabel

internal enum class SuctionRollerReachEnd { NO_START, ARRIVE, LOOP, DIES, LOST, STUCK }

/** One rollout at a time, on the main thread: the scratch arrays are fields. */
internal class SuctionRollerReach(private val owner: IBodyEntity) {

    companion object {
        private const val MAX_CELLS_ACROSS = 17
        private const val RING_CELLS_ACROSS = MAX_CELLS_ACROSS + 2
        private const val RING_CELLS = RING_CELLS_ACROSS * RING_CELLS_ACROSS
        private const val MAX_STATES = MAX_CELLS_ACROSS * MAX_CELLS_ACROSS * 16
        private const val VIEW_EPSILON = 0.01f
        private const val CELL_EPSILON = 0.01f
        private const val CONTACT_MARGIN = 0.05f
        private const val FALL_STEP = 1f / 60f
        private const val MAX_FALL_SAMPLES = 240
        private const val EDGE_LAUNCH = 0.625f
        private const val FEET_HALF_WIDTH = 0.125f
        private const val WALL_REACH = 0.07f
    }

    private enum class CellKind { BLOCKS, WALL, FLOOR, DEATH }

    private val solid = BooleanArray(RING_CELLS)
    private val sensing = BooleanArray(RING_CELLS)
    private val slope = BooleanArray(RING_CELLS)
    private val ceiling = BooleanArray(RING_CELLS)
    private val oneWay = BooleanArray(RING_CELLS)
    private val death = BooleanArray(RING_CELLS)
    private val stamps = IntArray(MAX_STATES)
    private var generation = 0

    private var originX = 0
    private var originY = 0
    private var columns = 0
    private var rows = 0
    private val view = GameRectangle()
    private val bounds = GameRectangle()

    private var playerLive = BooleanArray(0)
    private var playerSeen = BooleanArray(0)
    private var playerBoxes = FloatArray(0)

    private var gravity = Direction.UP
    private var nodeI = 0
    private var nodeJ = 0
    private var nodeFrame = Direction.UP
    private var nodeClimbing = false
    private var nodeFacing = Facing.RIGHT
    private var foundU = 0
    private var foundV = 0

    private val bodyAction: (IBody, IWorldContainer) -> Boolean = { body, _ ->
        markBody(body)
        true
    }

    private val fixtureAction: (IFixture, IWorldContainer) -> Boolean = { fixture, _ ->
        markDeath(fixture)
        true
    }

    fun ensurePlayerCapacity(capacity: Int) {
        if (playerLive.size >= capacity) return
        playerLive = BooleanArray(capacity)
        playerSeen = BooleanArray(capacity)
        playerBoxes = FloatArray(4 * capacity)
    }

    fun resetPlayers() {
        playerLive.fill(false)
        playerSeen.fill(false)
    }

    fun dropPlayer(index: Int) {
        playerLive[index] = false
    }

    fun updatePlayer(index: Int, grounded: Boolean, playerBounds: GameRectangle) {
        playerLive[index] = true
        if (playerSeen[index] && !grounded) return
        val ppm = ConstVals.PPM.toFloat()
        playerSeen[index] = true
        playerBoxes[4 * index] = playerBounds.getX() / ppm
        playerBoxes[4 * index + 1] = playerBounds.getY() / ppm
        playerBoxes[4 * index + 2] = playerBounds.getMaxX() / ppm
        playerBoxes[4 * index + 3] = playerBounds.getMaxY() / ppm
    }

    fun hasAnchor(index: Int) = playerSeen[index]

    fun anyPlayerLive(): Boolean {
        for (index in playerLive.indices) if (playerLive[index]) return true
        return false
    }

    fun playersKey(): Int {
        var key = 17
        for (index in playerLive.indices) {
            key = 31 * key + if (playerLive[index]) 1 else 0
            if (!playerLive[index]) continue
            key = 31 * key + MathUtils.floor(anchorCenterX(index))
            key = 31 * key + MathUtils.floor(anchorCenterY(index))
        }
        return key
    }

    /** In tiles, not pixels. */
    fun anchorCenterX(index: Int) = (playerBoxes[4 * index] + playerBoxes[4 * index + 2]) / 2f

    /** In tiles, not pixels. */
    fun anchorCenterY(index: Int) = (playerBoxes[4 * index + 1] + playerBoxes[4 * index + 3]) / 2f

    fun fill(container: IWorldContainer, viewBounds: GameRectangle) {
        val ppm = ConstVals.PPM.toFloat()
        originX = MathUtils.ceil(viewBounds.getX() / ppm - VIEW_EPSILON)
        originY = MathUtils.ceil(viewBounds.getY() / ppm - VIEW_EPSILON)
        val endX = MathUtils.floor(viewBounds.getMaxX() / ppm + VIEW_EPSILON)
        val endY = MathUtils.floor(viewBounds.getMaxY() / ppm + VIEW_EPSILON)
        columns = MathUtils.clamp(endX - originX, 0, MAX_CELLS_ACROSS)
        rows = MathUtils.clamp(endY - originY, 0, MAX_CELLS_ACROSS)
        view.set(
            x = (originX - 1) * ppm,
            y = (originY - 1) * ppm,
            width = (columns + 2) * ppm,
            height = (rows + 2) * ppm
        )
        val used = (columns + 2) * (rows + 2)
        clearCells(
            cells = solid,
            used = used
        )
        clearCells(
            cells = sensing,
            used = used
        )
        clearCells(
            cells = slope,
            used = used
        )
        clearCells(
            cells = ceiling,
            used = used
        )
        clearCells(
            cells = oneWay,
            used = used
        )
        clearCells(
            cells = death,
            used = used
        )
        container.forEachBody(
            minX = originX - 1,
            minY = originY - 1,
            maxX = originX + columns,
            maxY = originY + rows,
            action = bodyAction
        )
        container.forEachFixture(
            minX = originX - 1,
            minY = originY - 1,
            maxX = originX + columns,
            maxY = originY + rows,
            action = fixtureAction
        )
    }

    /** Call [fill] first in the same frame. The center is in world pixels. */
    fun run(
        centerX: Float,
        centerY: Float,
        frame: Direction,
        climbing: Boolean,
        facing: Facing,
        gravity: Direction
    ): SuctionRollerReachEnd {
        val ppm = ConstVals.PPM.toFloat()
        val startI = MathUtils.floor(centerX / ppm) - originX
        val startJ = MathUtils.floor(centerY / ppm) - originY
        val startInView = inView(
            i = startI,
            j = startJ
        )
        if (!startInView || !anyPlayerLive()) return SuctionRollerReachEnd.NO_START

        this.gravity = gravity
        nodeI = startI
        nodeJ = startJ
        nodeFrame = frame
        nodeClimbing = climbing
        nodeFacing = facing
        generation++

        repeat(MAX_STATES + 1) {
            val nodeInView = inView(
                i = nodeI,
                j = nodeJ
            )
            if (!nodeInView) return SuctionRollerReachEnd.LOST
            if (nodeDeadly()) return SuctionRollerReachEnd.DIES
            val arrived = touchesPlayer(
                minX = nodeI.toFloat(),
                minY = nodeJ.toFloat(),
                maxX = nodeI + 1f,
                maxY = nodeJ + 1f
            )
            if (arrived) return SuctionRollerReachEnd.ARRIVE
            val state = stateIndex()
            if (stamps[state] == generation) return SuctionRollerReachEnd.LOOP
            stamps[state] = generation
            val end = if (nodeClimbing) stepClimb() else stepWalk()
            if (end != null) return end
        }
        return SuctionRollerReachEnd.LOOP
    }

    private fun stepWalk(): SuctionRollerReachEnd? {
        val player = nearestPlayer()
        val along = nodeFrame.getRotatedClockwise()
        nodeFacing = SuctionRollerRules.faceOnFloor(
            facing = nodeFacing,
            playerMin = playerMinToward(
                index = player,
                axis = along
            ),
            playerMax = playerMaxToward(
                index = player,
                axis = along
            ),
            selfMin = cellMinToward(
                i = nodeI,
                j = nodeJ,
                axis = along
            ),
            selfMax = cellMaxToward(
                i = nodeI,
                j = nodeJ,
                axis = along
            )
        )
        val travel = travelOf(
            frame = nodeFrame,
            facing = nodeFacing
        )
        val nextI = nodeI + dx(travel)
        val nextJ = nodeJ + dy(travel)
        val nextBlocks = cellIs(
            kind = CellKind.BLOCKS,
            i = nextI,
            j = nextJ,
            frame = nodeFrame
        )
        if (nextBlocks) {
            val nextIsWall = cellIs(
                kind = CellKind.WALL,
                i = nextI,
                j = nextJ,
                frame = nodeFrame
            )
            if (!nextIsWall) return SuctionRollerReachEnd.STUCK
            nodeClimbing = true
            return null
        }

        val belowI = nextI - dx(nodeFrame)
        val belowJ = nextJ - dy(nodeFrame)
        val floorAhead = cellIs(
            kind = CellKind.FLOOR,
            i = belowI,
            j = belowJ,
            frame = nodeFrame
        )
        if (floorAhead) {
            nodeI = nextI
            nodeJ = nextJ
            return null
        }

        val launchX = nodeI + 0.5f + dx(travel) * EDGE_LAUNCH
        val launchY = nodeJ + 0.5f + dy(travel) * EDGE_LAUNCH
        val outerEdge = SuctionRollerRules.atOuterEdge(
            frame = nodeFrame,
            gravity = gravity
        )
        if (outerEdge == SuctionRollerOuterEdge.FALL) return fall(
            launchX = launchX,
            launchY = launchY,
            facing = nodeFacing,
            wallsIgnored = false
        )

        val cornerBlocked = cellIs(
            kind = CellKind.BLOCKS,
            i = belowI,
            j = belowJ,
            frame = nodeFrame
        )
        if (!cornerBlocked) {
            nodeI = belowI
            nodeJ = belowJ
            nodeFrame = travel
            return null
        }
        return fall(
            launchX = launchX,
            launchY = launchY,
            facing = SuctionRollerRules.facingAfterLetGo(
                facing = nodeFacing,
                frame = nodeFrame,
                gravity = gravity,
                fromClimb = false
            ),
            wallsIgnored = true
        )
    }

    private fun stepClimb(): SuctionRollerReachEnd? {
        val side = travelOf(
            frame = nodeFrame,
            facing = nodeFacing
        )
        val nextI = nodeI + dx(nodeFrame)
        val nextJ = nodeJ + dy(nodeFrame)
        val headBlocked = cellIs(
            kind = CellKind.BLOCKS,
            i = nextI,
            j = nextJ,
            frame = nodeFrame
        )
        if (headBlocked) {
            val ceilingChoice = SuctionRollerRules.atCeiling(
                frame = nodeFrame,
                gravity = gravity,
                ceilingStandable = isStandable(
                    i = nextI,
                    j = nextJ
                )
            )
            return when (ceilingChoice) {
                SuctionRollerCeiling.PRESS -> SuctionRollerReachEnd.STUCK
                SuctionRollerCeiling.TURN -> {
                    nodeFrame = nodeFrame.getOpposite()
                    nodeClimbing = false
                    null
                }
                SuctionRollerCeiling.RELEASE -> release()
            }
        }

        val wallI = nextI + dx(side)
        val wallJ = nextJ + dy(side)
        val wallGoesOn = cellIs(
            kind = CellKind.WALL,
            i = wallI,
            j = wallJ,
            frame = nodeFrame
        )
        if (wallGoesOn) {
            nodeI = nextI
            nodeJ = nextJ
            return null
        }
        val wallTopBlocked = cellIs(
            kind = CellKind.BLOCKS,
            i = wallI,
            j = wallJ,
            frame = nodeFrame
        )
        if (wallTopBlocked) return SuctionRollerReachEnd.STUCK

        val player = nearestPlayer()
        val drops = SuctionRollerRules.dropsAtWallTop(
            playerMax = playerMaxToward(
                index = player,
                axis = side
            ),
            selfMin = cellMinToward(
                i = nodeI,
                j = nodeJ,
                axis = side
            )
        )
        if (!drops) {
            nodeI = wallI
            nodeJ = wallJ
            nodeClimbing = false
            return null
        }

        val launchX = nodeI + 0.5f + 0.5f * dx(nodeFrame)
        val launchY = nodeJ + 0.5f + 0.5f * dy(nodeFrame)
        val turned = nodeFacing.opposite()
        if (nodeFrame == gravity) return fall(
            launchX = launchX,
            launchY = launchY,
            facing = turned,
            wallsIgnored = false
        )
        return fall(
            launchX = launchX,
            launchY = launchY,
            facing = SuctionRollerRules.facingAfterLetGo(
                facing = turned,
                frame = nodeFrame,
                gravity = gravity,
                fromClimb = false
            ),
            wallsIgnored = true
        )
    }

    private fun release(): SuctionRollerReachEnd? {
        val launchX = nodeI + 0.5f
        val launchY = nodeJ + 0.5f
        if (nodeFrame != gravity) return fall(
            launchX = launchX,
            launchY = launchY,
            facing = SuctionRollerRules.facingAfterLetGo(
                facing = nodeFacing,
                frame = nodeFrame,
                gravity = gravity,
                fromClimb = true
            ),
            wallsIgnored = true
        )
        return fall(
            launchX = launchX,
            launchY = launchY,
            facing = nodeFacing.opposite(),
            wallsIgnored = false
        )
    }

    private fun fall(
        launchX: Float,
        launchY: Float,
        facing: Facing,
        wallsIgnored: Boolean
    ): SuctionRollerReachEnd? {
        val up = gravity
        val travel = travelOf(
            frame = up,
            facing = facing
        )
        val launchU = launchX * dx(travel) + launchY * dy(travel)
        val launchV = launchX * dx(up) + launchY * dy(up)
        var alongBlocked = false
        var previousU = launchU
        var previousV = launchV

        for (sample in 1..MAX_FALL_SAMPLES) {
            val time = sample * FALL_STEP
            val v = launchV - 0.5f * SuctionRoller.GRAVITY * time * time
            var u = if (alongBlocked) previousU else launchU + SuctionRoller.VEL_X * time
            val centerX = dx(travel) * u + dx(up) * v
            val centerY = dy(travel) * u + dy(up) * v
            val centerInView = inView(
                i = MathUtils.floor(centerX),
                j = MathUtils.floor(centerY)
            )
            if (!centerInView) return SuctionRollerReachEnd.LOST

            val inDeath = localRegionHas(
                kind = CellKind.DEATH,
                minU = u - 0.5f,
                maxU = u + 0.5f,
                minV = v - 0.5f,
                maxV = v + 0.5f,
                travel = travel,
                up = up
            )
            if (inDeath) return SuctionRollerReachEnd.DIES
            val arrived = touchesPlayer(
                minX = centerX - 0.5f,
                minY = centerY - 0.5f,
                maxX = centerX + 0.5f,
                maxY = centerY + 0.5f
            )
            if (arrived) return SuctionRollerReachEnd.ARRIVE

            val wallAhead = !wallsIgnored && localRegionHas(
                kind = CellKind.WALL,
                minU = previousU + 0.5f,
                maxU = u + 0.5f + WALL_REACH,
                minV = v - SuctionRoller.SIDE_SENSOR_BELOW_CENTER,
                maxV = v + SuctionRoller.SIDE_SENSOR_ABOVE_CENTER,
                travel = travel,
                up = up
            )
            if (wallAhead) {
                setNodeFromLocal(
                    cellU = foundU - 1,
                    cellV = MathUtils.floor(v),
                    travel = travel,
                    up = up
                )
                nodeFrame = up
                nodeClimbing = true
                nodeFacing = facing
                return null
            }

            val blockAhead = !alongBlocked && localRegionHas(
                kind = CellKind.BLOCKS,
                minU = previousU + 0.5f,
                maxU = u + 0.5f,
                minV = v - 0.5f,
                maxV = v + 0.5f,
                travel = travel,
                up = up
            )
            if (blockAhead) {
                alongBlocked = true
                u = previousU
            }

            val landed = localRegionHas(
                kind = CellKind.FLOOR,
                minU = u - FEET_HALF_WIDTH,
                maxU = u + FEET_HALF_WIDTH,
                minV = v - 0.5f,
                maxV = previousV - 0.5f,
                travel = travel,
                up = up
            )
            if (landed) {
                setNodeFromLocal(
                    cellU = MathUtils.floor(u),
                    cellV = foundV + 1,
                    travel = travel,
                    up = up
                )
                nodeFrame = up
                nodeClimbing = false
                nodeFacing = facing
                return null
            }

            previousU = u
            previousV = v
        }
        return SuctionRollerReachEnd.LOST
    }

    private fun localRegionHas(
        kind: CellKind,
        minU: Float,
        maxU: Float,
        minV: Float,
        maxV: Float,
        travel: Direction,
        up: Direction
    ): Boolean {
        val firstU = MathUtils.floor(minU + CELL_EPSILON)
        val lastU = MathUtils.floor(maxU - CELL_EPSILON)
        val firstV = MathUtils.floor(minV + CELL_EPSILON)
        val lastV = MathUtils.floor(maxV - CELL_EPSILON)
        for (cellU in firstU..lastU) for (cellV in firstV..lastV) {
            val found = cellIs(
                kind = kind,
                i = gridIndexOf(
                    cellU = cellU,
                    cellV = cellV,
                    travel = travel,
                    up = up,
                    horizontal = true
                ),
                j = gridIndexOf(
                    cellU = cellU,
                    cellV = cellV,
                    travel = travel,
                    up = up,
                    horizontal = false
                ),
                frame = up
            )
            if (found) {
                foundU = cellU
                foundV = cellV
                return true
            }
        }
        return false
    }

    private fun setNodeFromLocal(cellU: Int, cellV: Int, travel: Direction, up: Direction) {
        nodeI = gridIndexOf(
            cellU = cellU,
            cellV = cellV,
            travel = travel,
            up = up,
            horizontal = true
        )
        nodeJ = gridIndexOf(
            cellU = cellU,
            cellV = cellV,
            travel = travel,
            up = up,
            horizontal = false
        )
    }

    private fun gridIndexOf(cellU: Int, cellV: Int, travel: Direction, up: Direction, horizontal: Boolean): Int {
        val travelSign = if (horizontal) dx(travel) else dy(travel)
        if (travelSign != 0) return if (travelSign > 0) cellU else -cellU - 1
        val upSign = if (horizontal) dx(up) else dy(up)
        return if (upSign > 0) cellV else -cellV - 1
    }

    private fun nodeDeadly(): Boolean {
        val inDeath = cellIs(
            kind = CellKind.DEATH,
            i = nodeI,
            j = nodeJ,
            frame = nodeFrame
        )
        if (inDeath) return true
        val touched = if (nodeClimbing) travelOf(
            frame = nodeFrame,
            facing = nodeFacing
        ) else nodeFrame.getOpposite()
        return cellIs(
            kind = CellKind.DEATH,
            i = nodeI + dx(touched),
            j = nodeJ + dy(touched),
            frame = nodeFrame
        )
    }

    private fun cellIs(kind: CellKind, i: Int, j: Int, frame: Direction): Boolean {
        val inGrid = inRing(
            i = i,
            j = j
        )
        if (!inGrid) return false
        val cell = index(
            i = i,
            j = j
        )
        return when (kind) {
            CellKind.BLOCKS -> solid[cell] ||
                (slope[cell] && frame != Direction.UP) ||
                (ceiling[cell] && frame == Direction.UP)
            CellKind.WALL -> sensing[cell]
            CellKind.FLOOR -> sensing[cell] || oneWay[cell] || slope[cell]
            CellKind.DEATH -> death[cell]
        }
    }

    private fun isStandable(i: Int, j: Int): Boolean {
        val inGrid = inRing(
            i = i,
            j = j
        )
        return inGrid && solid[index(
            i = i,
            j = j
        )]
    }

    private fun stateIndex(): Int {
        val cell = nodeJ * columns + nodeI
        val mode = if (nodeClimbing) 1 else 0
        val facing = if (nodeFacing == Facing.RIGHT) 1 else 0
        return ((cell * 4 + nodeFrame.ordinal) * 2 + mode) * 2 + facing
    }

    private fun nearestPlayer(): Int {
        val centerX = originX + nodeI + 0.5f
        val centerY = originY + nodeJ + 0.5f
        var nearest = -1
        var nearestDistance = Float.MAX_VALUE
        for (index in playerLive.indices) {
            if (!playerLive[index]) continue
            val offsetX = anchorCenterX(index) - centerX
            val offsetY = anchorCenterY(index) - centerY
            val distance = offsetX * offsetX + offsetY * offsetY
            if (distance < nearestDistance) {
                nearest = index
                nearestDistance = distance
            }
        }
        return nearest
    }

    private fun touchesPlayer(minX: Float, minY: Float, maxX: Float, maxY: Float): Boolean {
        for (index in playerLive.indices) {
            if (!playerLive[index]) continue
            if (minX + originX < playerBoxes[4 * index + 2] + CONTACT_MARGIN &&
                maxX + originX > playerBoxes[4 * index] - CONTACT_MARGIN &&
                minY + originY < playerBoxes[4 * index + 3] + CONTACT_MARGIN &&
                maxY + originY > playerBoxes[4 * index + 1] - CONTACT_MARGIN
            ) return true
        }
        return false
    }

    private fun playerMaxToward(index: Int, axis: Direction) = when (axis) {
        Direction.UP -> playerBoxes[4 * index + 3]
        Direction.DOWN -> -playerBoxes[4 * index + 1]
        Direction.LEFT -> -playerBoxes[4 * index]
        Direction.RIGHT -> playerBoxes[4 * index + 2]
    }

    private fun playerMinToward(index: Int, axis: Direction) = -playerMaxToward(
        index = index,
        axis = axis.getOpposite()
    )

    private fun cellMaxToward(i: Int, j: Int, axis: Direction) = when (axis) {
        Direction.UP -> originY + j + 1f
        Direction.DOWN -> -(originY + j).toFloat()
        Direction.LEFT -> -(originX + i).toFloat()
        Direction.RIGHT -> originX + i + 1f
    }

    private fun cellMinToward(i: Int, j: Int, axis: Direction) = -cellMaxToward(
        i = i,
        j = j,
        axis = axis.getOpposite()
    )

    private fun travelOf(frame: Direction, facing: Facing): Direction {
        val along = frame.getRotatedClockwise()
        return if (facing == Facing.RIGHT) along else along.getOpposite()
    }

    private fun dx(direction: Direction) = when (direction) {
        Direction.LEFT -> -1
        Direction.RIGHT -> 1
        else -> 0
    }

    private fun dy(direction: Direction) = when (direction) {
        Direction.UP -> 1
        Direction.DOWN -> -1
        else -> 0
    }

    private fun inView(i: Int, j: Int) = i in 0 until columns && j in 0 until rows

    private fun inRing(i: Int, j: Int) = i in -1..columns && j in -1..rows

    private fun index(i: Int, j: Int) = (j + 1) * (columns + 2) + (i + 1)

    private fun clearCells(cells: BooleanArray, used: Int) = cells.fill(
        element = false,
        fromIndex = 0,
        toIndex = used
    )

    private fun markBody(body: IBody) {
        if (body.type != BodyType.STATIC || !body.physics.collisionOn) return
        if (body.hasBodyLabel(BodyLabel.COLLIDE_UP_ONLY) || !passesBlockFilters(body)) return
        if (!clipToView(body.getBounds(bounds))) return
        when {
            body.hasBodyLabel(BodyLabel.CEILING) -> mark(ceiling)
            body.hasBodyLabel(BodyLabel.SLOPE) -> mark(slope)
            body.hasBodyLabel(BodyLabel.COLLIDE_DOWN_ONLY) -> mark(oneWay)
            else -> {
                mark(solid)
                if (body.getEntity() !is AbstractBlock) mark(sensing)
            }
        }
    }

    private fun markDeath(fixture: IFixture) {
        if (fixture.getType() != FixtureType.DEATH || !fixture.isActive()) return
        if (fixture.getEntity().getType() == EntityType.ENEMY) return
        if (!clipToView(fixture.getShape().getBoundingRectangle(bounds))) return
        mark(death)
    }

    // TODO: copies the private GroundProbe.isSolidFor filter check; share one helper (017a follow-up)
    private fun passesBlockFilters(body: IBody): Boolean {
        val solidFilters = body.getBlockFilters()
        val ownerFilters = owner.body.getBlockFilters()
        val noSolidFilters = solidFilters == null || solidFilters.isEmpty
        if (noSolidFilters && (ownerFilters == null || ownerFilters.isEmpty)) return true
        val solidEntity = body.getEntity()
        if (solidFilters != null) for (index in 0 until solidFilters.size)
            if (solidFilters[index].invoke(owner, solidEntity)) return false
        if (ownerFilters != null) for (index in 0 until ownerFilters.size)
            if (ownerFilters[index].invoke(solidEntity, owner)) return false
        return true
    }

    private fun clipToView(rectangle: GameRectangle): Boolean {
        val minX = Math.max(rectangle.getX(), view.getX())
        val minY = Math.max(rectangle.getY(), view.getY())
        val maxX = Math.min(rectangle.getMaxX(), view.getMaxX())
        val maxY = Math.min(rectangle.getMaxY(), view.getMaxY())
        if (maxX <= minX || maxY <= minY) return false
        rectangle.set(
            x = minX,
            y = minY,
            width = maxX - minX,
            height = maxY - minY
        )
        return true
    }

    private fun mark(cells: BooleanArray) {
        val ppm = ConstVals.PPM.toFloat()
        val firstI = Math.max(MathUtils.floor(bounds.getX() / ppm + CELL_EPSILON) - originX, -1)
        val lastI = Math.min(MathUtils.floor(bounds.getMaxX() / ppm - CELL_EPSILON) - originX, columns)
        val firstJ = Math.max(MathUtils.floor(bounds.getY() / ppm + CELL_EPSILON) - originY, -1)
        val lastJ = Math.min(MathUtils.floor(bounds.getMaxY() / ppm - CELL_EPSILON) - originY, rows)
        for (j in firstJ..lastJ) for (i in firstI..lastI) cells[index(
            i = i,
            j = j
        )] = true
    }
}
