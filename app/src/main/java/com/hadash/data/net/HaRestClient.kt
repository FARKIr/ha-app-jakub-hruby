package com.hadash.data.net

import com.hadash.data.model.HaConnection
import com.hadash.data.model.HaEntity
import com.hadash.data.model.HistoryPoint
import com.hadash.data.model.HistorySeries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

/**
 * Thin wrapper around the Home Assistant REST API.
 *
 * Only the calls the dashboard actually needs: state snapshot, history for
 * charts, service calls and a connectivity probe used by the setup screen.
 */
class HaRestClient(
    private val http: OkHttpClient = defaultHttpClient(),
) {

    suspend fun ping(connection: HaConnection): Result<String> = io {
        val request = Request.Builder()
            .url("${connection.baseUrl}/api/")
            .header("Authorization", "Bearer ${connection.token}")
            .get()
            .build()
        http.newCall(request).execute().use { response ->
            when {
                response.isSuccessful -> Result.success(response.body?.string().orEmpty())
                response.code == 401 -> Result.failure(HaException("Token byl odmítnut (401). Zkontroluj long-lived access token."))
                else -> Result.failure(HaException("Home Assistant odpověděl ${response.code}."))
            }
        }
    }

    suspend fun states(connection: HaConnection): Result<List<HaEntity>> = io {
        val request = Request.Builder()
            .url("${connection.baseUrl}/api/states")
            .header("Authorization", "Bearer ${connection.token}")
            .get()
            .build()
        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                Result.failure(HaException("Načtení entit selhalo (${response.code})."))
            } else {
                Result.success(HaJson.decodeFromString(ListSerializer(HaEntity.serializer()), body))
            }
        }
    }

    suspend fun callService(
        connection: HaConnection,
        domain: String,
        service: String,
        data: JsonObject,
    ): Result<Unit> = io {
        val request = Request.Builder()
            .url("${connection.baseUrl}/api/services/$domain/$service")
            .header("Authorization", "Bearer ${connection.token}")
            .post(HaJson.encodeToString(JsonObject.serializer(), data).toRequestBody(JSON_MEDIA))
            .build()
        http.newCall(request).execute().use { response ->
            if (response.isSuccessful) Result.success(Unit)
            else Result.failure(HaException("Služba $domain.$service selhala (${response.code})."))
        }
    }

    /**
     * Fetches recorder history for [entityIds] over the last [hours] hours.
     *
     * Uses `minimal_response` + `no_attributes` so long windows stay small; the
     * entity id therefore only appears on the first sample of each series.
     */
    suspend fun history(
        connection: HaConnection,
        entityIds: List<String>,
        hours: Int,
        names: Map<String, String> = emptyMap(),
        units: Map<String, String?> = emptyMap(),
    ): Result<List<HistorySeries>> = io {
        if (entityIds.isEmpty()) return@io Result.success(emptyList())

        val start = Instant.now().minusSeconds(hours.toLong() * 3600)
        val startText = DateTimeFormatter.ISO_INSTANT.format(start)
        val url = buildString {
            append(connection.baseUrl)
            append("/api/history/period/")
            append(startText)
            append("?filter_entity_id=")
            append(entityIds.joinToString(","))
            append("&minimal_response&no_attributes")
        }
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${connection.token}")
            .get()
            .build()

        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return@io Result.failure(HaException("Historie není dostupná (${response.code})."))
            }
            val root = HaJson.parseToJsonElement(body) as? JsonArray
                ?: return@io Result.success(emptyList())

            val series = root.mapIndexedNotNull { index, element ->
                val samples = element as? JsonArray ?: return@mapIndexedNotNull null
                val entityId = samples.firstNotNullOfOrNull { sample ->
                    ((sample as? JsonObject)?.get("entity_id") as? JsonPrimitive)?.contentOrNull
                } ?: entityIds.getOrNull(index) ?: return@mapIndexedNotNull null

                val points = samples.mapNotNull { sample ->
                    val obj = sample as? JsonObject ?: return@mapNotNull null
                    val stateText = (obj["state"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                    val value = stateText.toDoubleOrNull() ?: booleanish(stateText) ?: return@mapNotNull null
                    val millis = timestampOf(obj) ?: return@mapNotNull null
                    HistoryPoint(millis, value, stateText)
                }.sortedBy { it.timestampMillis }

                HistorySeries(
                    entityId = entityId,
                    label = names[entityId] ?: entityId.substringAfter('.').replace('_', ' '),
                    unit = units[entityId],
                    points = points,
                )
            }
            Result.success(series.filter { it.points.isNotEmpty() })
        }
    }

    private fun timestampOf(obj: JsonObject): Long? {
        (obj["lu"] as? JsonPrimitive)?.doubleOrNull?.let { return (it * 1000).toLong() }
        val text = ((obj["last_changed"] ?: obj["last_updated"]) as? JsonPrimitive)?.contentOrNull ?: return null
        return parseHaTime(text)
    }

    private suspend fun <T> io(block: suspend () -> Result<T>): Result<T> = withContext(Dispatchers.IO) {
        runCatching { block() }.getOrElse { error ->
            Result.failure(HaException(friendlyMessage(error), error))
        }
    }

    companion object {
        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}

class HaException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Maps low level IO failures onto something worth showing to a human. */
fun friendlyMessage(error: Throwable): String = when (error) {
    is HaException -> error.message ?: "Neznámá chyba"
    is java.net.UnknownHostException -> "Server nenalezen – zkontroluj IP adresu."
    is java.net.ConnectException -> "Spojení odmítnuto – běží Home Assistant na tomto portu?"
    is java.net.SocketTimeoutException -> "Vypršel časový limit spojení."
    is javax.net.ssl.SSLException -> "Chyba TLS – zkus vypnout HTTPS nebo použít platný certifikát."
    else -> error.message ?: error.javaClass.simpleName
}

/** HA timestamps come in a couple of shapes; accept all of them. */
fun parseHaTime(text: String): Long? = runCatching {
    OffsetDateTime.parse(text).toInstant().toEpochMilli()
}.recoverCatching {
    Instant.parse(text).toEpochMilli()
}.getOrNull()

/** Lets binary sensors be charted as 0/1 lines. */
private fun booleanish(state: String): Double? = when (state.lowercase()) {
    "on", "open", "home", "true", "playing", "unlocked", "detected" -> 1.0
    "off", "closed", "not_home", "false", "idle", "locked", "clear" -> 0.0
    else -> null
}
