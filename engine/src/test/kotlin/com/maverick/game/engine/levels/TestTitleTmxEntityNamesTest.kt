package com.maverick.game.engine.levels

import com.maverick.game.engine.titles.TestGameTitle
import io.kotest.core.spec.style.DescribeSpec
import java.io.File

class TestTitleTmxEntityNamesTest : DescribeSpec(tmxEntityNamesSpec(TestGameTitle, File("../assets/tiled_maps/tmx")))
