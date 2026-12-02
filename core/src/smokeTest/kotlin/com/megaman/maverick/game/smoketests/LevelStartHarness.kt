package com.megaman.maverick.game.smoketests

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessApplication
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics
import com.badlogic.gdx.graphics.GL20
import com.maverick.game.engine.common.GameLogLevel
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.LogReceiver
import com.megaman.maverick.game.LaunchOptions
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.MegamanMaverickGameParams
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.levels.LevelDefinition
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.titles.IGameTitle
import java.lang.reflect.Proxy
import java.nio.IntBuffer

class LevelStartHarness(title: IGameTitle) {

    companion object {
        const val FRAME_DELTA = 1f / 60f
        private const val NO_SCREEN = "LEVEL_START_SMOKE_TEST_NO_SCREEN"
        private const val PREFERENCES_DIRECTORY = ".prefs/level-start-smoke-test/"
    }

    val errors = ArrayList<String>()

    private val application: HeadlessApplication
    private val game: MegamanMaverickGame
    private val errorReceiver = object : LogReceiver {
        override fun receive(
            fullMessage: String,
            time: String,
            level: GameLogLevel,
            tag: String,
            message: String,
            throwable: Throwable?
        ) {
            if (level == GameLogLevel.ERROR) errors.add("$tag | $message" + (throwable?.let { " | $it" } ?: ""))
        }
    }

    init {
        val config = HeadlessApplicationConfiguration()
        config.updatesPerSecond = -1
        config.preferencesDirectory = PREFERENCES_DIRECTORY
        application = HeadlessApplication(object : ApplicationAdapter() {}, config)
        Gdx.graphics = FixedDeltaGraphics()
        val gl = mockGl20()
        Gdx.gl = gl
        Gdx.gl20 = gl
        MegaEntityFactory.reset()
        GameLogger.logReceivers.add(errorReceiver)
        val params = MegamanMaverickGameParams()
        params.title = title
        params.performance = Performance.HIGH
        params.pathfinding = "sync"
        params.musicVolume = 0f
        params.soundVolume = 0f
        params.launchOptions = LaunchOptions(level = title.levels.keys().first(), autoPerf = false, randSeed = "1")
        game = MegamanMaverickGame(params)
        game.create()
        while (game.currentScreen == null) game.render()
        game.setCurrentScreen(NO_SCREEN)
    }

    fun startLevelAndCheckPlayerLive(
        level: LevelDefinition,
        maxFramesToPlayerLive: Int,
        framesAfterPlayerLive: Int
    ): Boolean {
        try {
            game.startLevel(level)
            var frames = 0
            while (game.players.firstLive() == null && frames < maxFramesToPlayerLive) {
                game.render()
                frames++
            }
            if (game.players.firstLive() == null) return false
            repeat(framesAfterPlayerLive) { game.render() }
            return true
        } finally {
            game.setCurrentScreen(NO_SCREEN)
        }
    }

    fun dispose() {
        GameLogger.logReceivers.removeValue(errorReceiver, true)
        game.dispose()
        MegaEntityFactory.reset()
        application.exit()
    }

    private class FixedDeltaGraphics : MockGraphics() {
        override fun getDeltaTime() = FRAME_DELTA
    }

    private fun mockGl20(): GL20 {
        var nextHandle = 1
        return Proxy.newProxyInstance(GL20::class.java.classLoader, arrayOf(GL20::class.java)) { _, method, args ->
            when {
                method.name == "glGetShaderiv" || method.name == "glGetProgramiv" -> {
                    val status = args[1] == GL20.GL_COMPILE_STATUS || args[1] == GL20.GL_LINK_STATUS
                    (args[2] as IntBuffer).put(0, if (status) 1 else 0)
                    null
                }

                method.name == "glCheckFramebufferStatus" -> GL20.GL_FRAMEBUFFER_COMPLETE
                method.returnType == Int::class.javaPrimitiveType &&
                    (method.name.startsWith("glGen") || method.name.startsWith("glCreate")) -> nextHandle++

                method.returnType == Int::class.javaPrimitiveType -> 0
                method.returnType == Float::class.javaPrimitiveType -> 0f
                method.returnType == Boolean::class.javaPrimitiveType -> false
                method.returnType == String::class.java -> ""
                else -> null
            }
        } as GL20
    }
}
