package com.megaman.maverick.game.levels

import com.megaman.maverick.game.entities.ClassKey
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.special.GauntletMaster
import com.megaman.maverick.game.titles.MaverickTitle
import io.kotest.core.spec.style.DescribeSpec
import java.io.File

private val GAUNTLET_WAVE_RULE = TmxPropertyNameRule { owner, map, problems ->
    val names = ArrayList<TmxEntityName>()
    owner.properties.keys.filter { GauntletMaster.WAVE_KEY_REGEX.matches(it) }.forEach { key ->
        val refId = owner.objectRef(key)
        val name = if (refId == null) null else map.objectsById[refId]?.name
        if (name == null) {
            problems.add("$owner: $key is not a reference to a named object")
            return@forEach
        }
        names.add(TmxEntityName(EntityType.ENEMY, name, "$owner, property $key"))
    }
    names
}

class MaverickTmxEntityNamesTest : DescribeSpec(
    tmxEntityNamesSpec(
        title = MaverickTitle,
        tmxDir = File("../../../assets/tiled_maps/tmx"),
        propertyRules = mapOf(ClassKey.of(GauntletMaster::class) to GAUNTLET_WAVE_RULE),
        knownUnresolved = knownUnresolvedTmxObjects("/known-unresolved-tmx-objects.txt")
    )
)
