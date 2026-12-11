package com.megaman.maverick.game.assets

import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.utils.OrderedMap
import com.megaman.maverick.game.audio.MegaAudioManager
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify

class BossFightMusicTest : DescribeSpec({

    describe("the boss fight music") {
        it("plays its intro once, then its loop forever") {
            val intro = mockk<Music>(relaxed = true)
            val loop = mockk<Music>(relaxed = true)
            val introDone = slot<Music.OnCompletionListener>()
            every { intro.setOnCompletionListener(capture(introDone)) } just Runs
            val music = OrderedMap<MusicAsset, Music>()
            music.put(MusicAsset.MMX6_BOSS_FIGHT_MUSIC, intro)
            music.put(MusicAsset.MMX6_BOSS_FIGHT_LOOP_MUSIC, loop)
            val audio = MegaAudioManager(OrderedMap<SoundAsset, Sound>(), music)
            val asset = MusicAsset.MMX6_BOSS_FIGHT_MUSIC

            audio.playMusic(asset, asset.loop)

            verify(exactly = 1) { intro.isLooping = false }
            verify(exactly = 1) { intro.play() }
            verify(exactly = 0) { loop.play() }

            introDone.captured.onCompletion(intro)

            verify(exactly = 1) { loop.isLooping = true }
            verify(exactly = 1) { loop.play() }
            verify(exactly = 1) { intro.play() }
            audio.getCurrentMusicAsset() shouldBe MusicAsset.MMX6_BOSS_FIGHT_LOOP_MUSIC
            MusicAsset.MMX6_BOSS_FIGHT_LOOP_MUSIC.onCompletion shouldBe null
        }
    }
})
