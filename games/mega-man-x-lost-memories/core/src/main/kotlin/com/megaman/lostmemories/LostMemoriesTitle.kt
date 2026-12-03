package com.megaman.lostmemories

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.GamePair
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.screens.IScreen
import com.megaman.lostmemories.assets.LostMemoriesMusicAsset
import com.megaman.lostmemories.assets.LostMemoriesTextureAsset
import com.megaman.lostmemories.entities.bosses.MockBossA
import com.megaman.lostmemories.entities.bosses.MockBossB
import com.megaman.lostmemories.entities.items.LostMemoriesItems
import com.megaman.lostmemories.screens.LostMemoriesLevelPickerScreen
import com.megaman.lostmemories.screens.LostMemoriesSplashScreen
import com.megaman.lostmemories.screens.LostMemoriesTitleMenuScreen
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.MegamanMaverickGame
import com.maverick.game.engine.assets.IMusicAsset
import com.maverick.game.engine.assets.MusicAsset
import com.maverick.game.engine.assets.TitleAssets
import com.maverick.game.engine.damage.DamageNegotiation
import com.maverick.game.engine.drawables.backgrounds.Background
import com.maverick.game.engine.entities.EntityClassResolver
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.AbstractEnemy
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.entities.items.ItemDef
import com.maverick.game.engine.entities.megamanx.MegamanXCharacter
import com.maverick.game.engine.levels.LevelDefinition
import com.maverick.game.engine.players.IPlayerCharacter
import com.maverick.game.engine.titles.IGameTitle
import kotlin.reflect.KClass

object LostMemoriesTitle : IGameTitle {

    const val LOST_MEMORIES_SPLASH = "LOST_MEMORIES_SPLASH"
    const val SAVE_FILE_NAME = "Mega Man X Lost Memories - Save File"
    const val PLAYER_SETTINGS_FILE_NAME = "Mega Man X Lost Memories - Player Settings"
    const val TITLE_MENU = "LOST_MEMORIES_TITLE_MENU"
    const val LEVEL_PICKER = "LOST_MEMORIES_LEVEL_PICKER"
    const val ENTITY_PACKAGE_ROOT = "com.megaman.lostmemories.entities"

    override val saveFileName = SAVE_FILE_NAME

    override val playerSettingsFileName = PLAYER_SETTINGS_FILE_NAME

    override val entityPackageRoots: Array<String> =
        gdxArrayOf(ENTITY_PACKAGE_ROOT, EntityClassResolver.ENGINE_PACKAGE_ROOT)

    override val itemDefs: Array<ItemDef> = LostMemoriesItems.ALL

    override val assets = TitleAssets(
        textures = gdxArrayOf(*LostMemoriesTextureAsset.entries.toTypedArray()),
        music = gdxArrayOf(*LostMemoriesMusicAsset.entries.toTypedArray())
    )

    override val playerCharacters: Array<IPlayerCharacter> = gdxArrayOf(MegamanXCharacter)

    override val coopCharacter: IPlayerCharacter? = null

    override val stageBossFightMusic = objectMapOf<String, IMusicAsset>(
        MockBossA.TAG pairTo MusicAsset.MMX6_BOSS_FIGHT_MUSIC,
        MockBossB.TAG pairTo LostMemoriesMusicAsset.MMX5_BOSS_FIGHT_MUSIC
    )

    override val finalBossFightMusic = ObjectMap<String, IMusicAsset>()

    override val presetBackgrounds = ObjectMap<String, (MegamanMaverickGame, RectangleMapObject) -> Background>()

    override val levels: OrderedMap<String, LevelDefinition>
        get() = LostMemoriesLevels.all

    override val screenFactories = OrderedMap<String, (MegamanMaverickGame) -> IScreen>().apply {
        put(LOST_MEMORIES_SPLASH) { LostMemoriesSplashScreen(it) }
        put(TITLE_MENU) { LostMemoriesTitleMenuScreen(it) }
        put(LEVEL_PICKER) { LostMemoriesLevelPickerScreen(it) }
    }

    override val launchScreensThatNeedALevel = ObjectSet<String>()

    override val screenOnGameComplete = LEVEL_PICKER

    override val screenAfterGameOver = LEVEL_PICKER

    override val screenOnLevelExit = LEVEL_PICKER

    override val screenOnSettingsBack = TITLE_MENU

    override fun isExtraLevel(level: LevelDefinition) = false

    override fun isTestLevel(level: LevelDefinition) = false

    override fun usesMarioRules(level: LevelDefinition) = false

    override fun canAlwaysExit(level: LevelDefinition) = true

    override fun openDefaultStart(game: MegamanMaverickGame) {
        game.setCurrentScreen(LOST_MEMORIES_SPLASH)
    }

    override fun registerEntityFactories(services: MegaServices) = Unit

    override fun addPlayerDamage(
        services: MegaServices,
        fallbackDamage: (MegaGameEntity) -> Int,
        out: ObjectMap<String, DamageNegotiation>
    ) = Unit

    override fun addBossDamage(out: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation>) = Unit

    override fun addEnemyDamage(
        enemy: AbstractEnemy,
        out: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation?>
    ) = Unit

    override fun addSizeDamage(size: Size, out: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation>) = Unit

    override fun addEnemyItemDrops(out: Array<GamePair<ItemDef, (AbstractEnemy) -> Number>>) {
        out.add(LostMemoriesItems.LIFE pairTo { AbstractEnemy.lifeDropChance(it) })
        out.add(LostMemoriesItems.HEALTH_BULB pairTo { AbstractEnemy.healthBulbDropChance(it) })
        out.add(LostMemoriesItems.WEAPON_ENERGY_BULB pairTo { AbstractEnemy.WEAPON_CHANCE })
    }

    override fun addEnemyItemDropVetoes(out: Array<(AbstractEnemy, IGameEntity?) -> Boolean>) = Unit
}
