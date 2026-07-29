package com.hadash.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

// ---------------------------------------------------------------------------
// Enums describing every visual / behavioural choice the user can make
// ---------------------------------------------------------------------------

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class AppFont(val label: String) {
    SYSTEM("Systémové"),
    SANS("Sans serif"),
    SERIF("Serif"),
    MONO("Monospace"),
    CURSIVE("Rukopisné"),
}

enum class CardStyle(val label: String) {
    FILLED("Plná"),
    ELEVATED("Vyvýšená"),
    OUTLINED("Obrysová"),
    GLASS("Sklo"),
    GRADIENT("Přechod"),
    MINIMAL("Minimal"),
}

enum class BackgroundStyle(val label: String) {
    SOLID("Jednobarevné"),
    GRADIENT("Přechod"),
    AURORA("Aurora"),
    MESH("Mesh"),
    IMAGE("Vlastní fotka"),
}

/**
 * Protection against accidental activation — the dashboard is full of things
 * you really do not want to trigger by brushing the screen.
 */
enum class LockMode(val label: String, val description: String) {
    NONE("Bez zámku", "Reaguje hned"),
    CONFIRM("Potvrzení", "Zeptá se před provedením"),
    LONG_PRESS("Podržení", "Nutné podržet prst"),
    PIN("PIN kód", "Vyžádá si PIN z nastavení"),
}

enum class TapAction(val label: String) {
    NONE("Nic"),
    TOGGLE("Přepnout"),
    MORE_INFO("Detail entity"),
    CALL_SERVICE("Zavolat službu"),
}

enum class ChartType(val label: String) {
    LINE("Čára"),
    AREA("Plocha"),
    BAR("Sloupce"),
    STEP("Schody"),
}

enum class GaugeStyle(val label: String) {
    ARC("Oblouk"),
    RING("Kruh"),
    BAR("Pruh"),
    SEMI("Půlkruh"),
}

enum class TextAlignOption(val label: String) { START("Vlevo"), CENTER("Na střed"), END("Vpravo") }

enum class IconSizeOption(val label: String, val sizeDp: Int) {
    SMALL("Malá", 20), MEDIUM("Střední", 28), LARGE("Velká", 38), XLARGE("Extra velká", 52)
}

// ---------------------------------------------------------------------------
// Theme
// ---------------------------------------------------------------------------

/** Global look & feel. Every field is user-editable in the Appearance screen. */
@Serializable
data class ThemeConfig(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val accent: Long = 0xFF3B82F6,
    val secondaryAccent: Long = 0xFF8B5CF6,
    val backgroundColor: Long = 0xFF0B0F14,
    val lightBackgroundColor: Long = 0xFFF5F7FA,
    val cardColor: Long? = null,
    val textColor: Long? = null,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.AURORA,
    val cardStyle: CardStyle = CardStyle.GLASS,
    val cornerRadius: Int = 22,
    val cardOpacity: Float = 0.88f,
    val cardElevation: Int = 0,
    val cardBorderWidth: Float = 1f,
    val gridSpacing: Int = 12,
    val outerPadding: Int = 16,
    val font: AppFont = AppFont.SYSTEM,
    val fontScale: Float = 1f,
    val letterSpacing: Float = 0f,
    val boldTitles: Boolean = true,
    val uppercaseTitles: Boolean = false,
    val showIcons: Boolean = true,
    val colorfulIcons: Boolean = true,
    val showHeaderClock: Boolean = true,
    val animationsEnabled: Boolean = true,
    /** Content URI of a user-picked photo, used when [backgroundStyle] is IMAGE. */
    val backgroundImageUri: String? = null,
    /** How much the photo is darkened so cards stay readable. */
    val backgroundImageDim: Float = 0.45f,
    val backgroundImageBlur: Float = 0f,
)

/** Anti-mistap and privacy settings. */
@Serializable
data class SecurityConfig(
    /** Empty = no PIN configured; [LockMode.PIN] then falls back to a confirmation. */
    val pin: String = "",
    /** Ask for the PIN before the dashboard can be edited. */
    val lockEditMode: Boolean = false,
)

