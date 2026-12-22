package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.enums.Facing
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class ScooperPeteFacingTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach {
        rig = MetRig()
        rig.block(
            x = -30f,
            y = 0f,
            width = 60f,
            height = 1f
        )
    }

    afterEach { rig.dispose() }

    fun scooperPete(vararg extra: Pair<String, Any>): ScooperPete {
        val pete = MegaEntityFactory.fetch(ScooperPete::class)!!
        pete.spawn(
            rig.metProps(
                x = 0f,
                y = 1f,
                extra = extra
            )
        ) shouldBe true
        rig.engine.update(0f)
        return pete
    }

    describe("a Scooper Pete") {

        it("turns to the player with no facing property") {
            rig.placePlayer(10f, 1f)
            val pete = scooperPete()
            pete.facing shouldBe Facing.RIGHT
            rig.placePlayer(-10f, 1f)
            rig.tick()
            pete.facing shouldBe Facing.LEFT
        }

        it("keeps the facing of its property, and turns again in a next spawn with none") {
            rig.placePlayer(10f, 1f)
            val pete = scooperPete(ConstKeys.FACING to "left")
            pete.facing shouldBe Facing.LEFT
            rig.ticks(0.1f)
            pete.facing shouldBe Facing.LEFT

            pete.destroy()
            rig.tick()
            scooperPete().facing shouldBe Facing.RIGHT
        }
    }
})
