package com.megaman.maverick.game.entities.megaman.components

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.components.require
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.*
import com.maverick.game.engine.entities.isAnyBehaviorActive
import com.maverick.game.engine.entities.isBehaviorActive
import com.maverick.game.engine.players.playerSlot
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.players.BlackHolePullLookComponent
import com.megaman.maverick.game.players.applyHideAndFlash
import com.megaman.maverick.game.players.bodyOverGround
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.getPositionPoint
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import com.megaman.maverick.game.entities.megaman.weapons.currentLook

const val MEGAMAN_SPRITE_KEY = "Megaman"
const val MEGAMAN_SPRITE_SIZE = 3f
const val MEGAMAN_SQUINT_SPRITE_KEY = "MegamanSquint"

const val JETPACK_FLAME_SPRITE_KEY = "JetpackFlame"
const val JETPACK_FLAME_SPRITE_SIZE = 1f

const val DAMAGE_BURST_SPRITE_KEY = "DamagedBurst"
const val DAMAGE_BURST_SPRITE_SIZE = MEGAMAN_SPRITE_SIZE
const val DAMAGE_BURST_OFFSET = 0.25f

const val DESERT_TORNADO_SPRITE_KEY = "DesertTornado"
const val DESERT_TORNADO_SPRITE_SIZE = 3f
const val DESERT_TORNADO_OFFSET = -0.1f

const val GROUND_SLIDE_SPRITE_OFFSET_Y = 0.1f

const val AXE_THROW_PREVIEW_SPRITE_KEY_PREFIX = "axe_preview_"

private val SECOND_PLAYER_TINT = Color.ORANGE

fun Megaman.getSpriteDirection() = when {
    isBehaviorActive(BehaviorType.AIR_DASHING) -> airDashDirection!!
    else -> direction
}

fun Megaman.getSpriteRotation() = when (getSpriteDirection()) {
    Direction.UP -> 0f
    Direction.DOWN -> 180f
    Direction.LEFT -> 90f
    Direction.RIGHT -> 270f
}

fun Megaman.getSpriteXTranslation() = when (getSpriteDirection()) {
    Direction.UP, Direction.DOWN -> 0f
    Direction.LEFT -> when {
        isAnyBehaviorActive(BehaviorType.GROUND_SLIDING, BehaviorType.CROUCHING) -> 0f
        else -> 0.3f
    }
    Direction.RIGHT -> when {
        isAnyBehaviorActive(BehaviorType.GROUND_SLIDING, BehaviorType.CROUCHING) -> 0f
        !bodyOverGround || isBehaviorActive(BehaviorType.JUMPING) -> -0.5f
        else -> -0.3f
    }
}

fun Megaman.getSpriteYTranslation() = when (getSpriteDirection()) {
    Direction.UP -> when {
        isBehaviorActive(BehaviorType.AIR_DASHING) -> 0f
        !bodyOverGround && !isBehaviorActive(BehaviorType.WALL_SLIDING) -> -0.25f
        isBehaviorActive(BehaviorType.GROUND_SLIDING) -> -GROUND_SLIDE_SPRITE_OFFSET_Y
        else -> 0f
    }
    Direction.DOWN -> when {
        isBehaviorActive(BehaviorType.GROUND_SLIDING) -> GROUND_SLIDE_SPRITE_OFFSET_Y
        else -> 0f
    }
    Direction.LEFT -> when {
        isAnyBehaviorActive(BehaviorType.GROUND_SLIDING, BehaviorType.CROUCHING) -> 0f
        else -> 0.1f
    }
    Direction.RIGHT -> when {
        isAnyBehaviorActive(BehaviorType.GROUND_SLIDING, BehaviorType.CROUCHING) -> 0f
        else -> 0f
    }
}

private fun Megaman.slotTint(): Color = when {
    (playerSlot?.index ?: 0) > 0 -> SECOND_PLAYER_TINT
    else -> Color.WHITE
}

fun getMegamanSpritePriority(out: DrawingPriority): DrawingPriority {
    out.section = DrawingSection.PLAYGROUND
    out.value = 1
    return out
}

