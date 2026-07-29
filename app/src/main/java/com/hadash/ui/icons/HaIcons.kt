package com.hadash.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bathtub
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Help
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Microwave
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Outlet
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pool
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SensorDoor
import androidx.compose.material.icons.rounded.SensorWindow
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ToggleOff
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material.icons.rounded.Yard
import androidx.compose.ui.graphics.vector.ImageVector
import com.hadash.data.model.HaEntity

/**
 * Maps Home Assistant `mdi:` icon names (and, as a fallback, entity domains and
 * device classes) onto Material icons.
 *
 * Every icon reference in the app lives here, so extending the set — or fixing
 * a name after a Compose icon library update — only touches this file.
 */
object HaIcons {

    val fallback: ImageVector = Icons.Rounded.Sensors

    /** Icons offered in the icon picker, keyed by their `mdi:` name. */
    val picker: List<Pair<String, ImageVector>> = listOf(
        "mdi:lightbulb" to Icons.Rounded.Lightbulb,
        "mdi:ceiling-light" to Icons.Rounded.LightMode,
        "mdi:power" to Icons.Rounded.PowerSettingsNew,
        "mdi:power-plug" to Icons.Rounded.Outlet,
        "mdi:toggle-switch" to Icons.Rounded.ToggleOn,
        "mdi:gesture-tap-button" to Icons.Rounded.TouchApp,
        "mdi:thermostat" to Icons.Rounded.Thermostat,
        "mdi:thermometer" to Icons.Rounded.DeviceThermostat,
        "mdi:water-percent" to Icons.Rounded.WaterDrop,
        "mdi:water" to Icons.Rounded.Opacity,
        "mdi:air-filter" to Icons.Rounded.Air,
        "mdi:snowflake" to Icons.Rounded.AcUnit,
        "mdi:fire" to Icons.Rounded.LocalFireDepartment,
        "mdi:flash" to Icons.Rounded.Bolt,
        "mdi:battery" to Icons.Rounded.BatteryFull,
        "mdi:home" to Icons.Rounded.Home,
        "mdi:sofa" to Icons.Rounded.Weekend,
        "mdi:bed" to Icons.Rounded.Chair,
        "mdi:fridge" to Icons.Rounded.Kitchen,
        "mdi:microwave" to Icons.Rounded.Microwave,
        "mdi:silverware-fork-knife" to Icons.Rounded.Restaurant,
        "mdi:shower" to Icons.Rounded.Shower,
        "mdi:bathtub" to Icons.Rounded.Bathtub,
        "mdi:pool" to Icons.Rounded.Pool,
        "mdi:washing-machine" to Icons.Rounded.LocalLaundryService,
        "mdi:garage" to Icons.Rounded.Garage,
        "mdi:door" to Icons.Rounded.DoorFront,
        "mdi:window-shutter" to Icons.Rounded.Window,
        "mdi:lock" to Icons.Rounded.Lock,
        "mdi:lock-open" to Icons.Rounded.LockOpen,
        "mdi:key" to Icons.Rounded.Key,
        "mdi:shield-home" to Icons.Rounded.Security,
        "mdi:motion-sensor" to Icons.Rounded.Sensors,
        "mdi:cctv" to Icons.Rounded.Videocam,
        "mdi:camera" to Icons.Rounded.CameraAlt,
        "mdi:television" to Icons.Rounded.Tv,
        "mdi:speaker" to Icons.Rounded.Speaker,
        "mdi:music" to Icons.Rounded.MusicNote,
        "mdi:volume-high" to Icons.Rounded.VolumeUp,
        "mdi:microphone" to Icons.Rounded.Mic,
        "mdi:robot-vacuum" to Icons.Rounded.CleaningServices,
        "mdi:car" to Icons.Rounded.DirectionsCar,
        "mdi:tree" to Icons.Rounded.Yard,
        "mdi:weather-sunny" to Icons.Rounded.WbSunny,
        "mdi:weather-cloudy" to Icons.Rounded.WbCloudy,
        "mdi:weather-rainy" to Icons.Rounded.Umbrella,
        "mdi:weather-night" to Icons.Rounded.Nightlight,
        "mdi:wifi" to Icons.Rounded.Wifi,
        "mdi:router-network" to Icons.Rounded.Router,
        "mdi:server" to Icons.Rounded.Memory,
        "mdi:laptop" to Icons.Rounded.Computer,
        "mdi:cellphone" to Icons.Rounded.Smartphone,
        "mdi:account" to Icons.Rounded.Person,
        "mdi:account-group" to Icons.Rounded.People,
        "mdi:paw" to Icons.Rounded.Pets,
        "mdi:bell" to Icons.Rounded.Notifications,
        "mdi:alarm" to Icons.Rounded.Alarm,
        "mdi:timer" to Icons.Rounded.Timer,
        "mdi:calendar" to Icons.Rounded.CalendarToday,
        "mdi:clock-outline" to Icons.Rounded.Schedule,
        "mdi:speedometer" to Icons.Rounded.Speed,
        "mdi:ruler" to Icons.Rounded.Straighten,
        "mdi:flask" to Icons.Rounded.Science,
        "mdi:map-marker" to Icons.Rounded.Map,
        "mdi:star" to Icons.Rounded.Star,
        "mdi:heart" to Icons.Rounded.Favorite,
        "mdi:flag" to Icons.Rounded.Flag,
        "mdi:cog" to Icons.Rounded.Settings,
        "mdi:tune" to Icons.Rounded.Tune,
        "mdi:view-grid" to Icons.Rounded.GridView,
        "mdi:information" to Icons.Rounded.Info,
        "mdi:alert" to Icons.Rounded.Warning,
        "mdi:waves" to Icons.Rounded.Waves,
        "mdi:image-filter-hdr" to Icons.Rounded.Landscape,
    )

