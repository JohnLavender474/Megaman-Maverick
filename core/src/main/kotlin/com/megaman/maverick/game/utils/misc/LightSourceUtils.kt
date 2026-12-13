package com.megaman.maverick.game.utils.misc

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.extensions.toInt
import com.maverick.game.engine.common.extensions.toObjectSet
import com.maverick.game.engine.common.objects.Properties
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.contracts.ILightSource
import com.megaman.maverick.game.entities.contracts.MegaGameEntity

object LightSourceUtils {

    fun loadLightSourceFromProps(
        lightSource: ILightSource,
        props: Properties
    ) {
        loadLightSourceKeysFromProps(lightSource, props)
        lightSource.lightSourceRadius = props.get(ConstKeys.RADIUS, Int::class)!!
        lightSource.lightSourceRadiance = props.get(ConstKeys.RADIANCE, Float::class)!!
    }

    fun loadLightSourceKeysFromProps(
        lightSource: ILightSource,
        props: Properties
    ) {
        val keys = props
            .get(ConstKeys.KEYS, String::class)
            ?.replace(Regex("\\s+"), "")
            ?.split(",")
            ?.map { it.toInt() }
            ?.toObjectSet()
        keys?.let { lightSource.lightSourceKeys.addAll(it) }
    }

    fun <T> sendLightSourceEvent(lightSource: T) where T : MegaGameEntity, T : ILightSource = sendLightSourceEvent(
        batch = lightSource.lightSourceBatch,
        keys = lightSource.lightSourceKeys,
        center = lightSource.lightSourceCenter,
        radiance = lightSource.lightSourceRadiance,
        radius = lightSource.lightSourceRadius
    )

    fun sendLightSourceEvent(
        batch: LightSourceBatch,
        keys: ObjectSet<Int>,
        center: Vector2,
        radiance: Float,
        radius: Int
    ) = batch.add(
        keys = keys,
        center = center,
        radius = radius * ConstVals.PPM,
        radiance = radiance
    )
}
