package com.megaman.maverick.game.entities

import com.megaman.maverick.game.entities.items.MaverickItems
import com.megaman.maverick.game.titles.MaverickTitle

val MAVERICK_ENTITY_CLASS_SCAN = EntityClassScan(
    anchor = MaverickTitle::class.java,
    packageRoot = EntityClassResolver.CORE_PACKAGE_ROOT,
    minClasses = 378,
    notPooled = emptySet(),
    itemDefs = MaverickItems.ALL.toList()
)
