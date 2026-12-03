package com.megaman.maverick.game.entities.protoman

import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.entities.isBehaviorActive
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.maverick.game.engine.behaviors.BehaviorType
import com.maverick.game.engine.players.SabreParams
import com.maverick.game.engine.players.SabreState
import com.maverick.game.engine.players.bodyOverGround

internal fun protomanSabreParams(proto: Protoman) = SabreParams(
    moves = objectMapOf(
        SabreState.FLOOR pairTo gdxArrayOf(
            ProtomanSabreMoves.SLASH_1,
            ProtomanSabreMoves.SLASH_2,
            ProtomanSabreMoves.SLASH_3
        ),
        SabreState.AIR pairTo gdxArrayOf(ProtomanSabreMoves.AIR),
        SabreState.WALL pairTo gdxArrayOf(ProtomanSabreMoves.WALL)
    ),
    atlas = MaverickTextureAsset.PROTOMAN,
    spriteSize = ProtomanValues.SPRITE_SIZE,
    artPxPerBodyFrame = 48,
    sound = MaverickSoundAsset.PROTO_SABRE_SOUND,
    canStart = { !proto.buster.shooting },
    chooseState = {
        when {
            proto.isBehaviorActive(BehaviorType.WALL_SLIDING) -> SabreState.WALL
            !proto.bodyOverGround -> SabreState.AIR
            else -> SabreState.FLOOR
        }
    },
    spriteOffsetY = { proto.spriteOffsetY() },
    endOnStateChange = true,
    landingMoves = objectMapOf(ProtomanSabreMoves.AIR pairTo ProtomanSabreMoves.AIR_LAND)
)
