package com.megaman.maverick.game.screens.levels.stats

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.audio.MegaAudioManager
import com.megaman.maverick.game.drawables.ui.BossBitsBar
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private const val STEP = 1f / 60f
private const val JITTER = 0.004f

class BossHealthHandlerTest : DescribeSpec({

    fun handler(audio: MegaAudioManager = mockk(relaxed = true)): BossHealthHandler {
        val texture = mockk<Texture>(relaxed = true)
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 0, 8, 2)
        val assets = mockk<AssetManager>(relaxed = true)
        every { assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        val game = mockk<MegamanMaverickGame>(relaxed = true)
        every { game.assets } returns assets
        every { game.audio } returns audio
        return BossHealthHandler(game)
    }

    fun regions(phases: Int) =
        if (phases == 1) gdxArrayOf(ConstKeys.STANDARD) else gdxArrayOf(ConstKeys.STANDARD, BossBitsBar.PHASE_2_BITS)

    fun boss(phasesByGroup: List<Int>) = mockk<AbstractBoss>(relaxed = true).also {
        val groups = Array<Array<String>>()
        phasesByGroup.forEach { phases -> groups.add(regions(phases)) }
        every { it.healthBarRegionsByGroup } returns groups
        every { it.healthPhaseGroup } returns 0
        every { it.healthPhases } returns phasesByGroup[0]
        every { it.healthPhase } returns 1
        every { it.healthBarRegions } returns groups[0]
        every { it.getMaxHealth() } returns ConstVals.MAX_HEALTH
        every { it.getCurrentHealth() } returns ConstVals.MAX_HEALTH
    }

    fun runFill(phases: Int, phasesByGroup: List<Int> = listOf(phases)) {
        val handler = handler()
        var started = 0
        var ended = 0
        handler.set(boss(phasesByGroup), { started++ }, { ended++ })
        val fill = ConstVals.MAX_HEALTH * phases * ConstVals.DUR_PER_BIT
        handler.finished shouldBe false
        var time = 0f
        while (time + STEP < fill - STEP) {
            handler.update(STEP)
            time += STEP
        }
        withClue("not finished ${fill - time} s before the fill time of $fill s") { handler.finished shouldBe false }
        ended shouldBe 0
        repeat(3) { handler.update(STEP) }
        withClue("finished after the fill time of $fill s") { handler.finished shouldBe true }
        started shouldBe 1
        ended shouldBe 1
    }

    describe("the intro fill") {
        it("of a 1-phase boss takes max x DUR_PER_BIT") {
            runFill(phases = 1)
        }

        it("of a 2-phase boss takes max x 2 x DUR_PER_BIT, one pass per phase") {
            runFill(phases = 2)
        }

        it("of a boss with health phase groups of 2, 1 and 1 phases fills the first group only") {
            runFill(phases = 2, phasesByGroup = listOf(2, 1, 1))
        }
    }

    it("plays the fill bits 3 frames apart at 60 FPS, also when frame times jitter") {
        var frame = 0
        val bitFrames = mutableListOf<Int>()
        val audio = mockk<MegaAudioManager>(relaxed = true)
        every { audio.playSound(any<Any>(), any()) } answers { bitFrames.add(frame) }

        val handler = handler(audio)
        handler.set(boss(listOf(1)), {}, {})

        var offset = 0f
        while (!handler.finished) {
            frame++
            val next = if (frame % 2 == 0) -JITTER else JITTER
            handler.update(STEP + next - offset)
            offset = next
        }

        bitFrames.size shouldBe ConstVals.MAX_HEALTH
        bitFrames.zipWithNext { a, b -> b - a }.toSet() shouldBe setOf(3)
    }
})
