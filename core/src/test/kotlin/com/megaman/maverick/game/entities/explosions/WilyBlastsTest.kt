package com.megaman.maverick.game.entities.explosions

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.T
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.fixturesOf
import com.megaman.maverick.game.entities.projectiles.ProjectileTestWorld
import com.megaman.maverick.game.entities.projectiles.WilyPlaneBomb
import com.megaman.maverick.game.testTexture
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val STEP = 1f / 150f
private const val BLAST_RADIUS = 3f * T

/** Five frames of 0.075 s: the frames with fire. */
private const val BLAST_FIRE_DURATION = 0.375f
private const val BLAST_DURATION = 0.6f

/** The first crack frame shows fire at the ground only; the smoke starts after eight frames. */
private const val COLUMN_START = 0.04f
private const val COLUMN_END = 0.56f
private const val COLUMN_PROBE_Y = 2f * T
private const val GROUND_PROBE_Y = 4f

class WilyBlastsTest : DescribeSpec({

    lateinit var world: ProjectileTestWorld

    beforeEach {
        val region = AtlasRegion(testTexture(), 0, 0, 64, 16)
        world = ProjectileTestWorld(
            fixedStep = STEP,
            viewSize = 64f,
            playerX = 20f
        ) { region }
    }

    afterEach { world.dispose() }

    fun block(x: Float, y: Float, width: Float, height: Float) = Block(world.services).spawn(
        props(ConstKeys.BOUNDS pairTo GameRectangle(
            x = x,
            y = y,
            width = width,
            height = height
        ))
    ) shouldBe true

    fun blasts() = MegaGameEntities.getOfTag(WilyBombBlast.TAG).orderedItems().map { it as WilyBombBlast }

    fun hurtsAt(entity: IBodyEntity, type: FixtureType, y: Float): Boolean {
        val probe = GameRectangle(
            x = -1f,
            y = y - 1f,
            width = 2f,
            height = 2f
        )
        return fixturesOf(
            entity = entity,
            type = type
        ).any { it.getShape().overlaps(probe) }
    }

    describe("the bomb blast") {
        it("comes once per bomb, also on the seam of two blocks, on the ground, and hurts for its fire frames only") {
            block(
                x = -4f * T,
                y = -T,
                width = 4f * T,
                height = T
            )
            block(
                x = 0f,
                y = -T,
                width = 4f * T,
                height = T
            )
            MegaEntityFactory.fetch(WilyPlaneBomb::class)!!.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(0f, 6f * T),
                    ConstKeys.TRAJECTORY pairTo Vector2()
                )
            ) shouldBe true
            val seen = HashSet<WilyBombBlast>()
            var mostAtOnce = 0
            var burningSteps = 0
            var liveSteps = 0
            repeat(450) {
                world.step()
                val blasts = blasts()
                mostAtOnce = maxOf(mostAtOnce, blasts.size)
                for (blast in blasts) {
                    seen.add(blast)
                    liveSteps++
                    blast.body.getCenter(Vector2()) shouldBe Vector2()
                    if (hurtsAt(
                        entity = blast,
                        type = FixtureType.DAMAGER,
                        y = BLAST_RADIUS - 2f
                    )) burningSteps++
                }
            }
            seen.size shouldBe 1
            mostAtOnce shouldBe 1
            liveSteps * STEP shouldBe (BLAST_DURATION plusOrMinus 3f * STEP)
            burningSteps * STEP shouldBe (BLAST_FIRE_DURATION plusOrMinus 3f * STEP)
        }

        it("draws its whole square except the part that a platform covers, on both sides of the platform") {
            val platform = GameRectangle(
                x = -T,
                y = -T,
                width = 2f * T,
                height = T
            )
            block(
                x = platform.getX(),
                y = platform.getY(),
                width = platform.getWidth(),
                height = platform.getHeight()
            )
            MegaEntityFactory.fetch(WilyBombBlast::class)!!.spawn(
                props(ConstKeys.POSITION pairTo Vector2())
            ) shouldBe true
            world.step(2)
            val sprites = blasts().single().getComponent(SpritesComponent::class)!!
            sprites.preProcess(0f)
            val pieces = sprites.sprites.values().toList().filter { !it.hidden }.map {
                GameRectangle(
                    x = it.x,
                    y = it.y,
                    width = it.width,
                    height = it.height
                )
            }
            for ((index, piece) in pieces.withIndex()) withClue(piece) {
                platform.overlaps(piece) shouldBe false
                pieces.drop(index + 1).none { it.overlaps(piece) } shouldBe true
            }
            val square = 4f * BLAST_RADIUS * BLAST_RADIUS
            val covered = platform.getWidth() * platform.getHeight()
            pieces.map { it.getWidth() * it.getHeight() }.sum() shouldBe (square - covered plusOrMinus 1f)
            pieces.minOf { it.getY() } shouldBe -BLAST_RADIUS
        }
    }

    describe("the swoop eruption") {
        it("hurts at the ground in its first crack, then in the whole column until the smoke, then nowhere") {
            val eruption = MegaEntityFactory.fetch(WilySwoopEruption::class)!!
            eruption.spawn(props(ConstKeys.POSITION pairTo Vector2())) shouldBe true
            world.step()
            var time = 0f
            while (eruption.existenceState.liveAfterUpdate) {
                val nearFrameChange = listOf(COLUMN_START, COLUMN_END).any { Math.abs(time - it) < 2f * STEP }
                if (!nearFrameChange) for (type in listOf(FixtureType.DAMAGER, FixtureType.EXPLOSION))
                    withClue("$type at $time") {
                        hurtsAt(
                            entity = eruption,
                            type = type,
                            y = GROUND_PROBE_Y
                        ) shouldBe (time < COLUMN_END)
                        hurtsAt(
                            entity = eruption,
                            type = type,
                            y = COLUMN_PROBE_Y
                        ) shouldBe (time > COLUMN_START && time < COLUMN_END)
                    }
                world.step()
                time += STEP
            }
            time shouldBe (0.8f plusOrMinus 3f * STEP)
        }
    }
})
