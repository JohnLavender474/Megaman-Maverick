package com.megaman.maverick.game.levels

import com.megaman.maverick.game.titles.TestGameTitle
import io.kotest.core.spec.style.DescribeSpec
import java.io.File

class TestTitleTmxEntityNamesTest : DescribeSpec(tmxEntityNamesSpec(TestGameTitle, File("../assets/tiled_maps/tmx")))
