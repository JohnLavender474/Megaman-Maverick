package com.megaman.maverick.game.titles

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.GamePair
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.screens.IScreen
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.MegamanMaverickGame
import com.maverick.game.engine.MegamanMaverickGame.RunType
import com.maverick.game.engine.assets.IMusicAsset
import com.megaman.maverick.game.assets.MaverickMusicAsset
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.maverick.game.engine.assets.TitleAssets
import com.maverick.game.engine.damage.DamageNegotiation
import com.maverick.game.engine.damage.dmgNeg
import com.megaman.maverick.game.drawables.backgrounds.MaverickPresetBackgrounds
import com.maverick.game.engine.entities.EntityClassResolver
import com.maverick.game.engine.entities.EntityType
import com.megaman.maverick.game.entities.blocks.PropellerPlatform
import com.megaman.maverick.game.entities.blocks.RocketPlatform
import com.megaman.maverick.game.entities.bosses.BigAssMaverickRobot
import com.megaman.maverick.game.entities.bosses.BigAssMaverickRobotHand
import com.megaman.maverick.game.entities.bosses.DesertMan
import com.megaman.maverick.game.entities.bosses.ElecDevil
import com.megaman.maverick.game.entities.bosses.ElecDevilBodyPiece
import com.megaman.maverick.game.entities.bosses.ElecDevilBodyPieces
import com.megaman.maverick.game.entities.bosses.ElecDevilClaw
import com.megaman.maverick.game.entities.bosses.GlacierMan
import com.megaman.maverick.game.entities.bosses.GutsTank
import com.megaman.maverick.game.entities.bosses.InfernoMan
import com.megaman.maverick.game.entities.bosses.MechaDragon
import com.megaman.maverick.game.entities.bosses.MoonHead
import com.megaman.maverick.game.entities.bosses.MoonMan
import com.megaman.maverick.game.entities.bosses.PenguinMiniBoss
import com.megaman.maverick.game.entities.bosses.PreciousWoman
import com.megaman.maverick.game.entities.bosses.ReactorMan
import com.megaman.maverick.game.entities.bosses.ReactorMonkey
import com.megaman.maverick.game.entities.bosses.RodentMan
import com.megaman.maverick.game.entities.bosses.SigmaRat
import com.megaman.maverick.game.entities.bosses.TimberWalker
import com.megaman.maverick.game.entities.bosses.TimberWoman
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.AbstractEnemy
import com.maverick.game.engine.entities.special.CartV2
import com.maverick.game.engine.entities.state.SandReaction
import com.maverick.game.engine.entities.state.sandReaction
import com.maverick.game.engine.world.body.BodySense
import com.maverick.game.engine.world.body.isSensing
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.entities.enemies.HoverGunner
import com.maverick.game.engine.entities.enemies.Junkroid
import com.megaman.maverick.game.entities.explosions.BigAssMaverickRobotOrbExplosion
import com.megaman.maverick.game.entities.explosions.ElecExplosion
import com.megaman.maverick.game.entities.explosions.IceBombExplosion
import com.megaman.maverick.game.entities.explosions.MagmaExplosion
import com.megaman.maverick.game.entities.explosions.ReactorExplosion
import com.maverick.game.engine.entities.factories.EntityFactories
import com.megaman.maverick.game.entities.factories.impl.BlocksFactory
import com.megaman.maverick.game.entities.factories.impl.BossesFactory
import com.megaman.maverick.game.entities.factories.impl.DecorationsFactory
import com.megaman.maverick.game.entities.factories.impl.EnemiesFactory
import com.megaman.maverick.game.entities.factories.impl.ExplosionsFactory
import com.megaman.maverick.game.entities.factories.impl.HazardsFactory
import com.megaman.maverick.game.entities.factories.impl.ProjectilesFactory
import com.megaman.maverick.game.entities.factories.impl.SensorsFactory
import com.megaman.maverick.game.entities.factories.impl.SpecialsFactory
import com.megaman.maverick.game.entities.hazards.DrippingToxicGoop
import com.megaman.maverick.game.entities.hazards.Laser
import com.megaman.maverick.game.entities.hazards.MagmaFlame
import com.megaman.maverick.game.entities.hazards.Saw
import com.megaman.maverick.game.entities.hazards.SmallIceCube
import com.maverick.game.engine.entities.items.ItemDef
import com.megaman.maverick.game.entities.items.MaverickItems
import com.megaman.maverick.game.entities.megaman.Megaman
import com.maverick.game.engine.entities.megamanx.MegamanXCharacter
import com.megaman.maverick.game.entities.projectiles.Asteroid
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.BigAssMaverickRobotOrb
import com.megaman.maverick.game.entities.projectiles.ElecBall
import com.megaman.maverick.game.entities.projectiles.FallingIcicle
import com.megaman.maverick.game.entities.projectiles.Fireball
import com.megaman.maverick.game.entities.projectiles.GreenPelletBlast
import com.megaman.maverick.game.entities.projectiles.LampeonBullet
import com.megaman.maverick.game.entities.projectiles.MagmaWave
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.megaman.maverick.game.entities.projectiles.Needle
import com.megaman.maverick.game.entities.projectiles.PreciousGem
import com.megaman.maverick.game.entities.projectiles.PreciousShard
import com.megaman.maverick.game.entities.projectiles.ProtoBuster
import com.megaman.maverick.game.entities.projectiles.ReactorManProjectile
import com.megaman.maverick.game.entities.projectiles.ReactorMonkeyBall
import com.megaman.maverick.game.entities.projectiles.SlashWave
import com.megaman.maverick.game.entities.projectiles.Snowhead
import com.megaman.maverick.game.entities.projectiles.TimberWalkerChipWave
import com.megaman.maverick.game.entities.projectiles.TimberWalkerLog
import com.maverick.game.engine.entities.utils.hardMode
import com.maverick.game.engine.levels.ILevelRegistry
import com.megaman.maverick.game.levels.MaverickLevelRegistry
import com.megaman.maverick.game.levels.MaverickLevels
import com.maverick.game.engine.players.IPlayerCharacter
import com.megaman.maverick.game.players.MaverickCharacter
import com.megaman.maverick.game.screens.ScreenEnum
import com.megaman.maverick.game.screens.menus.ExtrasScreen
import com.megaman.maverick.game.screens.menus.MainMenuScreen
import com.megaman.maverick.game.screens.menus.SaveGameScreen
import com.megaman.maverick.game.screens.menus.SelectDifficultyScreen
import com.megaman.maverick.game.screens.menus.level.LevelSelectScreenV2
import com.megaman.maverick.game.screens.other.CreditsScreen
import com.megaman.maverick.game.screens.other.EndingScreen
import com.megaman.maverick.game.screens.other.GetWeaponScreen
import com.megaman.maverick.game.screens.other.LogoScreen
import com.megaman.maverick.game.screens.other.OpeningScreen
import com.megaman.maverick.game.screens.other.RobotMasterIntroScreen
import com.megaman.maverick.game.screens.other.SimpleInitGameScreen
import kotlin.math.ceil
import kotlin.reflect.KClass
import com.maverick.game.engine.titles.IGameTitle

