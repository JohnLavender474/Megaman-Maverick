package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.world.body.BodyComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.bosses.BOSS_RIG_PPM
import com.megaman.maverick.game.entities.bosses.BossRig
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.roundToInt

private const val STEP = 11.25f
private const val DIRECTIONS = 32
private const val SPEED = 10f * BOSS_RIG_PPM
private const val CELL = 32
private const val FRAMES_DIR = "../../../assets/sprites/frames/MechaDragon/SpitFireball"
private val DRAWINGS = listOf("000", "011", "022", "033", "045")
private val OFF_STEP = listOf(0f, 4f, -4f, 5.6f)

private fun interface Pixels {
    fun at(x: Int, y: Int): Int
}

private class Image(val width: Int, val height: Int, val pixels: Pixels)

private fun cell(key: String, frame: Int): Image {
    val png = ImageIO.read(File("$FRAMES_DIR/$key.png"))
    return Image(CELL, CELL) { x, y -> png.getRGB(x, frame * CELL + y) }
}

private fun Image.transverse() = Image(height, width) { x, y -> pixels.at(width - 1 - y, height - 1 - x) }

private fun Image.rotate90Ccw() = Image(height, width) { x, y -> pixels.at(width - 1 - y, x) }

private fun Image.flipVertical() = Image(width, height) { x, y -> pixels.at(x, height - 1 - y) }

private fun Image.turns(count: Int): Image {
    var out = this
    repeat(((count % 4) + 4) % 4) { out = out.rotate90Ccw() }
    return out
}

private fun Image.sameAs(other: Image): Boolean {
    if (width != other.width || height != other.height) return false
    for (y in 0 until height) for (x in 0 until width) {
        val a = pixels.at(x, y)
        val b = other.pixels.at(x, y)
        val aClear = (a ushr 24) == 0
        val bClear = (b ushr 24) == 0
        if (aClear != bClear || (!aClear && a != b)) return false
    }
    return true
}

private fun previewDirection(k: Int, frame: Int): Image {
    val quarter = k / 8
    val step = k % 8
    val im = if (step <= 4) cell(DRAWINGS[step], frame) else cell(DRAWINGS[8 - step], frame).transverse()
    return im.turns(quarter)
}

private fun asDrawn(key: String, frame: Int, flipY: Boolean, rotation: Float): Image {
    var im = cell(key, frame)
    if (flipY) im = im.flipVertical()
    return im.turns((rotation / 90f).roundToInt())
}

private fun copyOf(image: Image): BufferedImage {
    val out = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_ARGB)
    for (y in 0 until image.height) for (x in 0 until image.width) out.setRGB(x, y, image.pixels.at(x, y))
    return out
}

private class Drawn(val key: String, val rotation: Float, val flipY: Boolean, val velocity: Vector2)

class SpitFireballDirectionTest : DescribeSpec({

    lateinit var rig: BossRig

    beforeEach { rig = BossRig() }

    afterEach { rig.dispose() }

    fun fly(angle: Float): Drawn {
        val fireball = MegaEntityFactory.fetch(SpitFireball::class)!!
        fireball.spawn(
            props(
                ConstKeys.OWNER pairTo rig.player,
                ConstKeys.POSITION pairTo Vector2(5f * BOSS_RIG_PPM, 5f * BOSS_RIG_PPM),
                ConstKeys.BLOCKS pairTo Array<Int>(),
                ConstKeys.TRAJECTORY pairTo Vector2(SPEED, 0f).setAngleDeg(angle)
            )
        )
        rig.processSpawns()
        val sprites = fireball.getComponent(SpritesComponent::class)!!
        val sprite: GameSprite = sprites.sprites[SpitFireball.TAG]
        val animator = fireball.animators[SpitFireball.TAG] as Animator
        animator.animate(sprite, 0f)
        sprites.preProcess(0f)
        val velocity = fireball.getComponent(BodyComponent::class)!!.body.physics.velocity.cpy()
        val drawn = Drawn(animator.currentKey!!, sprite.rotation, sprite.isFlipY, velocity)
        fireball.destroy()
        return drawn
    }

    describe("SpitFireball, the 32 flight directions") {
        it("onSpawn snaps the flight angle to the nearest 11.25 degree step and keeps the speed") {
            (0 until DIRECTIONS).forEach { k ->
                OFF_STEP.forEach { off ->
                    val drawn = fly(k * STEP + off)
                    withClue("k=$k off=$off angle=${drawn.velocity.angleDeg()}") {
                        val expected = (k * STEP + if (off > STEP / 2f) STEP else 0f) % 360f
                        val delta = ((drawn.velocity.angleDeg() - expected + 540f) % 360f) - 180f
                        delta shouldBe (0f plusOrMinus 0.01f)
                        drawn.velocity.len() shouldBe (SPEED plusOrMinus 0.01f)
                    }
                }
            }
        }

        it("each direction draws the owner's map: drawing, rotation and flip") {
            (0 until DIRECTIONS).forEach { k ->
                val quarter = k / 8
                val step = k % 8
                val expectedKey = DRAWINGS[if (step <= 4) step else 8 - step]
                val expectedFlip = step >= 5
                val expectedRotation = if (step <= 4) quarter * 90f else (quarter + 1) * 90f
                OFF_STEP.forEach { off ->
                    val drawn = fly(k * STEP + off)
                    withClue("k=$k off=$off") {
                        drawn.key shouldBe expectedKey
                        drawn.flipY shouldBe expectedFlip
                        drawn.rotation shouldBe (expectedRotation plusOrMinus 0.001f)
                    }
                }
            }
        }

        it("the drawn pixels of each direction match preview.py: TRANSVERSE, then quarter turns counter-clockwise") {
            val mismatches = ArrayList<String>()
            (0 until DIRECTIONS).forEach { k ->
                val drawn = fly(k * STEP)
                (0 until 2).forEach { frame ->
                    val game = asDrawn(drawn.key, frame, drawn.flipY, drawn.rotation)
                    val preview = previewDirection(k, frame)
                    if (!game.sameAs(preview)) {
                        mismatches.add("k=$k frame=$frame")
                        val dir = File("build/test-results/spit-fireball-mismatch").apply { mkdirs() }
                        ImageIO.write(copyOf(game), "png", File(dir, "k${k}_f${frame}_game.png"))
                        ImageIO.write(copyOf(preview), "png", File(dir, "k${k}_f${frame}_preview.png"))
                    }
                }
            }
            mismatches shouldBe emptyList()
        }

        it("the pixel check can fail: the 5 drawings are different images, and a wrong turn is caught") {
            (1 until DRAWINGS.size).forEach { i ->
                withClue(DRAWINGS[i]) { cell(DRAWINGS[i], 0).sameAs(cell(DRAWINGS[0], 0)) shouldBe false }
            }
            asDrawn("011", 0, flipY = false, rotation = 90f).sameAs(previewDirection(1, 0)) shouldBe false
            asDrawn("033", 0, flipY = false, rotation = 90f).sameAs(previewDirection(5, 0)) shouldBe false
        }
    }
})
