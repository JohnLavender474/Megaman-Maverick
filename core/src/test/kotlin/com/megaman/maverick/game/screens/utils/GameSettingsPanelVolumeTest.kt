package com.megaman.maverick.game.screens.utils

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.enums.Direction
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.MusicAsset
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.audio.MegaAudioManager
import com.megaman.maverick.game.audio.VolumeStore
import com.megaman.maverick.game.audio.volumeTenths
import com.megaman.maverick.game.mockFontLoading
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.FakePreferencesFiles
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll

class GameSettingsPanelVolumeTest : DescribeSpec({

    lateinit var audio: MegaAudioManager
    lateinit var store: VolumeStore
    lateinit var panel: GameSettingsPanel

    beforeEach {
        FakePreferencesFiles().install()
        mockFontLoading()
        audio = MegaAudioManager(OrderedMap<SoundAsset, Sound>(), OrderedMap<MusicAsset, Music>())
        store = VolumeStore()
        val assets = mockk<AssetManager>(relaxed = true)
        val atlas = oneRegionAtlas()
        every { assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        val game = mockk<MegamanMaverickGame>(relaxed = true)
        every { game.assets } returns assets
        every { game.audio } returns audio
        every { game.volumeStore } returns store
        panel = GameSettingsPanel(game, onBack = {})
        panel.init()
    }

    afterEach { unmockkAll() }

    class VolumeRow(val key: String, val read: () -> Float, val write: (Float) -> Unit, val saved: () -> Float?)

    val rows = listOf(
        VolumeRow(
            key = GameSettingsPanel.MUSIC_VOLUME_KEY,
            read = { audio.musicVolume },
            write = { audio.musicVolume = it },
            saved = { store.loadMusicVolume() }
        ),
        VolumeRow(
            key = GameSettingsPanel.EFFECTS_VOLUME_KEY,
            read = { audio.soundVolume },
            write = { audio.soundVolume = it },
            saved = { store.loadSoundVolume() }
        )
    )

    rows.forEach { row ->
        describe(row.key) {
            fun shownAfter(direction: Direction, presses: Int) = (0 until presses).map {
                panel.buttons[row.key].onNavigate(direction, 0f)
                volumeTenths(row.read())
            }

            it("LEFT shows each whole step from 8 down to 0, then wraps to 10") {
                row.write(0.8f)

                shownAfter(Direction.LEFT, 10) shouldBe listOf(7, 6, 5, 4, 3, 2, 1, 0, 10, 9)
            }

            it("RIGHT shows each whole step from 0 up to 10, then wraps to 0") {
                row.write(0f)

                shownAfter(Direction.RIGHT, 12) shouldBe listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 0, 1)
            }

            it("saves the new volume on LEFT and on RIGHT, and not the other volume") {
                row.write(0.8f)

                panel.buttons[row.key].onNavigate(Direction.LEFT, 0f)
                row.saved() shouldBe 0.7f

                panel.buttons[row.key].onNavigate(Direction.RIGHT, 0f)
                row.saved() shouldBe 0.8f
                rows.first { it.key != row.key }.saved() shouldBe null
            }
        }
    }
})
