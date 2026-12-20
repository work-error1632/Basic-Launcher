package com.example.ui.drawer

import android.graphics.drawable.Drawable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.model.AppEntry
import com.example.model.AppearanceSettings
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    appearance: AppearanceSettings,
    pinnedApps: List<AppEntry>,
    recentApps: List<AppEntry>,
    allApps: List<AppEntry>,
    searchQuery: String,
    autoFocusSearch: Boolean,
    isLoadingApps: Boolean,
    onSearchChange: (String) -> Unit,
    onAppClick: (AppEntry) -> Unit,
    onTogglePin: (AppEntry) -> Unit,
    onMovePinned: (String, Int) -> Unit,
    onToggleHide: (AppEntry) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
    onUninstall: (AppEntry) -> Unit,
    onOpenSettings: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val dismissThresholdPx = with(density) { 110.dp.toPx() }
    var pullOffsetPx by remember { mutableFloatStateOf(0f) }
    var crossedDismissThreshold by remember { mutableStateOf(false) }
    var contextApp by remember { mutableStateOf<AppEntry?>(null) }

    // Resolve customizable background & text colors
    val baseBgColor = if (appearance.drawerBgColorArgb != -1L) {
        Color(appearance.drawerBgColorArgb)
    } else {
        MaterialTheme.colorScheme.background
    }
    val drawerAlpha = appearance.drawerOpacity.coerceIn(0f, 1f)
    val drawerBackground = baseBgColor.copy(alpha = drawerAlpha)
    val primaryTextColor = if (appearance.drawerTextColorArgb != -1L) {
        Color(appearance.drawerTextColorArgb)
    } else {
        MaterialTheme.colorScheme.onBackground
    }
    val secondaryTextColor = primaryTextColor.copy(alpha = 0.42f)
    val underlineColor = primaryTextColor.copy(alpha = 0.24f)

    // Auto-focus search & show keyboard on the very next frame (no artificial 140ms lag)
    val shouldFocusSearch = autoFocusSearch || appearance.autoOpenKeyboardOnDrawer
    LaunchedEffect(shouldFocusSearch) {
        if (shouldFocusSearch) {
            withFrameNanos { }
            try {
                focusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: IllegalStateException) {
                // Node not yet attached during instant teardown/test
            }
        }
    }

    // Track whether the list is truly at its topmost scroll position
    val isAtTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
    }

    // Nested scroll connection: ONLY close drawer when swiping down at top of list
    val nestedScrollConnection = remember(dismissThresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pullOffsetPx > 0f && available.y < 0f) {
                    val consumedY = maxOf(available.y, -pullOffsetPx)
                    pullOffsetPx = (pullOffsetPx + consumedY).coerceAtLeast(0f)
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && isAtTop) {
                    val nextOffset = (pullOffsetPx + available.y * 0.72f).coerceAtLeast(0f)
                    if (!crossedDismissThreshold && nextOffset >= dismissThresholdPx) {
                        crossedDismissThreshold = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    } else if (crossedDismissThreshold && nextOffset < dismissThresholdPx) {
                        crossedDismissThreshold = false
                    }
                    pullOffsetPx = nextOffset
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullOffsetPx >= dismissThresholdPx || (isAtTop && pullOffsetPx > 28f && available.y > 1400f)) {
                    pullOffsetPx = 0f
                    crossedDismissThreshold = false
                    keyboardController?.hide()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCloseDrawer()
                    return available
                }
                pullOffsetPx = 0f
                crossedDismissThreshold = false
                return Velocity.Zero
            }
        }
    }

    val hasLeadingSection = pinnedApps.isNotEmpty() || recentApps.isNotEmpty()

    // Map starting letters to LazyColumn item indices for fast A-Z scrubber
    val letterIndexMap by remember(pinnedApps, recentApps, allApps) {
        derivedStateOf {
            var offset = 0
            if (pinnedApps.isNotEmpty()) offset += 1 + pinnedApps.size
            if (recentApps.isNotEmpty()) offset += 1 + recentApps.size
            if (hasLeadingSection && allApps.isNotEmpty()) offset += 1 // subtle hairline divider
            val map = linkedMapOf<Char, Int>()
            allApps.forEachIndexed { idx, app ->
                val ch = app.label.firstOrNull()?.uppercaseChar() ?: '#'
                val bucket = if (ch in 'A'..'Z') ch else '#'
                if (bucket !in map) {
                    map[bucket] = offset + idx
                }
            }
            map
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(drawerBackground)
            .offset { IntOffset(0, pullOffsetPx.roundToInt()) }
            .nestedScroll(nestedScrollConnection)
            .testTag("app_drawer_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Minimalist borderless search line at the top (no box, no icon clutter)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 28.dp, end = 12.dp, top = 16.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_apps_hint),
                                style = TextStyle(
                                    fontFamily = appearance.font.family,
                                    fontWeight = FontWeight.Light,
                                    fontSize = 17.sp,
                                    letterSpacing = 0.2.sp,
                                    color = secondaryTextColor
                                )
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = appearance.font.family,
                                fontWeight = FontWeight.Normal,
                                fontSize = 17.sp,
                                letterSpacing = 0.2.sp,
                                color = primaryTextColor
                            ),
                            cursorBrush = SolidColor(primaryTextColor.copy(alpha = 0.72f)),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    val first = allApps.firstOrNull() ?: pinnedApps.firstOrNull()
                                    if (first != null) onAppClick(first)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("drawer_search_input")
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = underlineColor
                    )
                }

                Spacer(Modifier.width(4.dp))

                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.testTag("drawer_search_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear search",
                            tint = secondaryTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        keyboardController?.hide()
                        onOpenSettings()
                    },
                    modifier = Modifier.testTag("drawer_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Open settings",
                        tint = secondaryTextColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Pure unobstructed app list with lightweight gradient fade edges (zero offscreen reallocation)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (!isLoadingApps && allApps.isEmpty() && pinnedApps.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.empty_search_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = appearance.font.family,
                                fontWeight = FontWeight.Light,
                                color = primaryTextColor
                            )
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.empty_search_subtitle),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = appearance.font.family,
                                color = secondaryTextColor
                            )
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("drawer_app_list"),
                        contentPadding = PaddingValues(
                            start = 28.dp,
                            end = if (appearance.showAlphabetIndex && searchQuery.isEmpty()) 42.dp else 28.dp,
                            top = 12.dp,
                            bottom = 36.dp
                        )
                    ) {
                        if (pinnedApps.isNotEmpty()) {
                            item(key = "header_pinned") {
                                DrawerSectionLabel(
                                    text = stringResource(R.string.section_pinned),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                    appearance = appearance
                                )
                            }
                            items(
                                items = pinnedApps,
                                key = { "pinned_${it.componentKey}" }
                            ) { app ->
                                DrawerAppRow(
                                    app = app,
                                    appearance = appearance,
                                    textColor = primaryTextColor,
                                    showPinDot = true,
                                    onClick = { onAppClick(app) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        contextApp = app
                                    }
                                )
                            }
                        }

                        if (recentApps.isNotEmpty()) {
                            item(key = "header_recent") {
                                DrawerSectionLabel(
                                    text = stringResource(R.string.section_recent),
                                    color = secondaryTextColor,
                                    appearance = appearance
                                )
                            }
                            items(
                                items = recentApps,
                                key = { "recent_${it.componentKey}" }
                            ) { app ->
                                DrawerAppRow(
                                    app = app,
                                    appearance = appearance,
                                    textColor = primaryTextColor.copy(alpha = 0.82f),
                                    showPinDot = false,
                                    onClick = { onAppClick(app) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        contextApp = app
                                    }
                                )
                            }
                        }

                        if (hasLeadingSection && allApps.isNotEmpty()) {
                            item(key = "divider_main") {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = primaryTextColor.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .padding(top = 18.dp, bottom = 12.dp)
                                        .width(32.dp)
                                )
                            }
                        }

                        if (allApps.isNotEmpty()) {
                            items(
                                items = allApps,
                                key = { "all_${it.componentKey}" }
                            ) { app ->
                                DrawerAppRow(
                                    app = app,
                                    appearance = appearance,
                                    textColor = primaryTextColor,
                                    showPinDot = false,
                                    onClick = { onAppClick(app) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        contextApp = app
                                    }
                                )
                            }
                        }
                    }

                    // Soft fading edges without expensive offscreen GPU texture reallocation during IME resize
                    if (drawerAlpha >= 0.35f) {
                        val edgeColor = baseBgColor.copy(alpha = drawerAlpha)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(20.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(edgeColor, Color.Transparent)
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(28.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, edgeColor)
                                    )
                                )
                        )
                    }
                }

                // Subtle A-Z fast scroll index rail with haptic letter ticks
                androidx.compose.animation.AnimatedVisibility(
                    visible = appearance.showAlphabetIndex && searchQuery.isEmpty() && letterIndexMap.size > 4,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(120)),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 2.dp, top = 16.dp, bottom = 24.dp)
                ) {
                    val letters = remember(letterIndexMap) { letterIndexMap.keys.toList() }
                    var lastScrubbedIndex by remember { mutableStateOf(-1) }
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(28.dp)
                            .pointerInput(letters) {
                                detectVerticalDragGestures(
                                    onDragEnd = { lastScrubbedIndex = -1 },
                                    onDragCancel = { lastScrubbedIndex = -1 }
                                ) { change, _ ->
                                    change.consume()
                                    val fraction = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 0.999f)
                                    val idx = (fraction * letters.size).toInt().coerceIn(0, letters.lastIndex)
                                    if (idx != lastScrubbedIndex) {
                                        lastScrubbedIndex = idx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val targetListIndex = letterIndexMap[letters[idx]] ?: return@detectVerticalDragGestures
                                        coroutineScope.launch {
                                            listState.scrollToItem(targetListIndex)
                                        }
                                    }
                                }
                            },
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        letters.forEach { letter ->
                            Text(
                                text = letter.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    color = secondaryTextColor
                                ),
                                modifier = Modifier.clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val target = letterIndexMap[letter] ?: return@clickable
                                    coroutineScope.launch { listState.scrollToItem(target) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Long-press app context menu sheet
    val selectedApp = contextApp
    if (selectedApp != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { contextApp = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val bmp = rememberDrawableBitmap(selectedApp.icon)
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = selectedApp.label,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(14.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedApp.label,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = selectedApp.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                ContextSheetAction(
                    icon = Icons.Outlined.PushPin,
                    label = if (selectedApp.isPinned) "Unpin from top" else "Pin to top",
                    testTag = "context_pin_button"
                ) {
                    onTogglePin(selectedApp)
                    contextApp = null
                }

                if (selectedApp.isPinned) {
                    ContextSheetAction(
                        icon = Icons.Outlined.ArrowUpward,
                        label = "Move pinned up",
                        testTag = "context_move_up_button"
                    ) {
                        onMovePinned(selectedApp.componentKey, -1)
                        contextApp = null
                    }
                    ContextSheetAction(
                        icon = Icons.Outlined.ArrowDownward,
                        label = "Move pinned down",
                        testTag = "context_move_down_button"
                    ) {
                        onMovePinned(selectedApp.componentKey, 1)
                        contextApp = null
                    }
                }

                ContextSheetAction(
                    icon = Icons.Outlined.VisibilityOff,
                    label = "Hide from drawer",
                    testTag = "context_hide_button"
                ) {
                    onToggleHide(selectedApp)
                    contextApp = null
                }

                ContextSheetAction(
                    icon = Icons.Outlined.Info,
                    label = "App info & settings",
                    testTag = "context_app_info_button"
                ) {
                    onAppInfo(selectedApp)
                    contextApp = null
                }

                ContextSheetAction(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Uninstall",
                    tint = MaterialTheme.colorScheme.error,
                    testTag = "context_uninstall_button"
                ) {
                    onUninstall(selectedApp)
                    contextApp = null
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(
    text: String,
    color: Color,
    appearance: AppearanceSettings
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = appearance.font.family,
            color = color,
            letterSpacing = 1.4.sp
        ),
        modifier = Modifier.padding(top = 18.dp, bottom = 6.dp)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppRow(
    app: AppEntry,
    appearance: AppearanceSettings,
    textColor: Color,
    showPinDot: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val verticalPad = (appearance.itemSpacingDp / 2f).coerceIn(4f, 18f).dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = verticalPad, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (appearance.showAppIcons) {
            val bitmap = rememberDrawableBitmap(app.icon)
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                )
            } else {
                Spacer(Modifier.size(28.dp))
            }
            Spacer(Modifier.width(14.dp))
        } else if (showPinDot) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(Modifier.width(12.dp))
        }

        Text(
            text = app.label,
            style = TextStyle(
                fontFamily = appearance.font.family,
                fontWeight = appearance.fontWeight.weight,
                fontSize = appearance.fontSizeSp.sp,
                color = textColor
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ContextSheetAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}

@Composable
fun rememberDrawableBitmap(drawable: Drawable?): ImageBitmap? {
    return remember(drawable) {
        try {
            drawable?.toBitmap(width = 96, height = 96)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}
