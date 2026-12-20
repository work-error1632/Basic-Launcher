package com.example.ui.home

import android.appwidget.AppWidgetHostView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.AppearanceSettings
import com.example.model.GestureType
import com.example.model.WidgetPlacement
import com.example.system.AppWidgetHostController
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    appearance: AppearanceSettings,
    widgets: List<WidgetPlacement>,
    widgetHostController: AppWidgetHostController,
    isEditMode: Boolean,
    selectedWidgetId: Int?,
    isDefaultLauncher: Boolean,
    onRequestDefaultLauncher: () -> Unit,
    onGesture: (GestureType) -> Unit,
    onSelectWidget: (Int?) -> Unit,
    onEnterEditMode: (Int?) -> Unit,
    onExitEditMode: () -> Unit,
    onUpdateWidgetBounds: (Int, Float, Float, Float, Float) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onReconfigureWidget: (Int) -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            // Subtle wallpaper dimming scrim; system wallpaper renders natively beneath
            .background(Color.Black.copy(alpha = appearance.wallpaperDim))
            // Tap / double-tap / long-press handler on empty home canvas
            .pointerInput(isEditMode) {
                detectTapGestures(
                    onTap = {
                        if (isEditMode) {
                            onSelectWidget(null)
                        }
                    },
                    onDoubleTap = {
                        if (!isEditMode) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onGesture(GestureType.DOUBLE_TAP)
                        }
                    },
                    onLongPress = {
                        if (!isEditMode) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onGesture(GestureType.LONG_PRESS)
                        }
                    }
                )
            }
            // Single- and two-finger directional swipe recognizer
            .pointerInput(isEditMode) {
                val swipeThresholdPx = with(density) { 58.dp.toPx() }
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    var maxPointers = 1
                    var totalDx = 0f
                    var totalDy = 0f
                    var previousAvg = firstDown.position
                    var gestureTriggered = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break

                        if (pressed.size >= 2) {
                            maxPointers = maxOf(maxPointers, pressed.size)
                            val avgX = pressed.map { it.position.x }.average().toFloat()
                            val avgY = pressed.map { it.position.y }.average().toFloat()
                            val avg = Offset(avgX, avgY)
                            if (maxPointers >= 2 && pressed.size == 2) {
                                val delta = avg - previousAvg
                                if (abs(delta.x) < 200f && abs(delta.y) < 200f) {
                                    totalDx += delta.x
                                    totalDy += delta.y
                                }
                            }
                            previousAvg = avg
                        } else if (maxPointers == 1) {
                            val change = pressed.first()
                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y
                            previousAvg = change.position
                        }
                    }

                    if (!isEditMode && !gestureTriggered) {
                        if (maxPointers >= 2) {
                            if (abs(totalDy) >= swipeThresholdPx) {
                                gestureTriggered = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (totalDy < 0) onGesture(GestureType.TWO_FINGER_SWIPE_UP)
                                else onGesture(GestureType.TWO_FINGER_SWIPE_DOWN)
                            }
                        } else {
                            if (abs(totalDy) >= swipeThresholdPx && abs(totalDy) > abs(totalDx) * 1.15f) {
                                gestureTriggered = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (totalDy < 0) onGesture(GestureType.SWIPE_UP)
                                else onGesture(GestureType.SWIPE_DOWN)
                            } else if (abs(totalDx) >= swipeThresholdPx && abs(totalDx) > abs(totalDy) * 1.15f) {
                                gestureTriggered = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (totalDx < 0) onGesture(GestureType.SWIPE_LEFT)
                                else onGesture(GestureType.SWIPE_RIGHT)
                            }
                        }
                    }
                }
            }
            .testTag("home_screen_canvas")
    ) {
        val canvasWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val canvasHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // Subtle snap guide lines shown only while editing widgets
        if (isEditMode) {
            val guideColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            val cols = appearance.widgetGridColumns.coerceIn(2, 6)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
                for (i in 1 until cols) {
                    val x = size.width * (i.toFloat() / cols)
                    drawLine(
                        color = guideColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.5f,
                        pathEffect = dash
                    )
                }
                val rows = 8
                for (j in 1 until rows) {
                    val y = size.height * (j.toFloat() / rows)
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5f,
                        pathEffect = dash
                    )
                }
            }
        }

        // Native Android widgets layer
        widgets.forEach { widget ->
            keyedWidgetItem(
                widget = widget,
                canvasWidthPx = canvasWidthPx,
                canvasHeightPx = canvasHeightPx,
                widgetHostController = widgetHostController,
                isEditMode = isEditMode,
                isSelected = selectedWidgetId == widget.appWidgetId,
                onSelect = { onSelectWidget(widget.appWidgetId) },
                onLongPressWidget = { onEnterEditMode(widget.appWidgetId) },
                onUpdateBounds = { x, y, w, h ->
                    onUpdateWidgetBounds(widget.appWidgetId, x, y, w, h)
                },
                onRemove = { onRemoveWidget(widget.appWidgetId) },
                onReconfigure = { onReconfigureWidget(widget.appWidgetId) }
            )
        }

        // Subtle first-run hint & optional default-launcher pill when canvas has no widgets
        AnimatedVisibility(
            visible = (widgets.isEmpty() && appearance.showHomeHint || !isDefaultLauncher) && !isEditMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (!isDefaultLauncher) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onRequestDefaultLauncher)
                            .testTag("home_set_default_launcher_pill")
                    ) {
                        Text(
                            text = "Set Basic Launcher as default home",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }
                if (widgets.isEmpty() && appearance.showHomeHint) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.42f))
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.home_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.62f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Top subtle banner during Widget Edit Mode
        AnimatedVisibility(
            visible = isEditMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Widgets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Drag to move · Corner to resize",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Bottom control bar during Widget Edit Mode
        AnimatedVisibility(
            visible = isEditMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                tonalElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenWidgetPicker,
                        modifier = Modifier.testTag("home_edit_add_widget_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.widget_edit_add))
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_edit_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Launcher settings"
                        )
                    }
                    TextButton(
                        onClick = onExitEditMode,
                        modifier = Modifier.testTag("home_edit_done_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.widget_edit_done))
                    }
                }
            }
        }
    }
}

