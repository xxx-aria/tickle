package app.tickle.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.tickle.R
import app.tickle.data.ItemDraft
import app.tickle.ui.Swatch
import app.tickle.ui.formatTime
import app.tickle.ui.icons.TickleIcons
import app.tickle.ui.theme.TagColors
import app.tickle.ui.theme.TickleTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Bottom sheet for creating or editing an item: title, optional time and color tag.
 * [onDelete] is null when creating. [canRepeat] is off when planning one particular day.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemSheet(
    initial: ItemDraft?,
    onSave: (ItemDraft) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
    canRepeat: Boolean = true,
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
            canRepeat = canRepeat,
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
    canRepeat: Boolean = true,
) {
    val colors = TickleTheme.colors
    val focus = remember { FocusRequester() }
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var time by rememberSaveable { mutableStateOf(initial?.time) }
    var color by rememberSaveable { mutableStateOf(initial?.color) }
    var repeats by rememberSaveable { mutableStateOf(initial?.repeats ?: canRepeat) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }

    fun save() {
        if (title.isNotBlank()) onSave(ItemDraft(title, time, color, repeats))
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
        Spacer(Modifier.height(12.dp))
        if (canRepeat) {
            RepeatSwitch(repeats = repeats, onChange = { repeats = it }, modifier = Modifier.padding(start = 10.dp))
            Spacer(Modifier.height(8.dp))
        }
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

/** Sparkle (just today) — switch — loop (every day). */
@Composable
private fun RepeatSwitch(repeats: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colors = TickleTheme.colors
    val once by animateColorAsState(if (repeats) colors.muted else colors.accent, label = "once")
    val daily by animateColorAsState(if (repeats) colors.accent else colors.muted, label = "daily")
    val label = stringResource(R.string.cd_every_day)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Icon(TickleIcons.Sparkle, null, tint = once)
        Spacer(Modifier.width(14.dp))
        Switch(
            checked = repeats,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.accent,
                uncheckedTrackColor = colors.ring,
                uncheckedBorderColor = colors.ring,
            ),
            modifier = Modifier.semantics { contentDescription = label },
        )
        Spacer(Modifier.width(14.dp))
        Icon(TickleIcons.Repeat, null, tint = daily)
    }
}

@Composable
private fun ColorRow(selected: Int?, onSelect: (Int?) -> Unit, modifier: Modifier = Modifier) {
    val noColor = stringResource(R.string.cd_no_color)
    val colorLabel = stringResource(R.string.cd_color)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier) {
        Swatch(color = null, selected = selected == null, label = noColor) { onSelect(null) }
        TagColors.forEachIndexed { index, c ->
            Swatch(color = c, selected = selected == index, label = "$colorLabel ${index + 1}") { onSelect(index) }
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