    private val byName: Map<String, ImageVector> = buildMap {
        picker.forEach { (name, icon) -> put(name.removePrefix("mdi:"), icon) }
        // Extra aliases so more HA icons resolve without cluttering the picker.
        put("lightbulb-group", Icons.Rounded.Lightbulb)
        put("lamp", Icons.Rounded.Lightbulb)
        put("light-switch", Icons.Rounded.ToggleOn)
        put("toggle-switch-off", Icons.Rounded.ToggleOff)
        put("flash-off", Icons.Rounded.Bolt)
        put("lightning-bolt", Icons.Rounded.Bolt)
        put("counter", Icons.Rounded.Straighten)
        put("gauge", Icons.Rounded.Speed)
        put("chart-line", Icons.Rounded.TrendingUp)
        put("script-text", Icons.Rounded.TouchApp)
        put("palette", Icons.Rounded.LightMode)
        put("play", Icons.Rounded.PlayArrow)
        put("pause", Icons.Rounded.Pause)
        put("stop", Icons.Rounded.Stop)
        put("skip-next", Icons.Rounded.SkipNext)
        put("skip-previous", Icons.Rounded.SkipPrevious)
        put("volume-off", Icons.Rounded.VolumeOff)
        put("eye", Icons.Rounded.Visibility)
        put("wifi-off", Icons.Rounded.WifiOff)
        put("microphone-off", Icons.Rounded.MicOff)
        put("arrow-up", Icons.Rounded.ArrowUpward)
        put("arrow-down", Icons.Rounded.ArrowDownward)
        put("check-circle", Icons.Rounded.CheckCircle)
        put("close-circle", Icons.Rounded.Close)
        put("weather-partly-cloudy", Icons.Rounded.WbCloudy)
        put("weather-pouring", Icons.Rounded.Umbrella)
        put("weather-snowy", Icons.Rounded.AcUnit)
        put("weather-windy", Icons.Rounded.Air)
        put("white-balance-sunny", Icons.Rounded.WbSunny)
        put("moon-waning-crescent", Icons.Rounded.DarkMode)
        put("door-open", Icons.Rounded.SensorDoor)
        put("door-closed", Icons.Rounded.SensorDoor)
        put("window-open", Icons.Rounded.SensorWindow)
        put("window-closed", Icons.Rounded.SensorWindow)
        put("format-title", Icons.Rounded.Straighten)
        put("card-text", Icons.Rounded.Info)
        put("text", Icons.Rounded.Info)
        put("numeric", Icons.Rounded.Straighten)
        put("help-circle", Icons.Rounded.Help)
        put("link", Icons.Rounded.Link)
        put("power-plug-off", Icons.Rounded.Power)
    }

    /** Resolves an explicit `mdi:` name, falling back to [fallback]. */
    fun byMdiName(name: String?): ImageVector? {
        val key = name?.removePrefix("mdi:")?.trim()?.lowercase() ?: return null
        if (key.isEmpty()) return null
        byName[key]?.let { return it }
        // Progressive fallback: `weather-rainy-heavy` -> `weather-rainy` -> `weather`.
        var candidate = key
        while (candidate.contains('-')) {
            candidate = candidate.substringBeforeLast('-')
            byName[candidate]?.let { return it }
        }
        return null
    }

    /** Best icon for an entity: explicit card icon, HA icon, then domain heuristics. */
    fun forEntity(entity: HaEntity?, override: String? = null): ImageVector {
        byMdiName(override)?.let { return it }
        if (entity == null) return fallback
        byMdiName(entity.icon)?.let { return it }
        return byDomain(entity)
    }

