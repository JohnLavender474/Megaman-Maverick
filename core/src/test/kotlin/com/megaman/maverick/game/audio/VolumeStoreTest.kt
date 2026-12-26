package com.megaman.maverick.game.audio

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.players.PlayerSlot
import com.megaman.maverick.game.PreferenceFiles
import com.megaman.maverick.game.assets.MusicAsset
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.players.FakePreferencesFiles
import com.megaman.maverick.game.players.PlayerSettingsStore
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every

class VolumeStoreTest : DescribeSpec({

    val volumesFile = PreferenceFiles.MEGAMAN_MAVERICK_VOLUMES

    lateinit var files: FakePreferencesFiles
    lateinit var store: VolumeStore
    lateinit var audio: MegaAudioManager

    beforeEach {
        files = FakePreferencesFiles()
        files.install()
        store = VolumeStore()
        audio = MegaAudioManager(
            sounds = OrderedMap<SoundAsset, Sound>(),
            music = OrderedMap<MusicAsset, Music>()
        )
    }

    fun boot(music: Float? = null, sound: Float? = null) = applyBootVolumes(
        audio = audio,
        store = store,
        launchMusicVolume = music,
        launchSoundVolume = sound
    )

    describe("VolumeStore") {
        it("keeps both volumes after the file is read again from disk") {
            store.saveMusicVolume(0.3f)
            store.saveSoundVolume(0.6f)
            files.file(volumesFile).reopen()
            store.loadMusicVolume() shouldBe 0.3f
            store.loadSoundVolume() shouldBe 0.6f
        }

        it("gives null for a volume that was never saved") {
            store.saveMusicVolume(0.3f)
            store.loadSoundVolume() shouldBe null
        }

        it("gives null for a saved value that is not a number") {
            listOf("loud", "NaN").forEach {
                files.file(volumesFile).put(
                    key = "MUSIC_VOLUME",
                    value = it
                )
                store.loadMusicVolume() shouldBe null
            }
        }

        it("does not throw when the preferences cannot be written") {
            every { Gdx.app.getPreferences(any()) } throws RuntimeException("read-only disk")
            store.saveMusicVolume(0.3f)
        }

        it("keeps the volumes in a file of their own, which a reset of the bindings does not clear") {
            store.saveMusicVolume(0.3f)
            files.opened.toSet() shouldBe setOf(volumesFile)
            PlayerSettingsStore(PlayerSlot(0)).clear()
            store.loadMusicVolume() shouldBe 0.3f
            volumesFile shouldNotBe PreferenceFiles.MEGAMAN_MAVERICK_SAVE_FILE
        }
    }

    describe("applyBootVolumes") {
        it("uses the one default with no launch value and no saved value") {
            boot()
            audio.musicVolume shouldBe MegaAudioManager.DEFAULT_VOLUME
            audio.soundVolume shouldBe MegaAudioManager.DEFAULT_VOLUME
        }

        it("uses the saved volumes with no launch value") {
            store.saveMusicVolume(0f)
            store.saveSoundVolume(0.6f)
            boot()
            audio.musicVolume shouldBe 0f
            audio.soundVolume shouldBe 0.6f
        }

        it("a launch value wins over the saved volume, for that volume only, and does not replace it") {
            store.saveMusicVolume(0.3f)
            store.saveSoundVolume(0.6f)
            boot(music = 0f)
            audio.musicVolume shouldBe 0f
            audio.soundVolume shouldBe 0.6f
            store.loadMusicVolume() shouldBe 0.3f
        }

        it("a launch value that is not a number falls back to the saved volume") {
            store.saveMusicVolume(0.3f)
            store.saveSoundVolume(0.6f)
            boot(music = Float.NaN, sound = Float.NaN)
            audio.musicVolume shouldBe 0.3f
            audio.soundVolume shouldBe 0.6f
        }
    }
})
