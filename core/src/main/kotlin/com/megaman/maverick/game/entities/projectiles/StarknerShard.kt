package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.decorations.BulletResidual
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.misc.NesPixelGrid
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyFixtureDef
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter

/**
 * A shard of the red Starkner's supernova: it flies straight, and dies off the camera or on a block contact, where it
 * leaves a [BulletResidual] at its tip.
 */
class StarknerShard(services: MegaServices) : AbstractProjectile(services, Size.SMALL) {

    companion object {
        const val TAG = "StarknerShard"
        internal const val BODY_SIZE = 0.3125f
        private const val CELL = 8f
        private const val FRAMES = 2
        private val frames = Array<TextureRegion>()
    }

    /** How the shard is drawn: frame 0 (tip right) or 1 (tip down-right), turned by a multiple of 90 degrees. */
    val shardFrame = StarknerShardFrame()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (frames.isEmpty) services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
            .findRegion(TAG)
            .splitAndFlatten(FRAMES, 1, frames)
        super.init()
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        body.physics.velocity.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
        starknerShardFrame(
            directionIndex = MathUtils.round(body.physics.velocity.angleDeg() / 45f),
            out = shardFrame
        )
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        GameLogger.debug(TAG, "hitBlock()")
        spawnResidual()
        destroy()
    }

    private fun spawnResidual() {
        val rotation = body.physics.velocity.angleDeg()
        val tip = GameObjectPools.fetch(Vector2::class)
            .set(1f, 0f)
            .rotateDeg(rotation)
            .scl(body.getWidth() / 2f)
            .add(body.getCenter())
        val residual = MegaEntityFactory.fetch(BulletResidual::class)!!
        residual.spawn(
            props(
                ConstKeys.POSITION pairTo tip,
                ConstKeys.ROTATION pairTo rotation
            )
        )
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
        .preProcess { _, sprite ->
            sprite.setRegion(frames[shardFrame.frame])
            sprite.setSize(CELL * NesPixelGrid.PIXEL)
            sprite.setCenter(NesPixelGrid.snap(GameObjectPools.fetch(Vector2::class).set(body.getCenter())))
            sprite.setOriginCenter()
            sprite.rotation = shardFrame.rotation
        }
        .build()
}

class StarknerShardFrame {
    var frame = 0
    var rotation = 0f
}

/**
 * Direction `i` is `i * 45` degrees counter-clockwise from +x; any int maps into `0 until 8`. An even direction is
 * frame 0 (tip at 0°) turned by `i * 45`; an odd one is frame 1 (tip at -45°) turned by `(i + 1) * 45`.
 */
fun starknerShardFrame(directionIndex: Int, out: StarknerShardFrame): StarknerShardFrame {
    val index = Math.floorMod(directionIndex, 8)
    out.frame = index % 2
    out.rotation = (Math.floorMod(index + out.frame, 8) * 45).toFloat()
    return out
}
