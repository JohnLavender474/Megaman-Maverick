package com.megaman.maverick.game.levels

import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.utils.OrderedMap
import com.megaman.maverick.game.assets.IAsset
import com.megaman.maverick.game.assets.MusicAsset
import com.megaman.maverick.game.players.PlayerCharacter

data class LevelDefinition(
    val name: String,
    val type: String,
    val tmxMapSource: String,
    val screenOnCompletion: (LevelState) -> String,
    val music: MusicAsset? = null,
    val mugshotAtlas: String? = null,
    val mugshotRegion: String? = null,
    val levelOverride: LevelOverride? = null,
    val characters: Set<PlayerCharacter> = setOf(PlayerCharacter.MEGAMAN),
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
