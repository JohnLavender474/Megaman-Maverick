package com.megaman.maverick.game.entities.bosses.mechasanta

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.assets.MusicAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.bosses.MechaSanta
import com.megaman.maverick.game.entities.bosses.MechaSanta.SantaState
import com.megaman.maverick.game.entities.decorations.WarningSign
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.hazards.MechaReindeer
import com.megaman.maverick.game.entities.hazards.MechaReindeer.ReindeerPose
import com.megaman.maverick.game.entities.projectiles.ChristmasPresent
import com.megaman.maverick.game.entities.projectiles.PresentKind
import com.megaman.maverick.game.entities.projectiles.ReindeerNoseShot
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.fights.FightPlans
import com.megaman.maverick.game.players.PlayerDamageNegotiator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.setEntity
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.unmockkAll
import java.util.Random
import kotlin.math.abs

class MechaSantaTest : DescribeSpec({

    var made: MechaSantaRig? = null

    afterEach {
        made?.dispose()
        made = null
        unmockkAll()
    }

    fun rig(hard: Boolean = false, seed: Long = 0L) = MechaSantaRig(hard = hard, seed = seed).also { made = it }

    fun attacks(rig: MechaSantaRig) =
        rig.live<ChristmasPresent>() + rig.live<ReindeerNoseShot>() + rig.live<Explosion>()

    fun reach(rig: MechaSantaRig, state: SantaState) = withClue("reaches $state") {
        rig.until(12f) { rig.boss.state == state } shouldBe true
    }

    describe("the move choice") {

        for (inPhase2 in listOf(false, true)) it("repeats no move and no pair three times, phase 2: $inPhase2") {
            val pool = MechaSantaMovePool()
            val random = SeededRandom(Random(1L))
            val moves = List(4000) { pool.pick(random, inPhase2) }
            moves.toSet().size shouldBe 4
            moves.windowed(3).count { it.toSet().size == 1 } shouldBe 0
            moves.windowed(5).count { it[0] == it[2] && it[2] == it[4] && it[1] == it[3] && it[0] != it[1] } shouldBe 0
        }
    }

    describe("the entrance") {

        it("is ready at the hover, with both reindeer in the harness") {
            val rig = rig()
            rig.spawnBoss()
            rig.boss.canDamage(rig.base.player) shouldBe false
            rig.until(10f) { rig.boss.bossComponent.phase == BossPhase.INTRO } shouldBe true
            rig.boss.state shouldBe SantaState.HOVER
            rig.live<MechaReindeer>().map { it.pose } shouldBe listOf(ReindeerPose.FLY, ReindeerPose.FLY)
            rig.run(2f)
            rig.boss.state shouldBe SantaState.HOVER
        }

        it("names the object prop that the map does not give") {
            val rig = rig()
            val props = rig.arenaProps().also { it.remove("left_wall") }
            shouldThrow<IllegalStateException> { rig.spawnBoss(props) }.message shouldContain "left_wall"
        }
    }

    describe("the harness break") {

        for (state in listOf(SantaState.HOVER, SantaState.RUN, SantaState.CHARGE_WARN, SantaState.CHARGE_SWOOP)) {
            it("starts at half health in $state and hurts neither side") {
                val rig = rig()
                rig.startFight(
                    first = if (state == SantaState.RUN) MechaSantaMove.PRESENT_RUN else MechaSantaMove.LOW_CHARGE
                )
                reach(rig, state)
                if (state == SantaState.RUN) rig.until(3f) { rig.live<ChristmasPresent>().isNotEmpty() } shouldBe true
                rig.hurt(14)
                rig.tick()
                rig.boss.harmless shouldBe false
                rig.hurt(1)
                rig.tick()
                val shot = rig.base.bullet()
                rig.until(
                    seconds = 10f,
                    each = {
                        val sled = rig.bodyOf(rig.boss).getCenter(Vector2())
                        rig.place(rig.tilesX(sled.x), rig.tilesY(sled.y) - 0.75f)
                        rig.boss.harmless shouldBe true
                        rig.boss.canBeDamagedBy(shot) shouldBe false
                        rig.hitter() shouldBe null
                    }
                ) { !rig.boss.harmless } shouldBe true
                rig.boss.inPhase2 shouldBe true
                rig.boss.state shouldBe SantaState.HOVER
                rig.live<WarningSign>().shouldBeEmpty()
                rig.run(0.5f)
                rig.live<MechaReindeer>().all { it.pose == ReindeerPose.AWAY } shouldBe true
                rig.boss.canDamage(rig.base.player) shouldBe true
            }
        }
    }

    describe("a present") {

        fun drop(rig: MechaSantaRig, kind: PresentKind, sparks: Int = 4, dangerous: Boolean = true): ChristmasPresent {
            val present = MegaEntityFactory.fetch(ChristmasPresent::class)!!
            present.spawn(
                props(
                    ConstKeys.OWNER pairTo rig.boss,
                    ConstKeys.TYPE pairTo kind,
                    ConstKeys.POSITION pairTo Vector2(8f * TILE, FLOOR_Y + 4f * TILE),
                    ConstKeys.TRAJECTORY pairTo Vector2(),
                    ConstKeys.COUNT pairTo sparks,
                    ConstKeys.DAMAGER pairTo dangerous
                )
            )
            rig.base.processSpawns()
            return present
        }

        it("explodes when it lands, if it is red") {
            val rig = rig()
            val present = drop(rig, PresentKind.RED)
            rig.until(2f) { !present.existenceState.liveNow } shouldBe true
            rig.tick()
            rig.live<Explosion>().single().owner shouldBe rig.boss
            rig.live<ReindeerNoseShot>().shouldBeEmpty()
        }

        it("hops once and explodes after its fuse, if it is green, and is no danger in between") {
            val rig = rig()
            val present = drop(rig, PresentKind.GREEN)
            present.canDamage(rig.base.player) shouldBe true
            rig.until(2f) { rig.bodyOf(present).physics.velocity.y > 0f } shouldBe true
            present.canDamage(rig.base.player) shouldBe false
            val landed = rig.base.time
            rig.until(3f) { !present.existenceState.liveNow } shouldBe true
            val hop = 2f * ChristmasPresent.HOP_SPEED / -ChristmasPresent.GRAVITY
            val blast = landed + hop + ChristmasPresent.FUSE_DUR
            withClue("the time of the blast") { (rig.base.time in blast - 0.05f..blast + 0.1f) shouldBe true }
        }

        it("throws its sparks up when it lands, if it is gold") {
            val rig = rig()
            val present = drop(rig, PresentKind.GOLD, sparks = 6)
            rig.until(2f) { !present.existenceState.liveNow } shouldBe true
            rig.tick()
            val sparks = rig.live<ReindeerNoseShot>()
            sparks.size shouldBe 6
            sparks.all { rig.bodyOf(it).physics.velocity.angleDeg() in 44.9f..135.1f } shouldBe true
        }

        it("explodes with no sparks when a shot of the player hits it, and takes the bullet with it") {
            val rig = rig()
            val present = drop(rig, PresentKind.GOLD)
            val bullet = rig.base.bullet()
            val shape = rig.fixture(present, FixtureType.PROJECTILE)
            val shot = rig.fixture(bullet, FixtureType.PROJECTILE)
            present.hitProjectile(shot, shape.getShape(), shot.getShape())
            present.existenceState.liveAfterUpdate shouldBe false
            bullet.existenceState.liveAfterUpdate shouldBe false
            rig.tick()
            rig.live<Explosion>().size shouldBe 1
            rig.live<ReindeerNoseShot>().shouldBeEmpty()
        }

        it("ignores a shot of the boss") {
            val rig = rig()
            val present = drop(rig, PresentKind.RED)
            val other = drop(rig, PresentKind.RED)
            val shot = rig.fixture(other, FixtureType.PROJECTILE)
            present.hitProjectile(shot, rig.fixture(present, FixtureType.PROJECTILE).getShape(), shot.getShape())
            present.existenceState.liveAfterUpdate shouldBe true
        }

        it("hurts no one, also with its explosion, when it comes from the defeat") {
            val rig = rig()
            val present = drop(rig, PresentKind.RED, dangerous = false)
            present.canDamage(rig.base.player) shouldBe false
            rig.until(2f) { rig.live<Explosion>().isNotEmpty() } shouldBe true
            rig.live<Explosion>().single().canDamage(rig.base.player) shouldBe false
        }
    }

    describe("a nose shot") {

        it("breaks on the shield of a player") {
            val rig = rig()
            rig.startFight(first = MechaSantaMove.NOSE_SHOTS)
            rig.until(6f) { rig.live<ReindeerNoseShot>().isNotEmpty() } shouldBe true
            val shot = rig.live<ReindeerNoseShot>().first()
            val shield = Fixture(
                body = rig.playerBody,
                type = FixtureType.SHIELD
            )
            shield.setEntity(rig.base.player)
            shot.hitShield(
                shieldFixture = shield,
                thisShape = rig.fixture(shot, FixtureType.PROJECTILE).getShape(),
                otherShape = shield.getShape()
            )
            shot.existenceState.liveAfterUpdate shouldBe false
        }
    }

    describe("the stampede") {

        for (hard in listOf(false, true)) for (start in listOf(1f, 13f)) {
            it("rears in the view and hurts no player beside it before the gallop, hard: $hard, player at $start") {
                val rig = rig(hard = hard)
                rig.place(start)
                rig.startFight(
                    phase2 = true,
                    first = MechaSantaMove.STAMPEDE
                )
                reach(rig, SantaState.STAMPEDE)
                val sledAtLeft = rig.tilesX(rig.bodyOf(rig.boss).getCenter(Vector2()).x) < rig.width / 2f
                val fromWall = { reindeer: MechaReindeer ->
                    val x = rig.tilesX(rig.bodyOf(reindeer).getCenter(Vector2()).x)
                    if (sledAtLeft) rig.width - x else x
                }
                var visible = 0f
                val runners = HashSet<MechaReindeer>()
                rig.until(
                    seconds = 8f,
                    each = {
                        val rearing = rig.live<MechaReindeer>().filter { it.pose == ReindeerPose.REAR }
                        rearing.forEach {
                            rig.place(rig.tilesX(rig.bodyOf(it).getCenter(Vector2()).x))
                            (rig.hitter() is MechaReindeer) shouldBe false
                            if (fromWall(it) >= 0.99f) visible += FRAME
                        }
                        rig.live<MechaReindeer>().filterTo(runners) { it.pose == ReindeerPose.RUN }
                    }
                ) { runners.size == 2 } shouldBe true
                visible / 2f shouldBeGreaterThan 0.6f
            }
        }
    }

    describe("the sled dive") {

        it("does not jump across the arena when its target changes to a player on the other side") {
            val rig = rig()
            rig.startFight(
                phase2 = true,
                first = MechaSantaMove.SLED_DIVE
            )
            rig.place(2f)
            reach(rig, SantaState.DIVE_RISE)
            rig.run(0.5f)
            rig.place(12f)
            var last = rig.bodyOf(rig.boss).getCenter(Vector2()).x
            var largestStep = 0f
            rig.until(
                seconds = 1.5f,
                each = {
                    val now = rig.bodyOf(rig.boss).getCenter(Vector2()).x
                    largestStep = maxOf(largestStep, abs(now - last) / TILE)
                    last = now
                }
            ) { rig.boss.state == SantaState.DIVE } shouldBe true
            largestStep shouldBeLessThan 0.7f
        }
    }

    describe("the end of a fight") {

        for ((move, state) in listOf(
            MechaSantaMove.LOW_CHARGE to SantaState.CHARGE_WARN,
            MechaSantaMove.PRESENT_RUN to SantaState.RUN,
            MechaSantaMove.STAMPEDE to SantaState.STAMPEDE,
            MechaSantaMove.SLED_DIVE to SantaState.DIVE_AIM
        )) {
            val inPhase2 = move == MechaSantaMove.STAMPEDE || move == MechaSantaMove.SLED_DIVE

            it("leaves no reindeer, sign or present after a defeat in $state") {
                val rig = rig()
                rig.startFight(phase2 = inPhase2, first = move)
                reach(rig, state)
                rig.run(0.7f)
                rig.hurt(30)
                rig.boss.defeated shouldBe true
                rig.tick()
                attacks(rig).filter { it !is Explosion }.shouldBeEmpty()
                rig.live<MechaReindeer>().shouldBeEmpty()
                rig.live<WarningSign>().shouldBeEmpty()
                var burst = 0
                rig.until(4f, each = {
                    rig.hitter() shouldBe null
                    burst = maxOf(burst, rig.live<ChristmasPresent>().size)
                }) { !rig.boss.existenceState.liveNow } shouldBe true
                burst shouldBe 5
                rig.base.eventsOf(EventType.BOSS_DEFEATED) shouldBe 1
            }

            it("leaves no reindeer or sign after a level reset in $state, and starts again from phase 1") {
                val rig = rig()
                rig.startFight(phase2 = inPhase2, first = move)
                reach(rig, state)
                rig.base.services.events.submitEvent(Event(EventType.LEVEL_RESET))
                rig.tick()
                rig.boss.existenceState.liveNow shouldBe false
                rig.run(0.1f)
                rig.live<MechaReindeer>().shouldBeEmpty()
                rig.live<WarningSign>().shouldBeEmpty()

                rig.spawnBoss()
                rig.base.processSpawns()
                rig.boss.state shouldBe SantaState.ENTRANCE_PASS
                rig.boss.inPhase2 shouldBe false
                rig.boss.harmless shouldBe false
                rig.live<MechaReindeer>().size shouldBe 2
            }
        }
    }

    describe("a long fight") {

        for (hard in listOf(false, true)) it("plays all moves of both phases, hard: $hard") {
            val rig = rig(hard = hard, seed = 5L)
            rig.startFight()
            val seen = HashSet<MechaSantaMove>()
            rig.run(60f) { rig.boss.move?.let { seen.add(it) } }
            rig.hurt(15)
            rig.run(60f) { rig.boss.move?.let { seen.add(it) } }
            seen shouldContainExactlyInAnyOrder MechaSantaMove.entries
            rig.live<MechaReindeer>().size shouldBe 2
        }
    }

    describe("the game tables") {

        it("give the boss its music and its damage") {
            FightPlans.find(MechaSanta.TAG, props()).music shouldBe MusicAsset.CHRISTMAS_BOSS_MUSIC

            val rig = rig()
            rig.startFight(first = MechaSantaMove.NOSE_SHOTS)
            rig.until(6f) { rig.live<ReindeerNoseShot>().isNotEmpty() } shouldBe true
            val damage = PlayerDamageNegotiator(rig.base.player)
            damage.get(rig.boss) shouldBe 3
            damage.get(rig.live<MechaReindeer>().first() as IDamagerEntity) shouldBe 3
            damage.get(rig.live<ReindeerNoseShot>().first() as IDamagerEntity) shouldBe 2
        }
    }
})
