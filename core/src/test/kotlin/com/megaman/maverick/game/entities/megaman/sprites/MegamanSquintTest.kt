package com.megaman.maverick.game.entities.megaman.sprites

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.components.require
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.ITeleporterEntity
import com.megaman.maverick.game.entities.megaman.MegamanSpawnedRig
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_SPRITE_KEY
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_SQUINT_SPRITE_KEY
import com.megaman.maverick.game.entities.megaman.weapons.MEGAMAN_LOADOUT
import com.megaman.maverick.game.entities.state.TeleportableComponent
import com.megaman.maverick.game.entities.state.running
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
import java.io.File

private const val PPM = ConstVals.PPM.toFloat()
private const val FRAME_DELTA = 0.02f
private const val BUSTER_ATLAS = "Megaman_v3"
private const val ASSETS = "../assets"

private class SquintAtlases {

    val weaponTexture: Texture = sizedTexture()
    val squintTexture: Texture = sizedTexture()
    val patches = ObjectMap<String, AtlasRegion>()
    private val weaponAtlas = mockk<TextureAtlas>()
    private val squintAtlas = mockk<TextureAtlas>()

    fun patch(regionName: String, index: Int): AtlasRegion = patches.get("$regionName#$index")

    fun stub(services: MegaServices) {
        every { weaponAtlas.findRegion(any()) } returns AtlasRegion(weaponTexture, 0, 0, 192, 96)
        every { weaponAtlas.regions } returns Array()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns weaponAtlas

        val squintRegions = Array<AtlasRegion>()
        for (key in PATCHED_FRAMES) {
            val region = AtlasRegion(squintTexture, 0, 0, 48, 48)
            region.name = "$BUSTER_ATLAS/${key.first}"
            region.index = key.second
            squintRegions.add(region)
            patches.put("${key.first}#${key.second}", region)
        }
        every { squintAtlas.regions } returns squintRegions
        every { services.assets.get(TextureAsset.MEGAMAN_SQUINT.source, TextureAtlas::class.java) } returns squintAtlas
    }

    fun clearRecordedCalls() =
        clearMocks(weaponTexture, squintTexture, weaponAtlas, squintAtlas, answers = false, childMocks = false)

    private fun sizedTexture(): Texture {
        val texture = mockk<Texture>(relaxed = true)
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        return texture
    }

    companion object {
        val PATCHED_FRAMES = listOf(
            "run_trans" to 0, "stand" to 0, "run" to 0, "run" to 1, "brace" to 0
        )
    }
}

