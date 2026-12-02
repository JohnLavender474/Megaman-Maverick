package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.equalsAny
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.projectiles.Fireball
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.DrawableShapesComponentBuilder
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.extensions.getBoundingRectangle
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.world.body.*

class RedKoopa(services: MegaServices) : AbstractEnemy(services), IFaceable {

    companion object {
        const val TAG = "RedKoopa"

        private const val GRAVITY = -22.5f
        private const val GROUND_GRAVITY = -0.15f

        private const val BUMPED_NO_DMG_DUR = 0.1f

        private const val WALK_SPEED = 3f

        private val SHELL_TAGS = objectSetOf(GreenKoopaShell.TAG, RedKoopaShell.TAG)

        private const val KNOCKED_TO_DEATH_BUMP = 5f

        private val animDefs = orderedMapOf(
            "walk" pairTo AnimationDef(2, 1, 0.1f, true)
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    override lateinit var facing: Facing

    private var knockedToDeath = false

    private val bumpedNoDmgTimer = Timer(BUMPED_NO_DMG_DUR)

    private val tempOut = ObjectSet<MegaGameEntity>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(MaverickTextureAsset.SMB3_ENEMIES.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        addComponent(defineAnimationsComponent())
    }

    override fun canSpawn(spawnProps: Properties): Boolean {
        if (!super.canSpawn(spawnProps)) return false

        val thisId = spawnProps.get(ConstKeys.ID, Int::class)!!

        val shells = MegaGameEntities.getOfTag(RedKoopaShell.TAG)
        return !shells.any { (it as RedKoopaShell).koopaId == thisId }
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val position =
            spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(position)

        body.forEachFixture { it.setActive(true) }
        facing = if (targetPlayer.body.getBounds().getX() < position.x) Facing.LEFT else Facing.RIGHT
        knockedToDeath = false
        bumpedNoDmgTimer.setToEnd()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        tempOut.clear()
    }

    override fun onHealthDepleted() {
        GameLogger.debug(TAG, "onHealthDepleted()")
        super.onHealthDepleted()
        spawnFloatingPoints()
    }

    override fun canDamage(damageable: IDamageableEntity) = bumpedNoDmgTimer.isFinished() && super.canDamage(damageable)

    override fun canBeDamagedBy(damager: IDamagerEntity) = damager is Fireball || super.canBeDamagedBy(damager)

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        if (damager is Fireball) {
            val damagerBounds = damager.body.fixtures
                .get(FixtureType.DAMAGER)
                .first()
                .getShape()
                .getBoundingRectangle()

            getKnockedToDeath(damagerBounds)

            return false
        }

        return super.takeDamageFrom(damager)
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            bumpedNoDmgTimer.update(delta)

            tempOut.clear()

            if (knockedToDeath) body.physics.velocity.x = 0f
            else {
                val shells = MegaGameEntities.getOfTags(tempOut, SHELL_TAGS)
                for (shell in shells) {
                    shell as IBodyEntity
                    if (body.getBounds().overlaps(shell.body.getBounds())) {
                        getKnockedToDeath(shell.body.getBounds())
                        return@add
                    }
                }

                val speed = WALK_SPEED * ConstVals.PPM * facing.value
                body.physics.velocity.x = speed
            }
        }
    }

