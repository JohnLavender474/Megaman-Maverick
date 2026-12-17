package com.megaman.maverick.game.updatables

import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.components.IGameComponent

class VisualUpdatesComponent(vararg updatables: Updatable) : IGameComponent {

    val updatables = gdxArrayOf(*updatables)
}
