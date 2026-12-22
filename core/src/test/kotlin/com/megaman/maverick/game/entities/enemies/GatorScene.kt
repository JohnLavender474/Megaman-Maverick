package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.IGameEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.SinkingLog
import com.megaman.maverick.game.entities.enemies.Gator.GatorState
import com.megaman.maverick.game.entities.special.LilyPad
import com.megaman.maverick.game.entities.special.Mud
import io.kotest.matchers.shouldBe

fun tiles(x: Float, y: Float, width: Float, height: Float) =
    GameRectangle(x * MET_PPM, y * MET_PPM, width * MET_PPM, height * MET_PPM)

fun MetRig.gator(x: Float, y: Float, asleep: Boolean = false, facing: String = "left", vararg extra: Pair<String, Any>): Gator {
    val spawnProps = props(
        ConstKeys.BOUNDS pairTo tiles(x - 1f, y, 2f, 1f),
        ConstKeys.FACING pairTo facing,
        "asleep" pairTo asleep,
        ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
        ConstKeys.CULL_EVENTS pairTo false
    )
    extra.forEach { (key, value) -> spawnProps.put(key, value) }
    val gator = MegaEntityFactory.fetch(Gator::class)!!
    gator.spawn(spawnProps) shouldBe true
    engine.update(0f)
    return gator
}

/** `MetRig.block` is culled when it is off screen for a while: terrain off screen needs this one. */
fun MetRig.solid(x: Float, y: Float, width: Float, height: Float): com.megaman.maverick.game.entities.blocks.Block {
    val block = com.megaman.maverick.game.entities.blocks.Block(services)
    block.spawn(props(ConstKeys.BOUNDS pairTo tiles(x, y, width, height), ConstKeys.CULL_OUT_OF_BOUNDS pairTo false))
    return block
}

fun MetRig.mud(x: Float, y: Float, width: Float, height: Float, vararg extra: Pair<String, Any>): Mud {
    val spawnProps = props(ConstKeys.BOUNDS pairTo tiles(x, y, width, height))
    extra.forEach { (key, value) -> spawnProps.put(key, value) }
    val mud = MegaEntityFactory.fetch(Mud::class)!!
    mud.spawn(spawnProps) shouldBe true
    engine.update(0f)
    return mud
}

fun MetRig.sinkingLog(x: Float, top: Float, width: Float = 3f): SinkingLog {
    val log = MegaEntityFactory.fetch(SinkingLog::class)!!
    log.spawn(props(ConstKeys.BOUNDS pairTo tiles(x, top - 0.5f, width, 0.5f))) shouldBe true
    engine.update(0f)
    return log
}

fun MetRig.lilyPad(x: Float, y: Float): LilyPad {
    val pad = MegaEntityFactory.fetch(LilyPad::class)!!
    pad.spawn(props(ConstKeys.BOUNDS pairTo tiles(x, y, 2f, 0.5f))) shouldBe true
    engine.update(0f)
    return pad
}

fun MetRig.standPlayerAt(x: Float, y: Float) {
    playerBody.setBottomCenterToPoint(Vector2(x * MET_PPM, y * MET_PPM))
    playerBody.physics.velocity.setZero()
}

fun MetRig.ticksUntilState(gator: Gator, state: GatorState, maxSeconds: Float) =
    ticksUntil(maxSeconds) { gator.gatorState == state }

fun MetRig.ticksInState(gator: Gator, state: GatorState, maxSeconds: Float): Float {
    val start = time
    ticksUntil(maxSeconds) { gator.gatorState != state }
    return time - start
}

fun Gator.field(name: String): Any? {
    val field = Gator::class.java.getDeclaredField(name)
    field.isAccessible = true
    return field.get(this)
}

fun Gator.setField(name: String, value: Any?) {
    val field = Gator::class.java.getDeclaredField(name)
    field.isAccessible = true
    field.set(this, value)
}

val Gator.gatorState: GatorState
    get() = field("state") as GatorState

val Gator.transitionKey: String?
    get() = field("transitionKey") as String?

val Gator.rushing: Boolean
    get() = field("rushing") as Boolean

@Suppress("UNCHECKED_CAST")
fun Gator.animation(key: String) =
    (field("animations") as com.badlogic.gdx.utils.ObjectMap<String, com.maverick.game.engine.animations.Animation>)[key]!!

fun Gator.fixture(name: String) = field(name) as com.maverick.game.engine.world.body.Fixture

fun Gator.tilesX() = body.getCenter(Vector2()).x / MET_PPM

fun Gator.forceState(state: GatorState) {
    val method = Gator::class.java.getDeclaredMethod("changeState", GatorState::class.java)
    method.isAccessible = true
    method.invoke(this, state)
}

fun Gator.forceFacing(facing: com.maverick.game.engine.common.enums.Facing) {
    this.facing = facing
    setField("lastFacing", facing)
}

fun soundsOf(entity: IGameEntity, sound: SoundAsset) =
    entity.getComponent(AudioComponent::class)!!.playSoundRequests.count { it.source == sound }