/** Behaviour that is neither look nor security. */
@Serializable
data class BehaviorConfig(
    val keepScreenOn: Boolean = false,
    val hapticFeedback: Boolean = true,
    /** Keep the connection alive in a foreground service so alerts still fire. */
    val backgroundMonitoring: Boolean = false,
    val confirmCardDeletion: Boolean = true,
)

// ---------------------------------------------------------------------------
// Alerts
// ---------------------------------------------------------------------------

enum class AlertCondition(val label: String, val needsThreshold: Boolean) {
    ABOVE("Vyšší než", true),
    BELOW("Nižší než", true),
    OUTSIDE("Mimo rozsah", true),
    EQUALS("Rovná se textu", false),
    TURNS_ON("Zapne se / otevře", false),
    TURNS_OFF("Vypne se / zavře", false),
    CHANGES("Jakákoli změna", false),
    UNAVAILABLE("Přestane odpovídat", false),
}

/** One user-defined watch on an entity that can raise a notification. */
@Serializable
data class AlertRule(
    val id: String = newId(),
    val name: String = "",
    val entityId: String = "",
    val condition: AlertCondition = AlertCondition.ABOVE,
    val threshold: Float = 0f,
    /** Upper bound for [AlertCondition.OUTSIDE]. */
    val thresholdHigh: Float = 100f,
    /** Compared value for [AlertCondition.EQUALS]. */
    val textValue: String = "",
    val enabled: Boolean = true,
    /** Minimum gap between two notifications of this rule. */
    val cooldownMinutes: Int = 15,
    /** Also notify when the value returns to normal. */
    val notifyOnRecovery: Boolean = false,
    val customMessage: String = "",
) {
    val displayName: String
        get() = name.ifBlank { entityId.substringAfter('.').replace('_', ' ') }
}

// ---------------------------------------------------------------------------
// Cards
// ---------------------------------------------------------------------------

/**
 * Base type for everything that can be placed on a dashboard.
 *
 * Closed polymorphism: kotlinx.serialization writes the subclass's [SerialName]
 * into a `type` discriminator, so stored dashboards survive app updates.
 */
@Serializable
sealed class CardConfig {
    abstract val id: String

    /** Title shown in the card header; blank hides the header. */
    abstract val title: String

    /** How many grid columns the card occupies. */
    abstract val span: Int

    /** Per-card accent overriding [ThemeConfig.accent]. */
    abstract val accent: Long?

    /** Per-card style overriding [ThemeConfig.cardStyle]. */
    abstract val style: CardStyle?

    /** Human readable name of the card type, used by the editor. */
    val typeLabel: String get() = CardType.of(this).label

    abstract fun withCommon(
        title: String = this.title,
        span: Int = this.span,
        accent: Long? = this.accent,
        style: CardStyle? = this.style,
    ): CardConfig

    /** Used when duplicating a card, which must not reuse the original id. */
    abstract fun withId(newId: String): CardConfig
}

