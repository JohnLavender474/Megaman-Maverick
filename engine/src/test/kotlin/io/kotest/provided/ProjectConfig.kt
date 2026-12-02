package io.kotest.provided

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.utils.GameObjectPools
import io.kotest.core.config.AbstractProjectConfig
import io.kotest.core.extensions.Extension
import io.kotest.core.listeners.AfterEachListener
import io.kotest.core.listeners.AfterSpecListener
import io.kotest.core.spec.Spec
import io.kotest.core.test.TestCase
import io.kotest.core.test.TestResult
import io.mockk.MockKGateway
import io.mockk.impl.JvmMockKGateway
import kotlin.reflect.full.isSubclassOf

object ProjectConfig : AbstractProjectConfig() {

    private val CACHED_ASSET_TYPES = gdxArrayOf(Texture::class, TextureRegion::class, TextureAtlas::class)

    private val CLEAR_ALL = MockKGateway.ClearOptions(
        answers = true,
        recordedCalls = true,
        childMocks = true,
        verificationMarks = false,
        exclusionRules = false
    )

    private val CLEAR_CALLS = CLEAR_ALL.copy(answers = false, childMocks = false)

    // TODO: the asset mocks keep their answers, because about 320 entity classes cache their texture regions in a
    //  companion map, filled once from the first spec's mocks; clear them too (and release the mocks with MockK
    //  1.14.12 clearAllStubsFromMemory) after item 028; see ticket #423
    private fun clearMocksAfterSpec() = JvmMockKGateway.defaultImplementation.stubRepo.allStubs.forEach { stub ->
        val cachedAsset = CACHED_ASSET_TYPES.any { stub.type.isSubclassOf(it) }
        stub.clear(if (cachedAsset) CLEAR_CALLS else CLEAR_ALL)
    }

    private fun unregisterEntities() {
        val registered = Array<MegaGameEntity>()
        MegaGameEntities.forEach { registered.add(it) }
        registered.forEach { MegaGameEntities.remove(it) }
    }

    override fun extensions(): List<Extension> = listOf(object : AfterSpecListener, AfterEachListener {
        override suspend fun afterEach(testCase: TestCase, result: TestResult) =
            repeat(GameObjectPools.SCRATCH_LIFETIME_FRAMES) { GameObjectPools.performNextReclaim() }

        override suspend fun afterSpec(spec: Spec) {
            clearMocksAfterSpec()
            unregisterEntities()
        }
    })
}
