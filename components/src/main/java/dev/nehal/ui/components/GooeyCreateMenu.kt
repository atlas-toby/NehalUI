package dev.nehal.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.nehal.ui.components.theme.NehalTheme
import dev.nehal.ui.components.theme.NehalThemeDefaults
import dev.nehal.ui.haptics.HapticEvent
import dev.nehal.ui.haptics.LocalNehalHapticProfile
import dev.nehal.ui.haptics.NehalHapticProfile
import dev.nehal.ui.haptics.rememberNehalHaptics
import dev.nehal.ui.motion.LocalNehalMotionConfig
import dev.nehal.ui.motion.MotionTokens
import dev.nehal.ui.motion.tactilePress
import kotlinx.coroutines.delay

/**
 * Icon variants bundled for [GooeyCreateMenu] rows without external icon dependencies.
 */
enum class CreateMenuIcon {
    Document,
    Spreadsheet,
    Board,
    Folder
}

/**
 * Action item rendered inside [GooeyCreateMenu].
 */
@Immutable
data class CreateMenuItem(
    val id: String,
    val label: String,
    val icon: CreateMenuIcon
)

/**
 * Color tokens for [GooeyCreateMenu].
 */
@Immutable
data class GooeyCreateMenuColors(
    val container: Color,
    val rowHover: Color,
    val content: Color,
    val icon: Color,
    val border: Color
)

/**
 * Defaults for [GooeyCreateMenu].
 */
object GooeyCreateMenuDefaults {
    val DefaultCornerRadius: Dp = 20.dp
    val CollapsedWidth: Dp = 112.dp
    val CollapsedHeight: Dp = 40.dp
    val ExpandedWidth: Dp = 216.dp

    val DefaultItems: List<CreateMenuItem> = listOf(
        CreateMenuItem("document", "Document", CreateMenuIcon.Document),
        CreateMenuItem("spreadsheet", "Spreadsheet", CreateMenuIcon.Spreadsheet),
        CreateMenuItem("board", "Board", CreateMenuIcon.Board),
        CreateMenuItem("folder", "Folder", CreateMenuIcon.Folder)
    )

    @Composable
    fun colors(
        container: Color = NehalThemeDefaults.colors.accent,
        rowHover: Color = NehalThemeDefaults.colors.onAccent.copy(alpha = 0.10f),
        content: Color = NehalThemeDefaults.colors.onAccent,
        icon: Color = NehalThemeDefaults.colors.onAccent.copy(alpha = 0.85f),
        border: Color = NehalThemeDefaults.colors.hairline
    ): GooeyCreateMenuColors = GooeyCreateMenuColors(
        container = container,
        rowHover = rowHover,
        content = content,
        icon = icon,
        border = border
    )
}

