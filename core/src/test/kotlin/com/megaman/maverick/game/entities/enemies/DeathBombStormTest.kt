package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.projectiles.DeathBomb
import com.megaman.maverick.game.weather.StormLookTime
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

private const val GRAVITY = -22.5f
private const val GUST_GRAVITY = -11.25f

class DeathBombStormTest : DescribeSpec({

    lateinit var room: EnemyStormRoom

    afterEach { room.dispose() }

    fun bomb(): DeathBomb {
        val bomb = MegaEntityFactory.fetch(DeathBomb::class)!!
        bomb.spawn(
            props(
                ConstKeys.POSITION pairTo Vector2(0f, 12f * MET_PPM),
                ConstKeys.IMPULSE pairTo Vector2()
            )
        ) shouldBe true
        return bomb
    }

    fun DeathBomb.gravityTiles() = body.physics.gravity.y / MET_PPM

    describe("a death bomb") {

        it("falls at half its gravity while the storm pushes it, and at full gravity again after the push") {
            room = EnemyStormRoom()
            room.spawnZone(
                offset = STORM_GUST_START + 2.3f,
                height = 40f
            )
            val bomb = bomb()
            room.frame()
            bomb.gravityTiles() shouldBe GUST_GRAVITY
            bomb.body.setY(38f * MET_PPM)
            bomb.body.physics.velocity.setZero()
            room.framesUntil(StormLookTime.TAIL_DURATION + 0.5f) { !room.zone.stormVisible }
            room.frame()
            bomb.gravityTiles() shouldBe GRAVITY
        }

        it("falls at full gravity in the lee of a rock") {
            room = EnemyStormRoom(lees = listOf(floatArrayOf(-3f, 0f, 6f, 14f)))
            room.spawnZone(STORM_FULL_GUST)
            val bomb = bomb()
            room.frame()
            bomb.gravityTiles() shouldBe GRAVITY
        }

        it("starts its next spawn at full gravity after a life that ended in the gust") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_FULL_GUST)
            val first = bomb()
            room.frame()
            first.gravityTiles() shouldBe GUST_GRAVITY
            first.destroy()
            room.frame()

            val second = bomb()
            second shouldBeSameInstanceAs first
            room.rig.engine.update(0f)
            second.gravityTiles() shouldBe GRAVITY
        }
    }
})
