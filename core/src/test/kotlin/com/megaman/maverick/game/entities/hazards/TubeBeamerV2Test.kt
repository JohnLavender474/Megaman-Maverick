package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimationsSystem
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.bosses.ReactorMan
import com.megaman.maverick.game.entities.bosses.reactormonkey.FLOOR
import com.megaman.maverick.game.entities.bosses.reactormonkey.ReactorMonkeyRig
import com.megaman.maverick.game.entities.bosses.reactormonkey.STEP
import com.megaman.maverick.game.entities.bosses.reactormonkey.T
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.GameObjectPools
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val ROOM = "room1"
private const val BEAMER_KEY = ConstKeys.BEAMER

class TubeBeamerV2Test : DescribeSpec({

    lateinit var rig: ReactorMonkeyRig
    lateinit var beamer: TubeBeamerV2
    lateinit var animations: AnimationsSystem
    var currentRoom = ROOM

    afterEach { rig.dispose() }

    fun spawnProps(vararg extra: Pair<String, Any>): Properties {
        val out = props(
            ConstKeys.DIRECTION pairTo "up",
            ConstKeys.BOUNDS pairTo GameRectangle(5f * T, FLOOR, T, T),
            SpawnType.SPAWN_ROOM pairTo ROOM
        )
        extra.forEach { (key, value) -> out.put(key, value) }
        return out
    }

    fun start(hardMode: Boolean = false, vararg extra: Pair<String, Any>) {
        rig = ReactorMonkeyRig(hardMode = hardMode)
        animations = AnimationsSystem()
        currentRoom = ROOM
        rig.services.levelState.currentRoomSupplier = { RectangleMapObject().apply { name = currentRoom } }
        beamer = MegaEntityFactory.fetch(TubeBeamerV2::class)!!
        beamer.spawn(spawnProps(*extra))
        rig.processSpawns()
    }

    fun tick() {
        beamer.body.preProcess()
        beamer.getComponent(UpdatablesComponent::class)!!.updatables.values().toList().forEach { it.update(STEP) }
        beamer.body.postProcess()
        if (!animations.contains(beamer)) animations.add(beamer)
        animations.update(STEP)
        beamer.getComponent(SpritesComponent::class)!!.preProcess(STEP)
        rig.services.events.run()
        rig.processSpawns()
        GameObjectPools.performNextReclaim()
    }

    fun ticks(seconds: Float) {
        var elapsed = 0f
        while (elapsed < seconds - STEP / 2f) {
            tick()
            elapsed += STEP
        }
    }

    fun key(spriteKey: Any = BEAMER_KEY) =
        (beamer.getComponent(AnimationsComponent::class)!!.getAnimator(spriteKey) as Animator).currentKey

    fun sprite(key: Any): GameSprite = beamer.getComponent(SpritesComponent::class)!!.sprites[key]!!

    fun secondsWhile(max: Float, condition: () -> Boolean): Float {
        var count = 0
        while (condition() && count * STEP < max) {
            tick()
            count++
        }
        return count * STEP
    }

    fun beamCells() = (0 until 20).map { "${ConstKeys.BEAM}_$it" }

    describe("the charge") {
        listOf(false to 1.75f, true to 1.25f).forEach { (hardMode, delay) ->
            it("hard=$hardMode: shows idle, then charge and charge_sparks for the last 0.8 s of the $delay s delay") {
                start(hardMode)
                tick()
                key() shouldBe "beamer_idle"
                val idle = secondsWhile(3f) { key() == "beamer_idle" }
                (idle + STEP) shouldBe ((delay - 0.8f) plusOrMinus 2f * STEP)
                key() shouldBe "beamer_charge"
                key("charge_sparks") shouldBe "charge_sparks"
                sprite("charge_sparks").hidden shouldBe false
                val charge = secondsWhile(2f) { key() == "beamer_charge" }
                charge shouldBe (0.8f plusOrMinus 2f * STEP)
                key() shouldBe "beamer_fire"
            }
        }

        it("charges at once when the delay is under 0.8 s") {
            start(false, ConstKeys.DELAY to 0.5f)
            tick()
            key() shouldBe "beamer_charge"
        }
    }

    describe("the beam") {
        it("fires for 1 s, then fades the cells for 0.15 s and cools down for 0.3 s, then idles") {
            start()
            secondsWhile(3f) { key() != "beamer_fire" }
            val fire = secondsWhile(2f) { key() == "beamer_fire" }
            fire shouldBe (1f plusOrMinus 2f * STEP)
            key() shouldBe "beamer_cooldown"
            key("${ConstKeys.BEAM}_0") shouldBe "beam_fade_start"
            key("${ConstKeys.BEAM}_1") shouldBe "beam_fade"
            sprite("${ConstKeys.BEAM}_1").hidden shouldBe false
            val fade = secondsWhile(1f) { !sprite("${ConstKeys.BEAM}_0").hidden }
            (fade + STEP) shouldBe (0.15f plusOrMinus 2f * STEP)
            val cooldown = secondsWhile(1f) { key() == "beamer_cooldown" }
            (cooldown + fade + STEP) shouldBe (0.3f plusOrMinus 2f * STEP)
            key() shouldBe "beamer_idle"
        }

        it("charge has priority over cooldown") {
            start(false, ConstKeys.DELAY to 0.5f)
            secondsWhile(3f) { key() != "beamer_fire" }
            secondsWhile(2f) { key() == "beamer_fire" }
            key() shouldBe "beamer_charge"
        }

        it("shows beam_start on tile 0, beam_mid on each tile under the length, and beam_end at the length") {
            start()
            secondsWhile(3f) { key() != "beamer_fire" }
            ticks(0.3f)
            val startCenter = sprite("${ConstKeys.BEAM}_0").let { Vector2(it.x + it.width / 2f, it.y + it.height / 2f) }
            val endCenter = sprite("beam_end").let { Vector2(it.x + it.width / 2f, it.y + it.height / 2f) }
            endCenter.x shouldBe (startCenter.x plusOrMinus 0.01f)
            val length = endCenter.y - startCenter.y + T
            (length > 3f * T) shouldBe true
            (length < 19f * T) shouldBe true
            beamCells().forEachIndexed { i, cell ->
                withClue("cell $i, length ${length / T}") {
                    sprite(cell).hidden shouldBe (i > 0 && i * T >= length - 0.01f)
                    if (!sprite(cell).hidden) key(cell) shouldBe if (i == 0) "beam_start" else "beam_mid"
                }
            }
            val times = beamCells().filter { !sprite(it).hidden }.map {
                (beamer.getComponent(AnimationsComponent::class)!!.getAnimator(it) as Animator)
                    .currentAnimation!!.getCurrentTime()
            }
            withClue("all beam cells in the same frame") { times.toSet().size shouldBe 1 }
        }

        listOf(false, true).forEach { hardMode ->
            it("hard=$hardMode: draws no cell and no beam_end past a block, also on the frame the beam reaches it") {
                val blockBottom = 7f * T
                start(hardMode, "${ConstKeys.OBSTACLE}_0" to RectangleMapObject(4f * T, blockBottom, 3f * T, T))
                secondsWhile(3f) { key() != "beamer_fire" }
                secondsWhile(1f) {
                    beamCells().forEachIndexed { i, cell ->
                        withClue("cell $i") { if (i >= 5) sprite(cell).hidden shouldBe true }
                    }
                    val end = sprite("beam_end")
                    withClue("beam_end top ${end.y + end.height}") { (end.y + end.height <= blockBottom + 0.01f) shouldBe true }
                    key() == "beamer_fire"
                }
            }
        }

        it("draws in PLAYGROUND: beam mid 2, start and sparks 3, end 4, beamer 5; each sprite turns by rotation + 90") {
            start()
            secondsWhile(3f) { key() != "beamer_fire" }
            ticks(0.3f)
            sprite("${ConstKeys.BEAM}_0").priority.value shouldBe 3
            sprite("${ConstKeys.BEAM}_1").priority.value shouldBe 2
            sprite("charge_sparks").priority.value shouldBe 3
            sprite("beam_end").priority.value shouldBe 4
            sprite(BEAMER_KEY).priority.value shouldBe 5
            (beamCells() + listOf("beam_end", "charge_sparks", BEAMER_KEY)).forEach {
                sprite(it).priority.section shouldBe DrawingSection.PLAYGROUND
                sprite(it).rotation shouldBe 90f
            }
        }
    }

    describe("the boss beamers") {
        it("a can_beam=false beamer stays idle; startBeamDelay charges, fires for 1 s and calls onEndBeam once") {
            start(false, "${ConstKeys.CAN}_${ConstKeys.BEAM}" to false)
            ticks(3f)
            key() shouldBe "beamer_idle"
            var ends = 0
            beamer.onEndBeam = { ends++ }
            beamer.startBeamDelay(1f)
            val idle = secondsWhile(1f) { key() == "beamer_idle" }
            (idle + STEP) shouldBe (0.2f plusOrMinus 2f * STEP)
            secondsWhile(1f) { key() == "beamer_charge" }
            key() shouldBe "beamer_fire"
            secondsWhile(2f) { key() == "beamer_fire" }
            ends shouldBe 1
        }

        it("stopBeaming ends a beam into its fade and cooldown, and calls no onEndBeam") {
            start()
            var ends = 0
            beamer.onEndBeam = { ends++ }
            secondsWhile(3f) { key() != "beamer_fire" }
            ticks(0.2f)
            beamer.stopBeaming()
            tick()
            key() shouldBe "beamer_cooldown"
            sprite("${ConstKeys.BEAM}_0").hidden shouldBe false
            ticks(3f)
            key() shouldBe "beamer_idle"
            beamer.canBeam shouldBe false
            ends shouldBe 0
        }

        it("a boss defeat stops the beamer and does not destroy it") {
            start()
            beamer.onBossDefeated(ReactorMan(rig.services))
            beamer.canBeam shouldBe false
            beamer.existenceState.liveAfterUpdate shouldBe true
        }
    }

    describe("the level reset") {
        fun culled() = beamer.getComponent(CullablesComponent::class)!!.cullables[ConstKeys.CULL_ROOM].shouldBeCulled(0f)

        it("keeps a beamer of the room after the reset, back in its spawn state") {
            start()
            secondsWhile(3f) { key() != "beamer_fire" }
            rig.services.events.submitEvent(Event(EventType.LEVEL_RESET, props()))
            tick()
            culled() shouldBe false
            tick()
            key() shouldBe "beamer_idle"
            sprite("${ConstKeys.BEAM}_0").hidden shouldBe true
            val idle = secondsWhile(3f) { key() == "beamer_idle" }
            idle shouldBe (0.95f plusOrMinus 3f * STEP)
        }

        it("culls a beamer of another room") {
            start()
            currentRoom = "room2"
            rig.services.events.submitEvent(Event(EventType.LEVEL_RESET, props()))
            tick()
            culled() shouldBe true
        }
    }

    describe("a respawn of a pooled beamer") {
        it("starts in idle with no fade and no cooldown") {
            start()
            secondsWhile(3f) { key() != "beamer_fire" }
            secondsWhile(2f) { key() == "beamer_fire" }
            key() shouldBe "beamer_cooldown"
            beamer.destroy()
            rig.processDestroys()
            beamer.spawn(spawnProps())
            rig.processSpawns()
            tick()
            key() shouldBe "beamer_idle"
            beamCells().forEach { sprite(it).hidden shouldBe true }
        }
    }
})
