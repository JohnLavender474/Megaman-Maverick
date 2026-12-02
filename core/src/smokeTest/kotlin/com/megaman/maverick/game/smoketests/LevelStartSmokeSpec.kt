package com.megaman.maverick.game.smoketests

import com.megaman.maverick.game.titles.IGameTitle
import io.kotest.assertions.fail
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty

private const val KNOWN_LEVEL_FAILURES = "/known-level-start-failures.txt"
private const val MAX_FRAMES_TO_PLAYER_LIVE = 300
private const val FRAMES_AFTER_PLAYER_LIVE = 60

private fun knownLevelFailures(): Set<String> {
    val file = requireNotNull(LevelStartHarness::class.java.getResource(KNOWN_LEVEL_FAILURES)) { KNOWN_LEVEL_FAILURES }
    return file.readText().lines().map { it.substringBefore('#').trim() }.filter { it.isNotEmpty() }.toSet()
}

fun levelStartSmokeSpec(title: IGameTitle): DescribeSpec.() -> Unit = {

    val levels = title.levels.values().toList()
    val knownFailures = knownLevelFailures()
    val harnessHolder = lazy { LevelStartHarness(title) }
    val harness by harnessHolder

    afterSpec { if (harnessHolder.isInitialized()) harness.dispose() }

    fun startProblem(name: String): AssertionError? {
        harness.errors.clear()
        val result = runCatching {
            harness.startLevelAndCheckPlayerLive(title.levels[name], MAX_FRAMES_TO_PLAYER_LIVE, FRAMES_AFTER_PLAYER_LIVE)
        }
        val thrown = result.exceptionOrNull()
        val errors = harness.errors.toList()
        return when {
            thrown != null -> AssertionError("$name: the level start threw; logged errors: $errors", thrown)
            errors.isNotEmpty() -> AssertionError("$name: logged errors:\n${errors.joinToString("\n")}")
            !result.getOrThrow() -> AssertionError("$name: no player is live after $MAX_FRAMES_TO_PLAYER_LIVE frames")
            else -> null
        }
    }

    describe("the levels of ${title::class.simpleName}") {
        it("include every level on the known-failures list") {
            val names = levels.map { it.name }.toSet()
            withClue("Listed levels that do not exist") { (knownFailures - names).shouldBeEmpty() }
        }

        levels.forEach { level ->
            it("${level.name} starts, the player beams in and $FRAMES_AFTER_PLAYER_LIVE frames run") {
                val problem = startProblem(level.name)
                when {
                    level.name in knownFailures && problem == null ->
                        fail("${level.name} now passes. Remove it from $KNOWN_LEVEL_FAILURES.")

                    level.name !in knownFailures && problem != null -> throw problem
                }
            }
        }
    }
}
