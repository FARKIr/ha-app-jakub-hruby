package com.hadash.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hadash.ServiceLocator
import com.hadash.data.model.AlertRule
import com.hadash.data.model.AppConfig
import com.hadash.data.model.BehaviorConfig
import com.hadash.data.model.CardConfig
import com.hadash.data.model.ConnectionStatus
import com.hadash.data.model.DashboardPage
import com.hadash.data.model.HaConnection
import com.hadash.data.model.HaEntity
import com.hadash.data.model.HistorySeries
import com.hadash.data.model.SecurityConfig
import com.hadash.data.model.TapAction
import com.hadash.data.model.ThemeConfig
import com.hadash.data.net.HaJson
import com.hadash.service.MonitorService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/**
 * Bridges the repository to Compose: exposes state, funnels every user gesture
 * into a service call and keeps one-off messages for the snackbar.
 */
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ServiceLocator.repository(application)

    val config: StateFlow<AppConfig> = repository.config
    val entities: StateFlow<Map<String, HaEntity>> = repository.entities
    val connection: StateFlow<HaConnection> = repository.connection
    val status: StateFlow<ConnectionStatus> = repository.status
    val statusDetail: StateFlow<String?> = repository.statusDetail
    val configLoaded: StateFlow<Boolean> = repository.configLoaded

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _editMode = MutableStateFlow(false)
    val editMode: StateFlow<Boolean> = _editMode.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    fun entity(entityId: String?): HaEntity? = entityId?.let { entities.value[it] }

    fun setEditMode(enabled: Boolean) {
        _editMode.value = enabled
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun notify(text: String) {
        _message.value = text
    }

    // -- connection ---------------------------------------------------------

    suspend fun testConnection(candidate: HaConnection): Result<Unit> = repository.testConnection(candidate)

    fun saveConnection(candidate: HaConnection, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveConnection(candidate)
            onSaved()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _refreshing.value = true
            repository.refreshStates()
                .onFailure { _message.value = it.message }
            _refreshing.value = false
        }
    }

    fun reconnect() = repository.reconnect()

    fun pauseLiveUpdates() = repository.stopLiveUpdates()

    fun resumeLiveUpdates() = repository.resumeLiveUpdates()

    fun forgetConnection(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.forgetEverything()
            onDone()
        }
    }

    // -- configuration ------------------------------------------------------

    fun updateTheme(transform: (ThemeConfig) -> ThemeConfig) {
        repository.updateConfig { it.copy(theme = transform(it.theme)) }
    }

    fun updateConfig(transform: (AppConfig) -> AppConfig) {
        repository.updateConfig(transform)
    }

    fun saveCard(pageId: String, card: CardConfig) {
        repository.updateConfig { it.updateCard(pageId, card) }
    }

    fun deleteCard(pageId: String, cardId: String) {
        repository.updateConfig { it.removeCard(pageId, cardId) }
        _message.value = "Karta smazána"
    }

    fun moveCard(pageId: String, cardId: String, offset: Int) {
        repository.updateConfig { it.moveCard(pageId, cardId, offset) }
    }

    fun duplicateCard(pageId: String, cardId: String) {
        repository.updateConfig { it.duplicateCard(pageId, cardId) }
        _message.value = "Karta zkopírována"
    }

    // -- behaviour, security and alerts --------------------------------------

    fun updateBehavior(transform: (BehaviorConfig) -> BehaviorConfig) {
        repository.updateConfig { it.copy(behavior = transform(it.behavior)) }
    }

    fun updateSecurity(transform: (SecurityConfig) -> SecurityConfig) {
        repository.updateConfig { it.copy(security = transform(it.security)) }
    }

    /** Turns background monitoring on or off, keeping the service in sync. */
    fun setBackgroundMonitoring(enabled: Boolean) {
        updateBehavior { it.copy(backgroundMonitoring = enabled) }
        MonitorService.sync(getApplication(), enabled)
    }

    /** Re-applies the stored preference, e.g. after the app was restarted. */
    fun syncBackgroundMonitoring() {
        MonitorService.sync(getApplication(), config.value.behavior.backgroundMonitoring)
    }

    fun saveAlert(rule: AlertRule) {
        repository.updateConfig { it.upsertAlert(rule) }
    }

    fun deleteAlert(ruleId: String) {
        repository.updateConfig { it.removeAlert(ruleId) }
        _message.value = "Hlídání smazáno"
    }

    fun canPostNotifications(): Boolean =
        ServiceLocator.alertMonitor(getApplication()).canPostNotifications()

    fun addPage(name: String) {
        repository.updateConfig { it.copy(pages = it.pages + DashboardPage(name = name.ifBlank { "Nový" })) }
    }

    fun updatePage(page: DashboardPage) {
        repository.updateConfig { config ->
            config.copy(pages = config.pages.map { if (it.id == page.id) page else it })
        }
    }

    fun deletePage(pageId: String) {
        repository.updateConfig { config ->
            if (config.pages.size <= 1) config
            else config.copy(pages = config.pages.filterNot { it.id == pageId })
        }
    }

    fun movePage(pageId: String, offset: Int) {
        repository.updateConfig { config ->
            val index = config.pages.indexOfFirst { it.id == pageId }
            val target = index + offset
            if (index < 0 || target !in config.pages.indices) config
            else {
                val pages = config.pages.toMutableList()
                pages.add(target, pages.removeAt(index))
                config.copy(pages = pages)
            }
        }
    }

    fun exportConfig(): String = repository.exportConfig()

    fun importConfig(raw: String) {
        viewModelScope.launch {
            repository.importConfig(raw)
                .onSuccess { _message.value = "Konfigurace načtena" }
                .onFailure { _message.value = "Neplatný JSON konfigurace" }
        }
    }

    // -- actions ------------------------------------------------------------

    fun toggle(entityId: String) {
        if (entityId.isBlank()) return
        viewModelScope.launch {
            repository.toggle(entityId).onFailure { _message.value = it.message }
        }
    }

    fun callService(serviceSpec: String, entityId: String?, extraJson: String = "") {
        if (serviceSpec.isBlank()) {
            _message.value = "Karta nemá nastavenou službu"
            return
        }
        viewModelScope.launch {
            repository.callServiceSpec(serviceSpec, entityId, parseServiceData(extraJson))
                .onFailure { _message.value = it.message }
        }
    }

    fun callService(domain: String, service: String, entityId: String?, data: JsonObject) {
        viewModelScope.launch {
            repository.callService(domain, service, entityId, data).onFailure { _message.value = it.message }
        }
    }

    fun setNumericValue(entity: HaEntity, value: Float) {
        val entityId = entity.entityId
        when (entity.domain) {
            "input_number" -> callService(
                "input_number", "set_value", entityId,
                buildJsonObject { put("value", JsonPrimitive(value)) },
            )
            "number" -> callService(
                "number", "set_value", entityId,
                buildJsonObject { put("value", JsonPrimitive(value)) },
            )
            "light" -> callService(
                "light", "turn_on", entityId,
                buildJsonObject { put("brightness_pct", JsonPrimitive(value.toInt())) },
            )
            "media_player" -> callService(
                "media_player", "volume_set", entityId,
                buildJsonObject { put("volume_level", JsonPrimitive(value / 100f)) },
            )
            "cover" -> callService(
                "cover", "set_cover_position", entityId,
                buildJsonObject { put("position", JsonPrimitive(value.toInt())) },
            )
            "fan" -> callService(
                "fan", "set_percentage", entityId,
                buildJsonObject { put("percentage", JsonPrimitive(value.toInt())) },
            )
            "climate" -> callService(
                "climate", "set_temperature", entityId,
                buildJsonObject { put("temperature", JsonPrimitive(value)) },
            )
            else -> _message.value = "Tuto entitu nelze nastavit posuvníkem"
        }
    }

    /** Executes a card's configured tap behaviour. */
    fun handleTap(action: TapAction, entityId: String?, serviceSpec: String, serviceData: String, onMoreInfo: (String) -> Unit) {
        when (action) {
            TapAction.NONE -> Unit
            TapAction.TOGGLE -> entityId?.let { toggle(it) }
            TapAction.MORE_INFO -> entityId?.takeIf { it.isNotBlank() }?.let(onMoreInfo)
            TapAction.CALL_SERVICE -> callService(serviceSpec, entityId, serviceData)
        }
    }

    suspend fun history(entityIds: List<String>, hours: Int, force: Boolean = false): List<HistorySeries> =
        repository.history(entityIds, hours, force).getOrElse { emptyList() }

    fun entityPictureUrl(entity: HaEntity): String? = repository.cameraSnapshotUrl(entity)

    private fun parseServiceData(raw: String): JsonObject {
        if (raw.isBlank()) return JsonObject(emptyMap())
        return runCatching { HaJson.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: JsonObject(emptyMap())
    }
}
