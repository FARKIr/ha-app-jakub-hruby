package com.hadash.data

import android.content.Context
import com.hadash.data.model.AppConfig
import com.hadash.data.model.ConnectionStatus
import com.hadash.data.model.HaConnection
import com.hadash.data.model.HaEntity
import com.hadash.data.model.HistorySeries
import com.hadash.data.net.HaRestClient
import com.hadash.data.net.HaWebSocketClient
import com.hadash.data.net.friendlyMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/**
 * Single source of truth for Home Assistant data and user configuration.
 *
 * Live entity states arrive over the WebSocket API; history and service calls
 * go through REST. Everything is exposed as [StateFlow] so Compose can observe
 * it directly.
 */
class HaRepository(
    context: Context,
    private val scope: CoroutineScope,
) {

    private val appContext = context.applicationContext
    private val store = ConfigStore(appContext)
    private val http = HaRestClient.defaultHttpClient()
    private val rest = HaRestClient(http)

    private val _connection = MutableStateFlow(HaConnection())
    val connection: StateFlow<HaConnection> = _connection.asStateFlow()

    private val _config = MutableStateFlow(AppConfig())
    val config: StateFlow<AppConfig> = _config.asStateFlow()

    private val _entities = MutableStateFlow<Map<String, HaEntity>>(emptyMap())
    val entities: StateFlow<Map<String, HaEntity>> = _entities.asStateFlow()

    private val _status = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _statusDetail = MutableStateFlow<String?>(null)
    val statusDetail: StateFlow<String?> = _statusDetail.asStateFlow()

    private val _configLoaded = MutableStateFlow(false)
    val configLoaded: StateFlow<Boolean> = _configLoaded.asStateFlow()

    private val historyCache = mutableMapOf<String, CachedHistory>()
    private val historyMutex = Mutex()

    private val socket = HaWebSocketClient(
        http = http,
        scope = scope,
        onSnapshot = { list -> _entities.value = list.associateBy { it.entityId } },
        onEntityUpdated = { entity -> _entities.value = _entities.value + (entity.entityId to entity) },
        onEntityRemoved = { entityId -> _entities.value = _entities.value - entityId },
        onStatus = { status, detail ->
            _status.value = status
            _statusDetail.value = detail
        },
    )

    init {
        // One collector for both documents so the UI can wait for a single
        // "everything is loaded" signal before deciding where to navigate.
        store.connection
            .combine(store.config) { connection, config -> connection to config }
            .onEach { (storedConnection, storedConfig) ->
                _connection.value = storedConnection
                _config.value = storedConfig
                _configLoaded.value = true
                if (storedConnection.isConfigured) socket.connect(storedConnection) else socket.disconnect()
            }
            .launchIn(scope)
    }

    // -- configuration ------------------------------------------------------

    suspend fun saveConnection(connection: HaConnection) = store.saveConnection(connection)

    suspend fun saveConfig(config: AppConfig) {
        _config.value = config
        store.saveConfig(config)
    }

    fun updateConfig(transform: (AppConfig) -> AppConfig) {
        scope.launch { saveConfig(transform(_config.value)) }
    }

    suspend fun testConnection(candidate: HaConnection): Result<Unit> =
        rest.ping(candidate).map { }

    fun exportConfig(): String = store.export(_config.value)

    suspend fun importConfig(raw: String): Result<Unit> =
        store.import(raw).onSuccess { saveConfig(it) }.map { }

    suspend fun forgetEverything() {
        socket.disconnect()
        _entities.value = emptyMap()
        store.clearAll()
    }

    // -- live data ----------------------------------------------------------

    fun entity(entityId: String?): HaEntity? = entityId?.let { _entities.value[it] }

    fun reconnect() = socket.reconnectNow()

    fun stopLiveUpdates() = socket.disconnect()

    fun resumeLiveUpdates() {
        val current = _connection.value
        if (current.isConfigured) socket.connect(current)
    }

    /** REST refresh, used by pull-to-refresh and as a fallback when the socket is down. */
    suspend fun refreshStates(): Result<Unit> {
        val current = _connection.value
        if (!current.isConfigured) return Result.failure(IllegalStateException("Není nastaveno připojení."))
        return rest.states(current)
            .onSuccess { list ->
                _entities.value = list.associateBy { it.entityId }
                _statusDetail.value = null
                if (_status.value != ConnectionStatus.CONNECTED) socket.reconnectNow()
            }
            .onFailure { _statusDetail.value = friendlyMessage(it) }
            .map { }
    }

    // -- actions ------------------------------------------------------------

    suspend fun callService(
        domain: String,
        service: String,
        entityId: String? = null,
        data: JsonObject = JsonObject(emptyMap()),
    ): Result<Unit> {
        val current = _connection.value
        if (!current.isConfigured) return Result.failure(IllegalStateException("Není nastaveno připojení."))
        val payload = buildJsonObject {
            entityId?.takeIf { it.isNotBlank() }?.let { put("entity_id", JsonPrimitive(it)) }
            data.forEach { (key, value) -> put(key, value) }
        }
        return rest.callService(current, domain, service, payload)
            .onFailure { _statusDetail.value = friendlyMessage(it) }
    }

    /** Calls a `domain.service` string, e.g. `script.turn_on`. */
    suspend fun callServiceSpec(
        serviceSpec: String,
        entityId: String? = null,
        data: JsonObject = JsonObject(emptyMap()),
    ): Result<Unit> {
        val domain = serviceSpec.substringBefore('.', "")
        val service = serviceSpec.substringAfter('.', "")
        if (domain.isBlank() || service.isBlank()) {
            return Result.failure(IllegalArgumentException("Neplatná služba: $serviceSpec"))
        }
        return callService(domain, service, entityId, data)
    }

    /**
     * Toggles an entity using the most sensible service for its domain and
     * optimistically flips the local state so the UI reacts instantly.
     */
    suspend fun toggle(entityId: String): Result<Unit> {
        val entity = entity(entityId) ?: return Result.failure(IllegalStateException("Entita nenalezena."))
        val on = entity.isOn
        val (domain, service) = when (entity.domain) {
            "light", "switch", "fan", "input_boolean", "automation", "siren", "humidifier", "remote" ->
                entity.domain to if (on) "turn_off" else "turn_on"
            "cover" -> "cover" to if (on) "close_cover" else "open_cover"
            "lock" -> "lock" to if (entity.state == "locked") "unlock" else "lock"
            "media_player" -> "media_player" to "media_play_pause"
            "script" -> "script" to "turn_on"
            "scene" -> "scene" to "turn_on"
            "button" -> "button" to "press"
            "input_button" -> "input_button" to "press"
            "vacuum" -> "vacuum" to if (on) "return_to_base" else "start"
            "climate" -> "climate" to if (on) "turn_off" else "turn_on"
            else -> "homeassistant" to if (on) "turn_off" else "turn_on"
        }
        applyOptimisticState(entityId, if (on) "off" else "on")
        return callService(domain, service, entityId)
    }

    /** Local-only state nudge; the WebSocket event overwrites it moments later. */
    fun applyOptimisticState(entityId: String, state: String) {
        val current = _entities.value[entityId] ?: return
        if (current.domain in NON_OPTIMISTIC_DOMAINS) return
        _entities.value = _entities.value + (entityId to current.copy(state = state))
    }

    // -- history ------------------------------------------------------------

    /** Returns cached history when it is fresh enough, otherwise refetches. */
    suspend fun history(entityIds: List<String>, hours: Int, force: Boolean = false): Result<List<HistorySeries>> {
        val current = _connection.value
        if (!current.isConfigured || entityIds.isEmpty()) return Result.success(emptyList())
        val key = "${entityIds.sorted().joinToString(",")}|$hours"
        val now = System.currentTimeMillis()

        historyMutex.withLock {
            val cached = historyCache[key]
            if (!force && cached != null && now - cached.fetchedAt < HISTORY_TTL_MILLIS) {
                return Result.success(cached.series)
            }
        }

        val snapshot = _entities.value
        val result = rest.history(
            connection = current,
            entityIds = entityIds,
            hours = hours,
            names = entityIds.associateWith { snapshot[it]?.friendlyName ?: it },
            units = entityIds.associateWith { snapshot[it]?.unit },
        )
        result.onSuccess { series ->
            historyMutex.withLock { historyCache[key] = CachedHistory(now, series) }
        }
        return result
    }

    fun cameraSnapshotUrl(entity: HaEntity): String? {
        val picture = entity.attrString("entity_picture") ?: return null
        return if (picture.startsWith("http")) picture else _connection.value.baseUrl + picture
    }

    private data class CachedHistory(val fetchedAt: Long, val series: List<HistorySeries>)

    private companion object {
        const val HISTORY_TTL_MILLIS = 60_000L
        val NON_OPTIMISTIC_DOMAINS = setOf("script", "scene", "button", "input_button", "media_player", "vacuum")
    }
}
