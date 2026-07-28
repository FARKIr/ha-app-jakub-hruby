package com.hadash.ui.theme

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Framework-free ARGB colour helpers.
 *
 * The whole palette of the app is derived from a single user-picked accent, so
 * this is the maths that keeps every generated shade readable.
 */
object ColorMath {

    fun alpha(argb: Int): Int = (argb ushr 24) and 0xFF
    fun red(argb: Int): Int = (argb shr 16) and 0xFF
    fun green(argb: Int): Int = (argb shr 8) and 0xFF
    fun blue(argb: Int): Int = argb and 0xFF

    fun argb(a: Int, r: Int, g: Int, b: Int): Int =
        (a.clamp255() shl 24) or (r.clamp255() shl 16) or (g.clamp255() shl 8) or b.clamp255()

    fun withAlpha(argb: Int, alphaFraction: Float): Int =
        argb(((alphaFraction.coerceIn(0f, 1f)) * 255).roundToInt(), red(argb), green(argb), blue(argb))

    /** Relative luminance per WCAG, used to decide between light and dark text. */
    fun luminance(argb: Int): Float {
        fun channel(value: Int): Float {
            val c = value / 255f
            return if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
        }
        return 0.2126f * channel(red(argb)) + 0.7152f * channel(green(argb)) + 0.0722f * channel(blue(argb))
    }

    fun contrastRatio(a: Int, b: Int): Float {
        val la = luminance(a) + 0.05f
        val lb = luminance(b) + 0.05f
        return if (la > lb) la / lb else lb / la
    }

    /** Black or white, whichever stays readable on [background]. */
    fun onColorFor(background: Int): Int =
        if (contrastRatio(background, 0xFF000000.toInt()) >= contrastRatio(background, 0xFFFFFFFF.toInt())) {
            0xFF141414.toInt()
        } else {
            0xFFFFFFFF.toInt()
        }

    fun mix(from: Int, to: Int, fraction: Float): Int {
        val f = fraction.coerceIn(0f, 1f)
        return argb(
            (alpha(from) + (alpha(to) - alpha(from)) * f).roundToInt(),
            (red(from) + (red(to) - red(from)) * f).roundToInt(),
            (green(from) + (green(to) - green(from)) * f).roundToInt(),
            (blue(from) + (blue(to) - blue(from)) * f).roundToInt(),
        )
    }

    fun lighten(argb: Int, amount: Float): Int = mix(argb, 0xFFFFFFFF.toInt(), amount)

    fun darken(argb: Int, amount: Float): Int = mix(argb, 0xFF000000.toInt(), amount)

    /** HSL triple with hue in degrees [0,360) and s/l in [0,1]. */
    fun toHsl(argb: Int): FloatArray {
        val r = red(argb) / 255f
        val g = green(argb) / 255f
        val b = blue(argb) / 255f
        val maxV = max(r, max(g, b))
        val minV = min(r, min(g, b))
        val delta = maxV - minV
        val l = (maxV + minV) / 2f
        if (delta < 1e-5f) return floatArrayOf(0f, 0f, l)
        val s = delta / (1f - abs(2f * l - 1f))
        val h = when (maxV) {
            r -> 60f * (((g - b) / delta) % 6f)
            g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }
        return floatArrayOf((h + 360f) % 360f, s.coerceIn(0f, 1f), l)
    }

    fun fromHsl(hue: Float, saturation: Float, lightness: Float, alpha: Int = 255): Int {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val l = lightness.coerceIn(0f, 1f)
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = l - c / 2f
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return argb(
            alpha,
            ((r1 + m) * 255).roundToInt(),
            ((g1 + m) * 255).roundToInt(),
            ((b1 + m) * 255).roundToInt(),
        )
    }

    /** Same hue, forced to a target lightness — the basis of the tonal ramp. */
    fun tone(argb: Int, lightness: Float, saturationScale: Float = 1f): Int {
        val hsl = toHsl(argb)
        return fromHsl(hsl[0], (hsl[1] * saturationScale).coerceIn(0f, 1f), lightness, alpha(argb))
    }

    fun rotateHue(argb: Int, degrees: Float): Int {
        val hsl = toHsl(argb)
        return fromHsl(hsl[0] + degrees, hsl[1], hsl[2], alpha(argb))
    }

    /** Parses `#RRGGBB`, `#AARRGGBB` (with or without `#`). Returns null when malformed. */
    fun parseHex(text: String): Int? {
        val cleaned = text.trim().removePrefix("#")
        return when (cleaned.length) {
            6 -> cleaned.toLongOrNull(16)?.let { (0xFF000000L or it).toInt() }
            8 -> cleaned.toLongOrNull(16)?.toInt()
            else -> null
        }
    }

    fun toHex(argb: Int, includeAlpha: Boolean = false): String =
        if (includeAlpha) "#%08X".format(argb) else "#%06X".format(argb and 0xFFFFFF)

    /** Evenly spaced hues around the accent, used to colour multi-series charts. */
    fun seriesPalette(accent: Int, count: Int): List<Int> {
        if (count <= 0) return emptyList()
        val hsl = toHsl(accent)
        val saturation = hsl[1].coerceAtLeast(0.55f)
        val lightness = hsl[2].coerceIn(0.45f, 0.68f)
        return List(count) { index ->
            val hue = hsl[0] + index * (360f / max(count, 5)) * 0.62f
            val wobble = if (index % 2 == 0) 0f else -0.07f
            fromHsl(hue, saturation, (lightness + wobble).coerceIn(0.3f, 0.8f))
        }
    }

    private fun Int.clamp255(): Int = coerceIn(0, 255)
}
