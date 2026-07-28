package com.hadash.data.net

import com.hadash.data.model.ConnectionStatus
import com.hadash.data.model.HaConnection
import com.hadash.data.model.HaEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.atomic.AtomicInteger

/**
 * Live state feed over `/api/websocket`.
 *
 * Authenticates with the long-lived access token, pulls one full state
 * snapshot and then keeps the entity map hot by subscribing to
 * `state_changed` events. Drops are retried with capped exponential backoff.
 */
class HaWebSocketClient(
    private val http: OkHttpClient,
    private val scope: CoroutineScope,
    private val onSnapshot: (List<HaEntity>) -> Unit,
    private val onEntityUpdated: (HaEntity) -> Unit,
    private val onEntityRemoved: (String) -> Unit,
    private val onStatus: (ConnectionStatus, String?) -> Unit,
) {

    private val requestId = AtomicInteger(1)

    @Volatile private var socket: WebSocket? = null
    @Volatile private var connection: HaConnection? = null
    @Volatile private var running = false
    @Volatile private var snapshotRequestId = -1
    private var reconnectJob: Job? = null
    private var attempt = 0

    fun connect(target: HaConnection) {
        if (!target.isConfigured) return
        // Re-target only when something actually changed.
        if (running && connection == target && socket != null) return
        disconnect()
        connection = target
        running = true
        attempt = 0
        openSocket()
    }

    fun disconnect() {
        running = false
        reconnectJob?.cancel()
        reconnectJob = null
        socket?.close(1000, "client closing")
        socket = null
        onStatus(ConnectionStatus.DISCONNECTED, null)
    }

    /** Forces a fresh socket, e.g. after the app returns to the foreground. */
    fun reconnectNow() {
        val target = connection ?: return
        attempt = 0
        socket?.cancel()
        socket = null
        if (running) openSocket() else connect(target)
    }

    private fun openSocket() {
        val target = connection ?: return
        onStatus(ConnectionStatus.CONNECTING, null)
        val request = Request.Builder().url(target.webSocketUrl).build()
        socket = http.newWebSocket(request, Listener(target))
    }

    private fun scheduleReconnect(reason: String?) {
        if (!running) return
        reconnectJob?.cancel()
        val backoffMillis = BACKOFF_STEPS[attempt.coerceIn(0, BACKOFF_STEPS.lastIndex)]
        attempt = (attempt + 1).coerceAtMost(BACKOFF_STEPS.lastIndex)
        onStatus(ConnectionStatus.ERROR, reason)
        reconnectJob = scope.launch {
            delay(backoffMillis)
            if (running) openSocket()
        }
    }

    private inner class Listener(private val target: HaConnection) : WebSocketListener() {

        override fun onMessage(webSocket: WebSocket, text: String) {
            val message = runCatching { HaJson.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return
            when (message.str("type")) {
                "auth_required" -> webSocket.sendJson(
                    """{"type":"auth","access_token":${quote(target.token)}}"""
                )

                "auth_ok" -> {
                    attempt = 0
                    onStatus(ConnectionStatus.CONNECTED, null)
                    snapshotRequestId = requestId.getAndIncrement()
                    webSocket.sendJson("""{"id":$snapshotRequestId,"type":"get_states"}""")
                    val subscriptionId = requestId.getAndIncrement()
                    webSocket.sendJson(
                        """{"id":$subscriptionId,"type":"subscribe_events","event_type":"state_changed"}"""
                    )
                }

                "auth_invalid" -> {
                    running = false
                    onStatus(ConnectionStatus.AUTH_FAILED, "Token byl odmítnut.")
                    webSocket.close(1000, "auth invalid")
                }

                "result" -> {
                    if (message.int("id") == snapshotRequestId && message.bool("success") != false) {
                        val array = message["result"] as? JsonArray ?: return
                        val entities = runCatching {
                            HaJson.decodeFromJsonElement(ListSerializer(HaEntity.serializer()), array)
                        }.getOrNull() ?: return
                        onSnapshot(entities)
                    }
                }

                "event" -> {
                    val event = message["event"] as? JsonObject ?: return
                    if (event.str("event_type") != "state_changed") return
                    val data = event["data"] as? JsonObject ?: return
                    val newState = data["new_state"]
                    if (newState == null || newState is kotlinx.serialization.json.JsonNull) {
                        (data["entity_id"] as? JsonPrimitive)?.contentOrNull?.let(onEntityRemoved)
                        return
                    }
                    val entity = runCatching {
                        HaJson.decodeFromJsonElement(HaEntity.serializer(), newState)
                    }.getOrNull() ?: return
                    onEntityUpdated(entity)
                }
            }
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            if (socket !== webSocket) return
            socket = null
            scheduleReconnect(friendlyMessage(t))
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            if (socket !== webSocket) return
            socket = null
            if (running) scheduleReconnect(reason.ifBlank { "Spojení ukončeno." })
        }
    }

    private fun WebSocket.sendJson(payload: String) {
        send(payload)
    }

    private companion object {
        val BACKOFF_STEPS = longArrayOf(1_000, 2_000, 4_000, 8_000, 15_000, 30_000)
    }
}

private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull
private fun JsonObject.bool(key: String): Boolean? =
    (this[key] as? JsonPrimitive)?.contentOrNull?.toBooleanStrictOrNull()

/** Minimal JSON string escaping for the hand-built auth frame. */
private fun quote(value: String): String = buildString {
    append('"')
    for (ch in value) {
        when (ch) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (ch < ' ') append("\\u%04x".format(ch.code)) else append(ch)
        }
    }
    append('"')
}
