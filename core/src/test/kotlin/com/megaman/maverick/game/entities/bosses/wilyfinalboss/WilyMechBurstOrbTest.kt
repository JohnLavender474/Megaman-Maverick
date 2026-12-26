package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.ChargedShot
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstOrb
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstOrbKind
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstOrbState
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstPiece
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.setEntity
import com.megaman.maverick.game.world.contacts.rules.ProjectileRule
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe

private const val PX = ConstVals.GAME_PX_PER_NES_PX
private const val FLOOR_Y = T
private const val LEFT_WALL = WilyMechFistMotion.NEAR_WALL_X * PX
private const val RIGHT_WALL = WilyMechFistMotion.FAR_WALL_X * PX

/** Harmless for this long after a bounce off the wooden shield. */
private const val SHIELD_HARMLESS_DURATION = 0.35f

/** The orb can be this far past a surface in the last frame of an arc. */
private const val PAST_SURFACE = 0.25f * T

class WilyMechBurstOrbTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    /** Phase 3 with the boss held, so that only the orbs of the test fly. */
    fun start(hardMode: Boolean = false) {
        rig = WilyFinalBossRig(hardMode = hardMode)
        rig.toPhase3Fight()
        rig.bossHeld = true
    }

    fun lob(kind: WilyMechBurstOrbKind, target: Vector2, bouncesRight: Boolean): WilyMechBurstOrb {
        val orb = MegaEntityFactory.fetch(WilyMechBurstOrb::class)!!
        orb.spawn(
            props(
                ConstKeys.OWNER pairTo rig.boss,
                ConstKeys.TYPE pairTo kind,
                ConstKeys.POSITION pairTo Vector2(8f * T, 9f * T),
                ConstKeys.TARGET pairTo target,
                ConstKeys.GROUND pairTo FLOOR_Y,
                ConstKeys.RIGHT pairTo bouncesRight,
                ConstKeys.ROOM pairTo GameRectangle(
                    x = 0f,
                    y = 0f,
                    width = 16f * T,
                    height = 14f * T
                ),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
            )
        ) shouldBe true
        rig.processSpawns()
        return orb
    }

    fun floorTarget(kind: WilyMechBurstOrbKind, x: Float) = Vector2(x, FLOOR_Y + kind.radius * PX)

    fun shot(fullyCharged: Boolean) = MegaEntityFactory.fetch(ChargedShot::class)!!.also {
        it.spawn(
            props(
                ConstKeys.OWNER pairTo rig.players[0],
                ConstKeys.POSITION pairTo Vector2(),
                ConstKeys.TRAJECTORY pairTo Vector2(),
                ConstKeys.BOOLEAN pairTo fullyCharged
            )
        )
        rig.processSpawns()
    }

    fun owned(projectile: AbstractProjectile) = projectile.also {
        it.init()
        it.owner = rig.players[0]
    }

    for (hardMode in listOf(false, true)) for (kind in WilyMechBurstOrbKind.entries) {
        val end = if (kind == WilyMechBurstOrbKind.BIG) "two more orbs" else "four pieces"
        it("bounces a $kind orb off the wall and the floor ${kind.bounces} times in the room, then bursts it into $end (hard=$hardMode)") {
            start(hardMode = hardMode)
            val radius = kind.radius * PX
            val target = if (kind == WilyMechBurstOrbKind.WALL) Vector2(RIGHT_WALL - radius, 7f * T)
            else floorTarget(
                kind = kind,
                x = RIGHT_WALL - 1.5f * T
            )
            val orb = lob(
                kind = kind,
                target = target,
                bouncesRight = kind != WilyMechBurstOrbKind.WALL
            )
            var bounces = 0
            var rising = true
            var highestX = 0f
            var lastX = 0f
            rig.ticksUntil(10f) {
                if (orb.state == WilyMechBurstOrbState.FLYING) {
                    val center = orb.body.getCenter(Vector2())
                    highestX = maxOf(highestX, center.x)
                    lastX = center.x
                    center.x shouldBeGreaterThanOrEqual LEFT_WALL + radius - PAST_SURFACE
                    center.x shouldBeLessThanOrEqual RIGHT_WALL - radius + PAST_SURFACE
                    center.y shouldBeGreaterThanOrEqual FLOOR_Y + radius - PAST_SURFACE
                    val risesNow = orb.body.physics.velocity.y > 0f
                    if (risesNow && !rising) bounces++
                    rising = risesNow
                }
                orb.state == WilyMechBurstOrbState.BURSTING
            } shouldBe true
            bounces shouldBe kind.bounces
            withClue("it reached the wall and came back") {
                highestX shouldBeGreaterThan RIGHT_WALL - radius - PAST_SURFACE
                highestX - lastX shouldBeGreaterThan T
            }
            orb.body.getCenter(Vector2()).y shouldBe (FLOOR_Y + radius plusOrMinus 0.1f)
            rig.processSpawns()
            rig.spawnLog.count { it is WilyMechBurstPiece } shouldBe if (kind == WilyMechBurstOrbKind.BIG) 0 else 4
            rig.spawnLog.count { it is WilyMechBurstOrb && it.kind == WilyMechBurstOrbKind.SPLIT && it !== orb } shouldBe
                if (kind == WilyMechBurstOrbKind.BIG) 2 else 0
        }
    }

    describe("the hits that break an orb") {
        for ((name, medium, big) in listOf(
            Triple("buster shot", 2, 4),
            Triple("half charged shot", 1, 2),
            Triple("full charged shot", 1, 1),
            Triple("moon scythe", 1, 1),
            Triple("axe", 1, 1)
        )) it("are $medium of a $name for a lobbed and a split orb, and $big for a big one") {
            start()
            fun attack(): IDamagerEntity = when (name) {
                "buster shot" -> rig.spawnBullet(
                    position = Vector2(),
                    trajectory = Vector2()
                )
                "half charged shot" -> shot(fullyCharged = false)
                "full charged shot" -> shot(fullyCharged = true)
                "moon scythe" -> owned(MoonScythe(rig.services))
                else -> owned(Axe(rig.services))
            }
            for ((kind, expected) in listOf(
                WilyMechBurstOrbKind.LOBBED to medium,
                WilyMechBurstOrbKind.SPLIT to medium,
                WilyMechBurstOrbKind.BIG to big
            )) withClue(kind) {
                val orb = lob(
                    kind = kind,
                    target = floorTarget(
                        kind = kind,
                        x = 4f * T
                    ),
                    bouncesRight = true
                )
                var hits = 0
                while (orb.state == WilyMechBurstOrbState.FLYING && hits < 10) {
                    val attack = attack()
                    orb.canBeDamagedBy(attack) shouldBe true
                    orb.takeDamageFrom(attack)
                    hits++
                }
                hits shouldBe expected
                orb.state shouldBe WilyMechBurstOrbState.POPPING
            }
        }
    }

    describe("the wooden shield") {
        fun raiseShield(): Fixture {
            val player = rig.players[0]
            val shield = Fixture(
                body = player.body,
                type = FixtureType.SHIELD,
                rawShape = GameRectangle(player.body)
            )
            shield.putProperty(
                key = ConstKeys.AXE,
                p = true
            )
            shield.setEntity(player)
            player.body.addFixture(shield)
            return shield
        }

        fun meet(orb: WilyMechBurstOrb, shield: Fixture) = ProjectileRule(rig.services.rules).onBegin(
            a = fixturesOf(
                entity = orb,
                type = FixtureType.PROJECTILE
            ).single(),
            b = shield,
            delta = 0f
        )

        for (side in listOf(-1f, 1f)) it("throws an orb back to the side ${side.toInt()} that it came from, harmless at first") {
            start()
            val player = rig.players[0]
            val shield = raiseShield()
            val orb = lob(
                kind = WilyMechBurstOrbKind.LOBBED,
                target = floorTarget(
                    kind = WilyMechBurstOrbKind.LOBBED,
                    x = 8f * T
                ),
                bouncesRight = side < 0f
            )
            rig.ticks(1f)
            val from = orb.body.getCenter(Vector2())
            player.body.setCenter(from.x - side * 3f * T, 2f * T)
            orb.canDamage(player) shouldBe true
            meet(
                orb = orb,
                shield = shield
            )
            orb.canDamage(player) shouldBe false
            rig.ticks(SHIELD_HARMLESS_DURATION - 3f * STEP)
            orb.canDamage(player) shouldBe false
            (orb.body.getCenter(Vector2()).x - from.x) * side shouldBeGreaterThan T / 2f
            rig.ticks(6f * STEP)
            orb.state shouldBe WilyMechBurstOrbState.FLYING
            orb.canDamage(player) shouldBe true
        }

        it("cannot keep an orb going: each throw costs a bounce, one more is free, and the next puts it out") {
            start()
            val shield = raiseShield()
            val kind = WilyMechBurstOrbKind.LOBBED
            val orb = lob(
                kind = kind,
                target = floorTarget(
                    kind = kind,
                    x = 8f * T
                ),
                bouncesRight = true
            )
            rig.ticks(0.5f)
            repeat(kind.bounces + 1) {
                meet(
                    orb = orb,
                    shield = shield
                )
                orb.state shouldBe WilyMechBurstOrbState.FLYING
                rig.ticks(0.1f)
            }
            meet(
                orb = orb,
                shield = shield
            )
            orb.state shouldBe WilyMechBurstOrbState.POPPING
        }
    }
})