object MaverickTitle : IGameTitle, ILevelRegistry by MaverickLevelRegistry {

    const val ENTITY_PACKAGE_ROOT = "com.megaman.maverick.game.entities"

    override val saveFileName = "Megaman Maverick - Save File"

    override val playerSettingsFileName = "Megaman Maverick - Player Settings"

    override val entityPackageRoots: Array<String> =
        gdxArrayOf(ENTITY_PACKAGE_ROOT, EntityClassResolver.ENGINE_PACKAGE_ROOT)

    override val itemDefs: Array<ItemDef> = MaverickItems.ALL

    override val assets = TitleAssets(
        textures = gdxArrayOf(*MaverickTextureAsset.entries.toTypedArray()),
        sounds = gdxArrayOf(*MaverickSoundAsset.entries.toTypedArray()),
        music = gdxArrayOf(*MaverickMusicAsset.entries.toTypedArray())
    )

    override val playerCharacters: Array<IPlayerCharacter> =
        gdxArrayOf(MaverickCharacter.MEGAMAN, MegamanXCharacter, MaverickCharacter.PROTOMAN)

    override val coopCharacter: IPlayerCharacter = MaverickCharacter.MEGAMAN

    override val stageBossFightMusic = objectMapOf<String, IMusicAsset?>(
        BigAssMaverickRobot.TAG pairTo MaverickMusicAsset.VINNYZ_INTRO_BOSS_MUSIC_INTRO,
        ElecDevil.TAG pairTo MaverickMusicAsset.JX_SHADOW_DEVIL_8BIT_REMIX_MUSIC,
        GutsTank.TAG pairTo MaverickMusicAsset.MMX6_SIGMA_2_BATTLE_INTRO_MUSIC,
        TimberWoman.TAG pairTo null,
        MoonMan.TAG pairTo null,
        GlacierMan.TAG pairTo null,
        DesertMan.TAG pairTo null,
        InfernoMan.TAG pairTo null,
        SigmaRat.TAG pairTo null,
        MechaDragon.TAG pairTo null,
        ReactorMonkey.TAG pairTo null,
        PenguinMiniBoss.TAG pairTo null,
        TimberWalker.TAG pairTo null,
        ReactorMan.TAG pairTo null,
        RodentMan.TAG pairTo null,
        PreciousWoman.TAG pairTo null,
        MoonHead.TAG pairTo null
    )

