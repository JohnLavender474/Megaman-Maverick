package com.maverick.game.engine.entities.contracts

import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.entities.decorations.Splash.SplashType

interface IWater : IBodyEntity {

    fun shouldSplash(fixture: IFixture): Boolean

    fun getSplashType(fixture: IFixture): SplashType

    fun doMakeSplashSound(fixture: IFixture): Boolean
}
