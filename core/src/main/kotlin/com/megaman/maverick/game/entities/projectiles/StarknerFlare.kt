package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.misc.NesPixelGrid
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyFixtureDef
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.abs

/**
 * A fireball that the red Starkner's meteor throws at its impact. An [StarknerFlareMode.ARC] flare flies from its
 * center under gravity and dies on a block contact. A [StarknerFlareMode.SKID] flare slides along the floor from its
 * bottom center; at a wall or after [SKID_MAX_DISTANCE] tiles it [fading]: it slows to a stop as a blinking ember for
 * [SKID_FADE_DUR], hurts no one, and dies. Both die off the camera.
 */
class StarknerFlare(services: MegaServices) : AbstractProjectile(services, Size.SMALL) {

    companion object {
        const val TAG = "StarknerFlare"
        const val GRAVITY = 14.0625f
        const val SKID_MAX_DISTANCE = 7.125f
        const val SKID_FADE_DUR = 10f / 30f
        private const val SKID_FADE_BLINK_STEP = 2f / 30f
        private const val EMBER_FRAME = 1
        private const val BODY_SIZE = 0.3125f
        private const val CELL = 8f
        private const val ARC_FRAME_DUR = 1f / 15f
        private const val SKID_FRAME = 2
        private const val FRAMES = 3
        private val frames = Array<TextureRegion>()
    }

    enum class StarknerFlareMode { ARC, SKID }

    var mode = StarknerFlareMode.ARC
        private set

    var fading = false
        private set

    private val start = Vector2()
    private var time = 0f
    private var fadeTime = 0f
    private var fadeStartSpeed = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (frames.isEmpty) services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
            .findRegion(TAG)
            .splitAndFlatten(FRAMES, 1, frames)
        super.init()
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        mode = spawnProps.get(ConstKeys.TYPE, StarknerFlareMode::class)!!
        val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        when (mode) {
            StarknerFlareMode.ARC -> body.setCenter(position)
            StarknerFlareMode.SKID -> body.setBottomCenterToPoint(position)
        }
        body.getCenter(start)
        body.physics.velocity.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
        body.physics.gravity.set(0f, if (mode == StarknerFlareMode.ARC) -GRAVITY * ConstVals.PPM else 0f)
        time = 0f
        fading = false
        fadeTime = 0f
    }

    override fun canDamage(damageable: IDamageableEntity) = !fading

    /** A skid ignores the floor it slides on: a block whose top is not above the flare's bottom. */
    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        if (mode == StarknerFlareMode.SKID && otherShape.getMaxY() <= body.getY() + NesPixelGrid.PIXEL) return
        GameLogger.debug(TAG, "hitBlock(): mode=$mode")
        if (mode == StarknerFlareMode.SKID) {
            body.physics.velocity.setZero()
            startFade()
        } else destroy()
    }

    private fun update(delta: Float) {
        time += delta
        if (mode != StarknerFlareMode.SKID) return
        if (fading) {
            fadeTime += delta
            val speedScale = MathUtils.clamp(1f - fadeTime / SKID_FADE_DUR, 0f, 1f)
            body.physics.velocity.x = Math.signum(body.physics.velocity.x) * fadeStartSpeed * speedScale
            if (fadeTime >= SKID_FADE_DUR) destroy()
        } else if (abs(body.getCenter().x - start.x) >= SKID_MAX_DISTANCE * ConstVals.PPM) startFade()
    }

    private fun startFade() {
        if (fading) return
        GameLogger.debug(TAG, "startFade()")
        fading = true
        fadeTime = 0f
        fadeStartSpeed = abs(body.physics.velocity.x)
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_SIZE * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.PROJECTILE, FixtureType.DAMAGER))
    }

    override fun defineSpritesComponent(): SpritesComponent = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 6)))
        .preProcess { _, sprite -> draw(sprite) }
        .build()

    private fun draw(sprite: GameSprite) {
        sprite.setSize(CELL * NesPixelGrid.PIXEL)
        when (mode) {
            StarknerFlareMode.ARC -> {
                sprite.hidden = false
                sprite.setRegion(frames[MathUtils.floor(time / ARC_FRAME_DUR) % 2])
                sprite.setCenter(NesPixelGrid.snap(GameObjectPools.fetch(Vector2::class).set(body.getCenter())))
                sprite.setFlip(false, false)
            }
            StarknerFlareMode.SKID -> {
                sprite.hidden = fading && MathUtils.floor(fadeTime / SKID_FADE_BLINK_STEP) % 2 == 1
                sprite.setRegion(frames[if (fading) EMBER_FRAME else SKID_FRAME])
                val bottomCenter = GameObjectPools.fetch(Vector2::class).set(body.getCenter().x, body.getY())
                val spot = NesPixelGrid.snap(bottomCenter)
                sprite.setPosition(spot.x - sprite.width / 2f, spot.y)
                sprite.setFlip(body.physics.velocity.x < 0f, false)
            }
        }
    }
}
