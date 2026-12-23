package com.megaman.maverick.game.players

import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.ISizable
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.damage.IDamagerEntity
import com.megaman.maverick.game.damage.IDamageNegotiator
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.blocks.PropellerPlatform
import com.megaman.maverick.game.entities.blocks.RocketPlatform
import com.megaman.maverick.game.entities.bosses.BigAssMaverickRobot
import com.megaman.maverick.game.entities.bosses.BigAssMaverickRobotHand
import com.megaman.maverick.game.entities.bosses.D1000
import com.megaman.maverick.game.entities.bosses.D1000Core
import com.megaman.maverick.game.entities.bosses.DesertMan
import com.megaman.maverick.game.entities.bosses.ElecDevil
import com.megaman.maverick.game.entities.bosses.ElecDevilBodyPiece
import com.megaman.maverick.game.entities.bosses.ElecDevilBodyPieces
import com.megaman.maverick.game.entities.bosses.ElecDevilClaw
import com.megaman.maverick.game.entities.bosses.GlacierMan
import com.megaman.maverick.game.entities.bosses.ReactorMonkey
import com.megaman.maverick.game.entities.bosses.TimberWalker
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.Gator
import com.megaman.maverick.game.entities.enemies.HoverGunner
import com.megaman.maverick.game.entities.enemies.Jellyfish
import com.megaman.maverick.game.entities.enemies.Junkroid
import com.megaman.maverick.game.entities.enemies.MetaDridler
import com.megaman.maverick.game.entities.enemies.MetaWheelF
import com.megaman.maverick.game.entities.enemies.MorayEel
import com.megaman.maverick.game.entities.enemies.Viperfish
import com.megaman.maverick.game.entities.explosions.BigAssMaverickRobotOrbExplosion
import com.megaman.maverick.game.entities.explosions.ElecExplosion
import com.megaman.maverick.game.entities.explosions.JellyfishShock
import com.megaman.maverick.game.entities.explosions.SeaMineBlast
import com.megaman.maverick.game.entities.hazards.D1000CeilingDebris
import com.megaman.maverick.game.entities.hazards.Laser
import com.megaman.maverick.game.entities.hazards.SmallIceCube
import com.megaman.maverick.game.entities.hazards.StingCoral
import com.megaman.maverick.game.entities.projectiles.BigAssMaverickRobotOrb
import com.megaman.maverick.game.entities.projectiles.D1000Bomb
import com.megaman.maverick.game.entities.projectiles.ElecBall
import com.megaman.maverick.game.entities.projectiles.EnemyShot
import com.megaman.maverick.game.entities.projectiles.FallingIcicle
import com.megaman.maverick.game.entities.projectiles.MorayEelGlob
import com.megaman.maverick.game.entities.projectiles.Needle
import com.megaman.maverick.game.entities.projectiles.ReactorMonkeyBall
import com.megaman.maverick.game.entities.projectiles.ReactorShockwave
import com.megaman.maverick.game.entities.projectiles.Snowhead
import com.megaman.maverick.game.entities.projectiles.TimberWalkerChipWave
import com.megaman.maverick.game.entities.projectiles.TimberWalkerLog
import com.megaman.maverick.game.entities.state.tags
import com.megaman.maverick.game.entities.utils.hardMode

// TODO: a player class cannot give its own entries yet; item 081 branch 081b adds an overrides parameter, with X as
//  its first caller
class PlayerDamageNegotiator(private val player: MegaGameEntity) : IDamageNegotiator {

    private val services = player.services

