package dev.nehal.ui.components

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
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
import dev.nehal.ui.motion.TactilePhysics
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Color tokens for [MagneticSegmentPicker].
 */
@Immutable
data class MagneticSegmentColors(
    val track: Color,
    val indicator: Color,
    val border: Color,
    val selectedText: Color,
    val unselectedText: Color
)

/**
 * Defaults for [MagneticSegmentPicker].
 */
object MagneticSegmentDefaults {
    val DefaultHeight: Dp = 48.dp
    val DefaultCornerRadius: Dp = 14.dp
    val DefaultPadding: Dp = 4.dp

    @Composable
    fun colors(
        track: Color = NehalThemeDefaults.colors.surfaceElevated,
        indicator: Color = NehalThemeDefaults.colors.accent,
        border: Color = NehalThemeDefaults.colors.hairline,
        selectedText: Color = NehalThemeDefaults.colors.onAccent,
        unselectedText: Color = NehalThemeDefaults.colors.inkMuted
    ): MagneticSegmentColors = MagneticSegmentColors(
        track = track,
        indicator = indicator,
        border = border,
        selectedText = selectedText,
        unselectedText = unselectedText
    )
}

/**
 * A magnetic, spring-driven segmented control inspired by physical instrument switches.
 *
 * Users can tap any segment or continuously drag/fling the floating indicator pill across
 * segments. While moving, the pill subtly stretches along its travel axis (volume-preserving
 * squash and stretch), applies rubber-band tension past track boundaries, and fires tactile
 * detent haptics at every segment boundary.
 *
 * Example:
 * ```kotlin
 * var index by remember { mutableIntStateOf(0) }
 * MagneticSegmentPicker(
 *     items = listOf("Snappy", "Playful", "Calm", "Crisp"),
 *     selectedIndex = index,
 *     onSelectedIndexChange = { index = it }
 * )
 * ```
 *
 * @param items Labels displayed across the segmented track. Must be non-empty.
 * @param selectedIndex Currently committed index in `0 until items.size`.
 * @param onSelectedIndexChange Callback invoked when a new index is committed.
 * @param modifier Modifier applied to the picker container.
 * @param enabled Whether touch gestures and selection changes are active.
 * @param tokens Motion physics and timing tokens; defaults to [LocalNehalMotionConfig].
 * @param hapticProfile Built-in haptic intensity preset; defaults to [LocalNehalHapticProfile].
 * @param cornerRadius Outer corner radius of the segmented track.
 * @param height Overall height of the picker.
 * @param colors Studio monochrome or custom [MagneticSegmentColors].
 */
