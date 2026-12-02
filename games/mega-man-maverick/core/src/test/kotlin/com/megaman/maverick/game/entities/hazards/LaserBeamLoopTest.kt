package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.interfaces.Updatable
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.IMusicAsset
import com.megaman.maverick.game.assets.ISoundAsset
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.megaman.maverick.game.audio.MegaAudioManager
import com.megaman.maverick.game.testServices
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

class LaserBeamLoopTest : DescribeSpec({

    val loopId = 3L

    lateinit var sound: Sound
    lateinit var audio: MegaAudioManager
    lateinit var services: MegaServices
    lateinit var loop: LaserBeamLoop

    fun tiles(value: Float) = value * ConstVals.PPM

    fun frame(delta: Float) {
        loop.update(delta)
        audio.update(delta)
    }

    beforeEach {
        sound = mockk(relaxed = true)
        every { sound.loop(any()) } returns loopId
        val sounds = OrderedMap<ISoundAsset, Sound>()
        sounds.put(MaverickSoundAsset.LASER_LOOP_SOUND, sound)
        audio = MegaAudioManager(sounds, OrderedMap<IMusicAsset, Music>())
        services = testServices(audio = audio)
        loop = LaserBeamLoop.of(services)
    }

    describe("of") {
        it("puts one instance in the session updatables and gives it back on each call") {
            LaserBeamLoop.of(services) shouldBeSameInstanceAs loop
            services.updatables.get(LaserBeamLoop.KEY) shouldBeSameInstanceAs loop
        }

        it("throws when another updatable holds the key") {
            val other = testServices(audio = audio)
            other.updatables.put(LaserBeamLoop.KEY, Updatable { })
            shouldThrow<IllegalStateException> { LaserBeamLoop.of(other) }
        }
    }

    describe("update") {
        it("starts the loop once while a beam is near") {
            repeat(3) {
                loop.report(tiles(1f))
                frame(0.1f)
            }
            verify(exactly = 1) { sound.loop(any()) }
            audio.isSoundPlaying(MaverickSoundAsset.LASER_LOOP_SOUND) shouldBe true
        }

        it("keeps the loop off while every beam is at or past the far distance") {
            loop.report(tiles(LaserBeamLoop.FAR_TILES))
            frame(0.1f)
            verify(exactly = 0) { sound.loop(any()) }
        }

        it("fades the loop out and stops it when no beam reports") {
            loop.report(tiles(1f))
            frame(0f)
            repeat(10) {
                loop.report(tiles(1f))
                frame(0.1f)
            }
            repeat(10) { frame(0.1f) }
            verify(exactly = 1) { sound.stop(loopId) }
            audio.isSoundPlaying(MaverickSoundAsset.LASER_LOOP_SOUND) shouldBe false
        }

        it("does not stop the loop while the game clock is paused") {
            loop.report(tiles(1f))
            frame(0.1f)
            services.clock.paused = true
            repeat(10) { frame(0.1f) }
            verify(exactly = 0) { sound.stop(loopId) }
        }

        it("takes the nearest of several reports") {
            loop.report(tiles(LaserBeamLoop.FAR_TILES + 4f))
            loop.report(tiles(1f))
            frame(0.1f)
            verify(exactly = 1) { sound.loop(any()) }
        }
    }
})
