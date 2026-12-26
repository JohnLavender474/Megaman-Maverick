package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.assets.SoundAsset

/**
 * What the phase 2 capsule shows during the tell (PREPARE) of each card: a claw pose, a cockpit face and a sound. The
 * rest card has no tell: its pose is the hang the claws keep between attacks. The collapse has no tell either: its
 * pose is the limp hang of the collapse. Between attacks (the hops, the settles, the rests) the claws hang away from
 * the hull and drift ([restPose]).
 */
object WilyCapsuleTells {

    /** The rest pose of the left claw, in tiles from its anchor; the right claw mirrors it. */
    private const val HANG_X = 0f
    private const val HANG_Y = -2f

    /**
     * The rest pose of a left claw whose hanging tip would be over a platform: down and in, toward the room center. It
     * is far enough in that the drift and the wander never take the tip into a platform's keep-out box, whose push
     * would make the tip jump.
     */
    private const val SIDE_HANG_X = 2.5f
    private const val SIDE_HANG_Y = -1.75f

    /** Half the size of a claw tip's damage box (tiles): the clearance of a tip from a platform's space. */
    private const val TIP_CLEARANCE = 0.375f

    /**
     * The clearance of a tell's path from a platform's space (tiles), more than [TIP_CLEARANCE]: the drawn claw and
     * its damage boxes trail the tip's path, and cut its corners.
     */
    private const val TELL_PATH_CLEARANCE = 0.6f

    private const val COIL_X = -3f
    private const val COIL_Y = 1.5f
    private const val LIFT_X = -1.5f
    private const val LIFT_Y = 3f
    private const val RAISE_X = -0.5f
    private const val RAISE_Y = 3.5f
    private const val TUCK_X = 1f
    private const val TUCK_Y = -1f
    private const val JAW_BACK_X = -2.5f
    private const val JAW_BACK_Y = 1.5f
    private const val JAW_BACK_HIGH_X = -0.5f
    private const val JAW_BACK_HIGH_Y = 2.75f
    private const val SPREAD_X = -3.5f
    private const val SPREAD_Y = 1f
    private const val REACH_DOWN_X = -0.5f
    private const val REACH_DOWN_Y = -3.5f
    private const val FOLD_X = -1.5f
    private const val FOLD_Y = 1.25f

    /** The open jaws of a charge: how far the tips are ahead of the hull center, and to each side of the aim. */
    private const val JAW_REACH = 6f
    private const val JAW_HALF_WIDTH = 1.25f

    /** The closed jaws: each tip this far to its side of the aimed place. */
    private const val JAW_CLOSED_HALF_WIDTH = 0.4f
    private const val LIMP_X = 0f
    private const val LIMP_Y = -1.25f

    /** A suffix of the phase 2 animation keys; null for the rest card. */
    fun face(card: WilyCapsuleCard) = when (card) {
        WilyCapsuleCard.DIVE, WilyCapsuleCard.CHARGE, WilyCapsuleCard.SLINGSHOT, WilyCapsuleCard.WALK -> "angry"
        WilyCapsuleCard.LUNGE, WilyCapsuleCard.PIN -> "laugh"
        WilyCapsuleCard.REST, WilyCapsuleCard.COLLAPSE -> null
    }

    fun sound(card: WilyCapsuleCard) = when (card) {
        WilyCapsuleCard.LUNGE -> SoundAsset.CAPSULE_LUNGE_TELL_SOUND
        WilyCapsuleCard.PIN -> SoundAsset.CAPSULE_PIN_TELL_SOUND
        WilyCapsuleCard.DIVE -> SoundAsset.CAPSULE_DIVE_TELL_SOUND
        WilyCapsuleCard.CHARGE -> SoundAsset.CAPSULE_CHARGE_TELL_SOUND
        WilyCapsuleCard.SLINGSHOT -> SoundAsset.CAPSULE_LOW_SWAY_TELL_SOUND
        WilyCapsuleCard.WALK -> SoundAsset.CAPSULE_WALK_TELL_SOUND
        WilyCapsuleCard.REST, WilyCapsuleCard.COLLAPSE -> null
    }

    /**
     * The idle offset of one claw, in tiles from its anchor. A lunge coils back and a pin lifts only the claw on
     * [attackerLeft]'s side; a dive raises both high, a charge swings both back and wide, a slingshot spreads both, a
     * walk reaches both down to the floor. In a collapse both hang limp, shorter than the rest hang.
     */
    fun pose(card: WilyCapsuleCard, leftClaw: Boolean, attackerLeft: Boolean, out: Vector2): Vector2 {
        when (card) {
            WilyCapsuleCard.LUNGE ->
                if (leftClaw == attackerLeft) out.set(COIL_X, COIL_Y) else out.set(HANG_X, HANG_Y)

            WilyCapsuleCard.PIN ->
                if (leftClaw == attackerLeft) out.set(LIFT_X, LIFT_Y) else out.set(HANG_X, HANG_Y)

            WilyCapsuleCard.DIVE -> out.set(RAISE_X, RAISE_Y)
            WilyCapsuleCard.CHARGE -> out.set(JAW_BACK_X, JAW_BACK_Y)
            WilyCapsuleCard.SLINGSHOT -> out.set(SPREAD_X, SPREAD_Y)
            WilyCapsuleCard.WALK -> out.set(REACH_DOWN_X, REACH_DOWN_Y)
            WilyCapsuleCard.REST -> out.set(HANG_X, HANG_Y)
            WilyCapsuleCard.COLLAPSE -> out.set(LIMP_X, LIMP_Y)
        }
        if (!leftClaw) out.x = -out.x
        return out
    }

