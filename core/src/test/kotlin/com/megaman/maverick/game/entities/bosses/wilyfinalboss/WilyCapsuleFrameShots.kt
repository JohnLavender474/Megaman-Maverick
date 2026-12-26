package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.entities.hazards.WilyCapsuleBarrel
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.contacts.rules.ProjectileRule
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe

/** The phase 2 capsule frame is 128 NES px square; a frame point is in NES px from its top left, y down. */
internal const val CAPSULE_FRAME_NES_PX = 128

internal fun WilyFinalBossRig.preProcessShipSprites() =
    boss.getComponent(SpritesComponent::class)!!.preProcess(0f)

/** The world point of a point of the drawn capsule frame. */
internal fun WilyFinalBossRig.framePoint(x: Float, y: Float): Vector2 {
    preProcessShipSprites()
    val sprite = shipSprite
    val px = sprite.width / CAPSULE_FRAME_NES_PX
    return Vector2(sprite.x + x * px, sprite.y + (CAPSULE_FRAME_NES_PX - y) * px)
}

internal fun WilyFinalBossRig.framePoint(point: Pair<Int, Int>) = framePoint(
    x = point.first.toFloat(),
    y = point.second.toFloat()
)

/** The health that a buster shot takes off a barrel. */
internal const val BUSTER_SHOT_COST = 5

/** The live capsule barrels: left, right, then the hard-mode bottom barrel. */
internal fun WilyFinalBossRig.barrels(): List<WilyCapsuleBarrel> = spawned
    .filterIsInstance<WilyCapsuleBarrel>()
    .filter { it.existenceState.liveNow }
    .sortedBy { it.mount.ordinal }

internal fun WilyFinalBossRig.barrel(mount: WilyCapsuleBarrelMount) = barrels().single { it.mount == mount }

/** A frame point on the middle of each barrel, on a shield of the whole barrel. */
internal fun barrelPoint(mount: WilyCapsuleBarrelMount) = when (mount) {
    WilyCapsuleBarrelMount.LEFT -> 24 to 66
    WilyCapsuleBarrelMount.RIGHT -> 104 to 66
    WilyCapsuleBarrelMount.BOTTOM -> 64 to 113
}

/** One buster shot at the middle of [barrel]: it must touch one of its shields. */
internal fun WilyFinalBossRig.shootBarrel(barrel: WilyCapsuleBarrel) {
    val bullet = bulletAt(barrelPoint(barrel.mount))
    val shot = bulletFixture(
        bullet = bullet,
        type = FixtureType.PROJECTILE
    ).getShape()
    val shield = fixturesOf(
        entity = barrel,
        type = FixtureType.SHIELD
    ).firstOrNull { it.getShape().overlaps(shot) }
    withClue("the shot touches a shield of the barrel") { (shield != null) shouldBe true }
    hitWith(
        bullet = bullet,
        fixture = shield!!
    )
}

/** Runs the pause after a hit on a barrel, so that the next shot costs it health. */
internal fun WilyFinalBossRig.passHitPause() = ticks(WilyCapsuleBarrel.HIT_PAUSE_DURATION + STEP)

/** Shoots each of [barrels] in turn until one more shot breaks it; the hit pauses take time. */
internal fun WilyFinalBossRig.wearBarrels(vararg barrels: WilyCapsuleBarrel) {
    while (barrels.any { it.health > BUSTER_SHOT_COST }) {
        for (barrel in barrels) if (barrel.health > BUSTER_SHOT_COST) shootBarrel(barrel)
        passHitPause()
    }
}

/** Breaks [barrels] in the same tick; no time passes when all of them are worn ([wearBarrels]). */
internal fun WilyFinalBossRig.breakBarrels(vararg barrels: WilyCapsuleBarrel) {
    wearBarrels(*barrels)
    for (barrel in barrels) if (!barrel.broken) shootBarrel(barrel)
    withClue("broken barrels") { barrels.all { it.broken } shouldBe true }
}

/**
 * The active `DAMAGER` fixtures that a 2 game px square on a frame point touches: of [entity], or with none of the boss
 * and its barrels.
 */
internal fun WilyFinalBossRig.damagersAt(point: Pair<Int, Int>, entity: IBodyEntity? = null): List<IFixture> {
    val center = framePoint(point)
    val probe = GameRectangle().setSize(
        width = 2f,
        height = 2f
    ).setCenter(center)
    val fixtures = if (entity == null) capsuleFixtures(FixtureType.DAMAGER) else fixturesOf(
        entity = entity,
        type = FixtureType.DAMAGER
    )
    return fixtures.filter { it.getShape().overlaps(probe) }
}

internal fun fixturesOf(entity: IBodyEntity, type: FixtureType): List<IFixture> {
    val out = Array<IFixture>()
    entity.body.getFixtures(out, type)
    return out.filter { it.isActive() }
}

/** The active fixtures of [type] of the boss and of its live barrels. */
internal fun WilyFinalBossRig.capsuleFixtures(type: FixtureType): List<IFixture> =
    fixturesOf(
        entity = boss,
        type = type
    ) + barrels().flatMap {
        fixturesOf(
            entity = it,
            type = type
        )
    }

internal fun bulletFixture(bullet: Bullet, type: FixtureType): IFixture {
    val out = Array<IFixture>()
    bullet.body.getFixtures(out, type)
    return out.single()
}

/** A bullet of Mega Man centered on a frame point, flying right on the left half and left on the right half. */
internal fun WilyFinalBossRig.bulletAt(point: Pair<Int, Int>): Bullet {
    val speed = MegamanValues.BULLET_VEL * T
    val bullet = spawnBullet(
        position = framePoint(point),
        trajectory = Vector2(if (point.first < CAPSULE_FRAME_NES_PX / 2) speed else -speed, 0f)
    )
    bullet.body.setCenter(framePoint(point))
    return bullet
}

internal fun WilyFinalBossRig.touched(bullet: Bullet, type: FixtureType): List<IFixture> {
    val shot = bulletFixture(
        bullet = bullet,
        type = FixtureType.PROJECTILE
    ).getShape().copy()
    return capsuleFixtures(type).filter { it.getShape().overlaps(shot) }
}

/** Runs the projectile contact of [bullet] with [fixture], then the bullet's step, as the world does. */
internal fun WilyFinalBossRig.hitWith(bullet: Bullet, fixture: IFixture) {
    ProjectileRule(services.rules).onBegin(
        a = bulletFixture(
            bullet = bullet,
            type = FixtureType.PROJECTILE
        ),
        b = fixture,
        delta = STEP
    )
    bullet.body.preProcess()
}