    override val finalBossFightMusic = objectMapOf<String, IMusicAsset>(
        WilyFinalBoss.TAG pairTo MaverickMusicAsset.OUR_BLOOD_BOILS_8_BIT
    )

    override val presetBackgrounds = MaverickPresetBackgrounds.BY_NAME

    override val screenFactories = OrderedMap<String, (MegamanMaverickGame) -> IScreen>().apply {
        put(ScreenEnum.LOGO_SCREEN.name) { LogoScreen(it) }
        put(ScreenEnum.OPENING_SCREEN.name) { OpeningScreen(it) }
        put(ScreenEnum.MAIN_MENU_SCREEN.name) { MainMenuScreen(it) }
        put(ScreenEnum.SAVE_GAME_SCREEN.name) { SaveGameScreen(it) }
        put(ScreenEnum.SELECT_DIFFICULTY_SCREEN.name) { SelectDifficultyScreen(it) }
        put(ScreenEnum.LEVEL_SELECT_SCREEN.name) { LevelSelectScreenV2(it) }
        put(ScreenEnum.ROBOT_MASTER_INTRO_SCREEN.name) { RobotMasterIntroScreen(it) }
        put(ScreenEnum.GET_WEAPONS_SCREEN.name) { GetWeaponScreen(it) }
        put(ScreenEnum.SIMPLE_INIT_GAME_SCREEN.name) { SimpleInitGameScreen(it) }
        put(ScreenEnum.ENDING_SCREEN.name) { EndingScreen(it) }
        put(ScreenEnum.CREDITS_SCREEN.name) { CreditsScreen(it) }
        put(ScreenEnum.EXTRAS_SCREEN.name) { ExtrasScreen(it) }
    }

    override val launchScreensThatNeedALevel: ObjectSet<String> =
        objectSetOf(ScreenEnum.ROBOT_MASTER_INTRO_SCREEN.name)

    override val screenOnGameComplete = ScreenEnum.ENDING_SCREEN.name

    override val screenAfterGameOver = ScreenEnum.SAVE_GAME_SCREEN.name

    override val screenOnLevelExit = ScreenEnum.SAVE_GAME_SCREEN.name

    override val screenOnSettingsBack = ScreenEnum.MAIN_MENU_SCREEN.name

    override fun registerEntityFactories(services: MegaServices) {
        EntityFactories.factories.put(EntityType.EXPLOSION, ExplosionsFactory(services))
        EntityFactories.factories.put(EntityType.DECORATION, DecorationsFactory(services))
        EntityFactories.factories.put(EntityType.BLOCK, BlocksFactory(services))
        EntityFactories.factories.put(EntityType.PROJECTILE, ProjectilesFactory(services))
        EntityFactories.factories.put(EntityType.ENEMY, EnemiesFactory(services))
        EntityFactories.factories.put(EntityType.BOSS, BossesFactory(services))
        EntityFactories.factories.put(EntityType.SPECIAL, SpecialsFactory(services))
        EntityFactories.factories.put(EntityType.HAZARD, HazardsFactory(services))
        EntityFactories.factories.put(EntityType.SENSOR, SensorsFactory(services))
    }

