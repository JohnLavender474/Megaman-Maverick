package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.misc.NesPixelGrid
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter

/** A speck of glitter that the yellow Starkner's ricochet drops: it hangs, twinkles, flickers out and hurts. */
class StarknerGlitter(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity,
    IDamagerEntity, IHazard, IOwnable<IGameEntity> {

    companion object {
        const val TAG = "StarknerGlitter"
        const val LIFE = 1f
        const val FLICKER_START = 0.7f
        const val DAMAGE = 2
        private const val FRAME_DUR = 0.1f
        private const val FRAMES = 3
        private const val CELL = 8f
        private const val BODY_SIZE = 0.25f
        private val frames = Array<TextureRegion>()
    }

    override var owner: IGameEntity? = null

    private val lifeTimer = Timer(LIFE)
    private var firstFrame = 0
    private var updates = 0

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (frames.isEmpty) services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
            .findRegion(TAG)
            .splitAndFlatten(FRAMES, 1, frames)
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        owner = spawnProps.get(ConstKeys.OWNER, IGameEntity::class)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        lifeTimer.reset()
        firstFrame = services.random.nextInt(0, FRAMES - 1)
        updates = 0
    }

    override fun onDestroy() {
        super.onDestroy()
        owner = null
    }

    override fun getDamageToMegaman() = DAMAGE

    private fun update(delta: Float) {
        lifeTimer.update(delta)
        updates++
        if (lifeTimer.isFinished()) destroy()
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_SIZE * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameRectangle().set(body))
        body.addFixture(damagerFixture)
        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 6)))
        .preProcess { _, sprite ->
            val frame = (firstFrame + MathUtils.floor(lifeTimer.time / FRAME_DUR)) % FRAMES
            sprite.setRegion(frames[frame])
            sprite.setSize(CELL * NesPixelGrid.PIXEL)
            sprite.setCenter(NesPixelGrid.snap(GameObjectPools.fetch(Vector2::class).set(body.getCenter())))
            sprite.hidden = lifeTimer.time >= FLICKER_START && updates % 2 == 1
        }
        .build()

    override fun getType() = EntityType.HAZARD
}