@Composable
fun MagneticSegmentPicker(
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tokens: MotionTokens = LocalNehalMotionConfig.current.tokens,
    hapticProfile: NehalHapticProfile = LocalNehalHapticProfile.current,
    cornerRadius: Dp = MagneticSegmentDefaults.DefaultCornerRadius,
    height: Dp = MagneticSegmentDefaults.DefaultHeight,
    colors: MagneticSegmentColors = MagneticSegmentDefaults.colors()
) {
    if (items.isEmpty()) return

    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val motionConfig = LocalNehalMotionConfig.current
    val reducedMotion = motionConfig.reducedMotion
    val haptics = rememberNehalHaptics(hapticProfile)
    val scope = rememberCoroutineScope()

    val latestSelected by rememberUpdatedState(safeIndex)
    val latestOnSelect by rememberUpdatedState(onSelectedIndexChange)
    val latestTokens by rememberUpdatedState(tokens)
    val latestReduced by rememberUpdatedState(reducedMotion)

    // Continuous index space in 0f..(items.lastIndex).toFloat()
    val animatedIndex = remember { Animatable(safeIndex.toFloat()) }
    val stretchFactor = remember { Animatable(0f) }
    val pressScale = remember { Animatable(1f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(safeIndex, items.size, reducedMotion) {
        if (!isDragging) {
            if (reducedMotion) {
                animatedIndex.snapTo(safeIndex.toFloat())
                stretchFactor.snapTo(0f)
            } else {
                val distance = abs(safeIndex.toFloat() - animatedIndex.value)
                launch {
                    if (distance >= 0.5f) {
                        stretchFactor.snapTo((distance * 0.08f).coerceAtMost(0.18f))
                        stretchFactor.animateTo(
                            targetValue = 0f,
                            animationSpec = latestTokens.settleSpring(reducedMotion = false)
                        )
                    }
                }
                animatedIndex.animateTo(
                    targetValue = safeIndex.toFloat(),
                    animationSpec = latestTokens.interactiveSpring(reducedMotion = false)
                )
            }
        }
    }

    val outerShape = RoundedCornerShape(cornerRadius)
    val innerCorner = (cornerRadius - MagneticSegmentDefaults.DefaultPadding).coerceAtLeast(4.dp)
    val innerShape = RoundedCornerShape(innerCorner)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(outerShape)
            .background(colors.track)
            .border(1.dp, colors.border, outerShape)
            .padding(MagneticSegmentDefaults.DefaultPadding)
            .selectableGroup()
    ) {
        val density = LocalDensity.current
        val innerWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val segmentWidthPx = innerWidthPx / items.size
        val segmentWidthDp = maxWidth / items.size

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(enabled, items.size, innerWidthPx) {
                    if (!enabled || items.size <= 1) return@pointerInput
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        val downIndex = (down.position.x / segmentWidthPx)
                            .toInt()
                            .coerceIn(0, items.lastIndex)

                        haptics.trigger(HapticEvent.Press)
                        if (!latestReduced) {
                            scope.launch {
                                pressScale.animateTo(
                                    targetValue = latestTokens.pressScale,
                                    animationSpec = latestTokens.settleSpring(reducedMotion = false)
                                )
                            }
                        }

                        var totalDragX = 0f
                        var dragged = false
                        var lastDetent = animatedIndex.value.roundToInt().coerceIn(0, items.lastIndex)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break

                            val deltaX = change.positionChange().x
                            totalDragX += deltaX
                            velocityTracker.addPosition(change.uptimeMillis, change.position)

                            if (!dragged && abs(totalDragX) > touchSlop) {
                                dragged = true
                                isDragging = true
                            }

                            if (dragged) {
                                change.consume()
                                val maxTravelPx = segmentWidthPx * items.lastIndex
                                val rawPointerCenter = change.position.x - segmentWidthPx * 0.5f
                                val centeredOffset = rawPointerCenter - maxTravelPx * 0.5f
                                val rubberOffset = TactilePhysics.rubberBand(
                                    offset = centeredOffset,
                                    limit = maxTravelPx * 0.5f,
                                    resistance = 0.42f
                                )
                                val continuousIndex = ((rubberOffset + maxTravelPx * 0.5f) / segmentWidthPx)
                                    .coerceIn(-0.18f, items.lastIndex + 0.18f)

                                val currentDetent = continuousIndex.roundToInt().coerceIn(0, items.lastIndex)
                                if (currentDetent != lastDetent) {
                                    lastDetent = currentDetent
                                    haptics.trigger(HapticEvent.Detent)
                                }

                                val vx = velocityTracker.calculateVelocity().x
                                val dynamicStretch = TactilePhysics.computeStretchFactor(
                                    velocityPxPerSec = vx,
                                    maxStretch = 0.20f
                                )

                                scope.launch {
                                    animatedIndex.snapTo(continuousIndex)
                                    if (!latestReduced) {
                                        stretchFactor.snapTo(dynamicStretch)
                                    }
                                }
                            }
                        }

                        val releaseVelocityX = velocityTracker.calculateVelocity().x
                        val targetIndex = if (dragged) {
                            val fraction = if (items.lastIndex == 0) 0f else animatedIndex.value / items.lastIndex
                            TactilePhysics.resolveSegmentIndex(
                                positionFraction = fraction,
                                velocityPxPerSec = releaseVelocityX,
                                itemCount = items.size
                            )
                        } else {
                            downIndex
                        }

                        isDragging = false
                        if (targetIndex != latestSelected) {
                            haptics.trigger(HapticEvent.Snap)
                            latestOnSelect(targetIndex)
                        } else {
                            haptics.trigger(HapticEvent.Tick)
                        }

                        scope.launch {
                            if (latestReduced) {
                                animatedIndex.snapTo(targetIndex.toFloat())
                                stretchFactor.snapTo(0f)
                                pressScale.snapTo(1f)
                            } else {
                                launch {
                                    animatedIndex.animateTo(
                                        targetValue = targetIndex.toFloat(),
                                        animationSpec = latestTokens.interactiveSpring(reducedMotion = false)
                                    )
                                }
                                launch {
                                    stretchFactor.animateTo(
                                        targetValue = 0f,
                                        animationSpec = latestTokens.settleSpring(reducedMotion = false)
                                    )
                                }
                                launch {
                                    pressScale.animateTo(
                                        targetValue = 1f,
                                        animationSpec = latestTokens.settleSpring(reducedMotion = false)
                                    )
                                }
                            }
                        }
                    }
                }
        ) {
            // Floating magnetic pill indicator
            Box(
                modifier = Modifier
                    .width(segmentWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = animatedIndex.value * segmentWidthPx
                        val s = if (reducedMotion) 0f else stretchFactor.value
                        val p = if (reducedMotion) 1f else pressScale.value
                        scaleX = (1f + s) * p
                        scaleY = (1f - s * 0.42f) * p
                    }
                    .clip(innerShape)
                    .background(colors.indicator)
            )

            // Foreground segment labels with magnetic micro-offset
            Row(modifier = Modifier.fillMaxSize()) {
                items.forEachIndexed { index, label ->
                    val distanceFromPill = abs(animatedIndex.value - index.toFloat())
                    val isVisuallyActive = distanceFromPill < 0.5f
                    val textColor by animateColorAsState(
                        targetValue = if (isVisuallyActive) colors.selectedText else colors.unselectedText,
                        animationSpec = tokens.stateTween(
                            reducedMotion = reducedMotion,
                            durationOverrideMillis = (tokens.stateDurationMillis * 0.7f).roundToInt()
                        ),
                        label = "magnetic_segment_text_$index"
                    )
                    val magneticShiftPx = if (!reducedMotion && distanceFromPill < 1f) {
                        (animatedIndex.value - index.toFloat()) * 4f * tokens.magneticPullFactor
                    } else {
                        0f
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics {
                                role = Role.Tab
                                selected = index == safeIndex
                                onClick(label = "Select $label") {
                                    if (!enabled) return@onClick false
                                    haptics.trigger(HapticEvent.Snap)
                                    latestOnSelect(index)
                                    true
                                }
                            }
                    ) {
                        Text(
                            text = label,
                            color = textColor,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                translationX = magneticShiftPx
                            }
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "MagneticSegmentPicker Light", showBackground = true)
@Preview(name = "MagneticSegmentPicker Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "MagneticSegmentPicker Large Font", fontScale = 1.35f, showBackground = true)
@Composable
private fun MagneticSegmentPickerPreview() {
    NehalTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            MagneticSegmentPicker(
                items = listOf("Snappy", "Playful", "Calm", "Crisp"),
                selectedIndex = 1,
                onSelectedIndexChange = {}
            )
        }
    }
}