/**
 * A liquid-morphing "+ Create" pill that expands seamlessly into a rounded action menu card
 * with staggered row entrances (22ms cadence) and instant collapse on selection.
 *
 * Example:
 * ```kotlin
 * var expanded by remember { mutableStateOf(false) }
 * GooeyCreateMenu(
 *     expanded = expanded,
 *     onExpandedChange = { expanded = it },
 *     onItemSelected = { item -> /* handle create action */ }
 * )
 * ```
 *
 * @param expanded Whether the menu card is currently open.
 * @param onExpandedChange Callback invoked when toggling open/close state.
 * @param onItemSelected Callback invoked when the user taps an action row.
 * @param modifier Modifier applied to the morphing surface.
 * @param triggerLabel Text shown inside the collapsed trigger pill.
 * @param items Action items listed when expanded.
 * @param tokens Motion physics and timing tokens.
 * @param hapticProfile Built-in haptic intensity preset.
 * @param cornerRadius Outer corner radius of the pill and expanded card.
 * @param colors Studio monochrome or custom [GooeyCreateMenuColors].
 */
@Composable
fun GooeyCreateMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onItemSelected: (CreateMenuItem) -> Unit,
    modifier: Modifier = Modifier,
    triggerLabel: String = "Create",
    items: List<CreateMenuItem> = GooeyCreateMenuDefaults.DefaultItems,
    tokens: MotionTokens = LocalNehalMotionConfig.current.tokens,
    hapticProfile: NehalHapticProfile = LocalNehalHapticProfile.current,
    cornerRadius: Dp = GooeyCreateMenuDefaults.DefaultCornerRadius,
    colors: GooeyCreateMenuColors = GooeyCreateMenuDefaults.colors()
) {
    val motionConfig = LocalNehalMotionConfig.current
    val reducedMotion = motionConfig.reducedMotion
    val haptics = rememberNehalHaptics(hapticProfile)

    val rowHeight = 38.dp
    val expandedHeight = (items.size * 38 + 20).dp

    val targetWidth by animateDpAsState(
        targetValue = if (expanded) GooeyCreateMenuDefaults.ExpandedWidth else GooeyCreateMenuDefaults.CollapsedWidth,
        animationSpec = tokens.interactiveSpring(reducedMotion = reducedMotion),
        label = "create_menu_width"
    )
    val targetHeight by animateDpAsState(
        targetValue = if (expanded) expandedHeight else GooeyCreateMenuDefaults.CollapsedHeight,
        animationSpec = tokens.interactiveSpring(reducedMotion = reducedMotion),
        label = "create_menu_height"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val rowShape = RoundedCornerShape((cornerRadius - 10.dp).coerceAtLeast(8.dp))

    Box(
        contentAlignment = Alignment.TopStart,
        modifier = modifier
            .tactilePress(enabled = !expanded, tokens = tokens)
            .width(targetWidth)
            .height(targetHeight)
            .clip(shape)
            .background(colors.container)
            .border(1.dp, colors.border.copy(alpha = 0.35f), shape)
            .semantics {
                role = Role.Button
                contentDescription = if (expanded) "Close $triggerLabel menu" else "Open $triggerLabel menu"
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
        if (!expanded) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                PlusGlyph(color = colors.content, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = triggerLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.content
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items.forEachIndexed { index, item ->
                    StaggeredMenuRow(
                        item = item,
                        index = index,
                        rowHeight = rowHeight,
                        rowShape = rowShape,
                        colors = colors,
                        tokens = tokens,
                        reducedMotion = reducedMotion,
                        onClick = {
                            haptics.trigger(HapticEvent.Confirm)
                            onItemSelected(item)
                            onExpandedChange(false)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StaggeredMenuRow(
    item: CreateMenuItem,
    index: Int,
    rowHeight: Dp,
    rowShape: RoundedCornerShape,
    colors: GooeyCreateMenuColors,
    tokens: MotionTokens,
    reducedMotion: Boolean,
    onClick: () -> Unit
) {
    val reveal = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (reducedMotion) {
            reveal.snapTo(1f)
        } else {
            delay(30L + index * 22L)
            reveal.animateTo(
                targetValue = 1f,
                animationSpec = tokens.settleSpring(reducedMotion = false)
            )
        }
    }

    val p = reveal.value
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight)
            .graphicsLayer {
                alpha = p.coerceIn(0f, 1f)
                translationY = (1f - p) * 14f
            }
            .tactilePress(tokens = tokens)
            .clip(rowShape)
            .background(colors.rowHover.copy(alpha = 0.0f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp)
    ) {
        MenuRowGlyph(
            icon = item.icon,
            color = colors.icon,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = colors.content
        )
    }
}

@Composable
private fun PlusGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 2.1.dp.toPx()
        val inset = size.minDimension * 0.14f
        val mid = size.minDimension / 2f
        drawLine(color, Offset(inset, mid), Offset(size.width - inset, mid), stroke, StrokeCap.Round)
        drawLine(color, Offset(mid, inset), Offset(mid, size.height - inset), stroke, StrokeCap.Round)
    }
}

@Composable
private fun MenuRowGlyph(icon: CreateMenuIcon, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.6.dp.toPx()

        when (icon) {
            CreateMenuIcon.Document -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.18f, h * 0.10f),
                    size = Size(w * 0.64f, h * 0.80f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = Stroke(width = stroke)
                )
                drawLine(color, Offset(w * 0.34f, h * 0.38f), Offset(w * 0.66f, h * 0.38f), stroke, StrokeCap.Round)
                drawLine(color, Offset(w * 0.34f, h * 0.58f), Offset(w * 0.58f, h * 0.58f), stroke, StrokeCap.Round)
            }

            CreateMenuIcon.Spreadsheet -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.12f, h * 0.16f),
                    size = Size(w * 0.76f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = Stroke(width = stroke)
                )
                drawLine(color, Offset(w * 0.14f, h * 0.44f), Offset(w * 0.86f, h * 0.44f), stroke)
                drawLine(color, Offset(w * 0.48f, h * 0.18f), Offset(w * 0.48f, h * 0.82f), stroke)
            }

            CreateMenuIcon.Board -> {
                val boxSize = Size(w * 0.32f, h * 0.32f)
                val r = CornerRadius(w * 0.08f, w * 0.08f)
                drawRoundRect(color, Offset(w * 0.12f, h * 0.12f), boxSize, r, style = Stroke(stroke))
                drawRoundRect(color, Offset(w * 0.56f, h * 0.12f), boxSize, r, style = Stroke(stroke))
                drawRoundRect(color, Offset(w * 0.12f, h * 0.56f), boxSize, r, style = Stroke(stroke))
                drawRoundRect(color, Offset(w * 0.56f, h * 0.56f), boxSize, r, style = Stroke(stroke))
            }

            CreateMenuIcon.Folder -> {
                val path = Path().apply {
                    moveTo(w * 0.12f, h * 0.24f)
                    lineTo(w * 0.40f, h * 0.24f)
                    lineTo(w * 0.50f, h * 0.34f)
                    lineTo(w * 0.88f, h * 0.34f)
                    lineTo(w * 0.88f, h * 0.80f)
                    lineTo(w * 0.12f, h * 0.80f)
                    close()
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

@Preview(name = "GooeyCreateMenu Light", showBackground = true)
@Preview(name = "GooeyCreateMenu Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "GooeyCreateMenu Large Font", fontScale = 1.35f, showBackground = true)
@Composable
private fun GooeyCreateMenuPreview() {
    NehalTheme {
        Row(
            modifier = Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GooeyCreateMenu(expanded = false, onExpandedChange = {}, onItemSelected = {})
            GooeyCreateMenu(expanded = true, onExpandedChange = {}, onItemSelected = {})
        }
    }
}