@Composable
private fun keyedWidgetItem(
    widget: WidgetPlacement,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    widgetHostController: AppWidgetHostController,
    isEditMode: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onLongPressWidget: () -> Unit,
    onUpdateBounds: (Float, Float, Float, Float) -> Unit,
    onRemove: () -> Unit,
    onReconfigure: () -> Unit
) {
    val density = LocalDensity.current
    var dragX by remember(widget.appWidgetId, widget.xFraction) { mutableFloatStateOf(widget.xFraction) }
    var dragY by remember(widget.appWidgetId, widget.yFraction) { mutableFloatStateOf(widget.yFraction) }
    var dragW by remember(widget.appWidgetId, widget.widthFraction) { mutableFloatStateOf(widget.widthFraction) }
    var dragH by remember(widget.appWidgetId, widget.heightFraction) { mutableFloatStateOf(widget.heightFraction) }

    val widthPx = (dragW * canvasWidthPx).coerceAtLeast(100f)
    val heightPx = (dragH * canvasHeightPx).coerceAtLeast(70f)
    val widthDp = with(density) { widthPx.toDp() }
    val heightDp = with(density) { heightPx.toDp() }

    LaunchedEffect(widget.appWidgetId, widthDp.value.roundToInt(), heightDp.value.roundToInt()) {
        widgetHostController.updateWidgetSizeDp(
            widget.appWidgetId,
            widthDp.value.roundToInt(),
            heightDp.value.roundToInt()
        )
    }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (dragX * canvasWidthPx).roundToInt(),
                    y = (dragY * canvasHeightPx).roundToInt()
                )
            }
            .width(widthDp)
            .height(heightDp)
    ) {
        // Real AppWidgetHostView (or calm unavailable placeholder)
        val borderColor = when {
            isSelected -> MaterialTheme.colorScheme.primary
            isEditMode -> MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            else -> Color.Transparent
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .border(
                    width = if (isEditMode) 1.5.dp else 0.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            if (widget.isAvailable) {
                AndroidView(
                    factory = {
                        widgetHostController.createHostView(widget)
                            ?: AppWidgetHostView(it)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = widget.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Widget unavailable — remove or re-add",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Transparent intercept layer during edit mode so dragging never conflicts with widget clicks
            if (isEditMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            else Color.Transparent
                        )
                        .clickable { onSelect() }
                        .pointerInput(widget.appWidgetId) {
                            detectDragGestures(
                                onDragStart = { onSelect() },
                                onDragEnd = {
                                    onUpdateBounds(dragX, dragY, dragW, dragH)
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                dragX = (dragX + dragAmount.x / canvasWidthPx).coerceIn(0.02f, (0.98f - dragW).coerceAtLeast(0.02f))
                                dragY = (dragY + dragAmount.y / canvasHeightPx).coerceIn(0.03f, (0.95f - dragH).coerceAtLeast(0.03f))
                            }
                        }
                )
            } else {
                // Edge-safe invisible long-press trigger corner so widgets can enter edit mode cleanly
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(28.dp)
                        .pointerInput(widget.appWidgetId) {
                            detectTapGestures(onLongPress = { onLongPressWidget() })
                        }
                )
            }
        }

        // Edit controls when this widget is selected
        if (isEditMode && isSelected) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onReconfigure,
                    modifier = Modifier.testTag("widget_reconfigure_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Configure widget",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("widget_remove_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove widget",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Bottom-right corner resize handle (48dp touch target)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(48.dp)
                    .pointerInput(widget.appWidgetId) {
                        detectDragGestures(
                            onDragEnd = {
                                onUpdateBounds(dragX, dragY, dragW, dragH)
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            dragW = (dragW + dragAmount.x / canvasWidthPx).coerceIn(0.24f, (0.98f - dragX).coerceAtLeast(0.24f))
                            dragH = (dragH + dragAmount.y / canvasHeightPx).coerceIn(0.08f, (0.95f - dragY).coerceAtLeast(0.08f))
                        }
                    },
                contentAlignment = Alignment.BottomEnd
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(6.dp)
                        .size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.OpenInFull,
                            contentDescription = "Resize widget",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
