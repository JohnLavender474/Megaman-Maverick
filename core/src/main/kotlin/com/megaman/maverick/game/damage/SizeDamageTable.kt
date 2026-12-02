package com.megaman.maverick.game.damage

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.damage.IDamagerEntity
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.explosions.ChargedShotExplosion
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.ChargedShot
import com.megaman.maverick.game.entities.projectiles.ProtoBuster
import com.megaman.maverick.game.titles.ITitleEntityRules
import kotlin.reflect.KClass

class SizeDamageTable(titleEntityRules: ITitleEntityRules) {

    private val large = objectMapOf<KClass<out IDamagerEntity>, DamageNegotiation>(
        Bullet::class pairTo dmgNeg(3),
        ProtoBuster::class pairTo dmgNeg(3),
        PlayerSabreSlash::class pairTo dmgNeg {
            it as PlayerSabreSlash
            if (it.fullStrength) 12 else 10
        },
        ChargedShot::class pairTo dmgNeg {
            it as ChargedShot
            if (it.fullyCharged) 5 else 3
        },
        ChargedShotExplosion::class pairTo dmgNeg {
            it as ChargedShotExplosion
            if (it.fullyCharged) 3 else 1
        },
        Explosion::class pairTo dmgNeg(5),
        Megaman::class pairTo dmgNeg(15)
    ).also { titleEntityRules.addSizeDamage(Size.LARGE, it) }

    private val medium = objectMapOf<KClass<out IDamagerEntity>, DamageNegotiation>(
        Bullet::class pairTo dmgNeg(5),
        ProtoBuster::class pairTo dmgNeg(10),
        PlayerSabreSlash::class pairTo dmgNeg {
            it as PlayerSabreSlash
            if (it.fullStrength) 15 else 12
        },
        ChargedShot::class pairTo dmgNeg {
            it as ChargedShot
            if (it.fullyCharged) 15 else 10
        },
        ChargedShotExplosion::class pairTo dmgNeg {
            it as ChargedShotExplosion
            if (it.fullyCharged) 10 else 5
        },
        Explosion::class pairTo dmgNeg(15),
        Megaman::class pairTo dmgNeg(ConstVals.MAX_HEALTH)
    ).also { titleEntityRules.addSizeDamage(Size.MEDIUM, it) }

    private val small = objectMapOf<KClass<out IDamagerEntity>, DamageNegotiation>(
        Bullet::class pairTo dmgNeg(15),
        ProtoBuster::class pairTo dmgNeg(15),
        PlayerSabreSlash::class pairTo dmgNeg {
            it as PlayerSabreSlash
            if (it.fullStrength) ConstVals.MAX_HEALTH else 20
        },
        ChargedShot::class pairTo dmgNeg {
            it as ChargedShot
            if (it.fullyCharged) ConstVals.MAX_HEALTH else 15
        },
        ChargedShotExplosion::class pairTo dmgNeg {
            it as ChargedShotExplosion
            if (it.fullyCharged) 15 else 10
        },
        Explosion::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
        Megaman::class pairTo dmgNeg(ConstVals.MAX_HEALTH)
    ).also { titleEntityRules.addSizeDamage(Size.SMALL, it) }

    fun get(size: Size, damager: IDamagerEntity): Int {
        val negotiations: ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation> = when (size) {
            Size.LARGE -> large
            Size.MEDIUM -> medium
            Size.SMALL -> small
        }
        return negotiations.get(damager::class)?.get(damager) ?: 0
    }
}