    override fun addPlayerDamage(
        services: MegaServices,
        fallbackDamage: (MegaGameEntity) -> Int,
        out: ObjectMap<String, DamageNegotiation>
    ) {
        out.put(BigAssMaverickRobotHand.TAG, dmgNeg(1))
        out.put(BigAssMaverickRobot.TAG, dmgNeg(1))
        out.put(BigAssMaverickRobotOrbExplosion.TAG, dmgNeg(1))
        out.put(BigAssMaverickRobotOrb.TAG, dmgNeg {
            val owner = (it as BigAssMaverickRobotOrb).owner
            if (owner is BigAssMaverickRobot || owner is BigAssMaverickRobotHand) 1 else 3
        })
        // TODO: consider varied damage per Desert Man damager (item 077)
        out.put(DesertMan.TAG, dmgNeg(3))
        out.put(ElecDevil.TAG, dmgNeg(3))
        out.put(ElecDevilClaw.TAG, dmgNeg(3))
        out.put(ElecDevilBodyPieces.TAG, dmgNeg(3))
        out.put(ElecDevilBodyPiece.TAG, dmgNeg(3))
        out.put(ElecBall.TAG, dmgNeg(3))
        out.put(ElecExplosion.TAG, dmgNeg(3))
        out.put(GlacierMan.TAG, dmgNeg(3))
        out.put(Snowhead.TAG, dmgNeg { if ((it as Snowhead).owner is GlacierMan) 3 else fallbackDamage(it) })
        out.put(SmallIceCube.TAG, dmgNeg { if ((it as SmallIceCube).owner is GlacierMan) 3 else fallbackDamage(it) })
        out.put(FallingIcicle.TAG, dmgNeg { if ((it as FallingIcicle).owner is GlacierMan) 3 else fallbackDamage(it) })
        out.put(ReactorMonkey.TAG, dmgNeg(4))
        out.put(ReactorMonkeyBall.TAG, dmgNeg {
            if ((it as ReactorMonkeyBall).owner is ReactorMonkey) 3 else fallbackDamage(it)
        })
        out.put(RocketPlatform.TAG, dmgNeg(1))
        out.put(TimberWalker.TAG, dmgNeg(4))
        out.put(TimberWalkerLog.TAG, dmgNeg(3))
        out.put(TimberWalkerChipWave.TAG, dmgNeg(2))
        out.put(Needle.TAG, dmgNeg(3))
        out.put(PropellerPlatform.TAG, dmgNeg(1))
        out.put(Laser.TAG, dmgNeg { if (services.gameState.hardMode) 15 else 8 })
    }

    override fun addBossDamage(out: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation>) {
        out.put(ProtoBuster::class, dmgNeg(1))
        out.put(Fireball::class, dmgNeg(1))
        out.put(MagmaFlame::class, dmgNeg(1))
        out.put(MagmaWave::class, dmgNeg(1))
        out.put(MoonScythe::class, dmgNeg(1))
        out.put(SmallIceCube::class, dmgNeg(1))
        out.put(Axe::class, dmgNeg(1))
        out.put(Needle::class, dmgNeg(1))
        out.put(SlashWave::class, dmgNeg(1))
        out.put(PreciousGem::class, dmgNeg(1))
        out.put(ReactorManProjectile::class, dmgNeg(1))
        out.put(IceBombExplosion::class, dmgNeg(1))
        out.put(ReactorExplosion::class, dmgNeg(1))
    }

    override fun addEnemyDamage(enemy: AbstractEnemy, out: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation?>) {
        when (enemy) {
            is Junkroid -> out.put(ProtoBuster::class, dmgNeg(15))
            is HoverGunner -> out.put(ProtoBuster::class, dmgNeg(30))
        }
    }

