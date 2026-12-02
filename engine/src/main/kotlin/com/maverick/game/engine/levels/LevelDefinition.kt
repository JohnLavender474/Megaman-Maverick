package com.maverick.game.engine.levels

import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.assets.IAsset
import com.maverick.game.engine.assets.IMusicAsset
import com.maverick.game.engine.players.IPlayerCharacter

data class LevelDefinition(
    override val name: String,
    val type: String,
    val tmxMapSource: String,
    val screenOnCompletion: (LevelState) -> String,
    val music: IMusicAsset? = null,
    val mugshotAtlas: String? = null,
    val mugshotRegion: String? = null,
    val levelOverride: LevelOverride? = null,
    val characters: Set<IPlayerCharacter>,
    val hasLowGravity: Boolean = false,
    val isAirless: Boolean = false,
    val heartTanksGiveLight: Boolean = false
) : IAsset {

    companion object {
        const val TMX_SOURCE_PREFIX = "tiled_maps/tmx/"
    }

    override val source: String
        get() = "${TMX_SOURCE_PREFIX}${tmxMapSource}"
    override val assClass: Class<*>
        get() = TiledMap::class.java

    fun getFormattedName() = name.replace("_", " ")

    override fun toString() = name
}

fun levelsByName(vararg levels: LevelDefinition): OrderedMap<String, LevelDefinition> {
    val byName = OrderedMap<String, LevelDefinition>()
    levels.forEach { level ->
        if (byName.containsKey(level.name)) throw IllegalArgumentException("Two levels have the name ${level.name}")
        byName.put(level.name, level)
    }
    return byName
}