class MegamanSquintTest : DescribeSpec({

    lateinit var atlases: SquintAtlases
    lateinit var rig: MegamanSpawnedRig

    fun animation(key: String): IAnimation =
        (rig.megaman.require(AnimationsComponent::class).getAnimator(MEGAMAN_SPRITE_KEY) as Animator)
            .animations[MegamanAnimations.buildFullKey(key, rig.megaman.currentWeapon)]

    fun frame(key: String, index: Int): TextureRegion {
        val animation = animation(key)
        animation.setIndex(index)
        return animation.getCurrentRegion()!!
    }

    fun sprite(key: String): GameSprite = rig.megaman.require(SpritesComponent::class).sprites[key]!!

    fun drawFrame() {
        val animator = rig.megaman.require(AnimationsComponent::class).getAnimator(MEGAMAN_SPRITE_KEY) as Animator
        animator.animate(sprite(MEGAMAN_SPRITE_KEY), FRAME_DELTA)
        rig.megaman.require(SpritesComponent::class).preProcess(FRAME_DELTA)
    }

    fun push(kind: PushKind, velocityX: Float) = rig.megaman.require(PushComponent::class).record(
        kind = kind,
        sourceVelocityX = velocityX,
        full = false,
        active = true
    )

    beforeEach {
        atlases = SquintAtlases()
        rig = MegamanSpawnedRig(atlases::stub)
        rig.megaman.shooting = false
    }

    afterEach {
        atlases.clearRecordedCalls()
        unmockkAll()
    }

    describe("the squint map") {

        it("maps a frame with a patch to its patch") {
            rig.megaman.squintRegions[frame("run", 0)] shouldBeSameInstanceAs atlases.patch("run", 0)
            rig.megaman.squintRegions[frame("run", 1)] shouldBeSameInstanceAs atlases.patch("run", 1)
        }

        it("maps no patch to a frame with none") {
            rig.megaman.squintRegions[frame("run", 2)].shouldBeNull()
            rig.megaman.squintRegions[frame("jump", 0)].shouldBeNull()
        }

        it("maps the uncharged frame that a charge animation appends to the patch of the uncharged strip") {
            val charge = animation("run_charge_full") as Animation
            val appended = frame("run_charge_full", charge.size() - 1)

            rig.megaman.squintRegions[appended] shouldBeSameInstanceAs atlases.patch("run", 0)
            rig.megaman.squintRegions[frame("run_charge_full", 0)].shouldBeNull()
        }

        it("maps both parts of the composite stand animation") {
            val stand = animation("stand")
            stand.reset()
            rig.megaman.squintRegions[stand.getCurrentRegion()!!] shouldBeSameInstanceAs
                atlases.patch("run_trans", 0)

            stand.update(0.15f)
            rig.megaman.squintRegions[stand.getCurrentRegion()!!] shouldBeSameInstanceAs atlases.patch("stand", 0)

            stand.update(1.55f)
            rig.megaman.squintRegions[stand.getCurrentRegion()!!].shouldBeNull()
        }

        it("maps only the frames of the atlas that the patch names") {
            val fire = MEGAMAN_LOADOUT.weapons.first { MEGAMAN_LOADOUT.lookOf(it).atlas == TextureAsset.MEGAMAN_MAGMA_WAVE }
            val fireRun = (rig.megaman.require(AnimationsComponent::class).getAnimator(MEGAMAN_SPRITE_KEY) as Animator)
                .animations[MegamanAnimations.buildFullKey("run", fire)]

            rig.megaman.squintRegions[fireRun.getCurrentRegion()!!].shouldBeNull()
        }
    }

    describe("the squint overlay") {

        it("stays hidden with no storm push") {
            rig.megaman.facing = Facing.RIGHT
            drawFrame()

            rig.megaman.currentAnimKey shouldBe "stand"
            sprite(MEGAMAN_SQUINT_SPRITE_KEY).hidden shouldBe true
        }

        it("shows the patch of the current frame while the storm pushes him, with the main sprite's place") {
            rig.megaman.facing = Facing.LEFT
            push(PushKind.STORM, 5.5f * PPM)
            drawFrame()

            val main = sprite(MEGAMAN_SPRITE_KEY)
            val squint = sprite(MEGAMAN_SQUINT_SPRITE_KEY)
            rig.megaman.currentAnimKey shouldBe "brace"
            squint.hidden shouldBe false
            squint.texture shouldBeSameInstanceAs atlases.squintTexture
            squint.u shouldBe atlases.patch("brace", 0).u2
            squint.isFlipX shouldBe true
            main.isFlipX shouldBe true
            squint.x shouldBe main.x
            squint.y shouldBe main.y
            squint.width shouldBe main.width
            squint.height shouldBe main.height
            squint.originX shouldBe main.originX
            squint.originY shouldBe main.originY
            squint.rotation shouldBe main.rotation
            squint.color shouldBe main.color
        }

        it("stays hidden while a fan pushes him") {
            rig.megaman.facing = Facing.LEFT
            push(PushKind.FAN, 5.5f * PPM)
            drawFrame()

            rig.megaman.currentAnimKey shouldBe "brace"
            sprite(MEGAMAN_SQUINT_SPRITE_KEY).hidden shouldBe true
        }

        it("shows on a frame with a patch and hides on a frame with none") {
            rig.megaman.facing = Facing.LEFT
            rig.megaman.running = true
            push(PushKind.STORM, 5.5f * PPM)
            drawFrame()

            rig.megaman.currentAnimKey shouldBe "run"
            sprite(MEGAMAN_SQUINT_SPRITE_KEY).hidden shouldBe false

            (rig.megaman.require(AnimationsComponent::class).getAnimator(MEGAMAN_SPRITE_KEY) as Animator)
                .currentAnimation!!.setIndex(2)
            rig.megaman.require(SpritesComponent::class).preProcess(FRAME_DELTA)

            sprite(MEGAMAN_SQUINT_SPRITE_KEY).hidden shouldBe true
        }

        it("stays hidden while the main sprite is hidden, also on a frame with a patch") {
            rig.megaman.require(TeleportableComponent::class).teleporter = mockk<ITeleporterEntity>(relaxed = true)
            rig.megaman.facing = Facing.LEFT
            push(PushKind.STORM, 5.5f * PPM)
            drawFrame()

            rig.megaman.currentAnimKey shouldBe "brace"
            sprite(MEGAMAN_SPRITE_KEY).hidden shouldBe true
            sprite(MEGAMAN_SQUINT_SPRITE_KEY).hidden shouldBe true
        }
    }

    describe("the squint atlas") {

        it("names only regions that a Megaman atlas holds") {
            val atlasRegions = MEGAMAN_LOADOUT.weapons.associate { weapon ->
                val source = MEGAMAN_LOADOUT.lookOf(weapon).atlas.source
                source.substringAfterLast('/').removeSuffix(".txt") to File("$ASSETS/$source").readLines().toSet()
            }
            val names = File("$ASSETS/${TextureAsset.MEGAMAN_SQUINT.source}").readLines()
                .filter { it.contains("/") && !it.startsWith(" ") }
                .toSet()

            names.isEmpty() shouldBe false
            names.forEach { name ->
                withClue(name) {
                    atlasRegions[name.substringBefore("/")]!!.contains(name.substringAfter("/")) shouldBe true
                }
            }
        }
    }
})
