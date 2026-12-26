package com.megaman.maverick.game.smoketests

import com.badlogic.gdx.Application
import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputProcessor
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
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.state.Performance
import java.io.File
import java.lang.reflect.Proxy
import java.nio.IntBuffer
import kotlin.io.path.createTempDirectory

/**
 * The whole game with no window and no sound; the test calls each frame.
 *
 * @param preferencesFolder holds the saved preferences. The caller owns it, and [dispose] keeps it, so that a later game
 * can read it. With `null`, the game uses a temporary folder that [dispose] deletes.
 */
class HeadlessGame(options: LaunchOptions, private val preferencesFolder: File? = null) {

    companion object {
        const val FRAME = 1f / 60f
        private const val LOAD_FRAMES = 100_000
    }

    val game = MegamanMaverickGame(MegamanMaverickGameParams().also {
        it.performance = Performance.MEDIUM
        it.pathfinding = "sync"
        it.launchOptions = options
    })

    /** The key codes (`Input.Keys`) that are down; a change takes effect in the next [frame]. */
    val held = LinkedHashSet<Int>()
    val megaman: Megaman
        get() = game.players.get(PlayerSlot(0)) as Megaman
    var frames = 0
        private set

    private val application = HeadlessApplication(object : ApplicationAdapter() {})
    private val folder = preferencesFolder ?: createTempDirectory("headless-game").toFile()
    private val preferences = HashMap<String, Preferences>()
    private var delivered = emptySet<Int>()

    init {
        Gdx.app = object : Application by application {
            override fun getPreferences(name: String): Preferences = preferences.getOrPut(name) {
                HeadlessPreferences(FileHandle(File(folder, name)))
            }
        }
        Gdx.graphics = object : MockGraphics() {
            override fun getDeltaTime() = FRAME
            override fun getWidth() = (ConstVals.VIEW_WIDTH * ConstVals.PPM).toInt()
            override fun getHeight() = (ConstVals.VIEW_HEIGHT * ConstVals.PPM).toInt()
        }
        Gdx.input = object : MockInput() {
            private var processor: InputProcessor? = null

            override fun isKeyPressed(key: Int) = key in held
            override fun getInputProcessor() = processor
            override fun setInputProcessor(processor: InputProcessor?) {
                this.processor = processor
            }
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
        sendKeyEvents()
        game.render()
        frames++
    }

    /** The menus act on the release, so the last frame runs with [key] up. */
    fun tap(key: Int, frames: Int = 1) {
        held.add(key)
        repeat(frames) { frame() }
        held.remove(key)
        frame()
    }

    fun until(seconds: Float, each: () -> Unit = {}, done: () -> Boolean): Boolean {
        repeat((seconds / FRAME).toInt()) {
            if (done()) return true
            each()
            frame()
        }
        return done()
    }

    /** [MegaEntityFactory] is global: without its reset, the next game gets pooled entities of this one. */
    fun dispose() {
        game.dispose()
        MegaEntityFactory.reset()
        application.exit()
        if (preferencesFolder == null) folder.deleteRecursively()
    }

    /** As in LWJGL3, one processor gets all events of a frame, also when an event sets another processor. */
    private fun sendKeyEvents() {
        val released = delivered - held
        val pressed = held - delivered
        delivered = held.toSet()
        val processor = Gdx.input.inputProcessor ?: return
        released.forEach { processor.keyUp(it) }
        pressed.forEach { processor.keyDown(it) }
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
