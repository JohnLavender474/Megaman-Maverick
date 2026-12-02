package com.maverick.game.engine.titles

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.screens.IScreen
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.MegamanMaverickGame
import com.maverick.game.engine.assets.IMusicAsset
import com.maverick.game.engine.assets.TitleAssets
import com.maverick.game.engine.drawables.backgrounds.Background
import com.maverick.game.engine.entities.items.ItemDef
import com.maverick.game.engine.levels.ILevelRegistry
import com.maverick.game.engine.players.IPlayerCharacter

interface IGameTitle : ILevelRegistry, ITitleEntityRules {

    val saveFileName: String

    val playerSettingsFileName: String

    val entityPackageRoots: Array<String>

    val itemDefs: Array<ItemDef>

    val assets: TitleAssets

    val playerCharacters: Array<IPlayerCharacter>

    val coopCharacter: IPlayerCharacter?

    val stageBossFightMusic: ObjectMap<String, out IMusicAsset?>

    val finalBossFightMusic: ObjectMap<String, IMusicAsset>

    val presetBackgrounds: ObjectMap<String, (MegamanMaverickGame, RectangleMapObject) -> Background>

    val screenFactories: OrderedMap<String, (MegamanMaverickGame) -> IScreen>

    val launchScreensThatNeedALevel: ObjectSet<String>

    val screenOnGameComplete: String

    val screenAfterGameOver: String

    val screenOnLevelExit: String

    val screenOnSettingsBack: String

    fun openDefaultStart(game: MegamanMaverickGame)

    fun registerEntityFactories(services: MegaServices)
}
