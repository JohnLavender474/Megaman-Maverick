package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.objects.pairTo

/** Not in the companion of [Met]: its init needs `MetHelmet`, whose companion reads this table. */
val MET_TYPE_FOLDERS = orderedMapOf(
    "" pairTo "Met",
    "Snow" pairTo "SnowMet",
    "Santa" pairTo "SantaMet"
)
