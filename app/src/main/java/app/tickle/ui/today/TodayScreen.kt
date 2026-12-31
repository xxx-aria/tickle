package app.tickle.ui.today

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.tickle.R
import app.tickle.data.DayEntry
import app.tickle.data.ItemDraft
import app.tickle.time.DayClock
import app.tickle.time.Highlight
import app.tickle.ui.formatFullDate
import app.tickle.ui.icons.TickleIcons
import app.tickle.ui.theme.TickleTheme
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.time.LocalDate

/** Sheet target meaning "new item" rather than an existing item id. */
private const val NEW_ITEM = 0L

@Composable
fun TodayScreen(
    state: TodayState,
    actions: TodayActions,
    onOpenHistory: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val colors = TickleTheme.colors
    val haptic = LocalHapticFeedback.current
    var editing by rememberSaveable { mutableStateOf(false) }
    var sheetFor by rememberSaveable { mutableStateOf<Long?>(null) }
    var noteFor by rememberSaveable { mutableStateOf<Long?>(null) }
    var scrollToEnd by remember { mutableStateOf(false) }

    // Local copy so drag and drop feels instant; synced from the database when not dragging.
    var list by remember { mutableStateOf(state.entries) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(state.entries) { if (!dragging) list = state.entries }

    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        list = list.toMutableList().apply { add(to.index, removeAt(from.index)) }
        haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    }

    LaunchedEffect(list.size) {
        if (scrollToEnd && list.isNotEmpty()) {
            listState.animateScrollToItem(list.lastIndex)
            scrollToEnd = false
        }
    }

    BackHandler(enabled = editing) { editing = false }

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            AnimatedVisibility(
                visible = state.loaded && (editing || list.isEmpty()),
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                FloatingActionButton(
                    onClick = { sheetFor = NEW_ITEM },
                    shape = CircleShape,
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                    elevation = FloatingActionButtonDefaults.elevation(2.dp, 2.dp, 2.dp, 2.dp),
                ) {
                    Icon(TickleIcons.Plus, contentDescription = stringResource(R.string.cd_add))
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Header(
                date = state.date,
                editing = editing,
                canEdit = list.isNotEmpty() || editing,
                onToggleEditing = { editing = !editing },
                onOpenHistory = onOpenHistory,
                onOpenSettings = onOpenSettings,
            )
            when {
                !state.loaded -> Unit
                list.isEmpty() -> EmptyState(Modifier.weight(1f).fillMaxSize())
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(list, key = { it.itemId }) { entry ->
                        ReorderableItem(reorderState, key = entry.itemId, enabled = editing) { isDragging ->
                            val lift by animateDpAsState(if (isDragging) 8.dp else 0.dp, label = "lift")
                            val onDragStart = { _: Offset ->
                                dragging = true
                                haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                            }
                            val onDragStop = {
                                dragging = false
                                haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                actions.reorder(list.map { it.itemId })
                            }
                            ItemRow(
                                entry = entry,
                                editing = editing,
                                oneTime = entry.itemId in state.oneTimeIds,
                                highlight = state.now
                                    ?.takeUnless { editing }
                                    ?.let { DayClock.highlight(entry.time, entry.done, it, state.resetHour) }
                                    ?: Highlight.None,
                                onToggle = { actions.toggle(entry) },
                                onNote = { noteFor = entry.itemId },
                                onEdit = { sheetFor = entry.itemId },
                                modifier = Modifier
                                    .shadow(lift, RowShape)
                                    .longPressDraggableHandle(
                                        enabled = editing,
                                        onDragStarted = onDragStart,
                                        onDragStopped = onDragStop,
                                    ),
                                dragHandle = Modifier.draggableHandle(
                                    enabled = editing,
                                    onDragStarted = onDragStart,
                                    onDragStopped = onDragStop,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    sheetFor?.let { target ->
        val editingEntry = list.firstOrNull { it.itemId == target }
        ItemSheet(
            initial = editingEntry?.let {
                ItemDraft(it.title, it.time, it.color, repeats = it.itemId !in state.oneTimeIds)
            },
            onSave = { draft ->
                if (editingEntry == null) {
                    actions.add(draft)
                    scrollToEnd = true
                } else {
                    actions.update(editingEntry.itemId, draft)
                }
            },
            onDelete = editingEntry?.let { { actions.delete(it.itemId) } },
            onDismiss = { sheetFor = null },
        )
    }

    noteFor?.let { target ->
        val entry = list.firstOrNull { it.itemId == target } ?: return@let
        NoteSheet(
            title = entry.title,
            initial = entry.note,
            onSave = { actions.setNote(entry, it) },
            onDismiss = { noteFor = null },
        )
    }
}

@Composable
private fun Header(
    date: LocalDate?,
    editing: Boolean,
    canEdit: Boolean,
    onToggleEditing: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = TickleTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
    ) {
        Text(
            text = date?.let(::formatFullDate).orEmpty(),
            style = MaterialTheme.typography.titleMedium,
            color = colors.muted,
            modifier = Modifier.weight(1f),
        )
        AnimatedVisibility(visible = date != null && !editing, enter = fadeIn(), exit = fadeOut()) {
            IconButton(onClick = onOpenHistory) {
                Icon(TickleIcons.Calendar, stringResource(R.string.cd_history), tint = colors.muted)
            }
        }
        // Settings are tucked away in edit mode.
        AnimatedVisibility(visible = editing, enter = fadeIn(), exit = fadeOut()) {
            IconButton(onClick = onOpenSettings) {
                Icon(TickleIcons.Sliders, stringResource(R.string.cd_settings), tint = colors.muted)
            }
        }
        if (canEdit) {
            IconButton(onClick = onToggleEditing) {
                Crossfade(editing, label = "edit") { on ->
                    if (on) {
                        Icon(TickleIcons.Check, stringResource(R.string.cd_finish), tint = colors.accent)
                    } else {
                        Icon(TickleIcons.Pencil, stringResource(R.string.cd_edit), tint = colors.muted)
                    }
                }
            }
        } else {
            Box(Modifier.size(48.dp))
        }
    }
}

/** A gently bobbing sprout instead of an "empty list" message. */
@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    val bob by rememberInfiniteTransition(label = "bob").animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "bob",
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Icon(
            imageVector = TickleIcons.Sprout,
            contentDescription = null,
            tint = TickleTheme.colors.accent.copy(alpha = 0.6f),
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer { translationY = bob * density },
        )
    }
}
