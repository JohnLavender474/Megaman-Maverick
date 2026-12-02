package com.megaman.maverick.game.smoketests

import com.megaman.maverick.game.levels.LevelDefinition
import com.megaman.maverick.game.levels.TmxMap
import com.megaman.maverick.game.screens.levels.tiled.layers.SpawnersLayerBuilder
import com.megaman.maverick.game.titles.IGameTitle
import io.kotest.core.spec.style.DescribeSpec
import java.io.File

private const val MAX_FRAMES_TO_PLAYER_LIVE = 300
private const val FRAMES_AFTER_PLAYER_LIVE = 60

private fun unresolvedSpawnerMessage(name: String?, layerName: String) =
    "Failed to create spawner for entity: name=$name, layer.name=$layerName"

fun levelStartSmokeSpec(
    title: IGameTitle,
    tmxDir: File = File("tiled_maps/tmx"),
    knownUnresolved: Set<String> = emptySet()
): DescribeSpec.() -> Unit = {

    val levels = title.levels.values().toList()
    var harness: LevelStartHarness? = null

    afterSpec { harness?.dispose() }

    fun expectedErrors(level: LevelDefinition): MutableList<String> {
        val ids = knownUnresolved
            .filter { it.substringBefore(':') == level.tmxMapSource }
            .map { it.substringAfter(':').toInt() }
        if (ids.isEmpty()) return ArrayList()
        val map = TmxMap(File(tmxDir, level.tmxMapSource))
        return ids.mapTo(ArrayList()) { id ->
            val mapObject = requireNotNull(map.objectsById[id]) { "${level.tmxMapSource}: no object id=$id" }
            unresolvedSpawnerMessage(mapObject.name, mapObject.layerName)
        }
    }

    fun startProblem(level: LevelDefinition): AssertionError? {
        val current = harness ?: LevelStartHarness(title).also { harness = it }
        current.errors.clear()
        val result = runCatching {
            current.startLevelAndCheckPlayerLive(level, MAX_FRAMES_TO_PLAYER_LIVE, FRAMES_AFTER_PLAYER_LIVE)
        }
        val thrown = result.exceptionOrNull()
        val expected = expectedErrors(level)
        val errors = current.errors.filterNot { it.tag == SpawnersLayerBuilder.TAG && expected.remove(it.message) }
        if (thrown != null) {
            harness = null
            runCatching { current.dispose() }.exceptionOrNull()?.let(thrown::addSuppressed)
        }
        val name = level.name
        return when {
            thrown != null -> AssertionError("$name: the level start threw; logged errors: $errors", thrown)
            errors.isNotEmpty() -> AssertionError("$name: logged errors:\n${errors.joinToString("\n")}")
            !result.getOrThrow() -> AssertionError("$name: no player is live after $MAX_FRAMES_TO_PLAYER_LIVE frames")
            else -> null
        }
    }

    describe("the levels of ${title::class.simpleName}") {
        levels.forEach { level ->
            it("${level.name} starts, the player beams in and $FRAMES_AFTER_PLAYER_LIVE frames run") {
                startProblem(level)?.let { throw it }
            }
        }
    }
}
