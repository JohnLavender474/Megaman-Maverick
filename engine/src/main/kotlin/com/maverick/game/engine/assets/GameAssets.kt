package com.megaman.maverick.game.assets

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap

class GameAssets(title: TitleAssets) {

    val textures = joined(TextureAsset.entries, title.textures)
    val sounds = joined(SoundAsset.entries, title.sounds)
    val music = joined(MusicAsset.entries, title.music)

    private val texturesByName = byName(textures)
    private val soundsByName = byName(sounds)
    private val musicByName = byName(music)

    fun texture(name: String): ITextureAsset = lookUp(texturesByName, name, "texture")

    fun sound(name: String): ISoundAsset = lookUp(soundsByName, name, "sound")

    fun music(name: String): IMusicAsset = lookUp(musicByName, name, "music")

    fun all(): Array<IAsset> {
        val all = Array<IAsset>()
        all.addAll(music)
        all.addAll(sounds)
        all.addAll(textures)
        return all
    }

    private fun <T : IAsset> joined(shared: List<T>, title: Array<T>): Array<T> {
        val joined = Array<T>()
        shared.forEach { joined.add(it) }
        joined.addAll(title)
        return joined
    }

    private fun <T : IAsset> byName(assets: Array<T>): ObjectMap<String, T> {
        val byName = ObjectMap<String, T>()
        for (index in 0 until assets.size) {
            val asset = assets[index]
            require(!byName.containsKey(asset.name)) {
                "Two assets are named ${asset.name}: a title asset must not repeat the name of a shared asset"
            }
            byName.put(asset.name, asset)
        }
        return byName
    }

    private fun <T : IAsset> lookUp(byName: ObjectMap<String, T>, name: String, kind: String): T =
        byName[name.uppercase()] ?: throw IllegalArgumentException(
            "No $kind asset is named ${name.uppercase()} in the shared list or the title's list (IGameTitle.assets)"
        )
}
