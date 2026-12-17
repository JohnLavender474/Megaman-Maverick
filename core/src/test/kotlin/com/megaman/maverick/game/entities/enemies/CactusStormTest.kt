package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.utils.VelocityAlteration
import com.megaman.maverick.game.utils.VelocityAlterationType
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.projectiles.Needle
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.setReceiver
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import com.megaman.maverick.game.world.push.setFullPushSpeedX
import com.megaman.maverick.game.world.push.setPushKind
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val CACTUS_X = 0f
private const val BIG_HEIGHT = 2.5f
private const val SHED_TOP_OFFSET = 0.25f
private const val SHED_X_SPREAD = 0.3f
private const val STORM_PUSH = 5.5f
private const val WIND_MIN_LEG = 4.894f
private const val WIND_MAX_LEG = 6.045f
private val LEE_ROCK = floatArrayOf(2f, 1f, 1f, 3f)

private class StormPushSource(services: MegaServices) : MegaGameEntity(services), IBodyEntity {

    var pushing = true
    private val alteration = VelocityAlteration(
        actionX = VelocityAlterationType.TRANSLATE,
        actionY = VelocityAlterationType.TRANSLATE
    )

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.ABSTRACT)
        body.physics.collisionOn = false
        body.physics.gravityOn = false
        val fixture = Fixture(body, FixtureType.FORCE, GameRectangle())
        fixture.setPushKind(PushKind.STORM)
        fixture.setFullPushSpeedX(STORM_PUSH * MET_PPM)
        fixture.setReceiver(Receivers.VELOCITY_ALTERATION) { _, delta, _ ->
            alteration.forceX = if (pushing) -STORM_PUSH * MET_PPM * delta else 0f
            alteration.forceY = 0f
            alteration
        }
        body.addFixture(fixture)
        body.preProcess.put(ConstKeys.DEFAULT) { (fixture.rawShape as GameRectangle).set(body) }
        addComponent(
            BodyComponentCreator.create(
                entity = this,
                body = body,
                doUpdate = { true }
            )
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        body.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
    }

    override fun getType() = EntityType.SPECIAL
}

