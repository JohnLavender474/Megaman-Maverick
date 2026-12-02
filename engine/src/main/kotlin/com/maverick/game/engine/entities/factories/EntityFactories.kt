package com.megaman.maverick.game.entities.factories

import com.maverick.game.engine.common.interfaces.IClearable
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.factories.Factories
import com.megaman.maverick.game.entities.contracts.MegaGameEntity

// TODO: This is deprecated by the MegaEntityFactory object.
object EntityFactories : Factories<Any?, MegaGameEntity>(), Initializable, IClearable {

    override fun init(vararg params: Any) = factories.forEach { (it.value as EntityFactory).init() }

    override fun clear() = factories.forEach { (it.value as EntityFactory).clear() }
}
