package com.megaman.maverick.game.screens.menus

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputProcessor
import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.controllers.Controller
import com.badlogic.gdx.controllers.ControllerListener
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.maverick.game.engine.input.InputFrameBuilder
import com.maverick.game.engine.players.PlayerSlot
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.controllers.ControllerUtils
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.mockFontLoading
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.FakePreferencesFiles
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.PlayerSettings
import com.megaman.maverick.game.players.PlayerSettingsStore
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll

private const val FRAME = 0.1f
private const val FRAMES_PAST_DELAY = 5
private const val NEW_KEY = Input.Keys.P
private const val NEW_PAD_CODE = 42

private class CaptureRig(private val isKeyboardSettings: Boolean) {
    val settings = PlayerSettings()

    private val players = MegaPlayers()
    private val frames = InputFrameBuilder(MegaControllerButton.entries)
    private var inputProcessor: InputProcessor? = null
    private var padListener: ControllerListener? = null
    private val pad = mockk<Controller>(relaxed = true)
    private val screen: ControllerSettingsScreen

    val isCapturing: Boolean
        get() = if (isKeyboardSettings) inputProcessor != null else padListener != null

    val selectedRow: String?
        get() = screen.getCurrentButtonKey()

    init {
        Gdx.input = mockk<Input>(relaxed = true) {
            every { inputProcessor } answers { this@CaptureRig.inputProcessor }
            every { inputProcessor = any() } answers { this@CaptureRig.inputProcessor = firstArg() }
        }
        every { pad.name } returns "Pad"
        every { pad.addListener(any()) } answers { padListener = firstArg() }
        every { pad.removeListener(any()) } answers { padListener = null }
        mockkObject(ControllerUtils)
        every { ControllerUtils.getController() } returns pad
        val assets = mockk<AssetManager>(relaxed = true)
        val atlas = oneRegionAtlas()
        every { assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        val camera = OrthographicCamera()
        val game = mockk<MegamanMaverickGame>(relaxed = true)
        every { game.assets } returns assets
        every { game.players } returns players
        every { game.getUiCamera() } returns camera

        screen = ControllerSettingsScreen(
            game = game,
            settings = settings,
            store = PlayerSettingsStore(PlayerSlot(0)),
            isKeyboardSettings = isKeyboardSettings
        )
        screen.show()
        repeat(FRAMES_PAST_DELAY) { frame() }
    }

    fun frame(vararg held: MegaControllerButton) {
        val bits = held.fold(0L) { bits, button -> bits or (1L shl button.index) }
        players.inputs[PlayerSlot(0)] = frames.build(bits)
        screen.render(FRAME)
    }

    fun tap(button: MegaControllerButton) {
        frame(button)
        frame()
    }

    fun startCapture(button: MegaControllerButton) {
        screen.setCurrentButtonKey(button.name)
        tap(MegaControllerButton.START)
        frame()
        isCapturing shouldBe true
    }

    fun pressNewCode() {
        if (isKeyboardSettings) inputProcessor!!.keyDown(NEW_KEY) else padListener!!.buttonDown(pad, NEW_PAD_CODE)
        isCapturing shouldBe false
    }

    fun codeOf(button: MegaControllerButton) =
        if (isKeyboardSettings) settings.keyCodes[button.index] else settings.padCodes[button.index]
}

class ControllerSettingsCaptureTest : DescribeSpec({

    beforeEach {
        FakePreferencesFiles().install()
        mockFontLoading()
    }

    afterEach { unmockkAll() }

    listOf(true, false).forEach { isKeyboardSettings ->
        describe(if (isKeyboardSettings) "keyboard settings" else "controller settings") {
            listOf(MegaControllerButton.START, MegaControllerButton.A).forEach { button ->
                it("the release of a new code for $button, held past the delay, does not start the capture again") {
                    val rig = CaptureRig(isKeyboardSettings)
                    rig.startCapture(button)
                    rig.pressNewCode()
                    repeat(FRAMES_PAST_DELAY) { rig.frame(button) }
                    rig.frame()
                    rig.frame()
                    rig.isCapturing shouldBe false
                    rig.codeOf(button) shouldBe if (isKeyboardSettings) NEW_KEY else NEW_PAD_CODE
                }

                it("a new press of $button after that release starts the next capture") {
                    val rig = CaptureRig(isKeyboardSettings)
                    rig.startCapture(button)
                    rig.pressNewCode()
                    repeat(FRAMES_PAST_DELAY) { rig.frame(button) }
                    rig.frame()
                    rig.tap(button)
                    rig.frame()
                    rig.isCapturing shouldBe true
                }
            }

            it("the release of a new code for DOWN, held past the delay, does not move the selection") {
                val rig = CaptureRig(isKeyboardSettings)
                rig.startCapture(MegaControllerButton.DOWN)
                rig.pressNewCode()
                repeat(FRAMES_PAST_DELAY) { rig.frame(MegaControllerButton.DOWN) }
                rig.frame()
                rig.selectedRow shouldBe MegaControllerButton.DOWN.name
                rig.tap(MegaControllerButton.UP)
                rig.selectedRow shouldBe MegaControllerButton.UP.name
            }
        }
    }
})
