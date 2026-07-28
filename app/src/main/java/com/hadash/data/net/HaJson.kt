package com.hadash.data.net

import kotlinx.serialization.json.Json

/** Shared, lenient JSON codec. Unknown keys are ignored so HA additions never crash the app. */
val HaJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    isLenient = true
    explicitNulls = false
    coerceInputValues = true
    prettyPrint = false
}

/** Same codec but human readable, used for config export. */
val HaJsonPretty: Json = Json(HaJson) { prettyPrint = true }
