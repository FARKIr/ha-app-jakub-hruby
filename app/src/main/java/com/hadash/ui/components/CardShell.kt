package com.hadash.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.hadash.data.model.CardStyle
import com.hadash.ui.theme.LocalIsDark
import com.hadash.ui.theme.LocalThemeConfig

/**
 * The single styled container behind every card.
 *
 * Reads corner radius, opacity, border width and elevation from the user's
 * theme so a style change instantly repaints the whole dashboard.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CardShell(
    modifier: Modifier = Modifier,
    style: CardStyle? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val theme = LocalThemeConfig.current
    val dark = LocalIsDark.current
    val resolvedStyle = style ?: theme.cardStyle
    val shape = RoundedCornerShape(theme.cornerRadius.dp)
    val surface = MaterialTheme.colorScheme.surface
    val opacity = theme.cardOpacity.coerceIn(0.1f, 1f)

    val background: Brush = remember(resolvedStyle, surface, accent, opacity, dark, highlighted) {
        val tint = if (highlighted) 0.16f else 0.06f
        when (resolvedStyle) {
            CardStyle.FILLED -> SolidColor(surface.copy(alpha = opacity))
            CardStyle.ELEVATED -> SolidColor(surface.copy(alpha = opacity))
            CardStyle.OUTLINED -> SolidColor(surface.copy(alpha = opacity * 0.25f))
            CardStyle.MINIMAL -> SolidColor(Color.Transparent)
            CardStyle.GLASS -> Brush.linearGradient(
                listOf(
                    accent.copy(alpha = tint).compositeOver(surface).copy(alpha = opacity * 0.85f),
                    surface.copy(alpha = opacity * 0.62f),
                )
            )
            CardStyle.GRADIENT -> Brush.linearGradient(
                listOf(
                    accent.copy(alpha = if (highlighted) 0.42f else 0.26f).compositeOver(surface).copy(alpha = opacity),
                    surface.copy(alpha = opacity),
                )
            )
        }
    }

    val borderColor = when (resolvedStyle) {
        CardStyle.OUTLINED -> if (highlighted) accent.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outline
        CardStyle.GLASS -> if (dark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f)
        CardStyle.MINIMAL -> Color.Transparent
        else -> if (highlighted) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }
    val borderWidth = when (resolvedStyle) {
        CardStyle.MINIMAL -> 0f
        CardStyle.OUTLINED -> theme.cardBorderWidth.coerceAtLeast(1f)
        else -> theme.cardBorderWidth
    }

    val elevation = when (resolvedStyle) {
        CardStyle.ELEVATED -> (theme.cardElevation + 6)
        CardStyle.MINIMAL, CardStyle.OUTLINED -> 0
        else -> theme.cardElevation
    }

    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    var shellModifier = modifier
    if (elevation > 0) {
        shellModifier = shellModifier.shadow(
            elevation = elevation.dp,
            shape = shape,
            clip = false,
            ambientColor = accent.copy(alpha = 0.35f),
            spotColor = accent.copy(alpha = 0.45f),
        )
    }
    shellModifier = shellModifier
        .clip(shape)
        .background(background, shape)
    if (borderWidth > 0f) {
        shellModifier = shellModifier.border(borderWidth.dp, borderColor, shape)
    }
    if (onClick != null || onLongClick != null) {
        shellModifier = shellModifier.combinedClickable(
            interactionSource = interactionSource,
            indication = indication,
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick,
        )
    }

    Column(modifier = shellModifier.padding(contentPadding), content = content)
}
