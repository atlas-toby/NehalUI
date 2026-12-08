package dev.nehal.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nehal.ui.components.theme.NehalTheme
import dev.nehal.ui.components.theme.NehalThemeDefaults
import dev.nehal.ui.haptics.HapticEvent
import dev.nehal.ui.haptics.LocalNehalHapticProfile
import dev.nehal.ui.haptics.NehalHapticProfile
import dev.nehal.ui.haptics.rememberNehalHaptics
import dev.nehal.ui.motion.LocalNehalMotionConfig
import dev.nehal.ui.motion.MotionTokens
import dev.nehal.ui.motion.magneticPull
import dev.nehal.ui.motion.tactilePress

/**
 * Color tokens for [MorphSearchBar].
 */
@Immutable
data class MorphSearchBarColors(
    val container: Color,
    val content: Color,
    val placeholder: Color,
    val cursor: Color,
    val border: Color
)

/**
 * Defaults for [MorphSearchBar].
 */
object MorphSearchBarDefaults {
    val CollapsedSize: Dp = 48.dp
    val DefaultExpandedWidth: Dp = 248.dp
    val DefaultCornerRadius: Dp = 24.dp

    @Composable
    fun colors(
        container: Color = NehalThemeDefaults.colors.accent,
        content: Color = NehalThemeDefaults.colors.onAccent,
        placeholder: Color = NehalThemeDefaults.colors.onAccent.copy(alpha = 0.52f),
        cursor: Color = NehalThemeDefaults.colors.onAccent,
        border: Color = NehalThemeDefaults.colors.hairline
    ): MorphSearchBarColors = MorphSearchBarColors(
        container = container,
        content = content,
        placeholder = placeholder,
        cursor = cursor,
        border = border
    )
}

/**
 * A single-object spring-morphing search control that expands from a magnetic 48dp circular
 * magnifying glass button into a full search pill with lagged text reveal so content never
 * clips while collapsing.
 *
 * Example:
 * ```kotlin
 * var query by remember { mutableStateOf("") }
 * var expanded by remember { mutableStateOf(false) }
 * MorphSearchBar(
 *     query = query,
 *     onQueryChange = { query = it },
 *     expanded = expanded,
 *     onExpandedChange = { expanded = it }
 * )
 * ```
 *
 * @param query Current search query text.
 * @param onQueryChange Callback invoked as the user types.
 * @param expanded Whether the search pill is currently expanded.
 * @param onExpandedChange Callback invoked when the user opens or collapses the search pill.
 * @param modifier Modifier applied to the morphing container.
 * @param placeholder Placeholder label displayed inside the expanded search pill.
 * @param expandedWidth Target width when expanded.
 * @param tokens Motion physics and timing tokens.
 * @param hapticProfile Built-in haptic intensity preset.
 * @param cornerRadius Corner radius of the pill (defaults to full capsule 24dp).
 * @param colors Studio monochrome or custom [MorphSearchBarColors].
 */
@Composable
fun MorphSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    expandedWidth: Dp = MorphSearchBarDefaults.DefaultExpandedWidth,
    tokens: MotionTokens = LocalNehalMotionConfig.current.tokens,
    hapticProfile: NehalHapticProfile = LocalNehalHapticProfile.current,
    cornerRadius: Dp = MorphSearchBarDefaults.DefaultCornerRadius,
    colors: MorphSearchBarColors = MorphSearchBarDefaults.colors()
) {
    val motionConfig = LocalNehalMotionConfig.current
    val reducedMotion = motionConfig.reducedMotion
    val haptics = rememberNehalHaptics(hapticProfile)
    val focusRequester = remember { FocusRequester() }

    val width by animateDpAsState(
        targetValue = if (expanded) expandedWidth else MorphSearchBarDefaults.CollapsedSize,
        animationSpec = tokens.interactiveSpring(reducedMotion = reducedMotion),
        label = "morph_search_width"
    )

    // Input opacity lags behind expansion on open and fades quickly on close to prevent clipping
    val contentAlpha by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tokens.stateTween(
            reducedMotion = reducedMotion,
            durationOverrideMillis = if (expanded) tokens.stateDurationMillis else (tokens.stateDurationMillis * 0.45f).toInt()
        ),
        label = "morph_search_alpha"
    )

    LaunchedEffect(expanded) {
        if (expanded) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .magneticPull(enabled = !expanded, maxOffsetPx = 10f, tokens = tokens)
            .tactilePress(enabled = !expanded, tokens = tokens)
            .width(width)
            .height(MorphSearchBarDefaults.CollapsedSize)
            .clip(shape)
            .background(colors.container)
            .border(1.dp, colors.border.copy(alpha = 0.35f), shape)
            .semantics {
                role = Role.Button
                contentDescription = if (expanded) "Collapse search" else "Open search"
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !expanded
            ) {
                haptics.trigger(HapticEvent.ToggleOn)
                onExpandedChange(true)
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 8.dp)
        ) {
            SearchGlassGlyph(
                color = colors.content,
                modifier = Modifier.size(20.dp)
            )

            if (expanded || contentAlpha > 0.02f) {
                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { alpha = contentAlpha }
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.placeholder,
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.content,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(colors.cursor),
                        modifier = Modifier
                            .focusRequester(focusRequester)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .graphicsLayer { alpha = contentAlpha }
                        .tactilePress(tokens = tokens)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.content.copy(alpha = 0.14f))
                        .semantics {
                            contentDescription = if (query.isNotEmpty()) "Clear query" else "Close search"
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button
                        ) {
                            if (query.isNotEmpty()) {
                                onQueryChange("")
                                haptics.trigger(HapticEvent.Tick)
                            } else {
                                onExpandedChange(false)
                                haptics.trigger(HapticEvent.ToggleOff)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.size(11.dp)) {
                        val stroke = 1.8.dp.toPx()
                        val inset = size.minDimension * 0.16f
                        drawLine(
                            color = colors.content,
                            start = Offset(inset, inset),
                            end = Offset(size.width - inset, size.height - inset),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = colors.content,
                            start = Offset(size.width - inset, inset),
                            end = Offset(inset, size.height - inset),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchGlassGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 2.0.dp.toPx()
        val radius = w * 0.30f
        val center = Offset(w * 0.42f, h * 0.42f)
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = stroke)
        )
        drawLine(
            color = color,
            start = Offset(w * 0.64f, h * 0.64f),
            end = Offset(w * 0.86f, h * 0.86f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Preview(name = "MorphSearchBar Light", showBackground = true)
@Preview(name = "MorphSearchBar Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "MorphSearchBar Large Font", fontScale = 1.35f, showBackground = true)
@Composable
private fun MorphSearchBarPreview() {
    NehalTheme {
        Row(modifier = Modifier.padding(20.dp)) {
            MorphSearchBar(
                query = "",
                onQueryChange = {},
                expanded = false,
                onExpandedChange = {}
            )
            Spacer(modifier = Modifier.width(12.dp))
            MorphSearchBar(
                query = "motion",
                onQueryChange = {},
                expanded = true,
                onExpandedChange = {}
            )
        }
    }
}
