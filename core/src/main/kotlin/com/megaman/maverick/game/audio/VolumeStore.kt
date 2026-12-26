package com.megaman.maverick.game.audio

import com.badlogic.gdx.Gdx
import com.maverick.game.engine.audio.IAudioManager
import com.maverick.game.engine.common.GameLogger
import com.megaman.maverick.game.PreferenceFiles

class VolumeStore {

    companion object {
        const val TAG = "VolumeStore"
        private const val MUSIC_VOLUME_KEY = "MUSIC_VOLUME"
        private const val SOUND_VOLUME_KEY = "SOUND_VOLUME"
    }

    private fun prefs() = Gdx.app.getPreferences(PreferenceFiles.MEGAMAN_MAVERICK_VOLUMES)

    private fun save(key: String, volume: Float) {
        try {
            val prefs = prefs()
            prefs.putFloat(key, volume)
            prefs.flush()
        } catch (e: Exception) {
            GameLogger.error(TAG, "save(): failed to save $key", e)
        }
    }

    private fun load(key: String): Float? {
        val prefs = prefs()
        if (!prefs.contains(key)) return null
        return try {
            prefs.getFloat(key).takeIf { it.isFinite() }
        } catch (e: NumberFormatException) {
            GameLogger.error(TAG, "load(): the saved $key is not a number", e)
            null
        }
    }

    fun saveMusicVolume(volume: Float) = save(
        key = MUSIC_VOLUME_KEY,
        volume = volume
    )

    fun saveSoundVolume(volume: Float) = save(
        key = SOUND_VOLUME_KEY,
        volume = volume
    )

    fun loadMusicVolume() = load(MUSIC_VOLUME_KEY)

    fun loadSoundVolume() = load(SOUND_VOLUME_KEY)
}

fun applyBootVolumes(
    audio: IAudioManager,
    store: VolumeStore,
    launchMusicVolume: Float?,
    launchSoundVolume: Float?
) {
    audio.musicVolume = launchMusicVolume?.takeIf { it.isFinite() }
        ?: store.loadMusicVolume()
        ?: MegaAudioManager.DEFAULT_VOLUME
    audio.soundVolume = launchSoundVolume?.takeIf { it.isFinite() }
        ?: store.loadSoundVolume()
        ?: MegaAudioManager.DEFAULT_VOLUME
}
