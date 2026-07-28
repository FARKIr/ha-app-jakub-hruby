package com.hadash.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.hadash.data.model.BackgroundStyle
import com.hadash.ui.theme.LocalIsDark
import com.hadash.ui.theme.LocalThemeConfig
import com.hadash.ui.theme.toColor

/**
 * Paints the dashboard backdrop according to [BackgroundStyle].
 *
 * The aurora / mesh variants are plain radial gradients drawn on a canvas, so
 * they cost nothing at runtime but give the app its depth.
 */
@Composable
fun AppBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val theme = LocalThemeConfig.current
    val dark = LocalIsDark.current
    val base = MaterialTheme.colorScheme.background
    val accent = theme.accent.toColor()
    val secondary = theme.secondaryAccent.toColor()
    val glowStrength = if (dark) 1f else 0.55f

    Box(modifier = modifier.fillMaxSize().background(base)) {
        when (theme.backgroundStyle) {
            BackgroundStyle.SOLID -> Unit

            BackgroundStyle.GRADIENT -> Canvas(Modifier.fillMaxSize()) {
                drawRect(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.22f * glowStrength),
                            Color.Transparent,
                            secondary.copy(alpha = 0.12f * glowStrength),
                        )
                    )
                )
            }

            BackgroundStyle.AURORA -> Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.30f * glowStrength), Color.Transparent),
                        center = Offset(w * 0.12f, h * 0.06f),
                        radius = w * 0.95f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(secondary.copy(alpha = 0.24f * glowStrength), Color.Transparent),
                        center = Offset(w * 0.95f, h * 0.22f),
                        radius = w * 0.85f,
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.14f * glowStrength), Color.Transparent),
                        center = Offset(w * 0.5f, h * 1.02f),
                        radius = w * 1.1f,
                    )
                )
            }

            BackgroundStyle.MESH -> Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val blobs = listOf(
                    Triple(Offset(w * 0.08f, h * 0.10f), accent, 0.26f),
                    Triple(Offset(w * 0.88f, h * 0.08f), secondary, 0.22f),
                    Triple(Offset(w * 0.20f, h * 0.55f), secondary, 0.16f),
                    Triple(Offset(w * 0.92f, h * 0.62f), accent, 0.18f),
                    Triple(Offset(w * 0.45f, h * 0.95f), accent, 0.20f),
                )
                blobs.forEach { (center, color, alpha) ->
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(color.copy(alpha = alpha * glowStrength), Color.Transparent),
                            center = center,
                            radius = w * 0.62f,
                        )
                    )
                }
            }
        }
        content()
    }
}
