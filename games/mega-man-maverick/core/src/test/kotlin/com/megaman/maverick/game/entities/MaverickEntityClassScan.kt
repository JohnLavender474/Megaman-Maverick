package com.megaman.maverick.game.entities

import com.megaman.maverick.game.entities.items.MaverickItems
import com.megaman.maverick.game.titles.MaverickTitle
import com.maverick.game.engine.entities.EntityClassResolver
import com.maverick.game.engine.entities.EntityClassScan

val MAVERICK_ENTITY_CLASS_SCAN = EntityClassScan(
    anchor = MaverickTitle::class.java,
    packageRoot = EntityClassResolver.CORE_PACKAGE_ROOT,
    minClasses = 400,
    notPooled = setOf("${EntityClassResolver.CORE_PACKAGE_ROOT}.blocks.PushableBlock\$InnerBlock"),
    itemDefs = MaverickItems.ALL.toList(),
    titleAssets = MaverickTitle.assets
)
