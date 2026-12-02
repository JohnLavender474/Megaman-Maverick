package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.entities.MegaEntityFactory
import com.maverick.game.engine.entities.decorations.FallingPiece
import com.maverick.game.engine.entities.decorations.FallingPieceDef
import com.megaman.maverick.game.entities.explosions.AsteroidExplosion
import com.maverick.game.engine.entities.explosions.Explosion
import com.megaman.maverick.game.entities.projectiles.Asteroid
import com.maverick.game.engine.events.EventType
import com.maverick.game.engine.events.PlayerEventKeys
import com.maverick.game.engine.utils.misc.StunType
import com.maverick.game.engine.world.body.FixtureType
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlin.math.abs
import com.maverick.game.engine.entities.bosses.BOSS_RIG_PPM

private const val T = BOSS_RIG_PPM
private const val STEP = 1f / 150f
private const val SLACK = 2f * STEP

private val ABOVE = Vector2(0f, 2f)
private val FAR_BELOW = Vector2(6f, -3f)
private val CLOSE_BELOW = Vector2(1f, -3f)

class MoonHeadTest : DescribeSpec({

    lateinit var moon: MoonHeadRig

    fun start(hard: Boolean = false, random: ScriptedRandom = ScriptedRandom(), health: Int? = null, fallSpawns: Int = 6) {
        moon = MoonHeadRig(random, hard)
        moon.spawn(fallSpawns)
        health?.let { moon.setHealth(it) }
    }

    afterEach { moon.dispose() }

    fun runLength(from: Int, matches: (String) -> Boolean): Int {
        var i = from
        while (i < moon.keys.size && matches(moon.keys[i])) i++
        return i - from
    }

    fun firstIndex(matches: (String) -> Boolean) = moon.keys.indexOfFirst(matches)

    fun untilWake(wake: Int) = moon.stepUntil(120f) { moon.wakes >= wake } shouldBe true

    fun untilAttacks(count: Int) = moon.stepUntil(60f) { moon.attacks.size >= count } shouldBe true

    fun fixturesActive(): List<Boolean> = listOf(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        .map { moon.body.fixtures[it].first().isActive() }

    fun defeat() {
        moon.setHealth(0)
        moon.head.defeated shouldBe true
        moon.rig.eventsOf(EventType.BOSS_DEFEATED) shouldBe 1
    }

    fun piecesRequested() = moon.queuedOf(FallingPiece::class.java)

    fun angleOf(v: Vector2) = Math.toDegrees(kotlin.math.atan2(v.y.toDouble(), v.x.toDouble())).toFloat()

    fun normalize(angle: Float): Float {
        var a = angle
        while (a > 180f) a -= 360f
        while (a < -180f) a += 360f
        return a
    }

    describe("the wake") {
        listOf(
            Triple("normal mode at full health", false, null) to ("awaken" to 1.6f),
            Triple("hard mode", true, null) to ("awaken_fast" to 1.0f),
            Triple("phase 2 at 15 HP", false, 15) to ("awaken_fast_p2" to 1.0f)
        ).forEach { (case, expected) ->
            val (name, hard, health) = case
            val (awakenKey, awakenSeconds) = expected
            it("in $name plays the 10-frame sweep, holds the angry face, and goes to the attack with no tell frames: $awakenKey for $awakenSeconds s") {
                start(hard = hard, health = health)
                moon.placePlayer(FAR_BELOW.x, FAR_BELOW.y)
                untilAttacks(1)
                val awaken = firstIndex { it.startsWith("awaken") }
                moon.keys.subList(0, awaken).toSet() shouldBe setOf("dark")
                moon.keys[awaken] shouldBe awakenKey
                (runLength(awaken) { it == awakenKey } * STEP) shouldBe (awakenSeconds plusOrMinus SLACK)
                val next = awaken + runLength(awaken) { it == awakenKey }
                withClue("the key right after the wake is the attack") {
                    moon.keys[next].removeSuffix("_p2") shouldBe "shoot"
                }
                val animation = moon.animation(awakenKey)
                animation.size() shouldBe 10
                animation.isLooping() shouldBe false
                val sweep = if (awakenKey == "awaken") 1.0f else 0.6f
                animation.getDuration() shouldBe (sweep plusOrMinus 0.001f)
            }
        }
    }

    describe("a chain") {
        it("starts the second attack 0.3 s after the first ends, on the angry face") {
            start(hard = true)
            moon.follow = FAR_BELOW
            untilAttacks(2)
            moon.attacksOf(1) shouldBe listOf(MoonAttack.VOLLEY, MoonAttack.SPREAD)
            val gap = moon.attacks[1].time - moon.shootEnds[0]
            gap shouldBe (0.3f plusOrMinus SLACK)
            val end = (moon.shootEnds[0] / STEP).let { Math.round(it) } - 1
            val second = (moon.attacks[1].time / STEP).let { Math.round(it) } - 1
            moon.keys.subList(end, second).toSet() shouldBe setOf("angry")
        }
    }

    describe("the attack choice") {
        data class Choice(val name: String, val offset: Vector2, val expected: MoonAttack, val roll: Float = 0.99f, val pick: Int = 0)

        listOf(
            Choice("above the head center", Vector2(0f, 2f), MoonAttack.SPREAD),
            Choice("above the head center and far to the side", Vector2(6f, 2f), MoonAttack.SPREAD),
            Choice("5 tiles to the side", Vector2(5.05f, -3f), MoonAttack.VOLLEY),
            Choice("6 tiles to the side", Vector2(-6f, -3f), MoonAttack.VOLLEY),
            Choice("3 tiles to the side", Vector2(2.95f, -3f), MoonAttack.SLAM),
            Choice("1 tile to the side", Vector2(-1f, -3f), MoonAttack.SLAM),
            Choice("4.95 tiles to the side", Vector2(4.95f, -3f), MoonAttack.SPREAD),
            Choice("3.05 tiles to the side", Vector2(-3.05f, -3f), MoonAttack.SPREAD),
            Choice("1 tile to the side, with a roll of 0.31", CLOSE_BELOW, MoonAttack.SLAM, roll = 0.31f),
            Choice("1 tile to the side, with a random roll of 0.29 that picks a volley", CLOSE_BELOW, MoonAttack.VOLLEY, roll = 0.29f),
            Choice("above, with a random roll of 0.29 that picks a slam", ABOVE, MoonAttack.SLAM, roll = 0.29f, pick = 2)
        ).forEach { choice ->
            it("with the player ${choice.name} is a ${choice.expected.name.lowercase()}") {
                val random = ScriptedRandom()
                random.roll = choice.roll
                random.pickIndex = choice.pick
                start(random = random)
                moon.placePlayer(choice.offset.x, choice.offset.y)
                untilAttacks(1)
                moon.attacks.first().attack shouldBe choice.expected
            }
        }
    }

    describe("the repeat rules") {
        it("never picks one attack 3 times in a row: 2 volleys, then another attack") {
            start()
            moon.follow = FAR_BELOW
            untilWake(4)
            moon.attacks.map { it.attack }.take(3) shouldBe listOf(MoonAttack.VOLLEY, MoonAttack.VOLLEY, MoonAttack.SPREAD)
        }

        it("never picks one attack 3 times in a row: 2 slams, then another attack") {
            start()
            moon.follow = CLOSE_BELOW
            untilWake(4)
            moon.attacks.map { it.attack }.take(3) shouldBe listOf(MoonAttack.SLAM, MoonAttack.SLAM, MoonAttack.VOLLEY)
        }

        it("with real random rolls never repeats an attack 3 times and never repeats the first attack of a chain") {
            val random = ScriptedRandom(seed = 7L)
            random.roll = null
            random.pickIndex = null
            start(hard = true, random = random)
            moon.follow = FAR_BELOW
            untilWake(9)
            val sequence = moon.attacks.map { it.attack }
            withClue("attacks $sequence") {
                (sequence.size >= 10) shouldBe true
                sequence.windowed(3).none { it.toSet().size == 1 } shouldBe true
                (1..8).forEach { wake ->
                    val chain = moon.attacksOf(wake)
                    if (chain.size == 2) chain[0] shouldNotBe chain[1]
                }
            }
        }
    }

    describe("the attacks per wake") {
        listOf(
            Triple("full health", false, null) to 1,
            Triple("16 HP", false, 16) to 1,
            Triple("15 HP", false, 15) to 2,
            Triple("hard mode at full health", true, null) to 2
        ).forEach { (case, count) ->
            val (name, hard, health) = case
            it("is $count at $name") {
                start(hard = hard, health = health)
                moon.follow = FAR_BELOW
                untilWake(4)
                (1..3).forEach { wake -> withClue("wake $wake") { moon.attacksOf(wake).size shouldBe count } }
            }
        }
    }

    describe("the phase 2 art") {
        fun regionName(key: String) = "${MoonHead.TAG}/" + key.replace("awaken_fast", "awaken")

        fun runPhase(health: Int): Set<String> {
            start(health = health)
            moon.follow = FAR_BELOW
            untilWake(3)
            moon.follow = CLOSE_BELOW
            untilWake(5)
            return moon.keys.toSet()
        }

        it("at 15 HP uses the _p2 region for every frame and the defeat pieces, and keeps the dark disc") {
            val keys = runPhase(15)
            keys shouldBe setOf("dark", "awaken_fast_p2", "shoot_p2", "angry_p2", "crumble_p2")
            keys.forEach { key ->
                withClue(key) {
                    moon.animation(key).getCurrentRegion().texture shouldBeSameInstanceAs moonTextures[regionName(key)]
                }
            }
            defeat()
            moon.step()
            moon.key() shouldBe "cracked_p2"
            moon.animation("cracked_p2").getCurrentRegion().texture shouldBeSameInstanceAs
                moonTextures["${MoonHead.TAG}/cracked_p2"]
            moon.stepUntil(1f) { piecesRequested().isNotEmpty() } shouldBe true
            piecesRequested().map { it.second.get(ConstKeys.KEY) as String }.forEach { it.endsWith("_p2") shouldBe true }
        }

        it("waits until the wake sweep ends when the head reaches 15 HP during it") {
            start(health = 16)
            moon.follow = FAR_BELOW
            untilWake(1)
            val wakeStart = moon.keys.size - 1
            moon.stepFor(0.5f)
            moon.setHealth(15)
            moon.stepUntil(5f) { !moon.key().startsWith("awaken") } shouldBe true
            val wakeKeys = moon.keys.subList(wakeStart, moon.keys.size - 1)
            withClue("the sweep keeps its key and its full length") {
                wakeKeys.toSet() shouldBe setOf("awaken")
                (wakeKeys.size * STEP) shouldBe (1.6f plusOrMinus SLACK)
            }
            moon.step()
            moon.key().endsWith("_p2") shouldBe true
        }

        it("at 16 HP uses no _p2 region") {
            val keys = runPhase(16)
            keys shouldBe setOf("dark", "awaken", "shoot", "angry", "crumble")
            keys.forEach { key ->
                withClue(key) {
                    moon.animation(key).getCurrentRegion().texture shouldBeSameInstanceAs moonTextures[regionName(key)]
                }
            }
            defeat()
            moon.step()
            moon.key() shouldBe "cracked"
            moon.stepUntil(1f) { piecesRequested().isNotEmpty() } shouldBe true
            piecesRequested().map { it.second.get(ConstKeys.KEY) as String }.forEach { it.endsWith("_p2") shouldBe false }
        }
    }

    describe("the spread") {
        listOf(false to 6f, true to 10f).forEach { (hard, speed) ->
            it("launches 3 asteroids from the mouth at -25, 0 and +25 degrees around the player direction at $speed tiles/s, hard=$hard") {
                start(hard = hard)
                moon.placePlayer(1.5f, 2.5f)
                untilAttacks(1)
                moon.attacks.first().attack shouldBe MoonAttack.SPREAD
                moon.step()
                val spread = moon.asteroidsRequested().map { it.first }
                spread.size shouldBe 3
                val mouth = moon.center().add(2f, -28f)
                spread.forEach { asteroid ->
                    asteroid.getComponent(BodyComponent::class)!!.body.getCenter(Vector2()).dst(mouth) shouldBe (0f plusOrMinus 0.01f)
                    asteroid.forming shouldBe true
                }
                moon.stepUntil(1f) { spread.none { it.forming } } shouldBe true
                val toPlayer = moon.rig.playerBody.getCenter(Vector2()).sub(mouth)
                spread.map { normalize(angleOf(it.impulse) - angleOf(toPlayer)) }.sorted().zip(listOf(-25f, 0f, 25f))
                    .forEach { (actual, expected) -> actual shouldBe (expected plusOrMinus 0.01f) }
                spread.forEach { it.impulse.len() shouldBe (speed * T plusOrMinus 0.01f) }
            }
        }
    }

    describe("the slam") {
        listOf(false to 3, true to 4).forEach { (hard, count) ->
            it("drops until a block, shakes the camera, stuns every player for 0.5 s and drops $count blinking asteroids from different fall spawns, hard=$hard") {
                start(hard = hard)
                moon.rig.addPlayer(1)
                moon.placePlayer(CLOSE_BELOW.x, CLOSE_BELOW.y)
                untilAttacks(1)
                moon.attacks.first().attack shouldBe MoonAttack.SLAM
                var lastY = moon.center().y
                val asteroidsBefore = moon.asteroidRequests()
                while (moon.key() != "crumble") {
                    withClue("no impact before the head touches a block") {
                        moon.rig.eventsOf(EventType.SHAKE_CAM) shouldBe 0
                        (moon.bounds().getY() > MOON_ARENA.getY() - 10f * T * STEP) shouldBe true
                    }
                    moon.step()
                    if (moon.key() != "crumble") {
                        (lastY - moon.center().y) shouldBe (10f * T * STEP plusOrMinus 0.01f)
                        lastY = moon.center().y
                    }
                    (moon.time < 10f) shouldBe true
                }
                withClue("the head stopped at the floor") {
                    moon.bounds().getY() shouldBe (MOON_ARENA.getY() plusOrMinus 10f * T * STEP)
                }
                moon.rig.eventsOf(EventType.SHAKE_CAM) shouldBe 1
                moon.stuns.size shouldBe 1
                val stun = moon.stuns.first()
                stun.getProperty(ConstKeys.DURATION) shouldBe 0.5f
                stun.getProperty(ConstKeys.TYPE) shouldBe StunType.STUN_BOUNCE_IF_ON_SURFACE
                stun.getProperty(PlayerEventKeys.SLOTS)!!.toList() shouldContainExactlyInAnyOrder
                    listOf(PlayerSlot(0), PlayerSlot(1))

                val falls = moon.asteroidsRequested().drop(asteroidsBefore)
                falls.size shouldBe count
                val centers = (1..6).map { fallSpawnCenter(it) }
                val positions = falls.map { Vector2(it.second.get(ConstKeys.POSITION) as Vector2) }
                positions.forEach { (it in centers) shouldBe true }
                positions.toSet().size shouldBe count
                falls.forEach { (_, spawnProps) ->
                    spawnProps.get(ConstKeys.DELAY) shouldBe 0.5f
                    spawnProps.get(ConstKeys.IMPULSE) shouldBe Vector2(0f, -4f * T)
                }

                val hidden = mutableSetOf<Boolean>()
                repeat(30) {
                    moon.step()
                    falls.forEach { (asteroid, _) ->
                        val sprites = asteroid.getComponent(SpritesComponent::class)!!
                        sprites.preProcess(STEP)
                        hidden.add(sprites.sprites.values().first().hidden)
                    }
                }
                withClue("the fall asteroids blink during their delay") { hidden shouldBe setOf(true, false) }
            }
        }

        it("takes its fall spawns from different objects with other random rolls too") {
            (1L..3L).forEach { seed ->
                start(hard = true, random = ScriptedRandom(seed))
                moon.placePlayer(CLOSE_BELOW.x, CLOSE_BELOW.y)
                val before = moon.asteroidRequests()
                moon.stepUntil(10f) { moon.key() == "crumble" } shouldBe true
                val positions = moon.asteroidsRequested().drop(before)
                    .map { Vector2(it.second.get(ConstKeys.POSITION) as Vector2) }
                withClue("seed $seed: $positions") { positions.toSet().size shouldBe 4 }
                moon.dispose()
            }
        }
    }

    describe("the fall spawns") {
        it("throws at spawn with 3 fall_spawn references") {
            moon = MoonHeadRig()
            val error = shouldThrow<IllegalStateException> { moon.spawn(fallSpawns = 3) }
            error.message!! shouldContain "fall_spawn"
        }

        it("spawns with 4 fall_spawn references") {
            moon = MoonHeadRig()
            shouldNotThrowAny { moon.spawn(fallSpawns = 4) }
        }
    }

    describe("after an attack") {
        listOf(FAR_BELOW to MoonAttack.VOLLEY, Vector2(1.5f, 2.5f) to MoonAttack.SPREAD).forEach { (offset, attack) ->
            it("the head charges at the player after a ${attack.name.lowercase()} and crumbles at a block") {
                start()
                moon.placePlayer(offset.x, offset.y)
                untilAttacks(1)
                moon.attacks.first().attack shouldBe attack
                moon.stepUntil(5f) { moon.shootEnds.isNotEmpty() } shouldBe true
                moon.key() shouldBe "angry"
                val player = moon.rig.playerBody.getCenter(Vector2())
                val startDistance = moon.center().dst(player)
                moon.stepFor(0.2f)
                moon.key() shouldBe "angry"
                (moon.center().dst(player) < startDistance - 0.5f * T) shouldBe true
                moon.stepUntil(10f) { moon.key() == "crumble" } shouldBe true
                withClue("the head crumbles when it touches a block") {
                    val bounds = moon.bounds()
                    val touching = bounds.getX() < MOON_ARENA.getX() || bounds.getMaxX() > MOON_ARENA.getMaxX() ||
                        bounds.getY() < MOON_ARENA.getY() || bounds.getMaxY() > MOON_ARENA.getMaxY()
                    touching shouldBe true
                }
            }
        }

        it("the head crumbles at once on slam impact, and a slam ends the chain") {
            start(hard = true)
            moon.placePlayer(CLOSE_BELOW.x, CLOSE_BELOW.y)
            untilAttacks(1)
            moon.attacks.first().attack shouldBe MoonAttack.SLAM
            moon.stepUntil(5f) { moon.rig.eventsOf(EventType.SHAKE_CAM) > 0 } shouldBe true
            moon.key() shouldBe "crumble"
            untilWake(2)
            moon.attacksOf(1) shouldBe listOf(MoonAttack.SLAM)
            val after = moon.keys.subList(moon.keys.lastIndexOf("crumble") + 1, moon.keys.size).toSet()
            after shouldBe setOf("dark", "awaken_fast")
        }
    }

    describe("the hit circles") {
        it("BODY, DAMAGER and DAMAGEABLE are circles of radius 1.25 tiles") {
            start()
            listOf(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE).forEach { type ->
                val shape = moon.body.fixtures[type].first().getShape() as GameCircle
                withClue(type) { shape.getRadius() shouldBe 1.25f * T }
            }
        }
    }

    describe("the volley") {
        listOf(false to 2, true to 4).forEach { (hard, count) ->
            it("launches $count shots, hard=$hard") {
                start(hard = hard)
                moon.placePlayer(FAR_BELOW.x, FAR_BELOW.y)
                untilAttacks(1)
                moon.attacks.first().attack shouldBe MoonAttack.VOLLEY
                val before = moon.asteroidRequests()
                moon.stepUntil(5f) { moon.shootEnds.isNotEmpty() } shouldBe true
                val shots = moon.asteroidsRequested().drop(before).map { it.first }
                shots.size shouldBe count
                shots.forEach { (it.impulse.len() > 0f) shouldBe true }
            }
        }
    }

    describe("the hit states") {
        it("the head can be hit in every state except DELAY, DARK and CRUMBLE") {
            start(hard = true)
            moon.follow = FAR_BELOW
            val seen = mutableSetOf<String>()
            var hittable = 0
            var safe = 0
            fun check() {
                val key = moon.key()
                seen.add(key)
                val expected = key != "dark" && key != "crumble"
                if (expected) hittable++ else safe++
                withClue("$key at ${moon.time} s") { fixturesActive() shouldBe listOf(expected, expected, expected) }
            }
            while (moon.wakes < 2) {
                moon.step()
                check()
                (moon.time < 30f) shouldBe true
            }
            moon.follow = CLOSE_BELOW
            while (moon.attacks.none { it.attack == MoonAttack.SLAM } || moon.key() != "dark") {
                moon.step()
                check()
                (moon.time < 30f) shouldBe true
            }
            moon.attacks.map { it.attack } shouldBe listOf(MoonAttack.VOLLEY, MoonAttack.SPREAD, MoonAttack.SLAM)
            seen shouldBe setOf("dark", "awaken_fast", "shoot", "angry", "crumble")
            (hittable > 0 && safe > 0) shouldBe true
            defeat()
            moon.step()
            fixturesActive() shouldBe listOf(false, false, false)
        }
    }

    describe("the defeat") {
        it("cracks for 0.25 s, then throws 8 pieces with no gravity that live 5 s and 5 non-damaging explosions, and the head is destroyed in that frame") {
            start()
            moon.placePlayer(FAR_BELOW.x, FAR_BELOW.y)
            untilAttacks(1)
            defeat()
            val defeatedAt = moon.time
            while (piecesRequested().isEmpty()) {
                moon.step()
                moon.key() shouldBe "cracked"
                if (piecesRequested().isEmpty()) withClue("not destroyed before it breaks apart") {
                    moon.rig.destroyed.contains(moon.head, true) shouldBe false
                }
                (moon.time - defeatedAt < 1f) shouldBe true
            }
            (moon.time - defeatedAt) shouldBe (0.25f plusOrMinus SLACK)
            withClue("destroyed in the frame it breaks apart") {
                moon.rig.destroyed.contains(moon.head, true) shouldBe true
                moon.head.existenceState shouldBe EntityExistenceState.DESTROY_QUEUED
            }

            val pieces = piecesRequested()
            pieces.size shouldBe 8
            pieces.map { it.second.get(ConstKeys.KEY) as String }.toSet().size shouldBe 8
            pieces.count { it.second.get(ConstKeys.DEF) == FallingPieceDef.MOON_HEAD_LARGE } shouldBe 4
            pieces.count { it.second.get(ConstKeys.DEF) == FallingPieceDef.MOON_HEAD_SMALL } shouldBe 4

            val explosions = moon.queuedOf(Explosion::class.java)
            explosions.size shouldBe 5
            explosions.forEach { it.second.get(ConstKeys.DAMAGER) shouldBe false }

            val pieceEntities = pieces.map { it.first as FallingPiece }
            moon.rig.processSpawns()
            pieceEntities.forEach { piece ->
                val body = piece.getComponent(BodyComponent::class)!!.body
                body.physics.gravity.y shouldBe 0f
                (body.physics.velocity.len() > 0f) shouldBe true
            }
            moon.rig.ticks(4.9f)
            pieceEntities.forEach { moon.rig.destroyed.contains(it, true) shouldBe false }
            moon.rig.ticks(0.2f)
            pieceEntities.forEach { moon.rig.destroyed.contains(it, true) shouldBe true }
        }
    }

    describe("the slam asteroids at the defeat") {
        it("are destroyed when the head is defeated while they fall") {
            start()
            moon.placePlayer(CLOSE_BELOW.x, CLOSE_BELOW.y)
            untilAttacks(1)
            moon.attacks.first().attack shouldBe MoonAttack.SLAM
            val before = moon.asteroidRequests()
            moon.stepUntil(5f) { moon.key() == "crumble" } shouldBe true
            val falls = moon.asteroidsRequested().drop(before).map { it.first }
            falls.size shouldBe 3
            moon.rig.processSpawns()
            falls.forEach { moon.rig.destroyed.contains(it, true) shouldBe false }
            defeat()
            moon.step()
            falls.forEach { moon.rig.destroyed.contains(it, true) shouldBe true }
        }
    }

    describe("the asteroids of the MoonHead") {
        fun asteroid(owner: MoonHead?): Asteroid {
            val asteroid = MegaEntityFactory.fetch(Asteroid::class)!!
            asteroid.spawn(props(ConstKeys.OWNER pairTo owner, ConstKeys.POSITION pairTo Vector2()))
            moon.rig.processSpawns()
            return asteroid
        }

        fun hit(a: Asteroid, b: Asteroid) {
            val fixture = b.getComponent(BodyComponent::class)!!.body.fixtures[FixtureType.PROJECTILE].first()
            val own = a.getComponent(BodyComponent::class)!!.body.fixtures[FixtureType.PROJECTILE].first()
            a.hitProjectile(fixture, own.getShape(), fixture.getShape())
        }

        fun explosions() = moon.rig.spawned.count { it is AsteroidExplosion } +
            moon.rig.queued.count { it.first is AsteroidExplosion }

        it("do not explode each other") {
            start()
            val a = asteroid(moon.head)
            val b = asteroid(moon.head)
            hit(a, b)
            a.existenceState.liveAfterUpdate shouldBe true
            b.existenceState.liveAfterUpdate shouldBe true
            explosions() shouldBe 0
        }

        it("still explode with an asteroid of another owner, and other asteroids still explode each other") {
            start()
            val a = asteroid(moon.head)
            val b = asteroid(null)
            hit(a, b)
            a.existenceState.liveAfterUpdate shouldBe false
            b.existenceState.liveAfterUpdate shouldBe false
            val c = asteroid(null)
            val d = asteroid(null)
            hit(c, d)
            c.existenceState.liveAfterUpdate shouldBe false
            d.existenceState.liveAfterUpdate shouldBe false
            explosions() shouldBe 4
        }
    }
})
