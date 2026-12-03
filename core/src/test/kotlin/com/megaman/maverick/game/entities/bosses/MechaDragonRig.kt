package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.world.body.FixtureType

const val DRAGON_ROOM_CENTER_X = 16f
const val DRAGON_ROOM_CENTER_Y = 8f
const val DRAGON_LEFT_X = 10f
const val DRAGON_RIGHT_X = 22f
const val DRAGON_HOVER_Y = 7f
const val DRAGON_HIGH_LANE_Y = DRAGON_HOVER_Y - 1f
const val DRAGON_LOW_LANE_Y = DRAGON_HOVER_Y - 3f
private const val BODY_CENTER_ABOVE_SPAWN = 2.5f

class MechaDragonRig {

    val rig = BossRig()
    lateinit var boss: MechaDragon

    private var nextId = 1

    private fun target(xTiles: Float, yTiles: Float): RectangleMapObject {
        val obj = RectangleMapObject(
            (xTiles - 0.5f) * BOSS_RIG_PPM, (yTiles - 0.5f) * BOSS_RIG_PPM, BOSS_RIG_PPM, BOSS_RIG_PPM
        )
        obj.properties.put(ConstKeys.ID, nextId++)
        return obj
    }

    fun spawn(
        bodyX: Float,
        bodyY: Float = DRAGON_HOVER_Y,
        firstTargetX: Float = bodyX,
        firstTargetY: Float = bodyY,
        lowChargeLane: Boolean = false
    ) {
        val bounds = GameRectangle().setSize(BOSS_RIG_PPM, BOSS_RIG_PPM)
            .setCenter((bodyX) * BOSS_RIG_PPM, (bodyY - BODY_CENTER_ABOVE_SPAWN) * BOSS_RIG_PPM) as GameRectangle
        val spawnProps = props(
            ConstKeys.BOUNDS pairTo bounds,
            "${ConstKeys.FIRST}_${ConstKeys.TARGET}" pairTo target(firstTargetX, firstTargetY),
            "${ConstKeys.ROOM}_${ConstKeys.CENTER}" pairTo target(DRAGON_ROOM_CENTER_X, DRAGON_ROOM_CENTER_Y),
            ConstKeys.MIN pairTo target(6f, 3f),
            ConstKeys.MAX pairTo target(26f, 13f),
            "${ConstKeys.BLOCK}_${ConstKeys.ON}_${ConstKeys.SPAWN}" pairTo target(16f, 1f),
            "left_hover_target_1" pairTo target(DRAGON_LEFT_X, DRAGON_HOVER_Y),
            "left_hover_target_2" pairTo target(DRAGON_LEFT_X, DRAGON_HOVER_Y + 2f),
            "right_hover_target_1" pairTo target(DRAGON_RIGHT_X, DRAGON_HOVER_Y),
            "right_hover_target_2" pairTo target(DRAGON_RIGHT_X, DRAGON_HOVER_Y + 2f),
            "left_charge_target_1" pairTo target(DRAGON_LEFT_X, DRAGON_HIGH_LANE_Y),
            "right_charge_target_1" pairTo target(DRAGON_RIGHT_X, DRAGON_HIGH_LANE_Y)
        )
        if (lowChargeLane) {
            spawnProps.put("left_charge_target_2", target(DRAGON_LEFT_X, DRAGON_LOW_LANE_Y))
            spawnProps.put("right_charge_target_2", target(DRAGON_RIGHT_X, DRAGON_LOW_LANE_Y))
        }
        boss = MegaEntityFactory.fetch(MechaDragon::class)!!
        boss.spawn(spawnProps)
        rig.processSpawns()
        animate()
    }

    fun body(): Body = boss.getComponent(BodyComponent::class)!!.body

    fun bodyCenter(): Vector2 = body().getCenter(Vector2())

    fun animator() = boss.animators[MechaDragon.TAG] as Animator

    fun stagedKey() = animator().currentKey

    fun key() = stagedKey()?.let { key ->
        MechaDragonDamageStage.entries.fold(key) { base, stage ->
            if (stage.keySuffix.isEmpty()) base else base.removeSuffix(stage.keySuffix)
        }
    }

    fun animate() {
        val sprite = boss.getComponent(SpritesComponent::class)!!.sprites[MechaDragon.TAG]
        animator().animate(sprite, rig.step)
    }

    fun tick() {
        rig.tick()
        animate()
    }

    fun tickUntilKey(key: String, maxSeconds: Float = 40f): Boolean {
        var time = 0f
        while (time < maxSeconds) {
            if (key() == key) return true
            tick()
            time += rig.step
        }
        return key() == key
    }

    fun showFrame(index: Int) {
        animator().currentAnimation!!.setIndex(index)
        body().preProcess()
    }

    fun fixtures(type: FixtureType): List<IFixture> {
        val out = Array<IFixture>()
        body().getFixtures(out, type)
        return out.toList()
    }

    fun allFixtures(): List<IFixture> {
        val out = ArrayList<IFixture>()
        body().forEachFixture { out.add(it) }
        return out
    }

    fun dispose() = rig.dispose()
}
