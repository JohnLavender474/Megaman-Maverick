package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.extensions.set
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.utils.misc.NesPixelGrid
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyFixtureDef
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.isAxeShield
import com.megaman.maverick.game.world.body.touchesAxeShieldOf

/**
 * Flies through blocks, whatever their labels; it bursts only on the rectangles of [ConstKeys.GROUND] and of
 * [ConstKeys.WALLS] in its spawn props (the Wily room passes its floor blocks, not the mid-air platforms; the phase 1
 * volleys and the phase 3 mouth also pass the arena's side walls, which `BossArenaWall` lets a boss's shots pass), on a
 * hit, on the wooden shield of Mega Man (no other shield stops it), or off camera.
 * A wall that the pellet overlaps at its spawn is left out, so that it leaves through it.
 */
class WilyPlasmaPellet(services: MegaServices) : AbstractProjectile(services), IAnimatedEntity {

    companion object {
        const val TAG = "WilyPlasmaPellet"

        /**
         * Tiles per second: one speed for every pellet of the fight, in each phase and mode (owner, 2026-12-25). In a phase
         * 1 lazor volley it is the speed down, so that all pellets land together: a diagonal flies faster
         * (`WilyPlasmaVolleyPattern.Spread`). The places of the phase 1 lazor volleys in the sway (`WilyLazorVolley`) and the delays of the electric card
         * (`WilyMechMouthOrbs.startElectric`) are set for it.
         */
        const val SPEED = 7f

        const val BURST_DUR = 0.16f
        const val NEAR_EMBER_DISTANCE = 10f
        const val FAR_EMBER_DISTANCE = 18f
        const val NEAR_EMBER = "near_ember"
        const val FAR_EMBER = "far_ember"

        private const val CLAMP = 10f

        private const val FLY = "fly"
        private const val BURST = "burst"
        private const val TRAIL = "trail"

        private val animDefs = orderedMapOf(
            FLY pairTo AnimationDef(1, 4, 0.05f, true),
            BURST pairTo AnimationDef(1, 4, BURST_DUR / 4f, false)
        )
        private val regions = ObjectMap<String, TextureRegion>()
        private val emberRegions = Array<TextureRegion>()
    }

    var bursting = false
        private set

    private val trajectory = Vector2()
    private val grounds = OwnedArray { GameRectangle() }
    private val walls = OwnedArray { GameRectangle() }
    private val nearEmberOffset = Vector2()
    private val farEmberOffset = Vector2()
    private val burstTimer = Timer(BURST_DUR)
    private val outOfCameraCull = getCullOnOutOfGameCam()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
            AnimationUtils.loadRegions(
                tag = TAG,
                atlas = atlas,
                keys = animDefs.keys(),
                regions = regions
            )
            val trail = atlas.findRegion("$TAG/$TRAIL") ?: throw IllegalStateException("Region is null: $TRAIL")
            trail.splitAndFlatten(
                rows = 1,
                columns = 2,
                out = emberRegions
            )
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        removeCullOnOutOfGameCam()
        outOfCameraCull.reset()
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        trajectory.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
        grounds.clear()
        val groundRects = spawnProps.get(ConstKeys.GROUND) as Array<*>?
        if (groundRects != null) for (i in 0 until groundRects.size) grounds.add().set(groundRects[i] as GameRectangle)
        walls.clear()
        val wallRects = spawnProps.get(ConstKeys.WALLS) as Array<*>?
        if (wallRects != null) {
            val spawnBounds = body.getBounds()
            for (i in 0 until wallRects.size) {
                val wall = wallRects[i] as GameRectangle
                if (!wall.overlaps(spawnBounds)) walls.add().set(wall)
            }
        }
        setEmberOffset(
            out = nearEmberOffset,
            distance = NEAR_EMBER_DISTANCE
        )
        setEmberOffset(
            out = farEmberOffset,
            distance = FAR_EMBER_DISTANCE
        )
        bursting = false
        burstTimer.reset()
    }

    private fun setEmberOffset(out: Vector2, distance: Float) {
        NesPixelGrid.snap(out.set(trajectory).nor().scl(-distance))
    }

    override fun canDamage(damageable: IDamageableEntity) =
        !bursting && super.canDamage(damageable) && !touchesAxeShieldOf(damageable)

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        super.onDamageInflictedTo(damageable)
        explodeAndDie()
    }

    override fun hitShield(shieldFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        if (bursting || !shieldFixture.isAxeShield()) return
        requestToPlaySound(
            source = SoundAsset.DINK_SOUND,
            loop = false
        )
        explodeAndDie()
    }

    override fun explodeAndDie(vararg params: Any?) {
        if (bursting) return
        GameLogger.debug(TAG, "explodeAndDie()")
        bursting = true
        burstTimer.reset()
        body.physics.velocity.setZero()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (!bursting && outOfCameraCull.shouldBeCulled(delta)) explodeAndDie()
        if (!bursting) {
            val bounds = body.getBounds()
            if (grounds.any { it.overlaps(bounds) } || walls.any { it.overlaps(bounds) }) explodeAndDie()
        }
        if (bursting) {
            burstTimer.update(delta)
            if (burstTimer.isFinished()) destroy()
        }
    })

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(
            width = 0.5f * ConstVals.PPM,
            height = 0.35f * ConstVals.PPM
        )
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.physics.velocityClamp.set(CLAMP * ConstVals.PPM)

        body.preProcess.put(ConstKeys.DEFAULT) {
            when {
                canMove && !bursting -> body.physics.velocity.set(trajectory).scl(movementScalar)
                else -> body.physics.velocity.setZero()
            }
        }

        addComponent(DrawableShapesComponent(
            debugShapeSuppliers = gdxArrayOf({ body.getBounds() }),
            debug = true
        ))

        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.PROJECTILE, FixtureType.DAMAGER))
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val ball = GameSprite(DrawingPriority(
            section = DrawingSection.PLAYGROUND,
            value = 10
        ))
        ball.setSize(ConstVals.PPM.toFloat())
        val nearEmber = GameSprite(
            textureRegion = emberRegions[0],
            priority = DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 9
            )
        )
        nearEmber.setSize(ConstVals.PPM.toFloat())
        val farEmber = GameSprite(
            textureRegion = emberRegions[1],
            priority = DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 8
            )
        )
        farEmber.setSize(ConstVals.PPM.toFloat())

        val component = SpritesComponent(TAG pairTo ball, NEAR_EMBER pairTo nearEmber, FAR_EMBER pairTo farEmber)
        component.putPreProcess(TAG) { _, _ -> ball.setCenter(body.getCenter()) }
        component.putPreProcess(NEAR_EMBER) { _, _ ->
            drawEmber(
                sprite = nearEmber,
                offset = nearEmberOffset
            )
        }
        component.putPreProcess(FAR_EMBER) { _, _ ->
            drawEmber(
                sprite = farEmber,
                offset = farEmberOffset
            )
        }
        return component
    }

    private fun drawEmber(sprite: GameSprite, offset: Vector2) {
        val center = body.getCenter()
        sprite.setCenter(center.x + offset.x, center.y + offset.y)
        sprite.hidden = bursting
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { if (bursting) BURST else FLY }
                .applyToAnimations {
                    AnimationUtils.loadAnimationDefs(
                        animDefs = animDefs,
                        animations = it,
                        regions = regions
                    )
                }
                .build()
        )
        .build()
}