    /** The pose of one claw tucked under the hull, in tiles from its anchor. */
    fun tuckPose(leftClaw: Boolean, out: Vector2): Vector2 = out.set(if (leftClaw) TUCK_X else -TUCK_X, TUCK_Y)

    /** The pose of one claw folded up over its barrel, clear of who ducks under the hull, in tiles from its anchor. */
    fun foldPose(leftClaw: Boolean, out: Vector2): Vector2 = out.set(if (leftClaw) FOLD_X else -FOLD_X, FOLD_Y)

    /**
     * The place of one claw of the open jaws of a charge, in tiles from the hull center: ahead of the hull along the
     * unit ([directionX], [directionY]) and to one side of it, the left claw on the side that keeps it left.
     */
    fun openJaw(leftClaw: Boolean, directionX: Float, directionY: Float, out: Vector2): Vector2 = jawSide(
        leftClaw = leftClaw,
        directionX = directionX,
        directionY = directionY,
        out = out
    ).scl(JAW_HALF_WIDTH).add(directionX * JAW_REACH, directionY * JAW_REACH)

    /** The place of one claw of the closed jaws of a charge toward the unit direction, from the aimed place (tiles). */
    fun closedJaw(leftClaw: Boolean, directionX: Float, directionY: Float, out: Vector2): Vector2 = jawSide(
        leftClaw = leftClaw,
        directionX = directionX,
        directionY = directionY,
        out = out
    ).scl(JAW_CLOSED_HALF_WIDTH)

    /** The unit vector across the direction, to the left for the left claw. */
    private fun jawSide(leftClaw: Boolean, directionX: Float, directionY: Float, out: Vector2): Vector2 {
        out.set(directionY, -directionX)
        return if ((out.x <= 0f) == leftClaw) out else out.scl(-1f)
    }

    /**
     * The pose of one claw at rest, in tiles from its anchor at ([anchorX], [anchorY]) (tiles from the room's bottom
     * left): the hang, or the side hang (down and toward the room center) where the hanging tip would be in a
     * platform's space.
     */
    fun restPose(leftClaw: Boolean, anchorX: Float, anchorY: Float, out: Vector2): Vector2 {
        pose(
            card = WilyCapsuleCard.REST,
            leftClaw = leftClaw,
            attackerLeft = true,
            out = out
        )
        val tipX = anchorX + out.x
        val tipY = anchorY + out.y
        return if (WilyCapsuleStations.crossesPlatformSpace(
            fromX = tipX,
            fromY = tipY,
            toX = tipX,
            toY = tipY,
            margin = TIP_CLEARANCE
        ))
            out.set(if (leftClaw) SIDE_HANG_X else -SIDE_HANG_X, SIDE_HANG_Y) else out
    }

    /**
     * The tell pose of one claw ([pose]) for the claw at ([anchorX], [anchorY]) (tiles from the room's bottom left)
     * that now holds the offset ([fromX], [fromY]) (tiles). The attacking claw of a lunge or a pin moves straight to
     * its pose; when that path passes a platform's space, it coils toward the room center instead (the pose mirrored),
     * so the tell itself never sweeps a Mega Man on a platform. A claw of a charge then goes high over the hull
     * instead of wide. The other claw of a lunge or a pin keeps its [restPose], since the plain hang can be in a platform's
     * space.
     */
    fun tellPose(
        card: WilyCapsuleCard,
        leftClaw: Boolean,
        attackerLeft: Boolean,
        anchorX: Float,
        anchorY: Float,
        fromX: Float,
        fromY: Float,
        out: Vector2
    ): Vector2 {
        val clawAttack = card == WilyCapsuleCard.LUNGE || card == WilyCapsuleCard.PIN
        if (clawAttack && leftClaw != attackerLeft) return restPose(
            leftClaw = leftClaw,
            anchorX = anchorX,
            anchorY = anchorY,
            out = out
        )
        pose(
            card = card,
            leftClaw = leftClaw,
            attackerLeft = attackerLeft,
            out = out
        )
        if ((clawAttack || card == WilyCapsuleCard.CHARGE) && WilyCapsuleStations.crossesPlatformSpace(
                fromX = anchorX + fromX,
                fromY = anchorY + fromY,
                toX = anchorX + out.x,
                toY = anchorY + out.y,
                margin = TELL_PATH_CLEARANCE
            )
        ) {
            if (clawAttack) out.x = -out.x
            else out.set(if (leftClaw) JAW_BACK_HIGH_X else -JAW_BACK_HIGH_X, JAW_BACK_HIGH_Y)
        }
        return out
    }
}
