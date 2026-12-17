package com.megaman.maverick.game.world.contacts.rules

import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.entities.isBehaviorActive
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.contacts.IContactRule
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.utils.VelocityAlteration
import com.megaman.maverick.game.utils.VelocityAlterationType
import com.megaman.maverick.game.utils.VelocityAlterator
import com.megaman.maverick.game.world.body.*
import com.megaman.maverick.game.world.push.FULL_PUSH_MIN_RATIO
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushHazardPhase
import com.megaman.maverick.game.world.push.PushKind
import com.megaman.maverick.game.world.push.fullPushSpeedX
import com.megaman.maverick.game.world.push.pushHazardPhase
import com.megaman.maverick.game.world.push.pushKind
import kotlin.math.abs

class ForceRule(private val receiverNeedsPushComponent: Boolean) : IContactRule {

    override fun onBegin(a: IFixture, b: IFixture, delta: Float) = push(ProcessState.BEGIN, a, b, delta)

    override fun onContinue(a: IFixture, b: IFixture, delta: Float) = push(ProcessState.CONTINUE, a, b, delta)

    override fun onEnd(a: IFixture, b: IFixture, delta: Float) = push(ProcessState.END, a, b, delta)

    // TODO: a decoration with a force fixture (ToxicWaterfall) adds velocity to a skipped body during a boss fill, and
    //  the body gets all of it at the release; no room with a fill has one
    private fun push(state: ProcessState, receiverFixture: IFixture, forceFixture: IFixture, delta: Float) {
        val receiveForce =
            receiverFixture.getOrDefaultProperty("${ConstKeys.RECEIVE}_${ConstKeys.FORCE}", true, Boolean::class)
        if (!receiveForce) return

        val kind = forceFixture.pushKind
        when {
            kind != null -> pushOfKind(kind, state, receiverFixture, forceFixture, delta)
            !receiverNeedsPushComponent -> pushWithNoKind(state, receiverFixture, forceFixture, delta)
        }
    }

    private fun pushWithNoKind(state: ProcessState, receiverFixture: IFixture, forceFixture: IFixture, delta: Float) {
        val alteration = forceFixture.receiver(Receivers.VELOCITY_ALTERATION)!!.invoke(receiverFixture, delta, state)
        apply(state, receiverFixture, alteration)
        receiverFixture.getBody().setBodySense(BodySense.FORCE_APPLIED, state != ProcessState.END)
        forceFixture.receiver(Receivers.RUNNABLE)?.invoke()
    }

    // TODO: an entity with a BODY and a PROJECTILE fixture in one push source is pushed once per fixture; no pushed
    //  entity has both (item 078i, #480)
    private fun pushOfKind(
        kind: PushKind,
        state: ProcessState,
        receiverFixture: IFixture,
        forceFixture: IFixture,
        delta: Float
    ) {
        val entity = receiverFixture.getEntity()
        val pushComponent = entity.getComponent(PushComponent::class)
        if (pushComponent == null && receiverNeedsPushComponent) return

        val scale = when {
            pushComponent == null -> kind.defaultScale
            receiverNeedsPushComponent -> pushComponent.scale(kind, default = 0f)
            else -> pushComponent.scale(kind)
        }
        if (scale == 0f && pushComponent?.lists(kind) != true) return

        val body = receiverFixture.getBody()
        if (state == ProcessState.END || entity.isBehaviorActive(BehaviorType.CLIMBING)) {
            body.setBodySense(BodySense.FORCE_APPLIED, false)
            return
        }

        val alteration = forceFixture.receiver(Receivers.VELOCITY_ALTERATION)!!.invoke(receiverFixture, delta, state)
        if (alteration.actionX != VelocityAlterationType.TRANSLATE ||
            alteration.actionY != VelocityAlterationType.TRANSLATE
        ) throw IllegalStateException(
            "A FORCE fixture of push kind $kind gave $alteration. A push of a kind is a position translate: " +
                "return TRANSLATE on both axes (a zero translate for no push)."
        )
        if (pushComponent != null && alteration.forceX != 0f) {
            val sourceVelocityX = alteration.forceX / delta
            val fullPushSpeedX = forceFixture.fullPushSpeedX
            pushComponent.record(
                kind = kind,
                sourceVelocityX = sourceVelocityX,
                full = fullPushSpeedX > 0f && abs(sourceVelocityX) >= fullPushSpeedX * FULL_PUSH_MIN_RATIO,
                active = forceFixture.pushHazardPhase == PushHazardPhase.ACTIVE
            )
        }
        if (scale == 0f) return
        alteration.forceX *= scale
        alteration.forceY *= scale
        apply(state, receiverFixture, alteration)

        val pushed = alteration.forceX != 0f || alteration.forceY != 0f
        body.setBodySense(BodySense.FORCE_APPLIED, pushed)
        forceFixture.receiver(Receivers.RUNNABLE)?.invoke()
    }

    private fun apply(state: ProcessState, receiverFixture: IFixture, alteration: VelocityAlteration) {
        val forceListener = receiverFixture.receiver(Receivers.FORCE_ALTERATION, state)
        if (forceListener != null) forceListener.invoke(alteration)
        else VelocityAlterator.alterate(receiverFixture.getBody(), alteration)
    }
}
