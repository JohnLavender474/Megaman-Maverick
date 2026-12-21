package com.megaman.maverick.game.damage

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.interfaces.ISizable
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.damage.IDamagerEntity
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.explosions.*
import com.megaman.maverick.game.entities.hazards.DrippingToxicGoop
import com.megaman.maverick.game.entities.hazards.MagmaFlame
import com.megaman.maverick.game.entities.hazards.Saw
import com.megaman.maverick.game.entities.hazards.SmallIceCube
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.projectiles.*
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import kotlin.math.ceil
import kotlin.reflect.KClass

class StandardDamageNegotiator(val overrides: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation?> = ObjectMap()) :
    IDamageNegotiator {

    companion object {
        private val LARGE_DMG_NEGS = objectMapOf<KClass<out IDamagerEntity>, DamageNegotiation>(
            Bullet::class pairTo dmgNeg(3),
            ProtoBuster::class pairTo dmgNeg(3),
            PlayerSabreSlash::class pairTo dmgNeg {
                it as PlayerSabreSlash
                if (it.fullStrength) 12 else 10
            },
            Fireball::class pairTo dmgNeg(5),
            MagmaFlame::class pairTo dmgNeg(5),
            MagmaWave::class pairTo dmgNeg(5),
            MagmaExplosion::class pairTo dmgNeg(5),
            ChargedShot::class pairTo dmgNeg {
                it as ChargedShot
                if (it.fullyCharged) 5 else 3
            },
            ChargedShotExplosion::class pairTo dmgNeg {
                it as ChargedShotExplosion
                if (it.fullyCharged) 3 else 1
            },
            Saw::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            MoonScythe::class pairTo dmgNeg(5),
            SmallIceCube::class pairTo dmgNeg(3),
            IceBombExplosion::class pairTo dmgNeg(3),
            DrippingToxicGoop::class pairTo dmgNeg(1),
            Asteroid::class pairTo dmgNeg(10),
            PreciousGem::class pairTo dmgNeg(10),
            PreciousShard::class pairTo dmgNeg(1),
            LampeonBullet::class pairTo dmgNeg(5),
            Explosion::class pairTo dmgNeg(5),
            SeaMineBlast::class pairTo dmgNeg(15),
            JellyfishShock::class pairTo dmgNeg(15),
            Axe::class pairTo dmgNeg(10),
            Needle::class pairTo dmgNeg(10),
            Megaman::class pairTo dmgNeg(15),
            SlashWave::class pairTo dmgNeg damage@{
                it as SlashWave
                return@damage ceil(0.5f * it.getDissipation()).toInt()
            },
            GreenPelletBlast::class pairTo dmgNeg(3),
            ReactorShot::class pairTo dmgNeg {
                it as ReactorShot
                if (it.big) 15 else 5
            },
            ReactorExplosion::class pairTo dmgNeg(8)
        )

        private val MEDIUM_DMG_NEGS = objectMapOf<KClass<out IDamagerEntity>, DamageNegotiation>(
            Bullet::class pairTo dmgNeg(5),
            ProtoBuster::class pairTo dmgNeg(10),
            PlayerSabreSlash::class pairTo dmgNeg {
                it as PlayerSabreSlash
                if (it.fullStrength) 15 else 12
            },
            Fireball::class pairTo dmgNeg(15),
            MagmaFlame::class pairTo dmgNeg(15),
            MagmaWave::class pairTo dmgNeg(15),
            MagmaExplosion::class pairTo dmgNeg(15),
            ChargedShot::class pairTo dmgNeg {
                it as ChargedShot
                if (it.fullyCharged) 15 else 10
            },
            ChargedShotExplosion::class pairTo dmgNeg {
                it as ChargedShotExplosion
                if (it.fullyCharged) 10 else 5
            },
            Saw::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            MoonScythe::class pairTo dmgNeg(15),
            SmallIceCube::class pairTo dmgNeg(5),
            IceBombExplosion::class pairTo dmgNeg(5),
            DrippingToxicGoop::class pairTo dmgNeg(1),
            Asteroid::class pairTo dmgNeg(20),
            PreciousGem::class pairTo dmgNeg(15),
            PreciousShard::class pairTo dmgNeg(5),
            LampeonBullet::class pairTo dmgNeg(15),
            Explosion::class pairTo dmgNeg(15),
            SeaMineBlast::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            JellyfishShock::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            Axe::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            Needle::class pairTo dmgNeg(20),
            Megaman::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            SlashWave::class pairTo dmgNeg damage@{
                it as SlashWave
                return@damage it.getDissipation()
            },
            GreenPelletBlast::class pairTo dmgNeg(10),
            ReactorShot::class pairTo dmgNeg {
                it as ReactorShot
                if (it.big) 20 else 10
            },
            ReactorExplosion::class pairTo dmgNeg(15)
        )

        private val SMALL_DMG_NEGS = objectMapOf<KClass<out IDamagerEntity>, DamageNegotiation>(
            Bullet::class pairTo dmgNeg(15),
            ProtoBuster::class pairTo dmgNeg(15),
            PlayerSabreSlash::class pairTo dmgNeg {
                it as PlayerSabreSlash
                if (it.fullStrength) ConstVals.MAX_HEALTH else 20
            },
            Fireball::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            MagmaFlame::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            MagmaWave::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            MagmaExplosion::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            ChargedShot::class pairTo dmgNeg {
                it as ChargedShot
                if (it.fullyCharged) ConstVals.MAX_HEALTH else 15
            },
            ChargedShotExplosion::class pairTo dmgNeg {
                it as ChargedShotExplosion
                if (it.fullyCharged) 15 else 10
            },
            Saw::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            MoonScythe::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            SmallIceCube::class pairTo dmgNeg(15),
            IceBombExplosion::class pairTo dmgNeg(15),
            DrippingToxicGoop::class pairTo dmgNeg(1),
            Asteroid::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            PreciousGem::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            PreciousShard::class pairTo dmgNeg(15),
            LampeonBullet::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            Explosion::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            SeaMineBlast::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            JellyfishShock::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            Axe::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            Needle::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            Megaman::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            SlashWave::class pairTo dmgNeg damage@{
                it as SlashWave
                return@damage 3 * it.getDissipation()
            },
            GreenPelletBlast::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            ReactorShot::class pairTo dmgNeg {
                it as ReactorShot
                if (it.big) ConstVals.MAX_HEALTH else 20
            },
            ReactorExplosion::class pairTo dmgNeg(25)
        )

        // damage is determined by the damageable's size instead of the damager's size
        fun get(size: Size, damager: IDamagerEntity): Int {
            val negotiations = when (size) {
                Size.LARGE -> LARGE_DMG_NEGS
                Size.MEDIUM -> MEDIUM_DMG_NEGS
                Size.SMALL -> SMALL_DMG_NEGS
            }
            return negotiations.get(damager::class)?.get(damager) ?: 0
        }
    }

    override fun get(damager: IDamagerEntity): Int {
        val key = damager::class
        return when {
            overrides.containsKey(key) -> overrides[key]?.get(damager) ?: 0
            damager is ISizable -> {
                val negotiations = when (damager.size) {
                    Size.LARGE -> LARGE_DMG_NEGS
                    Size.MEDIUM -> MEDIUM_DMG_NEGS
                    Size.SMALL -> SMALL_DMG_NEGS
                }
                negotiations.get(damager::class)?.get(damager) ?: 0
            }
            else -> 0
        }
    }
}
