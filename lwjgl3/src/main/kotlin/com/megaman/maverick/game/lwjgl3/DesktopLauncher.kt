package com.megaman.maverick.game.lwjgl3

import com.megaman.maverick.game.desktop.DesktopGame
import com.megaman.maverick.game.desktop.DesktopRunner
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.titles.MaverickTitle

object DesktopLauncher {

    @JvmStatic
    fun main(args: Array<String>) {
        DesktopRunner.run(
            args,
            DesktopGame(
                windowTitle = "Megaman Maverick",
                windowIconPath = "Megaman.png",
                title = MaverickTitle,
                testRunLevel = MaverickLevels.TEST_1.name
            )
        )
    }
}
