package com.hadash.data.alerts

import com.hadash.data.model.AlertCondition
import com.hadash.data.model.AlertRule
import com.hadash.data.model.HaEntity

/** What should happen with a rule after looking at a fresh entity state. */
enum class AlertOutcome { NONE, TRIGGER, RECOVER }

/**
 * Per-rule bookkeeping the evaluator needs between samples.
 *
 * [seeded] keeps the app quiet on startup: the first observation only records
 * the current situation instead of firing for a threshold that was already
 * crossed hours ago.
 */
data class AlertState(
    val seeded: Boolean = false,
    val active: Boolean = false,
    val lastState: String? = null,
    val lastFiredAt: Long = 0L,
)

data class AlertEvaluation(
    val outcome: AlertOutcome,
    val state: AlertState,
    val message: String = "",
)

/**
 * Pure decision logic for entity watches — no Android, no side effects, so the
 * tricky parts (edge detection, cooldown, recovery) stay testable.
 */
object AlertEvaluator {

    /** Is the watched condition true right now? */
    fun matches(rule: AlertRule, entity: HaEntity?): Boolean {
        if (rule.condition == AlertCondition.UNAVAILABLE) {
            return entity == null || entity.isUnavailable
        }
        if (entity == null || entity.isUnavailable) return false

        return when (rule.condition) {
            AlertCondition.ABOVE -> entity.numeric?.let { it > rule.threshold } ?: false
            AlertCondition.BELOW -> entity.numeric?.let { it < rule.threshold } ?: false
            AlertCondition.OUTSIDE -> entity.numeric?.let {
                val low = minOf(rule.threshold, rule.thresholdHigh)
                val high = maxOf(rule.threshold, rule.thresholdHigh)
                it < low || it > high
            } ?: false
            AlertCondition.EQUALS -> entity.state.equals(rule.textValue.trim(), ignoreCase = true)
            AlertCondition.TURNS_ON -> entity.isOn
            AlertCondition.TURNS_OFF -> !entity.isOn
            AlertCondition.CHANGES -> false // handled through lastState
            AlertCondition.UNAVAILABLE -> false // handled above
        }
    }

    fun evaluate(
        rule: AlertRule,
        entity: HaEntity?,
        previous: AlertState,
        now: Long,
    ): AlertEvaluation {
        if (!rule.enabled || rule.entityId.isBlank()) {
            return AlertEvaluation(AlertOutcome.NONE, previous)
        }

        val currentState = entity?.state
        val active = matches(rule, entity)
        val cooldownOver = now - previous.lastFiredAt >= rule.cooldownMinutes.coerceAtLeast(0) * 60_000L

        // First look at this rule: remember where things stand, stay silent.
        if (!previous.seeded) {
            return AlertEvaluation(
                outcome = AlertOutcome.NONE,
                state = previous.copy(seeded = true, active = active, lastState = currentState),
            )
        }

        if (rule.condition == AlertCondition.CHANGES) {
            val changed = currentState != null && previous.lastState != null && currentState != previous.lastState
            val fire = changed && cooldownOver
            return AlertEvaluation(
                outcome = if (fire) AlertOutcome.TRIGGER else AlertOutcome.NONE,
                state = previous.copy(
                    lastState = currentState,
                    lastFiredAt = if (fire) now else previous.lastFiredAt,
                ),
            )
        }

        val becameActive = active && !previous.active
        val becameInactive = !active && previous.active

        return when {
            becameActive && cooldownOver -> AlertEvaluation(
                outcome = AlertOutcome.TRIGGER,
                state = previous.copy(active = true, lastState = currentState, lastFiredAt = now),
                message = message(rule, entity),
            )

            becameInactive && rule.notifyOnRecovery && cooldownOver -> AlertEvaluation(
                outcome = AlertOutcome.RECOVER,
                state = previous.copy(active = false, lastState = currentState, lastFiredAt = now),
                message = recoveryMessage(rule, entity),
            )

            else -> AlertEvaluation(
                outcome = AlertOutcome.NONE,
                state = previous.copy(active = active, lastState = currentState),
            )
        }
    }

    /** Notification body for a triggered rule. */
    fun message(rule: AlertRule, entity: HaEntity?): String {
        if (rule.customMessage.isNotBlank()) return rule.customMessage
        val name = entity?.friendlyName ?: rule.entityId
        val unit = entity?.unit?.let { " $it" }.orEmpty()
        val value = entity?.state.orEmpty()
        return when (rule.condition) {
            AlertCondition.ABOVE -> "$name je $value$unit (nad ${trim(rule.threshold)}$unit)"
            AlertCondition.BELOW -> "$name je $value$unit (pod ${trim(rule.threshold)}$unit)"
            AlertCondition.OUTSIDE ->
                "$name je $value$unit (mimo ${trim(minOf(rule.threshold, rule.thresholdHigh))}–" +
                    "${trim(maxOf(rule.threshold, rule.thresholdHigh))}$unit)"
            AlertCondition.EQUALS -> "$name je „${rule.textValue}“"
            AlertCondition.TURNS_ON -> "$name se zapnulo"
            AlertCondition.TURNS_OFF -> "$name se vypnulo"
            AlertCondition.CHANGES -> "$name změnilo stav na $value$unit"
            AlertCondition.UNAVAILABLE -> "$name přestalo odpovídat"
        }
    }

    fun recoveryMessage(rule: AlertRule, entity: HaEntity?): String {
        val name = entity?.friendlyName ?: rule.entityId
        val unit = entity?.unit?.let { " $it" }.orEmpty()
        val value = entity?.state.orEmpty()
        return when (rule.condition) {
            AlertCondition.UNAVAILABLE -> "$name zase odpovídá"
            AlertCondition.TURNS_ON -> "$name se vypnulo"
            AlertCondition.TURNS_OFF -> "$name se zapnulo"
            else -> "$name je zpět v normálu ($value$unit)"
        }
    }

    private fun trim(value: Float): String =
        if (value == value.toLong().toFloat()) value.toLong().toString() else value.toString()
}