    private fun spawnShell() {
        val shell = MegaEntityFactory.fetch(RedKoopaShell::class)!!
        shell.spawn(
            props(
                "${ConstKeys.PARENT}_${ConstKeys.ID}" pairTo mapObjectId!!,
                ConstKeys.POSITION pairTo body.getPositionPoint(Position.BOTTOM_CENTER)
            )
        )
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(ConstVals.PPM.toFloat(), 1.5f * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.RED

        val drawableShapesComponent = DrawableShapesComponentBuilder().addDebug { body.getBounds() }

        val damagerFixture =
            Fixture(body, FixtureType.DAMAGER, GameRectangle().setSize(0.85f * ConstVals.PPM, 1.25f * ConstVals.PPM))
        body.addFixture(damagerFixture)
        drawableShapesComponent.addDebug { damagerFixture }

        val headFixture =
            Fixture(body, FixtureType.HEAD, GameRectangle().setSize(ConstVals.PPM.toFloat(), 0.1f * ConstVals.PPM))
        headFixture.offsetFromBodyAttachment.y = body.getHeight() / 2f
        headFixture.setReceiver(Receivers.HIT_BY_FEET, ProcessState.BEGIN) { feet, _ ->
            val player = feet.getEntity().asPlayer
            if (player != null && player.body.physics.velocity.y <= 0f && !knockedToDeath) {
                destroy()

                spawnShell()
                spawnWhackForOverlap(headFixture.getShape(), feet.getShape())
                spawnFloatingPoints()

                // TODO: every player bounces with Mega Man's jump velocity; a bounce for each character is for the
                //  second playable character (item 081)
                player.body.physics.velocity.y = MegamanValues.JUMP_VEL * ConstVals.PPM / 2f
                services.audio.playSound(MaverickSoundAsset.SWIM_SOUND, false)
            }
        }
        body.addFixture(headFixture)
        headFixture.drawingColor = Color.ORANGE
        drawableShapesComponent.addDebug { headFixture }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(ConstVals.PPM.toFloat(), 0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        drawableShapesComponent.addDebug { feetFixture }

        val leftFixture = Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM))
        leftFixture.putProperty(ConstKeys.SIDE, ConstKeys.LEFT)
        leftFixture.offsetFromBodyAttachment.x = -body.getWidth() / 2f
        body.addFixture(leftFixture)
        leftFixture.drawingColor = Color.YELLOW
        drawableShapesComponent.addDebug { leftFixture }

        val rightFixture = Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM))
        rightFixture.putProperty(ConstKeys.SIDE, ConstKeys.RIGHT)
        rightFixture.offsetFromBodyAttachment.x = body.getWidth() / 2f
        body.addFixture(rightFixture)
        rightFixture.drawingColor = Color.YELLOW
        drawableShapesComponent.addDebug { rightFixture }

        val leftScannerFixture = Fixture(body, FixtureType.CONSUMER, GameRectangle().setSize(0.25f * ConstVals.PPM))
        leftScannerFixture.offsetFromBodyAttachment.set(-0.75f * ConstVals.PPM, -body.getHeight() / 2f)
        leftScannerFixture.setReceiver(Receivers.FILTER) filter@{
            return@filter it.getType().equalsAny(FixtureType.BLOCK, FixtureType.DEATH)
        }
        leftScannerFixture.setReceiver(Receivers.CONSUMER) { _, fixture ->
            when (fixture.getType()) {
                FixtureType.BLOCK -> leftScannerFixture.putProperty(ConstKeys.BLOCK, true)
                FixtureType.DEATH -> leftScannerFixture.putProperty(ConstKeys.DEATH, true)
            }
        }
        body.addFixture(leftScannerFixture)
        leftScannerFixture.drawingColor = Color.GOLD
        drawableShapesComponent.addDebug { leftScannerFixture }

        val rightScannerFixture = Fixture(body, FixtureType.CONSUMER, GameRectangle().setSize(0.25f * ConstVals.PPM))
        rightScannerFixture.offsetFromBodyAttachment.set(0.75f * ConstVals.PPM, -body.getHeight() / 2f)
        rightScannerFixture.setReceiver(Receivers.FILTER) filter@{
            return@filter it.getType().equalsAny(FixtureType.BLOCK, FixtureType.DEATH)
        }
        rightScannerFixture.setReceiver(Receivers.CONSUMER) { _, fixture ->
            when (fixture.getType()) {
                FixtureType.BLOCK -> rightScannerFixture.putProperty(ConstKeys.BLOCK, true)
                FixtureType.DEATH -> rightScannerFixture.putProperty(ConstKeys.DEATH, true)
            }
        }
        body.addFixture(rightScannerFixture)
        rightScannerFixture.drawingColor = Color.YELLOW
        drawableShapesComponent.addDebug { rightScannerFixture }

        body.preProcess.put(ConstKeys.DEATH) {
            body.physics.collisionOn = !knockedToDeath
            if (knockedToDeath) body.forEachFixture { it.setActive(false) }
        }

        body.preProcess.put(ConstKeys.GRAVITY) {
            body.preProcess.put(ConstKeys.GRAVITY) {
                val gravity = when {
                    !body.isSensing(BodySense.FEET_ON_GROUND) || knockedToDeath -> GRAVITY
                    else -> GROUND_GRAVITY
                }
                body.physics.gravity.y = gravity * ConstVals.PPM
            }
        }

        body.preProcess.put(ConstKeys.SCANNER) {
            leftScannerFixture.putProperty(ConstKeys.BLOCK, false)
            leftScannerFixture.putProperty(ConstKeys.DEATH, false)

            rightScannerFixture.putProperty(ConstKeys.BLOCK, false)
            rightScannerFixture.putProperty(ConstKeys.DEATH, false)
        }

        body.postProcess.put(ConstKeys.SCANNER) {
            if (knockedToDeath) return@put

            if (isFacing(Facing.LEFT)) {
                if (body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_LEFT) ||
                    leftScannerFixture.getProperty(ConstKeys.DEATH, Boolean::class) == true ||
                    (body.isSensing(BodySense.FEET_ON_GROUND) &&
                        leftScannerFixture.getProperty(ConstKeys.BLOCK, Boolean::class) != true)
                ) facing = Facing.RIGHT
            } else if (isFacing(Facing.RIGHT)) {
                if (body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_RIGHT) ||
                    rightScannerFixture.getProperty(ConstKeys.DEATH, Boolean::class) == true ||
                    (body.isSensing(BodySense.FEET_ON_GROUND) &&
                        rightScannerFixture.getProperty(ConstKeys.BLOCK, Boolean::class) != true)
                ) facing = Facing.LEFT
            }
        }

        addComponent(drawableShapesComponent.build())

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGEABLE),
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { it.setSize(2f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            val position = Position.BOTTOM_CENTER
            sprite.setPosition(body.getPositionPoint(position), position)
            sprite.setFlip(isFacing(Facing.RIGHT), knockedToDeath)
            sprite.hidden = damageBlink
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { "walk" }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(animDefs, animations, regions)
                }
                .build()
        )
        .build()


    private fun getKnockedToDeath(shellBounds: GameRectangle) {
        knockedToDeath = true
        body.physics.velocity.y = KNOCKED_TO_DEATH_BUMP * ConstVals.PPM
        requestToPlaySound(SoundAsset.SMB3_KICK_SOUND, false)
        spawnWhackForOverlap(body.getBounds(), shellBounds)
    }
}
