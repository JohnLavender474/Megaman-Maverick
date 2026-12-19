package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.decorations.GatorMudEffect
import com.megaman.maverick.game.entities.enemies.Gator.GatorState
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.special.Mud
import com.megaman.maverick.game.world.body.addContactWater
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk

class GatorLookTest : DescribeSpec({

    lateinit var rig: MetRig

    fun clearGatorRegions() {
        for (name in listOf("regions", "glowFrames")) {
            val field = Gator::class.java.getDeclaredField(name)
            field.isAccessible = true
            (field.get(null) as com.badlogic.gdx.utils.ObjectMap<*, *>).clear()
        }
        val leapFrames = Gator::class.java.getDeclaredField("leapFrames")
        leapFrames.isAccessible = true
        (leapFrames.get(null) as Array<*>).clear()
    }

    beforeEach {
        rig = MetRig(cameraTiles = 200f)
        clearGatorRegions()
        val texture = mockk<Texture>(relaxed = true)
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        val atlas = mockk<com.badlogic.gdx.graphics.g2d.TextureAtlas>()
        every { atlas.findRegion(any()) } returns
            com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion(texture, 0, 0, 96, 192)
        every { rig.services.assets.get(any<String>(), com.badlogic.gdx.graphics.g2d.TextureAtlas::class.java) } returns atlas
    }

    afterEach {
        rig.dispose()
        clearGatorRegions()
    }

    fun floor() = rig.solid(-60f, 0f, 120f, 1f)

    fun pond(): Mud {
        rig.solid(-40f, -4f, 80f, 1f)
        val mud = rig.mud(-20f, -3f, 40f, 3f)
        rig.solid(-40f, -3f, 20f, 3.5f)
        rig.solid(20f, -3f, 20f, 3.5f)
        return mud
    }

    fun Gator.currentAnimation(): Animation? {
        val method = Gator::class.java.getDeclaredMethod("currentAnimation")
        method.isAccessible = true
        return method.invoke(this) as Animation?
    }

    fun Gator.preProcessSprites() = getComponent(SpritesComponent::class)!!.preProcess(0f)

    fun drawnQuads(sprite: GameSprite): Array<FloatArray> {
        val drawn = Array<FloatArray>()
        val batch = mockk<Batch>(relaxed = true)
        every { batch.draw(any<Texture>(), any<FloatArray>(), any(), any()) } answers {
            drawn.add(secondArg<FloatArray>().copyOf(20))
        }
        sprite.draw(batch)
        return drawn
    }

    describe("the transitions") {

        fun transitionAfter(previous: GatorState, next: GatorState): String? {
            val gator = rig.gator(0f, 30f)
            gator.setField("state", previous)
            gator.forceState(next)
            return gator.transitionKey
        }

        it("start at the state changes that the wiring table names") {
            rig.standPlayerAt(30f, 1f)
            transitionAfter(GatorState.SPIN, GatorState.DIZZY) shouldBe "dizzy_in"
            transitionAfter(GatorState.CRAWL, GatorState.DIZZY) shouldBe "dizzy_in"
            transitionAfter(GatorState.SPIN, GatorState.LURK) shouldBe "uncurl_mud"
            transitionAfter(GatorState.LURK, GatorState.CLIMB_OUT) shouldBe "climb_start"
            for (previous in listOf(GatorState.CLIMB_OUT, GatorState.LEAP, GatorState.JUMP))
                withClue("$previous -> CRAWL") { transitionAfter(previous, GatorState.CRAWL) shouldBe "land" }
            for (previous in listOf(
                GatorState.CRAWL, GatorState.OPEN_JAWS, GatorState.SNAP, GatorState.RECOVER, GatorState.CLIMB_OUT,
                GatorState.JUMP_CROUCH, GatorState.JUMP
            )) withClue("$previous -> LURK") { transitionAfter(previous, GatorState.LURK) shouldBe "mud_in" }
        }

        it("do not start at other state changes") {
            rig.standPlayerAt(30f, 1f)
            transitionAfter(GatorState.DIZZY, GatorState.CRAWL) shouldBe null
            transitionAfter(GatorState.STARTLE, GatorState.CRAWL) shouldBe null
            transitionAfter(GatorState.DIVE, GatorState.LURK) shouldBe null
            transitionAfter(GatorState.BITE, GatorState.LURK) shouldBe null
            transitionAfter(GatorState.STARTLE, GatorState.LURK) shouldBe null
        }

        it("play once and end, and a state change drops a running one") {
            floor()
            rig.standPlayerAt(30f, 1f)
            val gator = rig.gator(0f, 1f)
            gator.setField("state", GatorState.SPIN)
            gator.forceState(GatorState.DIZZY)
            gator.transitionKey shouldBe "dizzy_in"
            rig.ticks(3 * 0.06f + MET_DELTA)
            gator.transitionKey shouldBe null

            gator.setField("state", GatorState.SPIN)
            gator.forceState(GatorState.DIZZY)
            gator.forceState(GatorState.CRAWL)
            gator.transitionKey shouldBe null
        }

        it("keep DIZZY at 1 s (hard 0.6 s) with its transitions") {
            for (hard in listOf(false, true)) {
                val local = MetRig(cameraTiles = 200f)
                if (hard) local.hardMode()
                local.solid(-60f, 0f, 120f, 1f)
                local.standPlayerAt(30f, 1f)
                val gator = local.gator(0f, 1f)
                gator.setField("state", GatorState.SPIN)
                gator.forceState(GatorState.DIZZY)
                withClue("hard $hard") {
                    local.ticksInState(gator, GatorState.DIZZY, 2f) shouldBe
                        ((if (hard) 0.6f else 1f) plusOrMinus 1.5f * MET_DELTA)
                }
                local.dispose()
            }
        }

        it("hold spin_stop through the brake") {
            rig.camera.viewportWidth = 20f * MET_PPM
            rig.camera.viewportHeight = 20f * MET_PPM
            rig.lookAt(0f, 0f)
            floor()
            rig.standPlayerAt(30f, 1f)
            val gator = rig.gator(0f, 1f)
            gator.forceState(GatorState.CURL)
            gator.setField("spinTurnsLeft", 0)
            rig.ticksUntil(2f) { gator.transitionKey == "spin_stop" } shouldBe true
            val keys = HashSet<String?>()
            rig.ticksUntil(1f) {
                if (gator.gatorState == GatorState.SPIN) keys.add(gator.transitionKey)
                gator.gatorState != GatorState.SPIN
            } shouldBe true
            keys shouldBe setOf("spin_stop")
            gator.gatorState shouldBe GatorState.DIZZY
        }

        it("play turn at a facing change in CRAWL and lurk_turn in LURK") {
            floor()
            rig.block(-4f, 1f, 1f, 6f)
            rig.block(-40f, 10f, 4f, 1f)
            rig.standPlayerAt(-38f, 11f)
            val gator = rig.gator(0f, 1f)
            rig.ticksUntil(1.4f) { gator.facing == Facing.RIGHT } shouldBe true
            gator.transitionKey shouldBe "turn"

            val local = MetRig(cameraTiles = 200f)
            local.solid(-40f, -4f, 80f, 1f)
            local.mud(-20f, -3f, 40f, 3f)
            local.standPlayerAt(-35f, 1f)
            val lurker = local.gator(0f, -1.5f)
            local.ticksUntilState(lurker, GatorState.LURK, 1f) shouldBe true
            local.ticks(0.5f)
            lurker.facing shouldBe Facing.LEFT
            local.standPlayerAt(35f, 1f)
            local.ticksUntil(0.2f) { lurker.facing == Facing.RIGHT } shouldBe true
            lurker.transitionKey shouldBe "lurk_turn"
            local.dispose()
        }

        it("do not play turn while land, mud_in or uncurl_mud runs") {
            floor()
            rig.standPlayerAt(30f, 1f)
            val gator = rig.gator(0f, 1f, facing = "left")
            for (running in listOf("land", "mud_in", "uncurl_mud")) {
                gator.forceFacing(Facing.LEFT)
                gator.setField("state", GatorState.CLIMB_OUT)
                gator.forceState(GatorState.CRAWL)
                gator.setField("transitionKey", running)
                gator.animation(running).setIndex(0)
                gator.facing = Facing.RIGHT
                val method = Gator::class.java.getDeclaredMethod("updateTurnTransition")
                method.isAccessible = true
                method.invoke(gator)
                withClue(running) { gator.transitionKey shouldBe running }
            }
        }

        it("face the player 0.18 s before DIZZY ends and again at its end, and hide the stars from dizzy_out frame 3") {
            floor()
            rig.standPlayerAt(-10f, 1f)
            val gator = rig.gator(0f, 1f)
            gator.setField("state", GatorState.SPIN)
            gator.forceState(GatorState.DIZZY)
            gator.forceFacing(Facing.LEFT)
            rig.standPlayerAt(10f, 1f)
            rig.ticksUntil(1f) { gator.transitionKey == "dizzy_out" } shouldBe true
            rig.time shouldBe (1f - 0.24f plusOrMinus 1.5f * MET_DELTA)
            gator.preProcessSprites()
            gator.sprites["overhead"]!!.hidden shouldBe false
            gator.facing shouldBe Facing.LEFT
            rig.ticksUntil(1f) { gator.facing == Facing.RIGHT } shouldBe true
            rig.time shouldBe (1f - 0.18f plusOrMinus 1.5f * MET_DELTA)
            rig.standPlayerAt(-10f, 1f)
            rig.ticksUntil(1f) { gator.animation("dizzy_out").getIndex() >= 2 } shouldBe true
            gator.preProcessSprites()
            gator.sprites["overhead"]!!.hidden shouldBe true
            rig.ticksUntilState(gator, GatorState.CRAWL, 1f) shouldBe true
            gator.facing shouldBe Facing.LEFT
        }
    }

    describe("a frozen gator") {

        it("shows frozen_dizzy in DIZZY, frozen_sleep in SLEEP, frozen_lurk in the mud states, and frozen elsewhere") {
            pond()
            rig.standPlayerAt(-35f, 1f)
            val gator = rig.gator(0f, -1.5f)
            rig.ticksUntilState(gator, GatorState.LURK, 1f) shouldBe true
            gator.frozen = true
            val expected = mapOf(
                GatorState.DIZZY to "frozen_dizzy",
                GatorState.SLEEP to "frozen_sleep",
                GatorState.LURK_SLEEP to "frozen_lurk",
                GatorState.LURK to "frozen_lurk",
                GatorState.DIVE to "frozen_lurk",
                GatorState.SWIM to "frozen_lurk",
                GatorState.BITE to "frozen_lurk",
                GatorState.SUBMERGE to "frozen_lurk",
                GatorState.STARTLE to "frozen_lurk",
                GatorState.CRAWL to "frozen",
                GatorState.SPIN to "frozen",
                GatorState.LEAP to "frozen"
            )
            for ((state, key) in expected) {
                gator.setField("state", state)
                withClue("$state") { (gator.currentAnimation() === gator.animation(key)) shouldBe true }
            }
        }
    }

    describe("the eye glow and the bite burst") {

        /** The effects are pooled: one instance can end and come back as another kind between two polls. */
        fun effectsSeen(kinds: HashMap<GatorMudEffect.Kind, Int>, seen: HashMap<GatorMudEffect, GatorMudEffect.Kind>) {
            val live = HashMap<GatorMudEffect, GatorMudEffect.Kind>()
            for (entity in MegaGameEntities.getOfTag(GatorMudEffect.TAG)) {
                val effect = entity as GatorMudEffect
                val field = GatorMudEffect::class.java.getDeclaredField("kind")
                field.isAccessible = true
                val kind = field.get(effect) as GatorMudEffect.Kind
                live[effect] = kind
                if (seen[effect] != kind) kinds[kind] = (kinds[kind] ?: 0) + 1
            }
            seen.clear()
            seen.putAll(live)
        }

        it("draws the glow only below the silhouette line, in the dive, swim and bite; the bite burst plays once at the mud bite") {
            val mud = pond()
            rig.standPlayerAt(6f, -3f)
            rig.playerBody.addContactWater(mud)
            val gator = rig.gator(0f, -1.5f)
            rig.ticksUntilState(gator, GatorState.LURK, 1f) shouldBe true
            rig.tick()
            gator.preProcessSprites()
            gator.sprites["glow"]!!.hidden shouldBe true

            val clipY = mud.body.getMaxY() - Mud.SILHOUETTE_CLIP_DEPTH
            val shownIn = HashSet<GatorState>()
            val kinds = HashMap<GatorMudEffect.Kind, Int>()
            val seen = HashMap<GatorMudEffect, GatorMudEffect.Kind>()
            rig.ticksUntil(3f) {
                effectsSeen(kinds, seen)
                gator.preProcessSprites()
                val glow = gator.sprites["glow"]!!
                if (!glow.hidden) {
                    shownIn.add(gator.gatorState)
                    for (quad in drawnQuads(glow)) for (v in 0 until 4) quad[v * 5 + 1] shouldBeLessThanOrEqual clipY
                }
                gator.gatorState == GatorState.LURK && shownIn.contains(GatorState.BITE)
            } shouldBe true
            shownIn shouldContainExactlyInAnyOrder listOf(GatorState.DIVE, GatorState.SWIM, GatorState.BITE)
            rig.ticks(0.2f)
            effectsSeen(kinds, seen)
            kinds[GatorMudEffect.Kind.BITE_BURST] shouldBe 1
        }

        it("draws the glow in the submerge and the leap, and plays the bite burst when the leap jaws close") {
            pond()
            rig.solid(3f, -3f, 1f, 4.5f)
            rig.standPlayerAt(3.5f, 1.5f)
            val gator = rig.gator(0f, -1.5f)
            rig.ticksUntilState(gator, GatorState.SUBMERGE, 1f) shouldBe true
            val shownIn = HashSet<GatorState>()
            val kinds = HashMap<GatorMudEffect.Kind, Int>()
            val seen = HashMap<GatorMudEffect, GatorMudEffect.Kind>()
            var leapSeen = false
            rig.ticksUntil(1.2f) {
                effectsSeen(kinds, seen)
                gator.preProcessSprites()
                if (!gator.sprites["glow"]!!.hidden) shownIn.add(gator.gatorState)
                if (gator.gatorState == GatorState.LEAP) leapSeen = true
                leapSeen && gator.gatorState != GatorState.LEAP
            } shouldBe true
            shownIn.contains(GatorState.SUBMERGE) shouldBe true
            shownIn.contains(GatorState.LEAP) shouldBe true
            kinds[GatorMudEffect.Kind.BITE_BURST] shouldBe 1
            kinds[GatorMudEffect.Kind.SUBMERGE_BUBBLES] shouldBe 1
        }

        it("hides the glow and plays no bite burst on land at the snap") {
            floor()
            rig.standPlayerAt(-2.1f, 1f)
            val gator = rig.gator(0f, 1f)
            val kinds = HashMap<GatorMudEffect.Kind, Int>()
            val seen = HashMap<GatorMudEffect, GatorMudEffect.Kind>()
            var glowShown = false
            rig.ticksUntilState(gator, GatorState.SNAP, 1f) shouldBe true
            rig.ticksUntil(1f) {
                effectsSeen(kinds, seen)
                gator.preProcessSprites()
                if (!gator.sprites["glow"]!!.hidden) glowShown = true
                gator.gatorState == GatorState.CRAWL
            } shouldBe true
            glowShown shouldBe false
            kinds.isEmpty() shouldBe true
        }
    }

    describe("the gator mud effects") {

        fun spawnEffect(kind: GatorMudEffect.Kind, x: Float, y: Float, facing: Facing = Facing.LEFT): GatorMudEffect {
            val effect = MegaEntityFactory.fetch(GatorMudEffect::class)!!
            effect.spawn(
                props(
                    ConstKeys.TYPE pairTo kind,
                    ConstKeys.POSITION pairTo Vector2(x * MET_PPM, y * MET_PPM),
                    ConstKeys.FACING pairTo facing
                )
            )
            rig.engine.update(0f)
            return effect
        }

        it("each plays once and ends") {
            rig.mud(-20f, -3f, 40f, 3f)
            for (kind in GatorMudEffect.Kind.entries) {
                val effect = spawnEffect(kind, 0f, -0.3f)
                val start = rig.time
                rig.ticksUntil(2f) { !effect.existenceState.liveNow } shouldBe true
                withClue("$kind") { (rig.time - start) shouldBe (kind.durations.sum() plusOrMinus 1.5f * MET_DELTA) }
            }
        }

        it("draws each surface strip in the row of the mud wave frame, and the rows 5 to 8 when it faces right") {
            rig.mud(-20f, -3f, 40f, 3f)
            for (kind in GatorMudEffect.Kind.entries.filter { it.waveRows > 1 })
                for (facing in listOf(Facing.LEFT, Facing.RIGHT)) {
                    val effect = spawnEffect(kind, 0f, -0.3f, facing)
                    val sprite = effect.defaultSprite
                    var checked = 0
                    var last = Mud.waveFrame
                    rig.ticksUntil(kind.durations.sum()) {
                        if (!effect.existenceState.liveNow) return@ticksUntil true
                        val frame = Mud.waveFrame
                        if (frame == last) {
                            val shift = if (facing == Facing.RIGHT && kind.waveRows == 8) Mud.WAVE_FRAMES else 0
                            withClue("$kind $facing") { sprite.regionY / sprite.regionHeight shouldBe frame + shift }
                            checked++
                        }
                        last = frame
                        false
                    }
                    checked shouldNotBe 0
                    rig.ticksUntil(2f) { !effect.existenceState.liveNow }
                }
        }

        it("cuts a surface strip at a terrain block, and not the other strips") {
            rig.mud(-20f, -3f, 40f, 3f)
            val block = rig.solid(1f, -1f, 4f, 2f)
            rig.engine.update(0f)
            val bounds = block.body.getBounds(com.maverick.game.engine.common.shapes.GameRectangle())
            for (kind in GatorMudEffect.Kind.entries) {
                val effect = spawnEffect(kind, 0f, -0.3f)
                val quads = drawnQuads(effect.defaultSprite)
                var insideBlock = false
                for (quad in quads) {
                    val minX = minOf(quad[0], quad[5], quad[10], quad[15])
                    val maxX = maxOf(quad[0], quad[5], quad[10], quad[15])
                    val minY = minOf(quad[1], quad[6], quad[11], quad[16])
                    val maxY = maxOf(quad[1], quad[6], quad[11], quad[16])
                    if (maxX > bounds.getX() + 0.01f && minX < bounds.getMaxX() - 0.01f &&
                        maxY > bounds.getY() + 0.01f && minY < bounds.getMaxY() - 0.01f
                    ) insideBlock = true
                }
                withClue("$kind") { insideBlock shouldBe (kind.waveRows == 1) }
                effect.destroy()
                rig.engine.update(0f)
            }
        }
    }

    describe("a destroyed gator") {

        it("makes one explosion that does no damage and throws its 4 junk pieces") {
            floor()
            rig.standPlayerAt(30f, 1f)
            val gator = rig.gator(0f, 1f)
            gator.getHealthPoints().set(0)
            gator.destroy()
            rig.engine.update(0f)
            rig.engine.update(0f)
            val explosions = MegaGameEntities.getOfTag(Explosion.TAG).toList()
            explosions.size shouldBe 1
            val damager = Explosion::class.java.getDeclaredField("damager")
            damager.isAccessible = true
            damager.get(explosions[0]) shouldBe false
            val pieces = MegaGameEntities.getOfTag(FallingPiece.TAG).map { (it as FallingPiece).key }
            pieces shouldContainExactlyInAnyOrder listOf("Gator/debris1", "Gator/debris2", "Gator/debris3", "Gator/debris4")
        }
    }
})
