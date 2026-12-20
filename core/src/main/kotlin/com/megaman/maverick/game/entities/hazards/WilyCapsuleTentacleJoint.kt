package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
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
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.abs

class WilyCapsuleTentacleJoint(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IDamagerEntity,
    IHazard, IOwnable<WilyCapsuleTentacle> {

    companion object {
        const val TAG = "WilyCapsuleTentacleJoint"
        private const val SPRITE_SIZE = 1f
        private const val BODY_RADIUS = 0.5f

        /**
         * The ghosts of the path shadow: the joint art, from this size (NES px) at no lead down to the far size at the
         * longest lead, in steps of 2 NES px, so that a centered ghost stays on whole NES px. A ghost blinks every
         * flicker step of its lead; the leads of two ghosts are an odd number of steps apart, so they blink in turn.
         */
        private const val SHADOW_SIZE_NEAR = 14f
        private const val SHADOW_SIZE_FAR = 8f
        private const val SHADOW_FLICKER_STEP = 1f / 30f
        const val PATH_SHADOW_KEY_PREFIX = "${TAG}_shadow_"

        private val regions = ObjectMap<Int, TextureRegion>()
    }

    override var owner: WilyCapsuleTentacle? = null

    /** The place of this joint in its claw's chain, 0 at the anchor. */
    private var partIndex = 0

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            for (i in 0..2) regions.put(i, atlas.findRegion("phase_2/joints/$i"))
        }
        super.init(*params)
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val center = spawnProps.get(ConstKeys.CENTER, Vector2::class)!!
        body.setCenter(center)
        partIndex = spawnProps.get(ConstKeys.INDEX, Int::class)!!
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_RADIUS * 2f * ConstVals.PPM)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameCircle().setRadius(BODY_RADIUS * ConstVals.PPM))
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture }

        val shieldFixture = Fixture(body, FixtureType.SHIELD, GameCircle().setRadius(BODY_RADIUS * ConstVals.PPM))
        body.addFixture(shieldFixture)
        debugShapes.add { shieldFixture }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
            .sprite(
                TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5))
                    .also { it.setSize(SPRITE_SIZE * ConstVals.PPM) }
            )
            .preProcess { _, sprite ->
                sprite.setCenter(body.getCenter())
                sprite.translateX(owner!!.shiverOffsetX(partIndex))
                pointSpriteAlongClaw(sprite)
            }
        for (ghost in 0 until WilyCapsuleTentacle.PATH_SHADOW_GHOSTS) builder
            .sprite("$PATH_SHADOW_KEY_PREFIX$ghost", GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 0)))
            .preProcess { _, sprite -> placePathShadowGhost(sprite, ghost) }
        return builder.build()
    }

    /** Picks the joint art and its flip from the line from the claw's anchor to its tip. */
    private fun pointSpriteAlongClaw(sprite: GameSprite) {
        val anchor = owner!!.getAnchor(GameObjectPools.fetch(Vector2::class))!!
        val target = owner!!.getTarget(GameObjectPools.fetch(Vector2::class))!!
        val dx = target.x - anchor.x
        val dy = target.y - anchor.y

        // Base sprite points left; flip X when pointing right, flip Y when pointing down
        sprite.setFlip(dx > 0f, dy < 0f)

        // Angle from the y-axis in [0°, 90°]: 0° = vertical, 90° = horizontal
        val angleFromVertical = MathUtils.atan2(abs(dx), abs(dy)) * MathUtils.radiansToDegrees

        // Region 0 = 0° (vertical), Region 1 = 22.5°, Region 2 = 45° (diagonal) — pick nearest
        val regionIndex = when {
            angleFromVertical < 11.25f -> 0
            angleFromVertical < 33.75f -> 1
            else -> 2
        }
        sprite.setRegion(regions[regionIndex])
    }

    /**
     * A ghost of the path shadow: decorative, under Mega Man and the shots. It shows only for the joints that move
     * (not the one on the anchor), while the claw shows its path shadow.
     */
    private fun placePathShadowGhost(sprite: GameSprite, ghost: Int) {
        val claw = owner
        val lead = claw?.pathShadowLead(ghost) ?: 0f
        sprite.hidden = claw == null || partIndex == 0 || !claw.pathShadowShows ||
            (lead / SHADOW_FLICKER_STEP).toInt() % 2 == 1
        if (sprite.hidden) return
        val longestLead = WilyCapsuleTentacle.PATH_SHADOW_GHOSTS * WilyCapsuleTentacle.PATH_SHADOW_GAP
        val shrink = (SHADOW_SIZE_NEAR - SHADOW_SIZE_FAR) * (lead / longestLead).coerceIn(0f, 1f)
        val sizeNesPx = MathUtils.round((SHADOW_SIZE_NEAR - shrink) / 2f) * 2f
        sprite.setSize(sizeNesPx * ConstVals.GAME_PX_PER_NES_PX)
        pointSpriteAlongClaw(sprite)
        val point = claw!!.pathShadowPoint(
            ghost = ghost,
            partIndex = partIndex,
            out = GameObjectPools.fetch(Vector2::class)
        )
        val nesPx = ConstVals.GAME_PX_PER_NES_PX
        sprite.setCenter(MathUtils.round(point.x / nesPx) * nesPx, MathUtils.round(point.y / nesPx) * nesPx)
    }

    override fun getType() = EntityType.HAZARD
}
