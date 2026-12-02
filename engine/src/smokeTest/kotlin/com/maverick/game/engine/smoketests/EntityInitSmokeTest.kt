package com.megaman.maverick.game.smoketests

import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.CORE_ENTITY_CLASS_SCAN
import com.megaman.maverick.game.entities.ClassKey
import com.megaman.maverick.game.entities.EntityKey
import com.megaman.maverick.game.entities.EntityClassScan
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.TagsComponent
import io.kotest.assertions.fail
import io.kotest.assertions.withClue
import io.kotest.core.spec.Order
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual

private const val KNOWN_FAILURES = "/known-entity-failures.txt"
private const val EXPECTED_TAGS = "/entity-tags.txt"

private fun knownFailures(): Set<String> {
    val file = requireNotNull(HeadlessHarness::class.java.getResource(KNOWN_FAILURES)) { KNOWN_FAILURES }
    return file.readText().lines().map { it.substringBefore('#').trim() }.filter { it.isNotEmpty() }.toSet()
}

private fun expectedTags(): Map<String, List<String>> {
    val file = requireNotNull(HeadlessHarness::class.java.getResource(EXPECTED_TAGS)) { EXPECTED_TAGS }
    return file.readText().lines().filter { it.isNotBlank() }.associate { line ->
        line.substringBefore(':').trim() to line.substringAfter(':').split(',').map { it.trim() }
    }
}

private fun TagsComponent.toList() = (0 until size).map { get(it) }

fun entityInitSmokeSpec(scan: EntityClassScan): DescribeSpec.() -> Unit = {

    check(!LevelStartHarness.createdInThisJvm) {
        "A level-start harness ran before this spec: the entity region caches hold its regions (see SmokeSpecOrder.kt)"
    }
    val harness = HeadlessHarness(scan.titleAssets)
    val classes = scan.concreteEntityClasses()
    val knownFailures = knownFailures()
    val expectedTags = expectedTags()

    afterSpec { harness.dispose() }

    fun initProblem(id: String, key: EntityKey<out MegaGameEntity>): AssertionError? {
        harness.regionMisses.clear()
        val entity = MegaEntityFactory.fetch(key)
        val thrown = runCatching { entity.init() }.exceptionOrNull()
        if (thrown == null && entity is AbstractBoss) {
            val bits = harness.assets.getTextureAtlas(TextureAsset.BITS.source)
            entity.healthBarRegions.forEach { bits.findRegion(it) }
        }
        val misses = harness.regionMisses
        val tags = entity.getComponent(TagsComponent::class)?.toList()
        val expected = expectedTags[id]
        return when {
            thrown != null -> AssertionError("$id: init() threw, missing regions: $misses", thrown)
            misses.isNotEmpty() -> AssertionError("$id: missing regions: $misses")
            tags != expected -> AssertionError("$id: tags $tags, expected $expected (see $EXPECTED_TAGS)")
            else -> null
        }
    }

    fun checkInit(id: String, key: EntityKey<out MegaGameEntity>) {
        val problem = initProblem(id, key)
        when {
            id in knownFailures && problem == null -> fail("$id now passes. Remove it from $KNOWN_FAILURES.")
            id !in knownFailures && problem != null -> throw problem
        }
    }

    describe("the entity classes") {
        it("are found by the scan") {
            classes.size shouldBeGreaterThanOrEqual scan.minClasses
        }

        it("include every class on the known-failures list") {
            val ids = classes.map { scan.entityId(it) }.toSet() + scan.itemDefs.map { scan.itemId(it) }
            withClue("Listed classes that do not exist") { (knownFailures - ids).shouldBeEmpty() }
        }
    }

    describe("every concrete entity class") {
        classes.forEach { clazz ->
            val id = scan.entityId(clazz)
            it("$id builds and runs init()") {
                checkInit(id, ClassKey.of(clazz))
            }
        }
    }

    describe("every item def") {
        scan.itemDefs.forEach { def ->
            val id = scan.itemId(def)
            it("$id builds and runs init()") {
                checkInit(id, def)
            }
        }
    }
}

@Order(SMOKE_SPEC_ORDER_ENTITY_INIT)
class EntityInitSmokeTest : DescribeSpec(entityInitSmokeSpec(CORE_ENTITY_CLASS_SCAN))
