package app.orchard.tv.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatePriority
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.launch
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import app.orchard.tv.apps.AppEntry
import app.orchard.tv.ui.components.dismissOnTap
import app.orchard.tv.ui.theme.Motion
import app.orchard.tv.ui.theme.Type

/**
 * An open folder, as on tvOS: its name over its apps, at Home's tile size, on Home blurred and
 * dimmed. Apps open from here as from Home; holding one gives its menu, which comes back here.
 * Back closes the folder, and focus returns to its tile.
 */
@Composable
fun FolderView(
    name: String?,
    apps: List<AppEntry>,
    /** Open; the folder may still be on screen under its app's menu without taking keys. */
    visible: Boolean,
    enabled: Boolean,
    /** The app being moved inside this folder, which follows the remote; null when none is. */
    movingKey: String? = null,
    tileW: Dp,
    tileH: Dp,
    gap: Dp,
    columns: Int,
    onLaunch: (AppEntry, Rect?) -> Unit,
    onLongPress: (AppEntry, Rect?) -> Unit,
    /** Tablet drag reorder inside the folder: (dragged key, key on the target slot). */
    onMove: (String, String) -> Unit = { _, _ -> },
    /** Leave the move mode the app's menu put us in, once the finger lets go. */
    onEndMove: () -> Unit = {},
    /** Arrange mode uses the same draft/commit/cancel state machine as Home. */
    arranging: Boolean = false,
    onArrangeDone: () -> Unit = {},
    onArrangeCancel: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val shownName = rememberLatest(name) ?: return
    val shownApps = rememberLatest(apps.takeIf { it.isNotEmpty() }) ?: return
    val requesters = remember { HashMap<String, FocusRequester>() }
    fun requester(key: String) = requesters.getOrPut(key) { FocusRequester() }
    var focusedKey by remember(shownName) { mutableStateOf<String?>(null) }
    // The app whose menu is open: a closing menu hands focus to whatever lies under it first.
    var menuKey by remember(shownName) { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    // Where each row and the folder's window are, to scroll a focused row into sight.
    val rows = remember { HashMap<Int, LayoutCoordinates>() }
    var window by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val ringRoom = with(LocalDensity.current) { 20.dp.toPx() }
    // Tablet: drag reorder inside the folder, entered from "Move" in the tile's menu. The list
    // is only reordered on release, so a tile never changes parent Row mid-gesture (which would
    // restart its pointer input and make it jump away from the finger).
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragFrom by remember { mutableStateOf(0) }
    var dragTarget by remember { mutableStateOf(0) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }
    val pitchX = with(LocalDensity.current) { (tileW + gap).toPx() }
    val pitchY = with(LocalDensity.current) { (tileH + 50.dp).toPx() }
    fun targetAt() {
        if (shownApps.isEmpty()) return
        val col = (dragDelta.x / pitchX).roundToInt()
        val row = (dragDelta.y / pitchY).roundToInt()
        dragTarget = (dragFrom + row * columns + col).coerceIn(0, shownApps.lastIndex)
    }
    /**
     * Scrolls the row whole into sight: with the room under it (its zoom, ring and name, which lie
     * outside the tile's box), and a little over it for the ring. Focus alone scrolled only the
     * tile's own box in, and in a folder of four rows the last one stayed cut by the screen's edge
     * (issue #1748). Above the focus's own scroll in priority, so that one cannot cut it short.
     */
    fun showRow(r: Int) {
        val w = window?.takeIf { it.isAttached } ?: return
        val row = rows[r]?.takeIf { it.isAttached } ?: return
        val box = w.localBoundingBoxOf(row, clipBounds = false)
        val needed = when {
            // The first row with the folder's name over it, as it opened.
            r == 0 && scroll.value > 0 -> -scroll.value.toFloat()
            box.top - ringRoom < 0f -> box.top - ringRoom
            box.bottom > w.size.height -> box.bottom - w.size.height
            else -> return
        }
        scope.launch {
            scroll.scroll(MutatePriority.UserInput) {
                var done = 0f
                animate(0f, needed, animationSpec = spring(dampingRatio = 1f, stiffness = 280f)) { v, _ -> done += scrollBy(v - done) }
            }
        }
    }
    BackHandler(enabled = visible && enabled) {
        if (arranging) onArrangeCancel() else onDismiss()
    }
    // On opening, the first app; back from a menu, the app it was for, or its neighbour if it left.
    LaunchedEffect(visible, enabled, shownApps) {
        if (!visible || !enabled) return@LaunchedEffect
        withFrameNanos { }
        val wanted = menuKey ?: focusedKey
        menuKey = null
        val key = wanted?.takeIf { k -> shownApps.any { it.key == k } } ?: shownApps.first().key
        runCatching { requester(key).requestFocus() }
    }
    // While moving, focus follows the app to its new slot (Home takes the keys, as on Home).
    LaunchedEffect(movingKey, shownApps) {
        val key = movingKey?.takeIf { k -> shownApps.any { it.key == k } } ?: return@LaunchedEffect
        withFrameNanos { }
        runCatching { requester(key).requestFocus() }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200, easing = Motion.EaseOut)) + scaleIn(tween(300, easing = Motion.Drawer), initialScale = 0.94f),
        exit = fadeOut(tween(150, easing = Motion.EaseOut)) + scaleOut(tween(150, easing = Motion.EaseOut), targetScale = 0.97f),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(Modifier.fillMaxSize().dismissOnTap(onDismiss).background(Color.Black.copy(alpha = 0.45f))) {
            // The same Done/Cancel bar as Home: a folder is arranged with the same state machine.
            ArrangeBar(
                visible = arranging,
                onDone = onArrangeDone,
                onCancel = onArrangeCancel,
                modifier = Modifier.zIndex(12f),
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .onPlaced { window = it }
                    .verticalScroll(scroll)
                    // Room around the grid for a focused tile's zoom and its name.
                    .padding(start = 56.dp, end = 56.dp, top = 56.dp, bottom = 48.dp),
            ) {
                BasicText(
                    shownName, style = Type.LargeTitle, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 36.dp),
                )
                shownApps.chunked(columns).forEachIndexed { r, row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        modifier = Modifier.onPlaced { rows[r] = it }.padding(bottom = 50.dp),
                    ) {
                    row.forEachIndexed { c, app ->
                        val index = r * columns + c
                        // Where the tile is drawn between letting go and its new place in the
                        // list: it lands from under the finger with a spring, as on Home.
                        val drop = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
                        AppTile(
                                app = app,
                                width = tileW,
                                height = tileH,
                                focusRequester = requester(app.key),
                                enabled = enabled,
                                moving = if (arranging) app.key == dragKey else app.key == movingKey || app.key == dragKey,
                                arrangeMode = arranging,
                                onFocused = {
                                    focusedKey = app.key
                                    showRow(r)
                                },
                                // A folder tile opens with a single tap; in move mode a tap on
                                // the tile itself leaves that mode instead. In arrange mode a
                                // tap must not open anything: the finger is rearranging.
                                onClick = { bounds ->
                                    if (arranging) Unit
                                    else if (movingKey == null) onLaunch(app, bounds)
                                    else if (movingKey == app.key) onEndMove()
                                },
                                onLongPress = { bounds -> if (!arranging && movingKey == null) { menuKey = app.key; onLongPress(app, bounds) } },
                                dragEnabled = enabled && (arranging || movingKey == app.key),
                                onDragStart = {
                                    dragKey = app.key
                                    dragFrom = index
                                    dragTarget = index
                                    dragDelta = Offset.Zero
                                    scope.launch { drop.snapTo(Offset.Zero) }
                                },
                                onDrag = { amount ->
                                    dragDelta += amount
                                    targetAt()
                                },
                                onDragEnd = { moved ->
                                    // Read before the move: the list reorders under the finger.
                                    val fromDelta = dragDelta
                                    val toDelta = Offset(
                                        ((dragTarget % columns) - (dragFrom % columns)) * pitchX,
                                        ((dragTarget / columns) - (dragFrom / columns)) * pitchY,
                                    )
                                    if (moved && dragTarget != dragFrom && shownApps.isNotEmpty()) {
                                        val to = shownApps.getOrNull(dragTarget)
                                        if (to != null) onMove(app.key, to.key)
                                    }
                                    dragKey = null
                                    dragDelta = Offset.Zero
                                    if (moved && fromDelta != toDelta) {
                                        scope.launch {
                                            drop.snapTo(fromDelta - toDelta)
                                            drop.animateTo(Offset.Zero, spring(dampingRatio = 0.85f, stiffness = 380f))
                                        }
                                    }
                                    // A normal release stays in arrange mode; an interrupted
                                    // gesture throws the whole draft away, as on Home.
                                    if (arranging) { if (!moved) onArrangeCancel() }
                                    else onEndMove()
                                },
                                modifier = if (app.key == dragKey) Modifier
                                    .offset { IntOffset(dragDelta.x.roundToInt(), dragDelta.y.roundToInt()) }
                                    .zIndex(10f)
                                else Modifier.offset { IntOffset(drop.value.x.roundToInt(), drop.value.y.roundToInt()) },
                            )
                        }
                    }
                }
            }
        }
    }
}
