package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.projectiles.DeathBomb
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val JETTO_Y = 8f
private const val SPEED_FRAMES = 30
private const val VIEW_LEFT = -20f

class JettoStormTest : DescribeSpec({

    lateinit var room: EnemyStormRoom

    afterEach { room.dispose() }

    fun roomWithZone(offset: Float, playerX: Float) {
        room = EnemyStormRoom(cameraTiles = 2f * -VIEW_LEFT)
        room.spawnZone(offset, 14f, ConstKeys.GUST to 10f)
        room.rig.placePlayer(playerX, 1f)
    }

    fun jetto(x: Float): Jetto {
        val jetto = MegaEntityFactory.fetch(Jetto::class)!!
        val bounds = GameRectangle().setSize(3f * MET_PPM, MET_PPM)
        bounds.setCenter(x * MET_PPM, JETTO_Y * MET_PPM)
        jetto.spawn(
            props(
                ConstKeys.BOUNDS pairTo bounds,
                ConstKeys.ID pairTo 1,
                ConstKeys.COLOR pairTo "gray",
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        room.rig.engine.update(0f)
        return jetto
    }

    fun Jetto.key(): String {
        val animator = getComponent(AnimationsComponent::class)!!.getAnimator(Jetto.TAG) as Animator
        return animator.keySupplier(animator.currentKey)!!
    }

    fun Jetto.tileX() = body.getCenter(Vector2()).x / MET_PPM

    fun Jetto.speedOver(frames: Int = SPEED_FRAMES): Float {
        val start = tileX()
        room.frames(frames)
        return (tileX() - start) / (frames * MET_DELTA)
    }

    describe("a flying Jetto") {

        it("flies 12 tiles/s with its fly frames in calm") {
            roomWithZone(offset = 1f, playerX = -10f)
            val jetto = jetto(10f)
            room.frame()

            jetto.facing shouldBe Facing.LEFT
            jetto.speedOver() shouldBe (-12f plusOrMinus 0.1f)
            jetto.key() shouldBe "gray/fly"
        }

        it("keeps its hatch closed on the first pass and opens it for the bombing pass (fly_open)") {
            room = EnemyStormRoom(cameraTiles = 2f * -VIEW_LEFT)
            room.rig.placePlayer(-10f, 1f)
            val jetto = jetto(10f)
            room.frame()
            jetto.key() shouldBe "gray/fly"
            MegaGameEntities.getOfTag(DeathBomb.TAG).isEmpty shouldBe true

            room.framesUntil(3f) { jetto.facing == Facing.RIGHT }
            jetto.facing shouldBe Facing.RIGHT
            jetto.key() shouldBe "gray/fly_open"
            room.framesUntil(0.5f) {
                MegaGameEntities.getOfTag(DeathBomb.TAG).any { (it as DeathBomb).owner === jetto }
            }
            MegaGameEntities.getOfTag(DeathBomb.TAG).any { (it as DeathBomb).owner === jetto } shouldBe true
        }

        it("races 21 tiles/s with a full gust, squinting (fly_squint)") {
            roomWithZone(offset = STORM_FULL_GUST, playerX = -10f)
            val jetto = jetto(10f)
            room.frame()

            jetto.facing shouldBe Facing.LEFT
            jetto.speedOver() shouldBe (-21f plusOrMinus 0.1f)
            jetto.key() shouldBe "gray/fly_squint"
        }

        it("crawls 3 tiles/s into a full gust, squinting (fly_squint)") {
            roomWithZone(offset = STORM_FULL_GUST, playerX = 28f)
            val jetto = jetto(-10f)
            room.frame()

            jetto.facing shouldBe Facing.RIGHT
            jetto.speedOver() shouldBe (3f plusOrMinus 0.1f)
            jetto.key() shouldBe "gray/fly_squint"
        }

        it("races out with the wind, comes back at the downwind edge of the view and crawls into the wind, bombing") {
            roomWithZone(offset = STORM_FULL_GUST, playerX = -10f)
            val jetto = jetto(15f)

            room.framesUntil(3f) { jetto.facing == Facing.RIGHT }
            withClue("the second pass starts at the left edge of the view") {
                jetto.tileX() shouldBe (VIEW_LEFT plusOrMinus 0.01f)
            }
            val xs = ArrayList<Float>()
            withClue({ "x per frame $xs" }) {
                repeat(SPEED_FRAMES) {
                    room.frame()
                    xs.add(jetto.tileX())
                }
                ((xs.last() - xs.first()) / ((SPEED_FRAMES - 1) * MET_DELTA)) shouldBe (3f plusOrMinus 0.1f)
            }
            jetto.key() shouldBe "gray/fly_squint_open"
            room.framesUntil(0.5f) {
                MegaGameEntities.getOfTag(DeathBomb.TAG).any { (it as DeathBomb).owner === jetto }
            }
        }
    }

    describe("a Jetto in a full gust") {

        it("is not pushed while frozen, and falls straight down when it thaws") {
            roomWithZone(offset = STORM_FULL_GUST, playerX = -10f)
            val jetto = jetto(10f)
            room.frame()
            jetto.frozen = true
            room.frame()

            jetto.speedOver(60) shouldBe (0f plusOrMinus 0.01f)
            jetto.key() shouldBe "gray/frozen"

            room.framesUntil(1.5f) { jetto.key() == "gray/fall" }
            val fallTop = jetto.body.getY()
            jetto.speedOver(10) shouldBe (0f plusOrMinus 0.01f)
            jetto.key() shouldBe "gray/fall"
            jetto.body.getY() shouldBeLessThan fallTop
        }
    }
})
