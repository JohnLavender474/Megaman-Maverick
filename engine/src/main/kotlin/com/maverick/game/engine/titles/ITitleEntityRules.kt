package com.maverick.game.engine.titles

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.objects.GamePair
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.damage.DamageNegotiation
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.AbstractEnemy
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.entities.items.ItemDef
import kotlin.reflect.KClass

interface ITitleEntityRules {

    fun addPlayerDamage(
        services: MegaServices,
        fallbackDamage: (MegaGameEntity) -> Int,
        out: ObjectMap<String, DamageNegotiation>
    )

    fun addBossDamage(out: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation>)

    fun addEnemyDamage(enemy: AbstractEnemy, out: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation?>)

    fun addSizeDamage(size: Size, out: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation>)

    fun addEnemyItemDrops(out: Array<GamePair<ItemDef, (AbstractEnemy) -> Number>>)

    fun addEnemyItemDropVetoes(out: Array<(AbstractEnemy, IGameEntity?) -> Boolean>)
}
