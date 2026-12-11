package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.camera.CameraRotation
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.special.GravitySwitcharoo
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val SECOND_SCENE_Y = 20f
private const val SWITCH_X = -25f
private const val PLAYER_PARK_X = -40f

/**
 * Two rollers in the same situation, one before and one after a [GravitySwitcharoo] in update order. The scene of
 * each is turned to [surface]: UP puts the rollers on a floor, DOWN on a ceiling.
 */
private class OrderScene(val rig: MetRig, surface: Direction) {

    val first = TurnedScene(
        rig = rig,
        direction = surface
    )
    val second = TurnedScene(
        rig = rig,
        direction = surface,
        originY = SECOND_SCENE_Y
    )
    val firstRoller: SuctionRoller
    val secondRoller: SuctionRoller
    val switchDirection = surface.getOpposite()

    init {
        rig.gravity.set(surface)
        rig.rotation?.snap(surface)
        for (scene in listOf(first, second)) scene.block(
            localX = -12f,
            localY = -1f,
            width = 24f,
            height = 1f
        )
        rig.block(
            x = PLAYER_PARK_X - 2f,
            y = -1f,
            width = 4f,
            height = 1f
        )
        rig.standPlayer(
            x = PLAYER_PARK_X,
            y = 0f
        )
        firstRoller = first.roller(
            localCenterX = 0f,
            localCenterY = 0.5f
        )
        val switch = MegaEntityFactory.fetch(GravitySwitcharoo::class)!!
        switch.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(
                    x = (SWITCH_X - 0.5f) * MET_PPM,
                    y = 5f * MET_PPM,
                    width = MET_PPM,
                    height = MET_PPM
                ),
                ConstKeys.DIRECTION pairTo switchDirection.name.lowercase(),
                SpawnType.SPAWN_ROOM pairTo "room"
            )
        )
        secondRoller = second.roller(
            localCenterX = 0f,
            localCenterY = 0.5f
        )
    }

    fun touchSwitch() = rig.placePlayer(
        x = SWITCH_X - 0.4f,
        y = 5f
    )

    /** On the tick of the switch the key of the first roller may still show the walk: it reads the change next tick. */
    fun shouldMatch(keys: Boolean = true) {
        val a = first.local(firstRoller)
        val b = second.local(secondRoller)
        withClue("x") { b.x shouldBe (a.x plusOrMinus 0.001f) }
        withClue("y") { b.y shouldBe (a.y plusOrMinus 0.001f) }
        withClue("facing") { secondRoller.facing shouldBe firstRoller.facing }
        withClue("frame") { secondRoller.direction shouldBe firstRoller.direction }
        if (keys) withClue("key") { secondRoller.key() shouldBe firstRoller.key() }
    }
}

class SuctionRollerOrderTest : DescribeSpec({

    for (turn in listOf(false, true)) for (surface in listOf(Direction.UP, Direction.DOWN)) {
        val surfaceName = if (surface == Direction.UP) "floor" else "ceiling"
        val turnName = if (turn) "with a camera turn" else "with no camera turn"
        it("$surfaceName, $turnName: the rollers before and after the switch match in position, facing and frame on every tick, and in key from the tick after the switch") {
            val rig = if (turn) MetRig(rotation = CameraRotation()) else MetRig()
            try {
                val order = OrderScene(
                    rig = rig,
                    surface = surface
                )
                repeat(30) {
                    rig.tick()
                    order.shouldMatch()
                }
                order.touchSwitch()
                var changed = false
                var latched = false
                val end = rig.time + 3f
                while (rig.time < end) {
                    val before = rig.gravity.direction
                    rig.tick()
                    val switchTick = !changed && rig.gravity.direction != before
                    if (switchTick) {
                        changed = true
                        withClue("the roller after the switch latches on the switch tick") {
                            order.secondRoller.key() shouldBe "latch"
                        }
                        if (turn) rig.rotation!!.start(
                            direction = rig.gravity.direction,
                            time = ConstVals.GAME_CAM_ROTATE_TIME
                        )
                    }
                    if (order.firstRoller.key() == "latch") latched = true
                    order.shouldMatch(keys = !switchTick)
                }
                withClue("the switch turned the gravity") { changed.shouldBeTrue() }
                withClue("the rollers latched") { latched.shouldBeTrue() }
            } finally {
                rig.dispose()
            }
        }
    }
})