internal fun Megaman.defineMegamanSprite(component: SpritesComponent) {
    val priority = DrawingPriority()
    val sprite = SlicedGameSprite(getMegamanSpritePriority(priority))
    component.putSprite(MEGAMAN_SPRITE_KEY, sprite)
    val squint = SlicedGameSprite(getMegamanSpritePriority(DrawingPriority()), hidden = true)
    component.putSprite(MEGAMAN_SQUINT_SPRITE_KEY, squint)
    component.putPreProcess(MEGAMAN_SPRITE_KEY) { _, player ->
        player.setSize(MEGAMAN_SPRITE_SIZE * ConstVals.PPM)
        val direction = getSpriteDirection()
        player.setFlip(facing == Facing.LEFT, false)
        player.setOriginCenter()
        player.rotation = getSpriteRotation()
        val position = DirectionPositionMapper.getInvertedPosition(direction)
        player.setPosition(body.getPositionPoint(position), position)
        player.translateX(getSpriteXTranslation() * ConstVals.PPM)
        player.translateY(getSpriteYTranslation() * ConstVals.PPM)
        // TODO: a debug marker for the second player, for now; a real marker is an open choice in item 047
        if ((playerSlot?.index ?: 0) > 0) player.setColor(SECOND_PLAYER_TINT)
        applyHideAndFlash(player)
        require(BlackHolePullLookComponent::class).layOutSlices(sprite)
        updateSquintSprite(
            squint = squint,
            player = sprite
        )
    }
}

private fun Megaman.updateSquintSprite(squint: SlicedGameSprite, player: SlicedGameSprite) {
    val patch = currentSquintPatch()
    if (player.hidden || patch == null) {
        squint.hidden = true
        return
    }
    squint.hidden = false
    squint.set(player)
    squint.setRegion(patch)
    squint.setFlip(player.isFlipX, player.isFlipY)
    squint.sliceSize = player.sliceSize
    squint.sliceAxis = player.sliceAxis
    squint.sliceOffsets.clear()
    squint.sliceOffsets.addAll(player.sliceOffsets)
}

private fun Megaman.currentSquintPatch(): TextureRegion? {
    if (require(PushComponent::class).pushVelocityX(PushKind.STORM) == 0f) return null
    val animator = require(AnimationsComponent::class).getAnimator(MEGAMAN_SPRITE_KEY) as Animator
    val frame = animator.currentAnimation?.getCurrentRegion() ?: return null
    return squintRegions[frame]
}

internal fun Megaman.defineJetpackFlameSprite(component: SpritesComponent) {
    val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 0), false)
    component.putSprite(JETPACK_FLAME_SPRITE_KEY, sprite)
    component.putPreProcess(JETPACK_FLAME_SPRITE_KEY) { _, flame ->
        flame.setSize(JETPACK_FLAME_SPRITE_SIZE * ConstVals.PPM)

        val hidden = !isBehaviorActive(BehaviorType.JETPACKING)
        flame.hidden = hidden
        if (hidden) return@putPreProcess

        flame.setOriginCenter()
        flame.rotation = direction.rotation

        val verticalOffset = -0.25f * ConstVals.PPM
        val facingOffsetScaled = -0.45f * facing.value * ConstVals.PPM
        val offset = when (direction) {
            Direction.UP -> floatArrayOf(facingOffsetScaled, verticalOffset)
            Direction.DOWN -> floatArrayOf(facingOffsetScaled, -verticalOffset)
            Direction.LEFT -> floatArrayOf(verticalOffset, facingOffsetScaled)
            Direction.RIGHT -> floatArrayOf(-verticalOffset, -facingOffsetScaled)
        }
        val position = body.getPositionPoint(Position.CENTER).add(offset[0], offset[1])
        flame.setPosition(position, Position.CENTER)
    }
}

