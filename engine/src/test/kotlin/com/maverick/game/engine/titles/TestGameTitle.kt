package com.maverick.game.engine.titles

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.GamePair
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.screens.IScreen
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.MegamanMaverickGame
import com.maverick.game.engine.assets.IMusicAsset
import com.maverick.game.engine.assets.TitleAssets
import com.maverick.game.engine.damage.DamageNegotiation
import com.maverick.game.engine.drawables.backgrounds.Background
import com.maverick.game.engine.entities.EntityClassResolver
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.AbstractEnemy
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.entities.items.ItemDef
import com.maverick.game.engine.entities.items.TestItems
import com.maverick.game.engine.entities.megamanx.MegamanXCharacter
import com.maverick.game.engine.levels.LevelDefinition
import com.maverick.game.engine.levels.SharedLevels
import com.maverick.game.engine.levels.levelsByName
import com.maverick.game.engine.players.IPlayerCharacter
import kotlin.reflect.KClass

object TestGameTitle : IGameTitle {

    const val MENU = "TEST_TITLE_MENU"
    const val PICKER = "TEST_TITLE_PICKER"
    const val EXTRA = "TEST_TITLE_EXTRA"
    const val TEST = "TEST_TITLE_TEST"
    const val MARIO = "TEST_TITLE_MARIO"

    val X6_INTRO = SharedLevels.x6Intro(type = EXTRA, screenOnCompletion = { MENU })

    val TEST_LEVEL = LevelDefinition(
        name = "TEST_LEVEL",
        type = TEST,
        tmxMapSource = X6_INTRO.tmxMapSource,
        screenOnCompletion = { MENU },
        characters = setOf(MegamanXCharacter)
    )

    val MARIO_LEVEL = LevelDefinition(
        name = "MARIO_LEVEL",
        type = MARIO,
        tmxMapSource = X6_INTRO.tmxMapSource,
        screenOnCompletion = { MENU },
        characters = setOf(MegamanXCharacter)
    )

    override val saveFileName = "Test Title - Save File"

    override val playerSettingsFileName = "Test Title - Player Settings"

    override val entityPackageRoots: Array<String> = gdxArrayOf(EntityClassResolver.ENGINE_PACKAGE_ROOT)

    override val itemDefs: Array<ItemDef> = TestItems.ALL

    override val assets = TitleAssets(textures = gdxArrayOf(TestTitleTextureAsset.ITEMS_1))

    override val playerCharacters: Array<IPlayerCharacter> = gdxArrayOf(MegamanXCharacter)

    override val coopCharacter: IPlayerCharacter? = null

    override val stageBossFightMusic = ObjectMap<String, IMusicAsset>()

    override val finalBossFightMusic = ObjectMap<String, IMusicAsset>()

    override val presetBackgrounds = ObjectMap<String, (MegamanMaverickGame, RectangleMapObject) -> Background>()

    override val levels: OrderedMap<String, LevelDefinition> = levelsByName(X6_INTRO, TEST_LEVEL, MARIO_LEVEL)

    override val screenFactories = OrderedMap<String, (MegamanMaverickGame) -> IScreen>().apply {
        put(MENU) { throw UnsupportedOperationException("The test title builds no screens") }
        put(PICKER) { throw UnsupportedOperationException("The test title builds no screens") }
    }

    override val launchScreensThatNeedALevel: ObjectSet<String> = objectSetOf(PICKER)

    override val screenOnGameComplete = MENU

    override val screenAfterGameOver = MENU

    override val screenOnLevelExit = MENU

    override val screenOnSettingsBack = MENU

    override fun isExtraLevel(level: LevelDefinition) = level.type == EXTRA

    override fun isTestLevel(level: LevelDefinition) = level.type == TEST

    override fun usesMarioRules(level: LevelDefinition) = level.type == MARIO

    override fun canAlwaysExit(level: LevelDefinition) = false

    override fun openDefaultStart(game: MegamanMaverickGame) = game.setCurrentScreen(MENU)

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
        out.add(TestItems.LIFE pairTo { AbstractEnemy.lifeDropChance(it) })
        out.add(TestItems.HEALTH_BULB pairTo { AbstractEnemy.healthBulbDropChance(it) })
        out.add(TestItems.WEAPON_ENERGY_BULB pairTo { AbstractEnemy.WEAPON_CHANCE })
    }

    override fun addEnemyItemDropVetoes(out: Array<(AbstractEnemy, IGameEntity?) -> Boolean>) = Unit
}
