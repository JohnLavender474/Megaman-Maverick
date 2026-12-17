package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.decorations.Splash
import com.megaman.maverick.game.entities.enemies.Gator
import com.megaman.maverick.game.entities.decorations.Splash.SplashType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getBody
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.setReceiver
import kotlin.math.abs
import kotlin.math.sign

/**
 * A flower on a springy stem, rooted in a `Mud`, that bounces a player or a spinning `Gator` who lands on it from
 * above, as a `SpringBouncer` pointing up, and turns a straight shot that is level or falling to 45 degrees up, at the
 * speed it flew. Not a block. The spawn bounds sit on the mud surface; the body, which bounces the player, is
 * [PAD_RISE] above them. Shots hit only the bloom drawn in the current animation frame ([bloomSpans]).
 */
// TODO: in play only the buster's bullets and charged shots bounce; decide how other projectiles (moon scythes,
//  needles, axes, lobbed and homing shots, enemy shots) meet the bloom: turn, pass through or break, and whether each
//  needs its own `IProjectileEntity.straightCourse` or another hook
class LilyPad(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAnimatedEntity {

    companion object {
        const val TAG = "LilyPad"

        private const val BOUNCE_DUR = 0.25f
        private const val BOUNCE_FRAME_DUR = 0.05f
        private const val STILL_FRAME_DUR = 0.5f

        private const val PAD_RISE = 18f
        private const val BLOOM_WIDTH = 60f
        private const val BOUNCE_RESTART_TIME = 3 * BOUNCE_FRAME_DUR
        private const val LEVEL_SHOT_TOLERANCE = 0.01f * ConstVals.PPM

        private const val RIPPLE_FRAME_DUR = 0.25f
        private const val SPRITE_WIDTH = 2f
        private const val PLANT_HEIGHT = 2f
        private const val RIPPLE_HEIGHT = 0.5f
        private const val SPRITE_BELOW_SURFACE = 12f

        private val regions = ObjectMap<String, TextureRegion>()

        private val bloomSpans = objectMapOf(
            "still" pairTo gdxArrayOf(
                BloomSpan(bottom = 22f, top = 34f),
                BloomSpan(bottom = 22f, top = 32f)
            ),
            "bounce" pairTo gdxArrayOf(
                BloomSpan(bottom = 14f, top = 26f),
                BloomSpan(bottom = 20f, top = 30f),
                BloomSpan(bottom = 34f, top = 50f),
                BloomSpan(bottom = 20f, top = 30f),
                BloomSpan(bottom = 22f, top = 34f)
            )
        )
    }

    private class BloomSpan(val bottom: Float, val top: Float)

    private val bounceTimer = Timer(BOUNCE_DUR)
    private var surfaceY = 0f
    private lateinit var plantAnimator: Animator
    private val playerBounceFilter: (IFixture) -> Boolean = { other ->
        other.getType() == FixtureType.FEET && other.getBody().physics.velocity.y <= 0f &&
            other.getEntity().let { entity -> entity.asPlayer != null || entity is Gator && entity.spinning }
    }
    private val shotFilter: (IFixture) -> Boolean = { other -> other.getType() == FixtureType.PROJECTILE }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.SPECIALS_1.source)
            regions.put("still", atlas.findRegion("$TAG/still"))
            regions.put("bounce", atlas.findRegion("$TAG/bounce"))
            regions.put("ripple", atlas.findRegion("$TAG/ripple"))
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(UpdatablesComponent({ delta -> bounceTimer.update(delta) }))
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        surfaceY = bounds.getY()
        body.set(bounds)
        body.setY(surfaceY + PAD_RISE)
        bounceTimer.setToEnd()
    }

    private fun currentBloomSpan(): BloomSpan {
        val key = plantAnimator.currentKey ?: "still"
        return bloomSpans[key]!![plantAnimator.animations[key]!!.getIndex()]
    }

    private fun restartBounce() {
        bounceTimer.reset()
        plantAnimator.animations["bounce"]!!.reset()
        val position = GameObjectPools.fetch(Vector2::class).set(body.getCenter().x, surfaceY)
        MegaEntityFactory.fetch(Splash::class)!!.spawn(
            props(
                ConstKeys.POSITION pairTo position,
                ConstKeys.TYPE pairTo SplashType.MUD,
                ConstKeys.SOUND pairTo true
            )
        )
    }

    private fun onHitByShot(projectile: IProjectileEntity) {
        val course = projectile.straightCourse ?: return
        if (course.isZero || course.y > LEVEL_SHOT_TOLERANCE) return

        val shotBody = projectile.body
        val clamp = shotBody.physics.velocityClamp
        val courseSpeed = Vector2.len(
            course.x.coerceIn(-abs(clamp.x), abs(clamp.x)),
            course.y.coerceIn(-abs(clamp.y), abs(clamp.y))
        )
        val visibleSpeed = shotBody.physics.velocity.len()
        course.set(sign(course.x), 1f).setLength(courseSpeed)
        shotBody.physics.velocity.set(course).setLength(visibleSpeed)
        shotBody.setX(body.getCenter().x - shotBody.getWidth() / 2f)
        shotBody.setY(surfaceY + currentBloomSpan().top)
        shotBody.restartStep()

        if (bounceTimer.isFinished() || bounceTimer.time >= BOUNCE_RESTART_TIME) restartBounce()
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.STATIC)
        body.physics.collisionOn = false

        val debugShapes = Array<() -> IDrawableShape?>()

        val playerBounceFixture = Fixture(body, FixtureType.BOUNCER, GameRectangle())
        playerBounceFixture.setReceiver(Receivers.FILTER, playerBounceFilter)
        playerBounceFixture.setReceiver(Receivers.VELOCITY_ALTERATION) { fixture, _, state ->
            if (state == ProcessState.BEGIN) restartBounce()
            springBounce(
                direction = Direction.UP,
                fixture = fixture
            )
        }
        body.addFixture(playerBounceFixture)
        debugShapes.add { playerBounceFixture }

        val shotFixture = Fixture(body, FixtureType.BOUNCER, GameRectangle())
        shotFixture.setReceiver(Receivers.FILTER, shotFilter)
        shotFixture.setReceiver(Receivers.HIT_BY_PROJECTILE, ::onHitByShot)
        body.addFixture(shotFixture)
        debugShapes.add { shotFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            (playerBounceFixture.rawShape as GameRectangle).set(body)
            val span = currentBloomSpan()
            (shotFixture.rawShape as GameRectangle).setSize(BLOOM_WIDTH, span.top - span.bottom)
            shotFixture.offsetFromBodyAttachment.y = (span.bottom + span.top) / 2f - PAD_RISE - body.getHeight() / 2f
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val component = SpritesComponent()
        component.sprites.put("plant", defineSprite(0, PLANT_HEIGHT))
        component.sprites.put("ripple", defineSprite(Mud.SURFACE_DECOR_PRIORITY, RIPPLE_HEIGHT))
        component.putPreProcess("plant") { _, sprite -> place(sprite) }
        component.putPreProcess("ripple") { _, sprite -> place(sprite) }
        return component
    }

    private fun defineSprite(priority: Int, height: Float): GameSprite {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, priority))
        sprite.setSize(SPRITE_WIDTH * ConstVals.PPM, height * ConstVals.PPM)
        return sprite
    }

    private fun place(sprite: GameSprite) =
        sprite.setPosition(body.getCenter().x - sprite.width / 2f, surfaceY - SPRITE_BELOW_SURFACE)

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animations = objectMapOf<String, IAnimation>(
            "still" pairTo Animation(regions["still"], 1, 2, STILL_FRAME_DUR, true),
            "bounce" pairTo Animation(regions["bounce"], 1, 5, BOUNCE_FRAME_DUR, false)
        )
        val component = AnimationsComponent()
        plantAnimator = Animator({ if (bounceTimer.isFinished()) "still" else "bounce" }, animations)
        component.putAnimator("plant", sprites["plant"], plantAnimator)
        val rippleAnimator = Animator(Animation(regions["ripple"], 1, 2, RIPPLE_FRAME_DUR, true))
        component.putAnimator("ripple", sprites["ripple"], rippleAnimator)
        return component
    }

    override fun getType() = EntityType.SPECIAL
}
