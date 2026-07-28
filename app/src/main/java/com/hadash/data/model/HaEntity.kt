package com.hadash.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive

/** A single entity state as returned by `GET /api/states`. */
@Serializable
data class HaEntity(
    @SerialName("entity_id") val entityId: String,
    val state: String = "",
    val attributes: JsonObject = JsonObject(emptyMap()),
    @SerialName("last_changed") val lastChanged: String? = null,
    @SerialName("last_updated") val lastUpdated: String? = null,
) {
    val domain: String get() = entityId.substringBefore('.')
    val objectId: String get() = entityId.substringAfter('.')

    val friendlyName: String
        get() = attrString("friendly_name") ?: objectId.replace('_', ' ').replaceFirstChar { it.uppercase() }

    val unit: String? get() = attrString("unit_of_measurement")
    val icon: String? get() = attrString("icon")
    val deviceClass: String? get() = attrString("device_class")

    val isUnavailable: Boolean get() = state == "unavailable" || state == "unknown" || state.isEmpty()

    val isOn: Boolean
        get() = when (state) {
            "on", "open", "opening", "home", "playing", "heat", "cool", "heat_cool", "auto", "dry",
            "fan_only", "active", "cleaning", "above_horizon", "locked" -> true
            else -> false
        }

    val numeric: Double? get() = state.toDoubleOrNull()

    fun attrString(key: String): String? = (attributes[key] as? JsonPrimitive)?.contentOrNull

    fun attrDouble(key: String): Double? = (attributes[key] as? JsonPrimitive)?.doubleOrNull

    fun attrInt(key: String): Int? = attrDouble(key)?.toInt()

    fun attrBool(key: String): Boolean? = (attributes[key] as? JsonPrimitive)?.booleanOrNull

    fun attrStringList(key: String): List<String> =
        (attributes[key] as? JsonArray)
            ?.mapNotNull { runCatching { it.jsonPrimitive.content }.getOrNull() }
            ?: emptyList()

    /** Supported feature bit-mask, used by cover / media player / climate cards. */
    fun supports(featureBit: Int): Boolean {
        val features = attrInt("supported_features") ?: return false
        return features and featureBit == featureBit
    }
}

/** One point of an entity's recorded history. */
data class HistoryPoint(
    val timestampMillis: Long,
    val value: Double,
    val rawState: String,
)

/** Series of history points belonging to a single entity. */
data class HistorySeries(
    val entityId: String,
    val label: String,
    val unit: String?,
    val points: List<HistoryPoint>,
) {
    val min: Double get() = points.minOfOrNull { it.value } ?: 0.0
    val max: Double get() = points.maxOfOrNull { it.value } ?: 0.0
    val last: Double? get() = points.lastOrNull()?.value
    val first: Double? get() = points.firstOrNull()?.value
}

/** Coarse connection state surfaced in the UI. */
enum class ConnectionStatus { DISCONNECTED, CONNECTING, CONNECTED, AUTH_FAILED, ERROR }

/** Everything needed to reach a Home Assistant instance. */
@Serializable
data class HaConnection(
    val host: String = "",
    val port: Int = 8123,
    val useSsl: Boolean = false,
    val token: String = "",
) {
    val isConfigured: Boolean get() = host.isNotBlank() && token.isNotBlank()

    private val hostWithoutScheme: String
        get() = host.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .trimEnd('/')

    /** Host may already carry an explicit port (e.g. `10.0.0.5:8123`); respect it when it does. */
    private val authority: String
        get() {
            val h = hostWithoutScheme
            return if (h.contains(':') && !h.endsWith(":")) h else "$h:$port"
        }

    val baseUrl: String get() = "${if (useSsl) "https" else "http"}://$authority"

    val webSocketUrl: String get() = "${if (useSsl) "wss" else "ws"}://$authority/api/websocket"
}