@Serializable
@SerialName("entity")
data class EntityCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 1,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val entityId: String = "",
    val icon: String? = null,
    val showName: Boolean = true,
    val showState: Boolean = true,
    val showLastChanged: Boolean = false,
    val showUnit: Boolean = true,
    val decimals: Int = 1,
    val iconSize: IconSizeOption = IconSizeOption.MEDIUM,
    val tapAction: TapAction = TapAction.MORE_INFO,
    val tapService: String = "",
    val tapServiceData: String = "",
    val vertical: Boolean = true,
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("toggle")
data class ToggleCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 2,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val entityId: String = "",
    val icon: String? = null,
    val showState: Boolean = true,
    /** When true only the switch itself toggles, so scrolling can never flip it. */
    val switchOnly: Boolean = true,
    val lock: LockMode = LockMode.NONE,
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("button")
data class ButtonCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 1,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val label: String = "Tlačítko",
    val icon: String? = "mdi:gesture-tap-button",
    val entityId: String = "",
    /** `domain.service`, e.g. `light.turn_on` or `script.turn_on`. */
    val service: String = "",
    /** Raw JSON merged into the service payload. */
    val serviceData: String = "",
    /** Legacy flag kept for configs saved before [lock] existed. */
    val confirm: Boolean = false,
    val lock: LockMode = LockMode.NONE,
    val filled: Boolean = true,
    val iconSize: IconSizeOption = IconSizeOption.LARGE,
) : CardConfig() {

    /** Old `confirm = true` configs behave like [LockMode.CONFIRM]. */
    val effectiveLock: LockMode
        get() = if (lock == LockMode.NONE && confirm) LockMode.CONFIRM else lock

    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("light")
data class LightCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 2,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val entityId: String = "",
    val showBrightness: Boolean = true,
    val showColorTemp: Boolean = true,
    val showColorPresets: Boolean = true,
    val tintByLightColor: Boolean = true,
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("slider")
data class SliderCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 2,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val entityId: String = "",
    val min: Float = 0f,
    val max: Float = 100f,
    val step: Float = 1f,
    val showValue: Boolean = true,
    val unit: String = "",
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
data class GaugeSegment(val from: Float, val color: Long)

@Serializable
@SerialName("gauge")
data class GaugeCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 1,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val entityId: String = "",
    val min: Float = 0f,
    val max: Float = 100f,
    val gaugeStyle: GaugeStyle = GaugeStyle.ARC,
    val decimals: Int = 1,
    val showUnit: Boolean = true,
    val thickness: Float = 12f,
    val useSegments: Boolean = false,
    val segments: List<GaugeSegment> = listOf(
        GaugeSegment(0f, 0xFF22C55E),
        GaugeSegment(60f, 0xFFF59E0B),
        GaugeSegment(85f, 0xFFEF4444),
    ),
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("stat")
data class StatCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 1,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val entityId: String = "",
    val icon: String? = null,
    val hours: Int = 24,
    val decimals: Int = 1,
    val unitOverride: String = "",
    val showSparkline: Boolean = true,
    val showTrend: Boolean = true,
    val valueSize: Float = 34f,
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("chart")
data class ChartCard(
    override val id: String = newId(),
    override val title: String = "Graf",
    override val span: Int = 2,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val entityIds: List<String> = emptyList(),
    val hours: Int = 24,
    val chartType: ChartType = ChartType.AREA,
    val smooth: Boolean = true,
    val showGrid: Boolean = true,
    val showPoints: Boolean = false,
    val showLegend: Boolean = true,
    val showAxisLabels: Boolean = true,
    val fillOpacity: Float = 0.28f,
    val strokeWidth: Float = 2.5f,
    val height: Int = 190,
    val yMin: Float? = null,
    val yMax: Float? = null,
    val seriesColors: List<Long> = emptyList(),
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("glance")
data class GlanceCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 2,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val entityIds: List<String> = emptyList(),
    val columns: Int = 4,
    val showNames: Boolean = true,
    val showStates: Boolean = true,
    val iconSize: IconSizeOption = IconSizeOption.MEDIUM,
    val tapAction: TapAction = TapAction.MORE_INFO,
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("climate")
data class ClimateCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 2,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val entityId: String = "",
    val showModes: Boolean = true,
    val showCurrent: Boolean = true,
    val stepOverride: Float = 0.5f,
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("cover")
data class CoverCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 2,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val entityId: String = "",
    val showPosition: Boolean = true,
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("media")
data class MediaCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 2,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val entityId: String = "",
    val showArtwork: Boolean = true,
    val showVolume: Boolean = true,
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("weather")
data class WeatherCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 2,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val entityId: String = "",
    val showDetails: Boolean = true,
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("camera")
data class CameraCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 2,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val entityId: String = "",
    val refreshSeconds: Int = 10,
    val height: Int = 200,
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("text")
data class TextCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 2,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val text: String = "Poznámka",
    val textSize: Float = 15f,
    val align: TextAlignOption = TextAlignOption.START,
    val bold: Boolean = false,
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

@Serializable
@SerialName("header")
data class HeaderCard(
    override val id: String = newId(),
    override val title: String = "",
    override val span: Int = 2,
    override val accent: Long? = null,
    override val style: CardStyle? = null,
    val text: String = "Sekce",
    val textSize: Float = 20f,
    val showDivider: Boolean = true,
    val align: TextAlignOption = TextAlignOption.START,
) : CardConfig() {
    override fun withCommon(title: String, span: Int, accent: Long?, style: CardStyle?) =
        copy(title = title, span = span, accent = accent, style = style)

    override fun withId(newId: String) = copy(id = newId)
}

/** Catalogue of card types shown in the "add card" sheet. */
enum class CardType(val label: String, val description: String, val icon: String) {
    ENTITY("Entita", "Ikona, název a stav", "mdi:card-text"),
    TOGGLE("Přepínač", "Zapnout / vypnout jedním klepnutím", "mdi:toggle-switch"),
    BUTTON("Tlačítko", "Zavolá libovolnou službu", "mdi:gesture-tap-button"),
    LIGHT("Světlo", "Jas, teplota a barva", "mdi:lightbulb"),
    SLIDER("Posuvník", "number / input_number / hlasitost", "mdi:tune"),
    GAUGE("Budík", "Oblouk, kruh nebo pruh", "mdi:gauge"),
    STAT("Statistika", "Velká hodnota + trend", "mdi:numeric"),
    CHART("Graf", "Historie jedné či více entit", "mdi:chart-line"),
    GLANCE("Přehled", "Mřížka více entit", "mdi:view-grid"),
    CLIMATE("Termostat", "Teplota a režimy", "mdi:thermostat"),
    COVER("Žaluzie", "Nahoru / stop / dolů", "mdi:window-shutter"),
    MEDIA("Přehrávač", "Ovládání médií", "mdi:play-circle"),
    WEATHER("Počasí", "Aktuální počasí", "mdi:weather-partly-cloudy"),
    CAMERA("Kamera", "Snímek z kamery", "mdi:cctv"),
    TEXT("Text", "Vlastní poznámka", "mdi:text"),
    HEADER("Nadpis", "Rozdělení dashboardu", "mdi:format-title");

    fun create(): CardConfig = when (this) {
        ENTITY -> EntityCard()
        TOGGLE -> ToggleCard()
        BUTTON -> ButtonCard()
        LIGHT -> LightCard()
        SLIDER -> SliderCard()
        GAUGE -> GaugeCard()
        STAT -> StatCard()
        CHART -> ChartCard()
        GLANCE -> GlanceCard()
        CLIMATE -> ClimateCard()
        COVER -> CoverCard()
        MEDIA -> MediaCard()
        WEATHER -> WeatherCard()
        CAMERA -> CameraCard()
        TEXT -> TextCard()
        HEADER -> HeaderCard()
    }

    companion object {
        fun of(card: CardConfig): CardType = when (card) {
            is EntityCard -> ENTITY
            is ToggleCard -> TOGGLE
            is ButtonCard -> BUTTON
            is LightCard -> LIGHT
            is SliderCard -> SLIDER
            is GaugeCard -> GAUGE
            is StatCard -> STAT
            is ChartCard -> CHART
            is GlanceCard -> GLANCE
            is ClimateCard -> CLIMATE
            is CoverCard -> COVER
            is MediaCard -> MEDIA
            is WeatherCard -> WEATHER
            is CameraCard -> CAMERA
            is TextCard -> TEXT
            is HeaderCard -> HEADER
        }

        /** Suggests a card type for an entity picked from the entity list. */
        fun suggestFor(domain: String): CardType = when (domain) {
            "light" -> LIGHT
            "switch", "input_boolean", "fan", "automation", "siren" -> TOGGLE
            "script", "scene", "button", "input_button" -> BUTTON
            "climate", "water_heater" -> CLIMATE
            "cover" -> COVER
            "media_player" -> MEDIA
            "weather" -> WEATHER
            "camera" -> CAMERA
            "number", "input_number" -> SLIDER
            "sensor" -> STAT
            else -> ENTITY
        }
    }
}

// ---------------------------------------------------------------------------
// Pages & root config
// ---------------------------------------------------------------------------

@Serializable
data class DashboardPage(
    val id: String = newId(),
    val name: String = "Domů",
    val icon: String = "mdi:view-dashboard",
    val columns: Int = 2,
    val cards: List<CardConfig> = emptyList(),
)

/** Id of the page a fresh install starts with; deliberately stable, not random. */
const val DEFAULT_PAGE_ID = "home"

@Serializable
data class AppConfig(
    val version: Int = 1,
    val theme: ThemeConfig = ThemeConfig(),
    val pages: List<DashboardPage> = listOf(DashboardPage(id = DEFAULT_PAGE_ID)),
    val security: SecurityConfig = SecurityConfig(),
    val behavior: BehaviorConfig = BehaviorConfig(),
    val alerts: List<AlertRule> = emptyList(),
) {
    fun page(id: String): DashboardPage? = pages.firstOrNull { it.id == id }

    fun updatePage(pageId: String, transform: (DashboardPage) -> DashboardPage): AppConfig =
        copy(pages = pages.map { if (it.id == pageId) transform(it) else it })

    fun updateCard(pageId: String, card: CardConfig): AppConfig = updatePage(pageId) { page ->
        val exists = page.cards.any { it.id == card.id }
        if (exists) page.copy(cards = page.cards.map { if (it.id == card.id) card else it })
        else page.copy(cards = page.cards + card)
    }

    fun removeCard(pageId: String, cardId: String): AppConfig = updatePage(pageId) { page ->
        page.copy(cards = page.cards.filterNot { it.id == cardId })
    }

    /** Copies a card and drops the copy right after the original. */
    fun duplicateCard(pageId: String, cardId: String): AppConfig = updatePage(pageId) { page ->
        val index = page.cards.indexOfFirst { it.id == cardId }
        if (index < 0) {
            page
        } else {
            val copy = page.cards[index].withId(newId())
            page.copy(cards = page.cards.toMutableList().apply { add(index + 1, copy) })
        }
    }

    fun upsertAlert(rule: AlertRule): AppConfig =
        if (alerts.any { it.id == rule.id }) {
            copy(alerts = alerts.map { if (it.id == rule.id) rule else it })
        } else {
            copy(alerts = alerts + rule)
        }

    fun removeAlert(ruleId: String): AppConfig = copy(alerts = alerts.filterNot { it.id == ruleId })

    fun moveCard(pageId: String, cardId: String, offset: Int): AppConfig = updatePage(pageId) { page ->
        val index = page.cards.indexOfFirst { it.id == cardId }
        val target = index + offset
        if (index < 0 || target !in page.cards.indices) page
        else {
            val list = page.cards.toMutableList()
            list.add(target, list.removeAt(index))
            page.copy(cards = list)
        }
    }
}

fun newId(): String = UUID.randomUUID().toString().take(8)

/** Curated accent presets offered in the Appearance screen. */
val AccentPresets: List<Pair<String, Long>> = listOf(
    "Oceán" to 0xFF3B82F6,
    "Fialová" to 0xFF8B5CF6,
    "Smaragd" to 0xFF10B981,
    "Jantar" to 0xFFF59E0B,
    "Korál" to 0xFFF43F5E,
    "Tyrkys" to 0xFF06B6D4,
    "Limetka" to 0xFF84CC16,
    "Růžová" to 0xFFEC4899,
    "Indigo" to 0xFF6366F1,
    "Zlatá" to 0xFFD4AF37,
    "Břidlice" to 0xFF64748B,
    "Mandarinka" to 0xFFF97316,
)

/** Background presets, dark and light. */
val DarkBackgroundPresets: List<Pair<String, Long>> = listOf(
    "Půlnoc" to 0xFF0B0F14,
    "Uhel" to 0xFF121212,
    "Námořní" to 0xFF0F172A,
    "Les" to 0xFF0C1A14,
    "Švestka" to 0xFF16101F,
    "Černá" to 0xFF000000,
)

val LightBackgroundPresets: List<Pair<String, Long>> = listOf(
    "Mlha" to 0xFFF5F7FA,
    "Sníh" to 0xFFFFFFFF,
    "Pergamen" to 0xFFFAF6EF,
    "Šalvěj" to 0xFFF0F5F1,
    "Nebe" to 0xFFEFF6FF,
)