    override fun addSizeDamage(size: Size, out: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation>) {
        when (size) {
            Size.LARGE -> {
                out.put(ProtoBuster::class, dmgNeg(3))
                out.put(Megaman::class, dmgNeg(15))
                out.put(Fireball::class, dmgNeg(5))
                out.put(MagmaFlame::class, dmgNeg(5))
                out.put(MagmaWave::class, dmgNeg(5))
                out.put(MagmaExplosion::class, dmgNeg(5))
                out.put(Saw::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(MoonScythe::class, dmgNeg(5))
                out.put(SmallIceCube::class, dmgNeg(3))
                out.put(IceBombExplosion::class, dmgNeg(3))
                out.put(DrippingToxicGoop::class, dmgNeg(1))
                out.put(Asteroid::class, dmgNeg(10))
                out.put(PreciousGem::class, dmgNeg(10))
                out.put(PreciousShard::class, dmgNeg(1))
                out.put(LampeonBullet::class, dmgNeg(5))
                out.put(Axe::class, dmgNeg(10))
                out.put(Needle::class, dmgNeg(10))
                out.put(SlashWave::class, dmgNeg { ceil(0.5f * (it as SlashWave).getDissipation()).toInt() })
                out.put(GreenPelletBlast::class, dmgNeg(3))
                out.put(ReactorManProjectile::class, dmgNeg { if ((it as ReactorManProjectile).big) 15 else 5 })
                out.put(ReactorExplosion::class, dmgNeg(8))
            }
            Size.MEDIUM -> {
                out.put(ProtoBuster::class, dmgNeg(10))
                out.put(Megaman::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(Fireball::class, dmgNeg(15))
                out.put(MagmaFlame::class, dmgNeg(15))
                out.put(MagmaWave::class, dmgNeg(15))
                out.put(MagmaExplosion::class, dmgNeg(15))
                out.put(Saw::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(MoonScythe::class, dmgNeg(15))
                out.put(SmallIceCube::class, dmgNeg(5))
                out.put(IceBombExplosion::class, dmgNeg(5))
                out.put(DrippingToxicGoop::class, dmgNeg(1))
                out.put(Asteroid::class, dmgNeg(20))
                out.put(PreciousGem::class, dmgNeg(15))
                out.put(PreciousShard::class, dmgNeg(5))
                out.put(LampeonBullet::class, dmgNeg(15))
                out.put(Axe::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(Needle::class, dmgNeg(20))
                out.put(SlashWave::class, dmgNeg { (it as SlashWave).getDissipation() })
                out.put(GreenPelletBlast::class, dmgNeg(10))
                out.put(ReactorManProjectile::class, dmgNeg { if ((it as ReactorManProjectile).big) 20 else 10 })
                out.put(ReactorExplosion::class, dmgNeg(15))
            }
            Size.SMALL -> {
                out.put(ProtoBuster::class, dmgNeg(15))
                out.put(Megaman::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(Fireball::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(MagmaFlame::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(MagmaWave::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(MagmaExplosion::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(Saw::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(MoonScythe::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(SmallIceCube::class, dmgNeg(15))
                out.put(IceBombExplosion::class, dmgNeg(15))
                out.put(DrippingToxicGoop::class, dmgNeg(1))
                out.put(Asteroid::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(PreciousGem::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(PreciousShard::class, dmgNeg(15))
                out.put(LampeonBullet::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(Axe::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(Needle::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(SlashWave::class, dmgNeg { 3 * (it as SlashWave).getDissipation() })
                out.put(GreenPelletBlast::class, dmgNeg(ConstVals.MAX_HEALTH))
                out.put(ReactorManProjectile::class, dmgNeg {
                    if ((it as ReactorManProjectile).big) ConstVals.MAX_HEALTH else 20
                })
                out.put(ReactorExplosion::class, dmgNeg(25))
            }
        }
    }

    override fun addEnemyItemDrops(out: Array<GamePair<ItemDef, (AbstractEnemy) -> Number>>) {
        out.add(MaverickItems.LIFE pairTo { AbstractEnemy.lifeDropChance(it) })
        // TODO: out.add(MaverickItems.SCREW pairTo { AbstractEnemy.SCREW_CHANCE })
        out.add(MaverickItems.HEALTH_BULB pairTo { AbstractEnemy.healthBulbDropChance(it) })
        out.add(MaverickItems.WEAPON_ENERGY_BULB pairTo { AbstractEnemy.WEAPON_CHANCE })
    }

    override fun addEnemyItemDropVetoes(out: Array<(AbstractEnemy, IGameEntity?) -> Boolean>) {
        // An enemy that dies in sand drops nothing. Its center is below the surface, so a drop spawns inside the solid
        // ground around the sand, and the collision handler snaps the drop across the room into a wall.
        out.add { enemy, _ -> enemy.sandReaction == SandReaction.SINK && enemy.body.isSensing(BodySense.FEET_ON_SAND) }
        out.add { _, killer -> killer is CartV2 }
    }

    override fun openDefaultStart(game: MegamanMaverickGame) {
        when (game.params.runType) {
            RunType.GAME -> game.setCurrentScreen(ScreenEnum.SIMPLE_INIT_GAME_SCREEN.name)
            RunType.TEST -> game.startLevel(MaverickLevels.TEST_1)
        }
    }
}
