package com.hadash.data.alerts

import android.content.Context
import com.hadash.data.HaRepository
import com.hadash.data.model.AlertRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Watches every enabled [AlertRule] against the live entity map and turns
 * threshold crossings into notifications.
 *
 * All the decision-making lives in [AlertEvaluator]; this class only keeps the
 * per-rule state and talks to the notification system.
 */
class AlertMonitor(
    context: Context,
    private val repository: HaRepository,
    private val scope: CoroutineScope,
) {

    private val notifier = AlertNotifier(context.applicationContext)
    private val states = mutableMapOf<String, AlertState>()

    private val _lastTriggered = MutableStateFlow<String?>(null)

    /** Most recent alert text, so the UI can echo it while the app is open. */
    val lastTriggered: StateFlow<String?> = _lastTriggered.asStateFlow()

    fun start() {
        repository.config
            .combine(repository.entities) { config, entities -> config.alerts to entities }
            .onEach { (rules, entities) ->
                // Forget state of rules that no longer exist.
                val ids = rules.map { it.id }.toSet()
                states.keys.retainAll(ids)

                val now = System.currentTimeMillis()
                rules.forEach { rule ->
                    val previous = states[rule.id] ?: AlertState()
                    val evaluation = AlertEvaluator.evaluate(rule, entities[rule.entityId], previous, now)
                    states[rule.id] = evaluation.state
                    when (evaluation.outcome) {
                        AlertOutcome.TRIGGER -> {
                            notifier.notifyAlert(rule, evaluation.message, recovered = false)
                            _lastTriggered.value = evaluation.message
                        }
                        AlertOutcome.RECOVER -> {
                            notifier.notifyAlert(rule, evaluation.message, recovered = true)
                            _lastTriggered.value = evaluation.message
                        }
                        AlertOutcome.NONE -> Unit
                    }
                }
            }
            .launchIn(scope)
    }

    fun canPostNotifications(): Boolean = notifier.canPost()

    fun ongoingNotification(activeRules: Int) = notifier.buildOngoingNotification(activeRules)
}
