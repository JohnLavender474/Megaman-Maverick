package com.megaman.lostmemories.entities

import com.megaman.lostmemories.LostMemoriesTitle
import com.megaman.lostmemories.entities.items.LostMemoriesItems
import com.megaman.maverick.game.entities.EntityClassScan

val LOST_MEMORIES_ENTITY_CLASS_SCAN = EntityClassScan(
    anchor = LostMemoriesTitle::class.java,
    packageRoot = LostMemoriesTitle.ENTITY_PACKAGE_ROOT,
    minClasses = 10,
    notPooled = emptySet(),
    itemDefs = LostMemoriesItems.ALL.toList(),
    titleAssets = LostMemoriesTitle.assets
)
