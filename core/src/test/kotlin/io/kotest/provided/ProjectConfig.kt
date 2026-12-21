package io.kotest.provided

import com.badlogic.gdx.utils.Array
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

object ProjectConfig : AbstractProjectConfig() {

    private val CLEAR_ALL = MockKGateway.ClearOptions(
        answers = true,
        recordedCalls = true,
        childMocks = true,
        verificationMarks = false,
        exclusionRules = false
    )

    private fun clearMocksAfterSpec() =
        JvmMockKGateway.defaultImplementation.stubRepo.allStubs.forEach { it.clear(CLEAR_ALL) }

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
