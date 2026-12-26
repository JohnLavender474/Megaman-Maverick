package com.megaman.maverick.game.audio

import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedMap
import com.badlogic.gdx.utils.OrderedSet
import com.maverick.game.engine.audio.IAudioManager
import com.maverick.game.engine.audio.SoundRequest
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.time.Timer
import com.megaman.maverick.game.assets.MusicAsset
import com.megaman.maverick.game.assets.SoundAsset
import kotlin.math.max
import kotlin.math.min

class MegaAudioManager(
    private val sounds: OrderedMap<SoundAsset, Sound>, private val music: OrderedMap<MusicAsset, Music>
) : Updatable, IAudioManager {

    companion object {
        const val MIN_VOLUME = 0f
        const val MAX_VOLUME = 1f
        const val DEFAULT_VOLUME = 0.5f
    }

    private class SoundEntry(
        val id: Long,
        var loop: Boolean = false,
        var time: Float = 0f,
        val handle: SoundHandle? = null,
    )

    override var soundVolume: Float = DEFAULT_VOLUME
        set(value) {
            field = value.coerceIn(MIN_VOLUME, MAX_VOLUME)
            for (mapEntry in playingSoundsMap) {
                val sound = sounds[mapEntry.key]
                for (e in mapEntry.value) sound.setVolume(e.id, volumeOf(mapEntry.key, e.handle?.gain ?: 1f))
            }
        }

    override var musicVolume: Float = DEFAULT_VOLUME
        set(value) {
            field = value.coerceIn(MIN_VOLUME, MAX_VOLUME)
            for (m in music.values()) m.volume = musicVolume
        }

    private val soundQueue = OrderedSet<SoundRequest>()
    private val playingSoundsMap = ObjectMap<SoundAsset, Array<SoundEntry>>()
    private val handleQueue = Array<SoundHandle>()
    private var soundsPaused = false

    private var currentMusic: Music? = null
    private var currentMusicAss: MusicAsset? = null
    private var fadeOutMusicTimer: Timer? = null
    private var musicPaused = false

    init {
        musicVolume = DEFAULT_VOLUME
        soundVolume = DEFAULT_VOLUME
    }

    override fun update(delta: Float) {
        soundQueue.forEach { request ->
            val source = request.source as SoundAsset
            val sound = sounds.get(source)

            if (!(request.allowOverlap ?: source.defaultAllowOverlap)) stopEntries(source)
            val id = if (request.loop) sound.loop(volumeOf(source, 1f)) else sound.play(volumeOf(source, 1f))
            addEntry(source, SoundEntry(id, request.loop))
        }
        soundQueue.clear()

        if (!soundsPaused) startQueuedHandles()

        val mapIter = playingSoundsMap.iterator()
        while (mapIter.hasNext()) {
            val mapEntry = mapIter.next()
            val ass = mapEntry.key
            val sound = sounds[ass]
            val entries = mapEntry.value

            val entryIter = entries.iterator()
            while (entryIter.hasNext()) {
                val e = entryIter.next()

                val handle = e.handle
                if (handle != null && !soundsPaused && fadeHandle(handle, delta)) {
                    sound.setVolume(e.id, volumeOf(ass, handle.gain))
                } else if (handle != null && !soundsPaused) {
                    sound.stop(e.id)
                    markStopped(handle)
                    entryIter.remove()
                    continue
                }

                if (e.loop) continue

                e.time += delta
                if (e.time >= ass.seconds) {
                    sound.stop(e.id)
                    if (handle != null) markStopped(handle)
                    entryIter.remove()
                }
            }

            if (entries.size == 0) mapIter.remove()
        }

        if (!musicPaused && fadeOutMusicTimer != null) {
            fadeOutMusicTimer!!.update(delta)

            currentMusic?.volume = musicVolume - (musicVolume * fadeOutMusicTimer!!.getRatio())

            if (fadeOutMusicTimer!!.isFinished()) {
                fadeOutMusicTimer = null

                stopMusic()

                currentMusic = null
                currentMusicAss = null
            }
        }
    }

    override fun playMusic(key: Any?, loop: Boolean) {
        if (key == null) {
            if (currentMusic?.isPlaying != true) currentMusic?.play()
            return
        }

        if (currentMusic?.isPlaying == true) currentMusic?.stop()

        key as MusicAsset

        currentMusic = music.get(key)
        currentMusicAss = key

        if (currentMusic == null) return

        currentMusic!!.let {
            it.isLooping = loop
            it.volume = musicVolume
            it.setOnCompletionListener { key.onCompletion?.invoke(this) }
            it.play()
        }

        musicPaused = false
        fadeOutMusicTimer = null
    }

    fun getCurrentMusicAsset() = currentMusicAss

    fun unsetMusic() {
        currentMusic?.stop()
        currentMusic = null
        currentMusicAss = null
    }

    override fun stopMusic(key: Any?) {
        if (currentMusic?.isPlaying == true) currentMusic?.stop()
        fadeOutMusicTimer = null
        musicPaused = true
    }

    override fun pauseMusic(key: Any?) {
        if (currentMusic?.isPlaying == true) currentMusic?.pause()
        musicPaused = true
    }

    override fun playSound(key: Any?, loop: Boolean) {
        if (key == null) return
        playSound(SoundRequest(key, loop))
    }

    fun playSound(soundRequest: SoundRequest, handle: SoundHandle? = null) {
        if (handle == null) {
            soundQueue.add(soundRequest)
            return
        }

        stop(handle)
        handle.request = soundRequest
        handle.gain = 0f
        handle.state = SoundHandleState.QUEUED
        handleQueue.add(handle)
    }

    fun setTargetGain(handle: SoundHandle, gain: Float, fadeSeconds: Float) {
        handle.targetGain = if (gain.isFinite()) gain.coerceIn(0f, 1f) else 0f
        handle.fadeSeconds = fadeSeconds
    }

    fun stop(handle: SoundHandle) {
        when (handle.state) {
            SoundHandleState.QUEUED -> handleQueue.removeValue(handle, true)
            SoundHandleState.PLAYING -> {
                val ass = handle.request!!.source as SoundAsset
                val entries = playingSoundsMap.get(ass)
                if (entries != null) {
                    for (i in entries.size - 1 downTo 0) if (entries[i].handle === handle) {
                        sounds[ass].stop(entries[i].id)
                        entries.removeIndex(i)
                    }
                    if (entries.size == 0) playingSoundsMap.remove(ass)
                }
            }
            else -> return
        }
        markStopped(handle)
    }

    override fun stopSound(key: Any?) {
        val ass = key as SoundAsset
        stopEntries(ass)
        for (i in handleQueue.size - 1 downTo 0) {
            val handle = handleQueue[i]
            if (handle.request!!.source == ass) {
                handleQueue.removeIndex(i)
                markStopped(handle)
            }
        }
    }

    fun restartSound(sound: SoundAsset) {
        if (isSoundPlaying(sound)) stopSound(sound)
        playSound(
            key = sound,
            loop = false
        )
    }

    override fun pauseSound(key: Any?) = sounds.get(key as SoundAsset).pause()

    fun stopAllLoopingSounds() {
        val mapIter = playingSoundsMap.iterator()
        while (mapIter.hasNext()) {
            val mapEntry = mapIter.next()
            val sound = sounds[mapEntry.key]
            val entries = mapEntry.value

            val entryIter = entries.iterator()
            while (entryIter.hasNext()) {
                val e = entryIter.next()
                if (e.loop) {
                    sound.stop(e.id)
                    e.handle?.let { markStopped(it) }
                    entryIter.remove()
                }
            }

            if (entries.size == 0) mapIter.remove()
        }

        for (i in handleQueue.size - 1 downTo 0) {
            val handle = handleQueue[i]
            if (handle.request!!.loop) {
                handleQueue.removeIndex(i)
                markStopped(handle)
            }
        }
    }

    fun pauseAllSound() {
        soundsPaused = true
        sounds.values().forEach { it.pause() }
    }

    fun resumeAllSound() {
        soundsPaused = false
        sounds.values().forEach { it.resume() }
    }

    fun isSoundPlaying(sound: SoundAsset) = (playingSoundsMap.get(sound)?.size ?: 0) > 0

    private fun startQueuedHandles() {
        for (i in 0 until handleQueue.size) {
            val handle = handleQueue[i]
            val request = handle.request!!
            val source = request.source as SoundAsset
            val sound = sounds.get(source)

            if (!(request.allowOverlap ?: source.defaultAllowOverlap)) stopEntries(source)
            val volume = volumeOf(source, handle.gain)
            val id = if (request.loop) sound.loop(volume) else sound.play(volume)
            if (id == SoundHandle.NO_ID) {
                handle.state = SoundHandleState.FAILED
                continue
            }

            handle.id = id
            handle.state = SoundHandleState.PLAYING
            addEntry(source, SoundEntry(id, request.loop, handle = handle))
        }
        handleQueue.clear()
    }

    private fun fadeHandle(handle: SoundHandle, delta: Float): Boolean {
        val step = if (handle.fadeSeconds <= 0f) 1f else delta / handle.fadeSeconds
        handle.gain = if (handle.gain < handle.targetGain) min(handle.gain + step, handle.targetGain)
        else max(handle.gain - step, handle.targetGain)
        return handle.gain > 0f || handle.targetGain > 0f
    }

    private fun stopEntries(ass: SoundAsset) {
        val entries = playingSoundsMap.get(ass) ?: return
        val sound = sounds.get(ass)
        for (i in 0 until entries.size) {
            val e = entries[i]
            sound.stop(e.id)
            e.handle?.let { markStopped(it) }
        }
        playingSoundsMap.remove(ass)
    }

    private fun addEntry(ass: SoundAsset, entry: SoundEntry) {
        var entries = playingSoundsMap.get(ass)
        if (entries == null) {
            entries = Array()
            playingSoundsMap.put(ass, entries)
        }
        entries.add(entry)
    }

    private fun markStopped(handle: SoundHandle) {
        handle.id = SoundHandle.NO_ID
        handle.state = SoundHandleState.STOPPED
    }

    private fun volumeOf(ass: SoundAsset, gain: Float) = soundVolume * ass.volume * gain

    fun fadeOutMusic(time: Float, onFinished: (() -> Unit)? = null) {
        fadeOutMusicTimer = Timer(time)
        fadeOutMusicTimer!!.setRunOnJustFinished {
            currentMusic?.volume = musicVolume
            onFinished?.invoke()
        }
    }
}
