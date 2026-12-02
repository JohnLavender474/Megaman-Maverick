package com.megaman.maverick.game.audio

import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.audio.SoundRequest
import com.megaman.maverick.game.assets.IMusicAsset
import com.megaman.maverick.game.assets.ISoundAsset
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify

private object LoopSoundAsset : ISoundAsset {
    override val name = "LOOP_SOUND"
    override val source = "sounds/laser_loop.ogg"
    override val assClass = Sound::class.java
    override val seconds = 0.4f
    override val defaultAllowOverlap = false
    override val volume = 0.5f
}

class MegaAudioManagerHandleTest : DescribeSpec({

    val loopAsset = LoopSoundAsset
    val loopId = 7L

    lateinit var sound: Sound
    lateinit var audio: MegaAudioManager
    lateinit var handle: SoundHandle
    val lastVolume = slot<Float>()

    fun loopRequest() = SoundRequest(loopAsset, loop = true, allowOverlap = true)

    beforeEach {
        sound = mockk(relaxed = true)
        every { sound.loop(any()) } returns loopId
        every { sound.setVolume(loopId, capture(lastVolume)) } returns Unit
        val sounds = OrderedMap<ISoundAsset, Sound>()
        sounds.put(loopAsset, sound)
        audio = MegaAudioManager(sounds, OrderedMap<IMusicAsset, Music>())
        audio.soundVolume = 1f
        handle = SoundHandle()
    }

    fun startAtTarget(target: Float, fadeSeconds: Float) {
        audio.playSound(loopRequest(), handle)
        audio.setTargetGain(handle, target, fadeSeconds)
        audio.update(0f)
    }

    describe("start") {
        it("queues the handle, then starts the loop silent on the next update") {
            audio.playSound(loopRequest(), handle)
            audio.setTargetGain(handle, gain = 1f, fadeSeconds = 0.5f)
            handle.state shouldBe SoundHandleState.QUEUED
            audio.update(0f)
            handle.state shouldBe SoundHandleState.PLAYING
            verify(exactly = 1) { sound.loop(0f) }
        }

        it("marks the handle FAILED when no source is free") {
            every { sound.loop(any()) } returns -1L
            startAtTarget(target = 1f, fadeSeconds = 0.5f)
            handle.state shouldBe SoundHandleState.FAILED
            handle.active shouldBe false
        }

        it("does not start a queued handle while sounds are paused") {
            audio.pauseAllSound()
            startAtTarget(target = 1f, fadeSeconds = 0.5f)
            handle.state shouldBe SoundHandleState.QUEUED
            audio.resumeAllSound()
            audio.update(0f)
            handle.state shouldBe SoundHandleState.PLAYING
        }
    }

    describe("fade") {
        it("fades in to the target over the fade time, scaled by the asset volume") {
            startAtTarget(target = 1f, fadeSeconds = 0.5f)
            audio.update(0.25f)
            lastVolume.captured shouldBe (0.5f * loopAsset.volume plusOrMinus 0.001f)
            audio.update(0.25f)
            lastVolume.captured shouldBe (loopAsset.volume plusOrMinus 0.001f)
        }

        it("stops the loop when the gain fades out to 0") {
            startAtTarget(target = 1f, fadeSeconds = 0f)
            audio.update(0f)
            audio.setTargetGain(handle, gain = 0f, fadeSeconds = 0.5f)
            audio.update(0.25f)
            handle.state shouldBe SoundHandleState.PLAYING
            audio.update(0.25f)
            audio.update(0f)
            handle.state shouldBe SoundHandleState.STOPPED
            verify(exactly = 1) { sound.stop(loopId) }
            audio.isSoundPlaying(loopAsset) shouldBe false
        }

        it("holds the gain while sounds are paused") {
            startAtTarget(target = 1f, fadeSeconds = 0f)
            audio.update(0f)
            audio.pauseAllSound()
            audio.setTargetGain(handle, gain = 0f, fadeSeconds = 0.5f)
            audio.update(1f)
            handle.state shouldBe SoundHandleState.PLAYING
            handle.gain shouldBe 1f
        }

        it("takes a gain that is not finite as 0") {
            audio.setTargetGain(handle, gain = Float.NaN, fadeSeconds = 0.5f)
            handle.targetGain shouldBe 0f
        }
    }

    describe("stop paths") {
        it("stop() stops a playing handle") {
            startAtTarget(target = 1f, fadeSeconds = 0f)
            audio.stop(handle)
            handle.state shouldBe SoundHandleState.STOPPED
            verify(exactly = 1) { sound.stop(loopId) }
        }

        it("stop() drops a queued handle, so it never starts") {
            audio.playSound(loopRequest(), handle)
            audio.stop(handle)
            audio.update(0f)
            handle.state shouldBe SoundHandleState.STOPPED
            verify(exactly = 0) { sound.loop(any()) }
        }

        it("stopAllLoopingSounds() marks the handle STOPPED") {
            startAtTarget(target = 1f, fadeSeconds = 0f)
            audio.stopAllLoopingSounds()
            handle.state shouldBe SoundHandleState.STOPPED
        }

        it("stopSound(asset) marks the handle STOPPED") {
            startAtTarget(target = 1f, fadeSeconds = 0f)
            audio.stopSound(loopAsset)
            handle.state shouldBe SoundHandleState.STOPPED
        }

        it("a play of the asset with no overlap marks the handle STOPPED") {
            startAtTarget(target = 1f, fadeSeconds = 0f)
            audio.playSound(SoundRequest(loopAsset, loop = false, allowOverlap = false))
            audio.update(0f)
            handle.state shouldBe SoundHandleState.STOPPED
        }
    }

    describe("soundVolume") {
        it("keeps the gain of the handle when the setting changes") {
            startAtTarget(target = 0.5f, fadeSeconds = 0f)
            audio.update(0f)
            audio.soundVolume = 0.5f
            lastVolume.captured shouldBe (0.25f * loopAsset.volume plusOrMinus 0.001f)
        }
    }
})
