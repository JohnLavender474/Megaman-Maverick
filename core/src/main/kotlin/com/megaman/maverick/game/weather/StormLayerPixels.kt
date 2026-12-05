package com.megaman.maverick.game.weather

class StormLayerPixels(
    val veil: IntArray = IntArray(StormLayerFill.WIDTH * StormLayerFill.HEIGHT),
    val shine: IntArray = IntArray(StormLayerFill.SHINE_WIDTH * StormLayerFill.SHINE_HEIGHT),
    val backStrips: IntArray = IntArray(StormLayerFill.WIDTH * StormLayerFill.HEIGHT),
    val front: IntArray = IntArray(StormLayerFill.WIDTH * StormLayerFill.HEIGHT),
    val frontStrips: IntArray = IntArray(StormLayerFill.WIDTH * StormLayerFill.HEIGHT)
) {

    init {
        val viewPixels = StormLayerFill.WIDTH * StormLayerFill.HEIGHT
        require(veil.size == viewPixels && backStrips.size == viewPixels && front.size == viewPixels &&
            frontStrips.size == viewPixels) { "Each view layer needs $viewPixels pixels" }
        require(shine.size == StormLayerFill.SHINE_WIDTH * StormLayerFill.SHINE_HEIGHT) {
            "The shine layer needs ${StormLayerFill.SHINE_WIDTH * StormLayerFill.SHINE_HEIGHT} pixels"
        }
    }
}