    private fun byDomain(entity: HaEntity): ImageVector = when (entity.domain) {
        "light" -> Icons.Rounded.Lightbulb
        "switch" -> if (entity.isOn) Icons.Rounded.ToggleOn else Icons.Rounded.ToggleOff
        "input_boolean" -> if (entity.isOn) Icons.Rounded.ToggleOn else Icons.Rounded.ToggleOff
        "fan" -> Icons.Rounded.Air
        "climate", "water_heater" -> Icons.Rounded.Thermostat
        "cover" -> Icons.Rounded.Window
        "lock" -> if (entity.state == "locked") Icons.Rounded.Lock else Icons.Rounded.LockOpen
        "media_player" -> Icons.Rounded.Speaker
        "camera" -> Icons.Rounded.Videocam
        "vacuum" -> Icons.Rounded.CleaningServices
        "weather" -> weatherIcon(entity.state)
        "person", "device_tracker" -> Icons.Rounded.Person
        "sun" -> if (entity.state == "above_horizon") Icons.Rounded.WbSunny else Icons.Rounded.Nightlight
        "automation" -> Icons.Rounded.Bolt
        "script", "scene", "button", "input_button" -> Icons.Rounded.TouchApp
        "number", "input_number" -> Icons.Rounded.Tune
        "binary_sensor" -> binaryIcon(entity)
        "sensor" -> sensorIcon(entity)
        "zone" -> Icons.Rounded.Map
        "alarm_control_panel" -> Icons.Rounded.Security
        "update" -> Icons.Rounded.Refresh
        "timer" -> Icons.Rounded.Timer
        "calendar" -> Icons.Rounded.CalendarToday
        else -> fallback
    }

    private fun sensorIcon(entity: HaEntity): ImageVector = when (entity.deviceClass) {
        "temperature" -> Icons.Rounded.DeviceThermostat
        "humidity", "moisture" -> Icons.Rounded.WaterDrop
        "pressure", "atmospheric_pressure" -> Icons.Rounded.Speed
        "power", "current", "voltage", "energy" -> Icons.Rounded.Bolt
        "battery" -> Icons.Rounded.BatteryFull
        "illuminance" -> Icons.Rounded.LightMode
        "co2", "carbon_dioxide", "pm25", "aqi", "volatile_organic_compounds" -> Icons.Rounded.Air
        "water" -> Icons.Rounded.Opacity
        "gas" -> Icons.Rounded.LocalFireDepartment
        "signal_strength" -> Icons.Rounded.Wifi
        "timestamp", "duration" -> Icons.Rounded.Schedule
        "distance" -> Icons.Rounded.Straighten
        "speed", "wind_speed" -> Icons.Rounded.Air
        else -> Icons.Rounded.Sensors
    }

    private fun binaryIcon(entity: HaEntity): ImageVector = when (entity.deviceClass) {
        "door", "garage_door" -> Icons.Rounded.SensorDoor
        "window", "opening" -> Icons.Rounded.SensorWindow
        "motion", "occupancy", "presence" -> Icons.Rounded.Sensors
        "moisture" -> Icons.Rounded.WaterDrop
        "smoke", "gas", "heat" -> Icons.Rounded.LocalFireDepartment
        "lock" -> if (entity.isOn) Icons.Rounded.LockOpen else Icons.Rounded.Lock
        "problem", "safety" -> Icons.Rounded.Warning
        "battery" -> Icons.Rounded.BatteryFull
        "connectivity" -> if (entity.isOn) Icons.Rounded.Wifi else Icons.Rounded.WifiOff
        else -> if (entity.isOn) Icons.Rounded.CheckCircle else Icons.Rounded.Close
    }

    fun weatherIcon(state: String): ImageVector = when (state) {
        "sunny", "clear" -> Icons.Rounded.WbSunny
        "clear-night" -> Icons.Rounded.Nightlight
        "partlycloudy", "cloudy", "fog" -> Icons.Rounded.WbCloudy
        "rainy", "pouring", "hail" -> Icons.Rounded.Umbrella
        "snowy", "snowy-rainy" -> Icons.Rounded.AcUnit
        "lightning", "lightning-rainy" -> Icons.Rounded.Bolt
        "windy", "windy-variant" -> Icons.Rounded.Air
        else -> Icons.Rounded.Cloud
    }

    fun trendIcon(delta: Double): ImageVector = when {
        delta > 0.0001 -> Icons.Rounded.TrendingUp
        delta < -0.0001 -> Icons.Rounded.TrendingDown
        else -> Icons.Rounded.TrendingFlat
    }

    val error: ImageVector = Icons.Rounded.Error

    /** Named icons used by the app chrome rather than by entities. */
    val lock: ImageVector = Icons.Rounded.Lock
    val alert: ImageVector = Icons.Rounded.Notifications
    val image: ImageVector = Icons.Rounded.Image
    val duplicate: ImageVector = Icons.Rounded.ContentCopy
    val openInNew: ImageVector = Icons.Rounded.OpenInNew
}
