package com.megaman.maverick.game.entities.megaman.sprites

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.equalsAny
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.drawables.sprites.containsRegion
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.megaman.weapons.MEGAMAN_LOADOUT
import com.megaman.maverick.game.weapons.WeaponDef
import com.megaman.maverick.game.entities.megaman.sprites.MegamanAnimationDefs.CHARGING_FRAME_DUR
import java.util.function.Supplier

class MegamanAnimations(
    private val services: MegaServices,
    private val regionProcessor: MegaRegionProcessor? = null,
    private val squintRegions: ObjectMap<TextureRegion, TextureRegion>? = null
) : Initializable, Supplier<OrderedMap<String, IAnimation>> {

    companion object {
        const val TAG = "MegamanAnimations"

        private const val ATLAS_FILE_SUFFIX = ".txt"

        private val fullKeys = ObjectMap<WeaponDef<*>, ObjectMap<String, String>>()

        fun buildFullKey(regionKey: String, weapon: WeaponDef<*>): String {
            val keys = fullKeys.get(weapon) ?: ObjectMap<String, String>().also { fullKeys.put(weapon, it) }
            return keys.get(regionKey)
                ?: "${regionKey}_${weapon.id.replace("_", "")}".also { keys.put(regionKey, it) }
        }
    }

    private val animations = OrderedMap<String, IAnimation>()
    private val squintPatches = ObjectMap<String, TextureRegion>()

    private var initialized = false

    override fun init(vararg params: Any) {
        if (squintRegions != null) loadSquintPatches()

        MEGAMAN_LOADOUT.weapons.forEach { weapon ->
            val assetSource = MEGAMAN_LOADOUT.lookOf(weapon).atlas.source
            val atlas = services.assets.getTextureAtlas(assetSource)
            val atlasName = assetSource.substringAfterLast('/').removeSuffix(ATLAS_FILE_SUFFIX)

            MegamanAnimationDefs.getKeys().forEach { defKey ->
                if (!atlas.containsRegion(defKey)) return@forEach

                val fullKey = buildFullKey(defKey, weapon)
                val animation = buildAnimation(defKey, atlas, atlasName, fullKey)
                animations.put(fullKey, animation)

                GameLogger.debug(TAG, "init(): put animation \'$defKey\' with key \'$fullKey\'")
            }
        }
    }

    override fun get(): OrderedMap<String, IAnimation> {
        if (!initialized) {
            init()
            initialized = true
        }
        return animations
    }

    private fun loadSquintPatches() {
        val regions = services.assets.getTextureAtlas(TextureAsset.MEGAMAN_SQUINT.source).regions
        for (i in 0 until regions.size) {
            val region = regions[i]
            squintPatches.put(squintPatchKey(region.name, region.index), region)
        }
    }

    private fun squintPatchKey(regionName: String, index: Int) = "$regionName#$index"

    private fun putSquintFrame(atlasName: String, regionKey: String, index: Int, frame: TextureRegion) {
        val frameToPatch = squintRegions ?: return
        val patch = squintPatches.get(squintPatchKey("$atlasName/$regionKey", index)) ?: return
        frameToPatch.put(frame, patch)
    }

    private fun putSquintFrames(atlasName: String, regionKey: String, frames: Array<TextureRegion>, count: Int) {
        for (i in 0 until count) putSquintFrame(atlasName, regionKey, i, frames[i])
    }

    private fun buildAnimation(
        defKey: String,
        atlas: TextureAtlas,
        atlasName: String,
        fullKey: String
    ) = when (defKey) {
        "stand" -> buildStandAnimation(atlas, atlasName, shoot = false, loop = true)
        "stand_shoot" -> buildStandAnimation(atlas, atlasName, shoot = true, loop = true)
        else -> {
            val region = atlas.findRegion(defKey)
            var (rows, columns, durations, loop, reverse) = MegamanAnimationDefs.get(defKey)
            val regions = region.splitAndFlatten(rows, columns, Array())
            val stripFrameCount = regions.size
            var appendedFrameKey: String? = null

            // I'm too lazy to go in and manually add the "uncharged" region to each charging animation, so I'm doing
            // programatically here. Not the smartest move, but... well, yeah, just not the smartest move lol. This
            // is SUPER hacky, but... it's kinda fun to be stupid and hacky sometimes. Anyway, if this doesn't work,
            // then it's easy enough (though time-consuming as fuck) to go through each animation and manually add a
            // frame.
            if (defKey.contains("charge_half") || defKey.contains("charge_full")) {
                val unchargedKey = defKey.split("_")
                    .filter { keyPart -> !keyPart.equalsAny("charge", "half", "full") }
                    .joinToString("_")

                GameLogger.debug(
                    TAG,
                    "buildAnimation(): building charge animation: " +
                        "defKey=$defKey, unchargedKey=$unchargedKey, regions=${regions.size}, durations=${durations.size}"
                )

                if (atlas.containsRegion(unchargedKey)) {
                    appendedFrameKey = unchargedKey
                    val unchargedRegion = atlas.findRegion(unchargedKey)

                    val (uRows, uColumns, _, _) = MegamanAnimationDefs.get(unchargedKey)
                    val unchargedRegions = unchargedRegion.splitAndFlatten(uRows, uColumns, Array())

                    regions.add(unchargedRegions[0]) // only add the first region

                    durations = Array(durations) // create copy of array so that original isn't modified
                    durations.add(CHARGING_FRAME_DUR)

                    GameLogger.debug(
                        TAG, "buildAnimation(): built charge animation: " +
                            "regions=${regions.size}, durations=${durations.size}"
                    )
                } else GameLogger.error(TAG, "buildAnimation(): no region for uncharged key: $unchargedKey")
            }

            if (regionProcessor != null) for (i in 0 until regions.size)
                regions[i] = regionProcessor.process(regions[i], defKey, fullKey, rows, columns, durations, loop, i)

            putSquintFrames(atlasName, defKey, regions, stripFrameCount)
            if (appendedFrameKey != null) putSquintFrame(atlasName, appendedFrameKey, 0, regions[regions.size - 1])

            Animation(regions, durations, loop, reverse)
        }
    }

    private fun buildStandAnimation(
        atlas: TextureAtlas,
        atlasName: String?,
        shoot: Boolean,
        loop: Boolean = true,
        reverse: Boolean = false
    ): IAnimation {
        val runTransKey = if (shoot) "run_trans_shoot" else "run_trans"
        val region2 = atlas.findRegion(runTransKey)
        val runTransDef = MegamanAnimationDefs.get(runTransKey)
        val runTransRegs = region2.splitAndFlatten(runTransDef.rows, runTransDef.cols, Array())
        val runTransAnim = Animation(runTransRegs, runTransDef.durations, false, reverse)
        if (atlasName != null) putSquintFrames(atlasName, runTransKey, runTransRegs, runTransRegs.size)

        val standKey = if (shoot) "stand_shoot" else "stand"
        val region1 = atlas.findRegion(standKey)
        val standDef = MegamanAnimationDefs.get(standKey)
        val standRegs = region1.splitAndFlatten(standDef.rows, standDef.cols, Array())
        val standAnim = Animation(standRegs, standDef.durations, loop, reverse)
        if (atlasName != null) putSquintFrames(atlasName, standKey, standRegs, standRegs.size)

        return object : IAnimation {

            private var loop = loop

            override fun update(delta: Float) = when {
                !runTransAnim.isFinished() -> runTransAnim.update(delta)
                else -> standAnim.update(delta)
            }

            override fun reset() {
                runTransAnim.reset()
                standAnim.reset()
            }

            override fun getCurrentRegion() = when {
                !runTransAnim.isFinished() -> runTransAnim.getCurrentRegion()
                else -> standAnim.getCurrentRegion()
            }

            override fun isFinished() = !loop && standAnim.isFinished()

            override fun getDuration() = runTransAnim.getDuration() + standAnim.getDuration()

            override fun setFrameDuration(frameDuration: Float) {
                runTransAnim.setFrameDuration(frameDuration)
                standAnim.setFrameDuration(frameDuration)
            }

            override fun setFrameDuration(index: Int, frameDuration: Float) {
                val firstAnimSize = runTransAnim.size()
                if (index < firstAnimSize) runTransAnim.setFrameDuration(index, frameDuration)
                else standAnim.setFrameDuration(index - firstAnimSize, frameDuration)
            }

            override fun isLooping() = loop

            override fun setLooping(loop: Boolean) {
                this.loop = loop
            }

            override fun reversed(): IAnimation {
                throw Error("Not yet implemented")
            }

            override fun slice(start: Int, end: Int): IAnimation {
                throw Error("Not yet implemented")
            }

            override fun setIndex(index: Int) {
                throw Error("Not yet implemented")
            }

            override fun getIndex() = when {
                !runTransAnim.isFinished() -> runTransAnim.getIndex()
                else -> runTransAnim.size() + standAnim.getIndex()
            }

            override fun setCurrentTime(time: Float) {
                val firstAnimDur = runTransAnim.getDuration()
                if (time < firstAnimDur) runTransAnim.setCurrentTime(time)
                else standAnim.setCurrentTime(time - firstAnimDur)
            }

            override fun getCurrentTime() = when {
                !runTransAnim.isFinished() -> runTransAnim.getCurrentTime()
                else -> runTransAnim.getDuration() + standAnim.getCurrentTime()
            }

            override fun setToEnd() {
                runTransAnim.setToEnd()
                standAnim.setToEnd()
            }

            override fun copy() = buildStandAnimation(atlas, atlasName = null, shoot, loop, reverse)
        }
    }
}

interface MegaRegionProcessor {

    fun process(
        region: TextureRegion,
        defKey: String,
        fullKey: String,
        rows: Int,
        columns: Int,
        durations: Array<Float>,
        loop: Boolean,
        index: Int
    ): TextureRegion
}
