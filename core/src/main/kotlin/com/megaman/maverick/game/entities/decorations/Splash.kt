package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.special.Mud
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.getBounds
import kotlin.math.ceil
import kotlin.math.round

class Splash(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IAudioEntity {

    enum class SplashType(
        val defaultAlpha: Float,
        val defaultSection: DrawingSection,
        val defaultPriority: Int,
        val defaultSize: Float,
        val regionkey: String
    ) {
        BLUE(0.5f, DrawingSection.PLAYGROUND, -1, 2f * ConstVals.PPM, "Water/Splash_v2"),
        WHITE(0.5f, DrawingSection.PLAYGROUND, -1, 2f * ConstVals.PPM, "Water/WhiteSplash"),
        TOXIC(0.5f, DrawingSection.PLAYGROUND, -1, 2f * ConstVals.PPM, "Water/ToxicSplash"),
        BLUE_RAIN(1f, DrawingSection.PLAYGROUND, -1, ConstVals.PPM.toFloat(), "Water/BlueRainSplash"),
        PURPLE_RAIN(1f, DrawingSection.PLAYGROUND, -1, ConstVals.PPM.toFloat(), "Water/PurpleRainSplash"),
        SAND(1f, DrawingSection.PLAYGROUND, 10, 2f * ConstVals.PPM, "SandSplash"),
        MUD(1f, DrawingSection.PLAYGROUND, 23, 2f * ConstVals.PPM, "MudSplash")
    }

    companion object {
        const val TAG = "Splash"
        private const val CULL_TIME = 0.375f
        private const val FRAME_DUR = 0.075f
        private const val STAGES = 5

        private const val MUD_BASE_DEPTH = 10f
        private val regions = ObjectMap<String, TextureRegion>()

        /** `MudSplash` has one row for each wave frame of `Mud`, and one column for each stage of the splash. */
        private val mudFrames = Array<TextureRegion>()

        fun splashOnWaterSurface(
            splasher: GameRectangle,
            water: GameRectangle,
            type: SplashType,
            makeSound: Boolean = true
        ) {
            GameLogger.debug(TAG, "splashOnWaterSurface(): splasher=$splasher, water=$water, makeSound=$makeSound")

            val numSplashes = ceil(splasher.getWidth() / ConstVals.PPM).toInt()

            for (i in 0 until numSplashes) {
                val spawn = GameObjectPools.fetch(Vector2::class).set(
                    splasher.getX() + ConstVals.PPM / 2f + i * ConstVals.PPM,
                    water.getY() + water.getHeight()
                )

                val spawnProps = props(
                    ConstKeys.TYPE pairTo type,
                    ConstKeys.POSITION pairTo spawn
                )
                // TODO: pass makeSound for every type; the other types ignore it and keep their default sound
                if (type == SplashType.MUD) spawnProps.put(ConstKeys.SOUND, makeSound)

                val splash = MegaEntityFactory.fetch(Splash::class)!!
                splash.spawn(spawnProps)
            }
        }
    }

    private val cullTimer = Timer(CULL_TIME)
    private val terrainCut = Rectangle()
    private lateinit var type: SplashType

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENVIRONS_1.source)
            SplashType.entries.forEach { t -> regions.put(t.name, atlas.findRegion(t.regionkey)) }
            regions[SplashType.MUD.name].splitAndFlatten(Mud.WAVE_FRAMES, STAGES, mudFrames)
        }
        super.init()
        addComponent(SpritesComponent(ClippedSprite()))
        addComponent(defineAnimationsComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(AudioComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        type = when {
            spawnProps.containsKey(ConstKeys.TYPE) -> {
                val rawType = spawnProps.get(ConstKeys.TYPE)
                rawType as? SplashType ?: if (rawType is String) SplashType.valueOf(rawType.uppercase())
                else throw IllegalArgumentException("Type value must be a string or SplashType: $rawType")
            }

            else -> SplashType.BLUE
        }

        val spawn = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        val size = spawnProps.getOrDefault(ConstKeys.SIZE, type.defaultSize, Float::class)
        val rotation = spawnProps.getOrDefault(ConstKeys.ROTATION, 0f, Float::class)
        val alpha = spawnProps.getOrDefault(ConstKeys.ALPHA, type.defaultAlpha, Float::class)
        val priority = spawnProps.get(ConstKeys.PRIORITY, DrawingPriority::class)

        defaultSprite.let { sprite ->
            sprite.setSize(size)
            sprite.setPosition(spawn, Position.BOTTOM_CENTER)
            if (type == SplashType.MUD) {
                sprite.x = round(sprite.x / ConstVals.PPM) * ConstVals.PPM
                sprite.translateY(-MUD_BASE_DEPTH)
                sprite.setRegion(mudFrames[Mud.waveFrame * STAGES])
            }

            sprite.setOriginCenter()
            sprite.rotation = rotation

            sprite.setAlpha(alpha)

            sprite.priority.section = priority?.section ?: type.defaultSection
            sprite.priority.value = priority?.value ?: type.defaultPriority
        }
        clipMudSplash()

        cullTimer.reset()

        val makeSound = spawnProps.getOrDefault(ConstKeys.SOUND, type == SplashType.SAND, Boolean::class)
        if (makeSound) when (type) {
            SplashType.BLUE, SplashType.WHITE, SplashType.TOXIC ->
                requestToPlaySound(SoundAsset.SPLASH_SOUND, false)

            SplashType.SAND -> requestToPlaySound(SoundAsset.BRUSH_SOUND, false)

            SplashType.MUD -> requestToPlaySound(
                source = SoundAsset.MUD_SPLASH_SOUND,
                loop = false,
                allowOverlap = false
            )

            else -> {}
        }
    }

    private fun clipMudSplash() {
        val sprite = defaultSprite as ClippedSprite
        sprite.unclip()
        if (type != SplashType.MUD) return

        val blocks = MegaGameEntities.getOfType(EntityType.BLOCK).orderedItems()
        for (i in 0 until blocks.size) {
            val block = blocks[i]
            if (block.javaClass != Block::class.java) continue
            val bounds = (block as Block).body.getBounds()
            sprite.clip(terrainCut.set(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight()))
        }
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        cullTimer.update(delta)
        if (cullTimer.isFinished()) {
            destroy()
            return@UpdatablesComponent
        }
        if (type == SplashType.MUD) {
            val stage = (cullTimer.time / FRAME_DUR).toInt().coerceAtMost(STAGES - 1)
            defaultSprite.setRegion(mudFrames[Mud.waveFrame * STAGES + stage])
        }
    })

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { if (type == SplashType.MUD) null else type.name }
        val animations = ObjectMap<String, IAnimation>()
        SplashType.entries.forEach { t ->
            if (t != SplashType.MUD) animations.put(t.name, Animation(regions[t.name], 1, 5, 0.075f, false))
        }
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }

    override fun getType() = EntityType.DECORATION
}