internal fun Megaman.defineDamagedBurstSprite(component: SpritesComponent) {
    val region = services.assets.getTextureRegion(TextureAsset.DECORATIONS_1.source, "MegamanDamageBurst")
    val priority = getMegamanSpritePriority(DrawingPriority())
    val sprite = GameSprite(region, DrawingPriority(priority.section, priority.value - 1))
    component.putSprite(DAMAGE_BURST_SPRITE_KEY, sprite)
    component.putPreProcess(DAMAGE_BURST_SPRITE_KEY) { _, burst ->
        burst.setSize(DAMAGE_BURST_SPRITE_SIZE * ConstVals.PPM)

        val center = body.getCenter()

        val offset = GameObjectPools.fetch(Vector2::class)
        when (direction) {
            Direction.UP -> offset.set(0f, DAMAGE_BURST_OFFSET)
            Direction.DOWN -> offset.set(0f, -DAMAGE_BURST_OFFSET)
            Direction.LEFT -> offset.set(-DAMAGE_BURST_OFFSET, 0f)
            Direction.RIGHT -> offset.set(DAMAGE_BURST_OFFSET, 0f)
        }
        offset.scl(ConstVals.PPM.toFloat())
        center.add(offset)

        burst.setCenter(center)

        if (!damaged) {
            burst.hidden = true
            return@putPreProcess
        }

        val animator = require(AnimationsComponent::class).getAnimator(MEGAMAN_SPRITE_KEY) as Animator
        val animation = animator.currentAnimation
        if (animation == null) {
            burst.hidden = true
            return@putPreProcess
        }

        val index = animation.getIndex()
        if (index == 0) {
            burst.hidden = true
            return@putPreProcess
        }

        burst.hidden = false
    }
}

internal fun Megaman.defineDesertTornatoSprite(component: SpritesComponent) {
    val region = services.assets.getTextureRegion(TextureAsset.DECORATIONS_1.source, "DesertTornado")
    val priority = getMegamanSpritePriority(DrawingPriority())
    val sprite = GameSprite(region, DrawingPriority(priority.section, priority.value + 1))
    component.putSprite(DESERT_TORNADO_SPRITE_KEY, sprite)
    component.putPreProcess(DESERT_TORNADO_SPRITE_KEY) { _, tornado ->
        tornado.setSize(DESERT_TORNADO_SPRITE_SIZE * ConstVals.PPM)

        val center = body.getCenter()

        val offset = GameObjectPools.fetch(Vector2::class)
        when (direction) {
            Direction.UP -> offset.set(0f, DESERT_TORNADO_OFFSET)
            Direction.DOWN -> offset.set(0f, -DESERT_TORNADO_OFFSET)
            Direction.LEFT -> offset.set(-DESERT_TORNADO_OFFSET, 0f)
            Direction.RIGHT -> offset.set(DESERT_TORNADO_OFFSET, 0f)
        }
        offset.scl(ConstVals.PPM.toFloat())
        center.add(offset)

        tornado.setCenter(center)

        tornado.setOriginCenter()
        tornado.rotation = getSpriteRotation()

        if (!currentLook.showsTornadoWhileFiring || !shooting) {
            tornado.hidden = true
            return@putPreProcess
        }

        tornado.hidden = false
    }
}

internal fun Megaman.defineAxeThrowPreviewSprites(component: SpritesComponent) {
    val region = services.assets.getTextureRegion(TextureAsset.COLORS.source, ConstKeys.WHITE)
    for (i in 0 until MegamanValues.AXE_PREVIEW_MAX_DOTS) {
        val key = "$AXE_THROW_PREVIEW_SPRITE_KEY_PREFIX$i"
        val sprite = GameSprite(region, DrawingPriority(DrawingSection.FOREGROUND, 0), hidden = true)
        sprite.setSize(MegamanValues.AXE_PREVIEW_DOT_SIZE * ConstVals.PPM)
        component.putSprite(key, sprite)
        component.putPreProcess(key) { _, dot ->
            val count = axeThrowPreview.count
            dot.hidden = i >= count
            if (dot.hidden) return@putPreProcess

            dot.setCenter(axeThrowPreview.points[i])
            val alpha = MathUtils.lerp(
                MegamanValues.AXE_PREVIEW_FIRST_DOT_ALPHA,
                MegamanValues.AXE_PREVIEW_LAST_DOT_ALPHA,
                i / maxOf(count - 1, 1).toFloat()
            )
            val tint = slotTint()
            dot.setColor(tint.r, tint.g, tint.b, alpha)
        }
    }
}