    private val custom = objectMapOf(
        Needle.TAG pairTo dmgNeg(3),
        D1000.TAG pairTo dmgNeg(2),
        D1000Core.TAG pairTo dmgNeg(2),
        EnemyShot.TAG pairTo dmgNeg { (it as EnemyShot).kind.damage },
        Junkroid.TAG pairTo dmgNeg(4),
        HoverGunner.TAG pairTo dmgNeg(3),
        MetaWheelF.TAG pairTo dmgNeg(4),
        Gator.TAG pairTo dmgNeg { if ((it as Gator).attacking) 4 else 3 },
        MetaDridler.TAG pairTo dmgNeg(8),
        D1000Bomb.TAG pairTo dmgNeg(2),
        D1000CeilingDebris.TAG pairTo dmgNeg(D1000CeilingDebris.DAMAGE),
        PropellerPlatform.TAG pairTo dmgNeg(1),
        Laser.TAG pairTo dmgNeg { if (services.gameState.hardMode) 15 else 8 },
        BigAssMaverickRobotHand.TAG pairTo dmgNeg(1),
        BigAssMaverickRobot.TAG pairTo dmgNeg(1),
        BigAssMaverickRobotOrbExplosion.TAG pairTo dmgNeg(1),
        BigAssMaverickRobotOrb.TAG pairTo dmgNeg {
            val owner = (it as BigAssMaverickRobotOrb).owner
            if (owner is BigAssMaverickRobot || owner is BigAssMaverickRobotHand) 1 else 3
        },
        // TODO: consider varied damage per Desert Man damager (item 077)
        DesertMan.TAG pairTo dmgNeg(3),
        ElecDevil.TAG pairTo dmgNeg(3),
        ElecDevilClaw.TAG pairTo dmgNeg(3),
        ElecDevilBodyPieces.TAG pairTo dmgNeg(3),
        ElecDevilBodyPiece.TAG pairTo dmgNeg(3),
        ElecBall.TAG pairTo dmgNeg(3),
        ElecExplosion.TAG pairTo dmgNeg(3),
        GlacierMan.TAG pairTo dmgNeg(3),
        Snowhead.TAG pairTo dmgNeg { if ((it as Snowhead).owner is GlacierMan) 3 else fallbackDamage(it) },
        SmallIceCube.TAG pairTo dmgNeg { if ((it as SmallIceCube).owner is GlacierMan) 3 else fallbackDamage(it) },
        FallingIcicle.TAG pairTo dmgNeg { if ((it as FallingIcicle).owner is GlacierMan) 3 else fallbackDamage(it) },
        ReactorMonkey.TAG pairTo dmgNeg(4),
        ReactorMonkeyBall.TAG pairTo dmgNeg {
            if ((it as ReactorMonkeyBall).owner is ReactorMonkey) 3 else fallbackDamage(it)
        },
        ReactorShockwave.TAG pairTo dmgNeg(3),
        RocketPlatform.TAG pairTo dmgNeg(1),
        SeaMineBlast.TAG pairTo dmgNeg(4),
        Jellyfish.TAG pairTo dmgNeg(3),
        JellyfishShock.TAG pairTo dmgNeg { if ((it as JellyfishShock).big) 5 else 3 },
        MorayEel.TAG pairTo dmgNeg(3),
        MorayEelGlob.TAG pairTo dmgNeg(2),
        Viperfish.TAG pairTo dmgNeg(3),
        StingCoral.TAG pairTo dmgNeg(3),
        TimberWalker.TAG pairTo dmgNeg(4),
        TimberWalkerLog.TAG pairTo dmgNeg(3),
        TimberWalkerChipWave.TAG pairTo dmgNeg(2),
    )
    private val entityTypes = objectSetOf(EntityType.ENEMY, EntityType.EXPLOSION)

    override fun get(damager: IDamagerEntity): Int {
        val entity = damager as MegaGameEntity
        if (entity is IOwnable<*> && entity.owner == player) return 0

        val tag = customTagOf(entity)
        return if (tag != null) custom[tag].get(damager) else fallbackDamage(entity)
    }

    private fun fallbackDamage(entity: MegaGameEntity) = when {
        entity is ISizable -> when (entity.size) {
            Size.LARGE -> 4
            Size.MEDIUM -> 3
            Size.SMALL -> 2
        }
        entity is IHazard -> entity.getDamageToMegaman()
        entityTypes.contains(entity.getType()) -> 3
        else -> 0
    }

    private fun customTagOf(entity: MegaGameEntity): String? {
        val tags = entity.tags
        for (i in 0 until tags.size) if (custom.containsKey(tags[i])) return tags[i]
        return null
    }
}
