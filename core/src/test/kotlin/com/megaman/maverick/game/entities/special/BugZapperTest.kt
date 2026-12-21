package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.MET_PPM
import com.megaman.maverick.game.entities.enemies.MetRig
import com.megaman.maverick.game.entities.enemies.Mosquito
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.PlayerDamageNegotiator
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe

private const val SETTLE_TIME = 0.1f

private fun roomAt(name: String, x: Float): RectangleMapObject {
    val room = stormTestRoom(name)
    room.rectangle.set(x * MET_PPM, -20f * MET_PPM, 40f * MET_PPM, 40f * MET_PPM)
    return room
}

private fun MetRig.mosquitoes() = liveOf<Mosquito>(Mosquito.TAG)

private fun Mosquito.tiles() = body.getCenter(Vector2()).scl(1f / MET_PPM)

class BugZapperTest : DescribeSpec({

    lateinit var rig: MetRig
    lateinit var lightRoom: RectangleMapObject
    lateinit var otherRoom: RectangleMapObject

    beforeEach {
        rig = MetRig()
        rig.block(
            x = -25f,
            y = 0f,
            width = 8f,
            height = 1f
        )
        lightRoom = roomAt("light_room", -20f)
        otherRoom = roomAt("other_room", 20f)
        rig.services.levelState.currentRoomSupplier = { lightRoom }
    }

    afterEach { rig.dispose() }

    fun queueLight(width: Float = 2f, height: Float = 1f, count: Int? = null): BugZapper {
        val light = MegaEntityFactory.fetch(BugZapper::class)!!
        val spawnProps = props(
            ConstKeys.BOUNDS pairTo GameRectangle(0f, 10f * MET_PPM, width * MET_PPM, height * MET_PPM),
            SpawnType.SPAWN_ROOM pairTo "light_room, other_room"
        )
        if (count != null) spawnProps.put(ConstKeys.COUNT, count)
        light.spawn(spawnProps) shouldBe true
        return light
    }

    fun light(width: Float = 2f, height: Float = 1f, count: Int? = null): BugZapper {
        val light = queueLight(
            width = width,
            height = height,
            count = count
        )
        rig.ticks(SETTLE_TIME)
        return light
    }

    fun stillMosquito(owner: BugZapper, x: Float): Mosquito {
        val mosquito = MegaEntityFactory.fetch(Mosquito::class)!!
        val spawned = mosquito.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.CENTER pairTo Vector2(x * MET_PPM, 0f),
                ConstKeys.RADIUS pairTo Vector2()
            )
        )
        spawned shouldBe true
        return mosquito
    }

    fun shootAllMosquitoes() {
        repeat(20) {
            val target = rig.mosquitoes().firstOrNull() ?: return
            rig.bullet(target.tiles().x - 1f, target.tiles().y)
            rig.ticks(0.3f)
        }
        rig.mosquitoes().shouldBeEmpty()
    }

    fun waitForZap(): Mosquito {
        rig.ticksUntil(15f) { rig.mosquitoes().any { it.isShocked } } shouldBe true
        return rig.mosquitoes().first { it.isShocked }
    }

    describe("the swarm") {

        it("has the default size, or the size of `count`, for a lying and an upright light") {
            val lying = light()
            rig.mosquitoes() shouldHaveSize BugZapper.DEFAULT_COUNT
            lying.destroy()
            rig.ticks(SETTLE_TIME)
            light(
                width = 1f,
                height = 2f,
                count = 2
            )
            rig.mosquitoes() shouldHaveSize 2
        }

        it("rejects a light that is not 2x1 or 1x2 tiles") {
            queueLight(
                width = 2f,
                height = 2f
            )
            shouldThrow<IllegalArgumentException> { rig.engine.update(0f) }
        }

        it("rejects a count below 1") {
            queueLight(count = 0)
            shouldThrow<IllegalArgumentException> { rig.engine.update(0f) }
        }

        it("leaves with the light") {
            val light = light()
            light.destroy()
            rig.ticks(SETTLE_TIME)
            rig.mosquitoes().shouldBeEmpty()
        }

        it("lives only while the player is in the room of the light") {
            light()
            sendRoomEvent(
                services = rig.services,
                type = EventType.BEGIN_ROOM_TRANS,
                room = otherRoom
            )
            rig.ticks(SETTLE_TIME)
            rig.mosquitoes().shouldBeEmpty()
            sendRoomEvent(
                services = rig.services,
                type = EventType.BEGIN_ROOM_TRANS,
                room = lightRoom
            )
            rig.ticks(SETTLE_TIME)
            rig.mosquitoes() shouldHaveSize BugZapper.DEFAULT_COUNT
        }

        it("hurts no player during a room transition") {
            light(count = 1)
            val mosquito = rig.mosquitoes().single()
            mosquito.canDamage(rig.player) shouldBe true
            rig.services.levelState.roomTransition = true
            mosquito.canDamage(rig.player) shouldBe false
        }
    }

    describe("a zap") {

        it("does not come at the entry, and shocks one mosquito at a time") {
            light()
            while (rig.time < BugZapper.FIRST_ZAP_MIN_GAP - SETTLE_TIME) {
                rig.tick()
                withClue("time=${rig.time}") { rig.mosquitoes().count { it.isShocked } shouldBe 0 }
            }
            waitForZap()
            while (rig.time < 30f) {
                rig.tick()
                withClue("time=${rig.time}") {
                    rig.mosquitoes().count { it.isShocked } shouldBeLessThanOrEqual 1
                }
            }
        }

        it("shocks for a limited time, with more damage, and the mosquito falls and vanishes") {
            light(count = 1)
            val damage = PlayerDamageNegotiator(rig.player)
            damage.get(rig.mosquitoes().single()) shouldBe 1
            val mosquito = waitForZap()
            val startY = mosquito.tiles().y
            val start = rig.time
            damage.get(mosquito) shouldBe 3
            rig.ticksUntil(2f) { !mosquito.isShocked } shouldBe true
            rig.time - start shouldBe (Mosquito.SHOCK_TIME plusOrMinus 0.05f)
            startY - mosquito.tiles().y shouldBeGreaterThan 3f
            mosquito.canDamage(rig.player) shouldBe false
            rig.ticksUntil(1f) { rig.mosquitoes().isEmpty() } shouldBe true
        }

        it("ends at the ground when the ground is near") {
            rig.block(
                x = -5f,
                y = 7f,
                width = 12f,
                height = 1f
            )
            light(count = 1)
            waitForZap()
            rig.ticksUntil(Mosquito.SHOCK_TIME - 0.1f) { rig.mosquitoes().isEmpty() } shouldBe true
        }

        it("brings the mosquito back later") {
            light(count = 1)
            waitForZap()
            rig.ticks(BugZapper.RETURN_MIN_DELAY - 0.5f)
            rig.mosquitoes().shouldBeEmpty()
            rig.ticksUntil(BugZapper.RETURN_MAX_DELAY - BugZapper.RETURN_MIN_DELAY + 1f) {
                rig.mosquitoes().size == 1
            } shouldBe true
        }
    }

    describe("a player shot") {

        fun shouldPassThroughTwo(shoot: () -> MegaGameEntity) {
            rig.services.levelState.currentRoomSupplier = { otherRoom }
            val light = light()
            rig.mosquitoes().shouldBeEmpty()
            stillMosquito(
                owner = light,
                x = -5f
            )
            stillMosquito(
                owner = light,
                x = -3f
            )
            rig.ticks(SETTLE_TIME)
            rig.mosquitoes() shouldHaveSize 2
            val shot = shoot()
            rig.ticksUntil(1f) { rig.mosquitoes().isEmpty() } shouldBe true
            shot.existenceState.liveNow shouldBe true
        }

        it("kills each mosquito that it touches and flies on") {
            shouldPassThroughTwo { rig.bullet(-7f, 0f) }
        }

        listOf(false, true).forEach { full ->
            it("kills each mosquito that it touches and flies on (charged, full=$full)") {
                shouldPassThroughTwo { rig.chargedShot(full, -7f, 0f) }
            }
        }

        it("kills a mosquito that does not return until the player enters the room again") {
            light(count = 2)
            shootAllMosquitoes()
            rig.ticks(BugZapper.RETURN_MAX_DELAY + 3f)
            rig.mosquitoes().shouldBeEmpty()
            sendRoomEvent(
                services = rig.services,
                type = EventType.BEGIN_ROOM_TRANS,
                room = lightRoom
            )
            rig.ticks(SETTLE_TIME)
            rig.mosquitoes() shouldHaveSize 2
        }
    }
})
