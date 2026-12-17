package com.megaman.maverick.game.entities

import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.contracts.AbstractHealthEntity
import com.megaman.maverick.game.entities.contracts.IHealthEntity
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.players.MegaPlayer
import com.megaman.maverick.game.entities.state.CameraSubjectComponent
import com.maverick.game.engine.camera.IFocusable
import com.maverick.game.engine.camera.IRoomSubject

private fun IGameEntity.missing(part: String): Nothing = throw IllegalStateException("$this has no $part")

val IGameEntity.isDecoration: Boolean
    get() = (this as MegaGameEntity).getType() == EntityType.DECORATION

val IGameEntity.focus: IFocusable
    get() = getComponent(CameraSubjectComponent::class) ?: missing("camera focus")

val IGameEntity.roomSubject: IRoomSubject
    get() = getComponent(CameraSubjectComponent::class) ?: missing("camera room subject")

val IGameEntity.invincible: Boolean
    get() = (this as? IDamageableEntity)?.invincible ?: true

val IGameEntity.damaged: Boolean
    get() = (this as? AbstractHealthEntity)?.damaged == true

private val IGameEntity.health: IHealthEntity
    get() = this as? IHealthEntity ?: missing("health")

val IGameEntity.healthRatio: Float
    get() = health.getHealthRatio()

val IGameEntity.currentHealth: Int
    get() = health.getCurrentHealth()

val IGameEntity.maxHealth: Int
    get() = health.getMaxHealth()

fun IGameEntity.translateHealth(value: Int) = health.translateHealth(value)

fun IGameEntity.depleteHealth() = health.depleteHealth()

val IGameEntity.shooting: Boolean
    get() = (this as? MegaPlayer)?.shooting == true

val IGameEntity.feetFixture: Fixture
    get() = body.getProperty(ConstKeys.FEET) as Fixture

val IGameEntity.leftSideFixture: Fixture
    get() = body.getProperty("${ConstKeys.LEFT}_${ConstKeys.SIDE}", Fixture::class)!!

val IGameEntity.rightSideFixture: Fixture
    get() = body.getProperty("${ConstKeys.RIGHT}_${ConstKeys.SIDE}", Fixture::class)!!

val IGameEntity.damageableFixture: Fixture
    get() = body.getProperty(ConstKeys.DAMAGEABLE, Fixture::class)!!

val IGameEntity.headFixture: Fixture
    get() = body.getProperty(ConstKeys.HEAD, Fixture::class)!!

val IGameEntity.feetGravityFixture: Fixture
    get() = body.getProperty("${ConstKeys.FEET}_${ConstKeys.GRAVITY}") as Fixture
