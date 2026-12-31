package app.tickle.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.tickle.R
import app.tickle.data.ItemDraft
import app.tickle.ui.formatTime
import app.tickle.ui.icons.TickleIcons
import app.tickle.ui.theme.TagColors
import app.tickle.ui.theme.TickleTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Bottom sheet for creating or editing an item: title, optional time and color tag.
 * [onDelete] is null when creating.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemSheet(
    initial: ItemDraft?,
    onSave: (ItemDraft) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()

    fun close(action: () -> Unit) {
        action()
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TickleTheme.colors.card,
    ) {
        ItemForm(
            initial = initial,
            onSave = { draft -> close { onSave(draft) } },
            onDelete = onDelete?.let { delete -> { close(delete) } },
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

/** The content of [ItemSheet]. */
@Composable
fun ItemForm(
    initial: ItemDraft?,
    onSave: (ItemDraft) -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = TickleTheme.colors
    val focus = remember { FocusRequester() }
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var time by rememberSaveable { mutableStateOf(initial?.time) }
    var color by rememberSaveable { mutableStateOf(initial?.color) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }

    fun save() {
        if (title.isNotBlank()) onSave(ItemDraft(title, time, color))
    }

    Column(modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
        TextField(
            value = title,
            onValueChange = { title = it },
            placeholder = { Text(stringResource(R.string.item_title_hint)) },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { save() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = colors.accent,
                focusedPlaceholderColor = colors.muted,
                unfocusedPlaceholderColor = colors.muted,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus),
        )
        Spacer(Modifier.height(8.dp))
        ColorRow(selected = color, onSelect = { color = it }, modifier = Modifier.padding(start = 4.dp))
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TimeChip(time = time, onPick = { pickingTime = true }, onClear = { time = null })
            Spacer(Modifier.weight(1f))
            if (onDelete != null) {
                DeleteButton(onDelete = onDelete)
                Spacer(Modifier.width(8.dp))
            }
            FilledIconButton(
                onClick = ::save,
                enabled = title.isNotBlank(),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                    disabledContainerColor = colors.ring,
                    disabledContentColor = colors.card,
                ),
            ) {
                Icon(TickleIcons.Check, contentDescription = stringResource(R.string.cd_save))
            }
        }
    }

    if (pickingTime) {
        TimePickerDialog(
            initial = time,
            onPick = { time = it; pickingTime = false },
            onDismiss = { pickingTime = false },
        )
    }

    if (initial == null) {
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}

@Composable
private fun ColorRow(selected: Int?, onSelect: (Int?) -> Unit, modifier: Modifier = Modifier) {
    val noColor = stringResource(R.string.cd_no_color)
    val colorLabel = stringResource(R.string.cd_color)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier) {
        ColorDot(color = null, selected = selected == null, label = noColor) { onSelect(null) }
        TagColors.forEachIndexed { index, c ->
            ColorDot(color = c, selected = selected == index, label = "$colorLabel ${index + 1}") { onSelect(index) }
        }
    }
}

/** A round swatch; null draws the "no color" swatch, a ring with a little slash. */
@Composable
private fun ColorDot(color: Color?, selected: Boolean, label: String, onClick: () -> Unit) {
    val colors = TickleTheme.colors
    // A 0.dp border still draws a hairline, so fade the color instead of the width.
    val outline by animateColorAsState(
        if (selected) colors.text.copy(alpha = 0.55f) else Color.Transparent,
        label = "outline",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                this.selected = selected
                contentDescription = label
            }
            .border(2.dp, outline, CircleShape)
            .padding(5.dp),
    ) {
        if (color != null) {
            Box(Modifier.size(26.dp).background(color, CircleShape))
        } else {
            Box(
                Modifier
                    .size(24.dp)
                    .border(1.5.dp, colors.ring, CircleShape)
                    .drawBehind {
                        drawLine(
                            color = colors.ring,
                            start = Offset(size.width * 0.28f, size.height * 0.72f),
                            end = Offset(size.width * 0.72f, size.height * 0.28f),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    },
            )
        }
    }
}

/** A clock button, or once a time is set, a soft pill with the time and a small clear cross. */
@Composable
private fun TimeChip(time: Int?, onPick: () -> Unit, onClear: () -> Unit) {
    val colors = TickleTheme.colors
    if (time == null) {
        IconButton(onClick = onPick) {
            Icon(TickleIcons.Clock, stringResource(R.string.cd_time), tint = colors.muted)
        }
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.background)
            .clickable(onClick = onPick)
            .padding(start = 12.dp, end = 4.dp),
    ) {
        Icon(TickleIcons.Clock, null, tint = colors.accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(formatTime(time), style = MaterialTheme.typography.titleSmall, color = colors.text)
        IconButton(onClick = onClear, modifier = Modifier.size(36.dp)) {
            Icon(
                TickleIcons.Close,
                stringResource(R.string.cd_clear_time),
                tint = colors.muted,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** Needs two taps: the first turns it red with a little wiggle, the second deletes. */
@Composable
private fun DeleteButton(onDelete: () -> Unit) {
    val colors = TickleTheme.colors
    val haptic = LocalHapticFeedback.current
    var armed by remember { mutableStateOf(false) }
    val wiggle = remember { Animatable(0f) }
    val container by animateColorAsState(if (armed) colors.danger else Color.Transparent, label = "bg")
    val content by animateColorAsState(if (armed) colors.onAccent else colors.muted, label = "fg")

    LaunchedEffect(armed) {
        if (!armed) return@LaunchedEffect
        wiggle.animateTo(0f, keyframes {
            durationMillis = 420
            -14f at 60
            12f at 160
            -8f at 260
            4f at 340
        })
        delay(2_500)
        armed = false
    }

    IconButton(
        onClick = {
            if (armed) {
                onDelete()
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                armed = true
            }
        },
        colors = IconButtonDefaults.iconButtonColors(containerColor = container, contentColor = content),
    ) {
        Icon(TickleIcons.Trash, stringResource(R.string.cd_delete), modifier = Modifier.rotate(wiggle.value))
    }
}
