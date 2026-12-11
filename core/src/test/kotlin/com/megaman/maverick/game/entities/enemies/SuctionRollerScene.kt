package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.AbstractBlock
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.special.GravityChange
import com.megaman.maverick.game.world.body.BodyLabel
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.matchers.shouldBe
import kotlin.math.abs

/**
 * A scene built in the local frame of [direction] (local up is [direction]) and turned into the world, with its local
 * origin at ([originX], [originY]) in world tiles.
 */
internal class TurnedScene(
    val rig: MetRig,
    val direction: Direction,
    val originX: Float = 0f,
    val originY: Float = 0f
) {

    fun toWorld(localX: Float, localY: Float): Vector2 = when (direction) {
        Direction.UP -> Vector2(localX, localY)
        Direction.LEFT -> Vector2(-localY, localX)
        Direction.DOWN -> Vector2(-localX, -localY)
        Direction.RIGHT -> Vector2(localY, -localX)
    }.add(originX, originY)

    fun toLocal(world: Vector2): Vector2 {
        val x = world.x - originX
        val y = world.y - originY
        return when (direction) {
            Direction.UP -> Vector2(x, y)
            Direction.LEFT -> Vector2(y, -x)
            Direction.DOWN -> Vector2(-x, -y)
            Direction.RIGHT -> Vector2(-y, x)
        }
    }

    fun toWorld(local: Direction): Direction {
        var turned = local
        repeat(direction.ordinal) { turned = turned.getRotatedCounterClockwise() }
        return turned
    }

    fun worldRect(localX: Float, localY: Float, width: Float, height: Float): GameRectangle {
        val a = toWorld(
            localX = localX,
            localY = localY
        )
        val b = toWorld(
            localX = localX + width,
            localY = localY + height
        )
        return GameRectangle(
            x = minOf(
                a = a.x,
                b = b.x
            ),
            y = minOf(
                a = a.y,
                b = b.y
            ),
            width = abs(b.x - a.x),
            height = abs(b.y - a.y)
        )
    }

    fun worldRectPixels(localX: Float, localY: Float, width: Float, height: Float): GameRectangle {
        val rect = worldRect(
            localX = localX,
            localY = localY,
            width = width,
            height = height
        )
        return GameRectangle(
            x = rect.getX() * MET_PPM,
            y = rect.getY() * MET_PPM,
            width = rect.getWidth() * MET_PPM,
            height = rect.getHeight() * MET_PPM
        )
    }

    fun block(localX: Float, localY: Float, width: Float, height: Float) {
        val rect = worldRect(
            localX = localX,
            localY = localY,
            width = width,
            height = height
        )
        rig.block(
            x = rect.getX(),
            y = rect.getY(),
            width = rect.getWidth(),
            height = rect.getHeight()
        )
    }

    fun labeledBlock(localX: Float, localY: Float, width: Float, height: Float, label: BodyLabel): Block {
        val block = Block(rig.services)
        block.spawn(
            props(
                ConstKeys.BOUNDS pairTo worldRectPixels(
                    localX = localX,
                    localY = localY,
                    width = width,
                    height = height
                ),
                ConstKeys.BODY_LABELS pairTo objectSetOf(label)
            )
        )
        return block
    }

    fun abstractBlock(localX: Float, localY: Float, width: Float, height: Float): AbstractBlock {
        val block = AbstractBlock(rig.services)
        block.spawn(
            props(
                ConstKeys.BOUNDS pairTo worldRectPixels(
                    localX = localX,
                    localY = localY,
                    width = width,
                    height = height
                )
            )
        )
        return block
    }

    fun death(localX: Float, localY: Float, width: Float, height: Float) {
        val rect = worldRect(
            localX = localX,
            localY = localY,
            width = width,
            height = height
        )
        rig.death(
            x = rect.getX(),
            y = rect.getY(),
            width = rect.getWidth(),
            height = rect.getHeight()
        )
    }

    fun gravityZone(localX: Float, localY: Float, width: Float, height: Float, zoneDirection: Direction = direction) {
        GravityChange(rig.services).spawn(
            props(
                ConstKeys.BOUNDS pairTo worldRectPixels(
                    localX = localX,
                    localY = localY,
                    width = width,
                    height = height
                ),
                ConstKeys.DIRECTION pairTo zoneDirection,
                ConstKeys.CULL pairTo false
            )
        )
    }

    fun player(localX: Float, localY: Float) {
        val world = toWorld(
            localX = localX,
            localY = localY
        )
        rig.placePlayer(
            x = world.x,
            y = world.y
        )
    }

    fun roller(localCenterX: Float, localCenterY: Float): SuctionRoller {
        val roller = MegaEntityFactory.fetch(SuctionRoller::class)!!
        spawnRoller(
            roller = roller,
            localCenterX = localCenterX,
            localCenterY = localCenterY
        )
        return roller
    }

    /** Spawns [roller] with its bounds centered on the local point, then runs one engine update. */
    fun spawnRoller(roller: SuctionRoller, localCenterX: Float, localCenterY: Float) {
        val center = toWorld(
            localX = localCenterX,
            localY = localCenterY
        ).scl(MET_PPM)
        val bounds = GameRectangle().setSize(MET_PPM).setCenter(center)
        roller.spawn(
            props(
                ConstKeys.BOUNDS pairTo bounds,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        rig.engine.update(0f)
    }

    fun local(roller: SuctionRoller) = toLocal(roller.body.getCenter(Vector2()).scl(1f / MET_PPM))
}

/**
 * A map of characters, top row first, laid into a [TurnedScene] with its bottom-left cell at ([x0], [y0]) in the
 * local frame. `#` block, `a` AbstractBlock, `^` CEILING label, `/` SLOPE label, `-` COLLIDE_DOWN_ONLY label, `X`
 * Death, `R` the roller's cell, `1` and `2` the cells the players stand in. Runs of one kind merge into one body.
 */
internal class RollerMap(val scene: TurnedScene, rows: List<String>, val x0: Int = 0, val y0: Int = 0) {

    val width = rows[0].length
    val height = rows.size
    private val cells = rows.map { it.toCharArray() }

    init {
        rows.forEach { it.length shouldBe width }
        for (kind in charArrayOf('#', 'a', '^', '/', '-', 'X')) spawnRuns(kind)
    }

    fun localX(column: Int) = (x0 + column).toFloat()

    fun localY(row: Int) = (y0 + height - 1 - row).toFloat()

    fun find(mark: Char): Pair<Int, Int> {
        for (row in 0 until height) for (column in 0 until width)
            if (cells[row][column] == mark) return localX(column).toInt() to localY(row).toInt()
        throw IllegalArgumentException("no $mark in the map")
    }

    /** The world view of the whole map, in pixels. */
    fun viewPixels() = scene.worldRectPixels(
        localX = x0.toFloat(),
        localY = y0.toFloat(),
        width = width.toFloat(),
        height = height.toFloat()
    )

    /** A player box that stands in [mark]'s cell, 0.8 tile wide and 1 tile tall, in world pixels. */
    fun playerBoxPixels(mark: Char): GameRectangle {
        val (x, y) = find(mark)
        return scene.worldRectPixels(
            localX = x + 0.1f,
            localY = y.toFloat(),
            width = 0.8f,
            height = 1f
        )
    }

    fun rollerCenterPixels(): Vector2 {
        val (x, y) = find('R')
        return scene.toWorld(
            localX = x + 0.5f,
            localY = y + 0.5f
        ).scl(MET_PPM)
    }

    private fun spawnRuns(kind: Char) {
        val used = Array(height) { BooleanArray(width) }
        for (row in 0 until height) {
            var column = 0
            while (column < width) {
                if (cells[row][column] != kind || used[row][column]) {
                    column++
                    continue
                }
                var end = column
                while (end + 1 < width && cells[row][end + 1] == kind && !used[row][end + 1]) end++
                var bottom = row
                while (bottom + 1 < height && (column..end).all { cells[bottom + 1][it] == kind && !used[bottom + 1][it] })
                    bottom++
                for (r in row..bottom) for (c in column..end) used[r][c] = true
                spawn(
                    kind = kind,
                    localX = localX(column),
                    localY = localY(bottom),
                    width = (end - column + 1).toFloat(),
                    height = (bottom - row + 1).toFloat()
                )
                column = end + 1
            }
        }
    }

    private fun spawn(kind: Char, localX: Float, localY: Float, width: Float, height: Float) {
        when (kind) {
            '#' -> scene.block(
                localX = localX,
                localY = localY,
                width = width,
                height = height
            )
            'a' -> scene.abstractBlock(
                localX = localX,
                localY = localY,
                width = width,
                height = height
            )
            '^' -> scene.labeledBlock(
                localX = localX,
                localY = localY,
                width = width,
                height = height,
                label = BodyLabel.CEILING
            )
            '/' -> scene.labeledBlock(
                localX = localX,
                localY = localY,
                width = width,
                height = height,
                label = BodyLabel.SLOPE
            )
            '-' -> scene.labeledBlock(
                localX = localX,
                localY = localY,
                width = width,
                height = height,
                label = BodyLabel.COLLIDE_DOWN_ONLY
            )
            'X' -> scene.death(
                localX = localX,
                localY = localY,
                width = width,
                height = height
            )
        }
    }
}

internal fun SuctionRoller.animator() =
    getComponent(AnimationsComponent::class)!!.getAnimator(SuctionRoller.TAG) as Animator

/** The key the animator asks for now. */
internal fun SuctionRoller.key(): String {
    val animator = animator()
    return animator.keySupplier(animator.currentKey)!!
}

/** Runs the animator once, as the animations system does each frame. */
internal fun SuctionRoller.animate(delta: Float = MET_DELTA) {
    val component = getComponent(AnimationsComponent::class)!!
    animator().animate(
        sprite = component.getAnimatedSprite(SuctionRoller.TAG),
        delta = delta
    )
}

internal fun SuctionRoller.sprite(): GameSprite = getComponent(SpritesComponent::class)!!.let {
    it.preProcess(MET_DELTA)
    it.sprites.get(SuctionRoller.TAG)
}

/** The wall pose turns the sprite 90 degrees from the frame. */
internal fun SuctionRoller.inWallPose() = sprite().rotation != direction.rotation

internal fun SuctionRoller.tiles(): Vector2 = body.getCenter(Vector2()).scl(1f / MET_PPM)

internal val STILL_KEYS: ObjectSet<String> = objectSetOf(
    "stare_up",
    "stare_up_forward",
    "stare_forward",
    "stare_down_forward",
    "stare_down",
    "stare_up_forward_left",
    "stare_forward_left",
    "stare_down_forward_left",
    "stare_blink",
    "stare_blink_flat",
    "stare_blink_left",
    "plant_cup_back",
    "plant_cup_top",
    "plant_cup_front"
)

/** A settled stare shows a still key: a look, a blink or a plant. */
internal fun SuctionRoller.settledInStare() = STILL_KEYS.contains(key())

/** Places the player with its bottom-left corner at ([x], [y]) in tiles, and marks its feet on the ground. */
internal fun MetRig.standPlayer(x: Float, y: Float) {
    placePlayer(
        x = x,
        y = y
    )
    playerBody.setBodySense(
        bodySense = BodySense.FEET_ON_GROUND,
        value = true
    )
}
