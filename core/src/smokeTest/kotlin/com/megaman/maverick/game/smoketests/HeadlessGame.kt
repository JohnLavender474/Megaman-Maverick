package com.megaman.maverick.game.smoketests

import com.badlogic.gdx.Application
import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Preferences
import com.badlogic.gdx.backends.headless.HeadlessApplication
import com.badlogic.gdx.backends.headless.HeadlessPreferences
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics
import com.badlogic.gdx.backends.headless.mock.input.MockInput
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.GL20
import com.maverick.game.engine.players.PlayerSlot
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.LaunchOptions
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.MegamanMaverickGameParams
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.state.Performance
import java.io.File
import java.lang.reflect.Proxy
import java.nio.IntBuffer

/** The whole game with no window, no sound and no saved preferences; the test calls each frame. */
class HeadlessGame(options: LaunchOptions) {

    companion object {
        const val FRAME = 1f / 60f
        private const val LOAD_FRAMES = 100_000
    }

    val game = MegamanMaverickGame(MegamanMaverickGameParams().also {
        it.performance = Performance.MEDIUM
        it.pathfinding = "sync"
        it.launchOptions = options
    })
    val held = HashSet<MegaControllerButton>()
    val megaman: Megaman
        get() = game.players.get(PlayerSlot(0)) as Megaman
    var frames = 0
        private set

    private val application = HeadlessApplication(object : ApplicationAdapter() {})
    private val preferencesFile = File.createTempFile("headless-game", ".xml").also { it.delete() }

    init {
        Gdx.app = object : Application by application {
            override fun getPreferences(name: String): Preferences = HeadlessPreferences(FileHandle(preferencesFile))
        }
        Gdx.graphics = object : MockGraphics() {
            override fun getDeltaTime() = FRAME
            override fun getWidth() = (ConstVals.VIEW_WIDTH * ConstVals.PPM).toInt()
            override fun getHeight() = (ConstVals.VIEW_HEIGHT * ConstVals.PPM).toInt()
        }
        Gdx.input = object : MockInput() {
            override fun isKeyPressed(key: Int) = held.any { it.defaultKeyboardKey == key }
        }
        Gdx.gl20 = silentGl()
        Gdx.gl = Gdx.gl20
        game.create()
        var loading = 0
        while (game.currentScreen == null) {
            check(loading++ < LOAD_FRAMES) { "The game did not finish its loading" }
            game.render()
        }
    }

    fun frame() {
        game.render()
        frames++
    }

    fun until(seconds: Float, each: () -> Unit = {}, done: () -> Boolean): Boolean {
        repeat((seconds / FRAME).toInt()) {
            if (done()) return true
            each()
            frame()
        }
        return done()
    }

    fun dispose() {
        game.dispose()
        application.exit()
        preferencesFile.delete()
    }

    private fun silentGl() = Proxy.newProxyInstance(
        GL20::class.java.classLoader, arrayOf(GL20::class.java)
    ) { _, method, args ->
        when (method.name) {
            "glGetShaderiv" -> (args[2] as IntBuffer).put(0, 1)
            "glGetProgramiv" -> (args[2] as IntBuffer).put(0, if (args[1] == GL20.GL_LINK_STATUS) 1 else 0)
            "glCheckFramebufferStatus" -> return@newProxyInstance GL20.GL_FRAMEBUFFER_COMPLETE
        }
        when (method.returnType) {
            Int::class.javaPrimitiveType -> if (method.name == "glGetError") 0 else 1
            Boolean::class.javaPrimitiveType -> false
            String::class.java -> ""
            else -> null
        }
    } as GL20
}
