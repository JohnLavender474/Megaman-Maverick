package com.maverick.game.engine.entities

import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.interfaces.IPropertizable
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.components.IComponentBucket
import com.maverick.game.engine.components.IGameComponent
import com.maverick.game.engine.entities.contracts.IDestroyable
import kotlin.reflect.KClass

interface IGameEntity : IComponentBucket, IPropertizable, Initializable, IDestroyable {

    val components: OrderedMap<KClass<out IGameComponent>, IGameComponent>
    /**
     * Only GameEngine writes it. It changes at once on spawn() or destroy(); the entity joins or leaves the engine and
     * its systems at the next update().
     */
    var existenceState: EntityExistenceState
    var initialized: Boolean

    /**
     * Runs after init() and before the spawn is queued. Read no per-spawn state (on a pooled reuse it is from the last
     * life) and write nothing: set per-spawn fields in onSpawn.
     */
    fun canSpawn(spawnProps: Properties): Boolean

    fun onSpawnQueued() {}

    /**
     * Runs on each spawn. A pooled entity is reused, so reset all per-spawn state here, not in init() or a constructor.
     */
    fun onSpawn(spawnProps: Properties)

    fun onDestroyQueued() {}

    fun onDestroy()
}