class CactusStormTest : DescribeSpec({

    lateinit var room: EnemyStormRoom

    afterEach { room.dispose() }

    fun roomWithZone(offset: Float, vararg solids: FloatArray) {
        room = EnemyStormRoom(solids = listOf(STORM_FLOOR, *solids))
        room.spawnZone(offset, 14f, ConstKeys.GUST to 5f)
    }

    fun cactus(big: Boolean = true): Cactus {
        val cactus = MegaEntityFactory.fetch(Cactus::class)!!
        cactus.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(CACTUS_X * MET_PPM, MET_PPM, MET_PPM, BIG_HEIGHT * MET_PPM),
                ConstKeys.BIG pairTo big,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        room.rig.engine.update(0f)
        return cactus
    }

    fun Cactus.key(): String {
        val animator = getComponent(AnimationsComponent::class)!!.getAnimator(Cactus.TAG) as Animator
        return animator.keySupplier(animator.currentKey)!!
    }

    fun needlesOf(cactus: Cactus) = MegaGameEntities.getOfTag(Needle.TAG)
        .filterIsInstance<Needle>()
        .filter { it.owner === cactus && it.existenceState.liveNow }

    fun Needle.tiles() = body.getCenter(Vector2()).scl(1f / MET_PPM)

    /** The time of each needle that [cactus] spawns in the next [seconds], counted from now; pooled needles count again. */
    fun shedTimes(cactus: Cactus, seconds: Float): List<Float> {
        var live = needlesOf(cactus).toSet()
        val times = ArrayList<Float>()
        val start = room.time
        while (room.time < start + seconds) {
            room.frame()
            val now = needlesOf(cactus).toSet()
            repeat((now - live).size) { times.add(room.time - start) }
            live = now
        }
        return times
    }

    describe("the squint") {

        it("shows exactly while the storm pushes at the cactus: from the telegraph veil to the end of the gust tail") {
            roomWithZone(STORM_TELEGRAPH_START - 0.5f)
            val cactus = cactus()

            room.framesUntil(1f) {
                if (room.zone.phase == StormPhase.CALM) withClue("calm") { cactus.key() shouldBe "big/idle" }
                room.zone.phase == StormPhase.TELEGRAPH
            }
            val telegraphKeys = ArrayList<String>()
            room.framesUntil(2f) {
                telegraphKeys.add(cactus.key())
                room.zone.phase == StormPhase.GUST
            }
            withClue("the telegraph push starts with the veil") { telegraphKeys.last() shouldBe "big/squint_idle" }

            room.frames(2)
            room.framesUntil(6f) {
                val gust = room.zone.phase == StormPhase.GUST
                if (gust) withClue("gust") { cactus.key() shouldBe "big/squint_idle" }
                !gust
            }
            room.frames(2)
            withClue("the push fades through the tail") { cactus.key() shouldBe "big/squint_idle" }
            room.framesUntil(2f) { !room.zone.inGustTail }
            room.frames(2)
            cactus.key() shouldBe "big/idle"
        }

        it("does not show in the lee of a rock") {
            roomWithZone(STORM_FULL_GUST, LEE_ROCK)
            val cactus = cactus()

            repeat(60) {
                room.frame()
                cactus.key() shouldBe "big/idle"
            }
        }

        it("never shows frozen") {
            roomWithZone(STORM_FULL_GUST)
            room.rig.placePlayer(4f, 1f)
            val cactus = cactus()
            cactus.frozen = true

            repeat(60) {
                room.frame()
                cactus.key() shouldBe "big/frozen"
            }
        }
    }

    describe("the shed needles") {

        listOf(true to 0.5f, false to 0.75f).forEach { (big, interval) ->
            it("drop every $interval s in an exposed gust (big=$big), the first $interval s after a spawn in the gust") {
                roomWithZone(STORM_FULL_GUST)
                val cactus = cactus(big)
                room.frame()
                withClue("it squints at once") { cactus.key() shouldBe "${if (big) "big" else "small"}/squint_idle" }

                val times = shedTimes(cactus, 2.4f)
                withClue("shed times $times") {
                    times.size shouldBe (2.4f / interval).toInt()
                    times.first() shouldBe (interval plusOrMinus 1.5f * MET_DELTA)
                    times.zipWithNext { earlier, later -> (later - earlier) shouldBe (interval plusOrMinus 1.5f * MET_DELTA) }
                }
            }
        }

        it("spawn with gravity 15, then rise up-left at 45 degrees (within 6) with gravity off in the full gust") {
            roomWithZone(STORM_FULL_GUST)
            val cactus = cactus()
            room.framesUntil(1f) { needlesOf(cactus).isNotEmpty() }
            val needle = needlesOf(cactus).single()

            val start = needle.tiles()
            withClue("spawned under the top of the cactus, near its middle; one world step since") {
                start.y shouldBe ((1f + BIG_HEIGHT - SHED_TOP_OFFSET) plusOrMinus 0.06f)
                abs(start.x - (CACTUS_X + 0.5f)) shouldBeLessThan SHED_X_SPREAD + 0.01f
            }
            needle.body.physics.gravity.y / MET_PPM shouldBe (-15f plusOrMinus 0.01f)

            room.frames(2)
            val rise = needle.tiles()
            withClue("rising: no own x speed, a rise of $STORM_PUSH tiles/s turned by at most 6 degrees, gravity off") {
                needle.body.physics.gravityOn shouldBe false
                needle.body.physics.velocity.x / MET_PPM shouldBe (0f plusOrMinus 0.01f)
                needle.body.physics.velocity.y / MET_PPM shouldBeGreaterThan WIND_MIN_LEG - 0.01f
                needle.body.physics.velocity.y / MET_PPM shouldBeLessThan WIND_MAX_LEG + 0.01f
            }

            room.frames(30)
            withClue("for 0.5 s the wind carries it left at $STORM_PUSH tiles/s turned by at most 6 degrees") {
                val dx = needle.tiles().x - rise.x
                dx shouldBeLessThan -WIND_MIN_LEG * 0.5f + 0.05f
                dx shouldBeGreaterThan -WIND_MAX_LEG * 0.5f - 0.05f
                (needle.tiles().y - rise.y) shouldBeGreaterThan WIND_MIN_LEG * 0.5f - 0.05f
            }
        }

        it("drop only while a full storm push reaches the cactus, with no storm zone in the room") {
            room = EnemyStormRoom()
            val source = StormPushSource(room.rig.services)
            source.spawn(
                props(ConstKeys.BOUNDS pairTo GameRectangle(-2f * MET_PPM, 0f, 5f * MET_PPM, 5f * MET_PPM))
            ) shouldBe true
            val cactus = cactus()
            MegaGameEntities.getOfTag(SandstormZone.TAG).size shouldBe 0
            room.frame()
            withClue("pushed: it squints") { cactus.key() shouldBe "big/squint_idle" }
            withClue("pushed: it sheds every 0.5 s") { shedTimes(cactus, 1.2f).size shouldBe 2 }

            source.pushing = false
            room.frame()
            withClue("not pushed: no squint") { cactus.key() shouldBe "big/idle" }
            withClue("not pushed: no needle") { shedTimes(cactus, 1.2f).size shouldBe 0 }
        }

        it("do not drop in the telegraph, though the cactus squints") {
            roomWithZone(STORM_TELEGRAPH_START)
            val cactus = cactus()
            room.framesUntil(1f) { cactus.key() == "big/squint_idle" }

            shedTimes(cactus, 1f).size shouldBe 0
            room.zone.phase shouldBe StormPhase.TELEGRAPH
        }

        it("do not drop in the lee of a rock") {
            roomWithZone(STORM_FULL_GUST, LEE_ROCK)
            val cactus = cactus()

            shedTimes(cactus, 2f).size shouldBe 0
        }

        it("do not drop while the cactus is frozen") {
            roomWithZone(STORM_FULL_GUST)
            room.rig.placePlayer(4f, 1f)
            val cactus = cactus()
            cactus.frozen = true

            shedTimes(cactus, 1.5f).size shouldBe 0
        }
    }

    describe("the volley needles") {

        it("ride the full wind of the storm") {
            room = EnemyStormRoom()
            room.rig.placePlayer(4f, 1f)
            val cactus = cactus()
            room.framesUntil(4f) { needlesOf(cactus).isNotEmpty() }

            val scales = needlesOf(cactus).map { it.getComponent(PushComponent::class)!!.scale(PushKind.STORM) }
            scales.size shouldBe 5
            scales.toSet() shouldBe setOf(1f)
        }
    }
})
