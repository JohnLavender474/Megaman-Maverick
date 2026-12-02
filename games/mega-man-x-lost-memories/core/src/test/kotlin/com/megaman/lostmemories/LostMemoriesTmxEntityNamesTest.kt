package com.megaman.lostmemories

import com.megaman.maverick.game.levels.tmxEntityNamesSpec
import io.kotest.core.spec.style.DescribeSpec
import java.io.File

class LostMemoriesTmxEntityNamesTest :
    DescribeSpec(tmxEntityNamesSpec(LostMemoriesTitle, File("../../../assets/tiled_maps/tmx")))
