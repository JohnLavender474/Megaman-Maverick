package com.megaman.maverick.game.utils.misc

import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.extensions.toInt
import com.maverick.game.engine.common.extensions.toObjectSet
import com.maverick.game.engine.common.objects.Properties
import com.megaman.maverick.game.ConstKeys

object LightSourceUtils {

    /** Adds the comma-separated darkness keys of the [ConstKeys.KEYS] prop, if any, to [keys]. */
    fun loadLightSourceKeysFromProps(keys: ObjectSet<Int>, props: Properties) {
        props
            .get(ConstKeys.KEYS, String::class)
            ?.replace(Regex("\\s+"), "")
            ?.split(",")
            ?.map { it.toInt() }
            ?.toObjectSet()
            ?.let { keys.addAll(it) }
    }
}
