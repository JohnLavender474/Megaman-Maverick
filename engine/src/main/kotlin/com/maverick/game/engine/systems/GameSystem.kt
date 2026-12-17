package com.maverick.game.engine.systems

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.Disposable
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.interfaces.Resettable
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.objects.ImmutableCollection
import com.maverick.game.engine.common.objects.MutableOrderedSet
import com.maverick.game.engine.components.IGameComponent
import com.maverick.game.engine.entities.IGameEntity
import kotlin.reflect.KClass

abstract class GameSystem(
    private val componentMask: ObjectSet<KClass<out IGameComponent>>,
    private val entities: MutableOrderedSet<IGameEntity> = MutableOrderedSet()
) : Updatable, Resettable, Disposable {

    companion object {
        const val TAG = "GameSystem"

        private fun buildComponentMaskFromVarArgs(
            componentMask: kotlin.Array<out KClass<out IGameComponent>>
        ): ObjectSet<KClass<out IGameComponent>> {
            val set = ObjectSet<KClass<out IGameComponent>>()
            componentMask.forEach { set.add(it) }
            return set
        }
    }

    private val entitiesToAdd = Array<IGameEntity>()
    private val entitiesToRemove = Array<IGameEntity>()
    private val processedEntities = MutableOrderedSet<IGameEntity>()

    protected val disposables = Array<Disposable>()

    var on = true

    /**
     * The entities that this system skips: null skips none. [process] gets only the entities that are not skipped,
     * unless [handlesSkippedEntities] is true; then [process] gets all of them and asks [isSkipped]. [on] = false still
     * wins.
     */
    var isEntitySkipped: ((IGameEntity) -> Boolean)? = null

    var updating = false
        private set

    protected open val handlesSkippedEntities = false

    constructor(vararg componentMask: KClass<out IGameComponent>) : this(buildComponentMaskFromVarArgs(componentMask))

    protected abstract fun process(on: Boolean, entities: ImmutableCollection<IGameEntity>, delta: Float)

    fun contains(e: IGameEntity) = entities.contains(e)

    fun remove(e: IGameEntity) = if (contains(e)) {
        if (updating) {
            entitiesToRemove.add(e)
            2
        } else {
            entities.remove(e)
            onEntityLeft(e)
            1
        }
    } else 0

    fun add(e: IGameEntity): Int = if (qualifies(e)) {
        if (updating) {
            entitiesToAdd.add(e)
            2
        } else {
            if (entities.add(e)) onEntityJoined(e)
            1
        }
    } else 0

    protected open fun onEntityJoined(entity: IGameEntity) {}

    protected open fun onEntityLeft(entity: IGameEntity) {}

    fun qualifies(e: IGameEntity) = componentMask.all { e.hasComponent(it) }

    protected fun isSkipped(entity: IGameEntity) = isEntitySkipped?.invoke(entity) == true

    final override fun update(delta: Float) {
        updating = true

        for (i in 0 until entitiesToAdd.size) {
            val e = entitiesToAdd[i]
            if (entities.add(e)) onEntityJoined(e)
        }
        entitiesToAdd.clear()

        for (i in 0 until entitiesToRemove.size) {
            val e = entitiesToRemove[i]
            if (entities.remove(e)) onEntityLeft(e)
        }
        entitiesToRemove.clear()

        val iter = entities.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            if (!qualifies(e)) {
                iter.remove()
                onEntityLeft(e)
            }
        }
        if (on && isEntitySkipped != null && !handlesSkippedEntities) {
            val items = entities.orderedItems()
            for (i in 0 until items.size) {
                val e = items[i]
                if (!isSkipped(e)) processedEntities.add(e)
            }
            process(on, ImmutableCollection(processedEntities), delta)
            processedEntities.clear()
        } else process(on, ImmutableCollection(entities), delta)

        updating = false
    }

    override fun reset() {
        entities.forEach { onEntityLeft(it) }
        entities.clear()
        entitiesToAdd.clear()
        entitiesToRemove.clear()
    }

    override fun dispose() = disposables.forEach { it.dispose() }
}
