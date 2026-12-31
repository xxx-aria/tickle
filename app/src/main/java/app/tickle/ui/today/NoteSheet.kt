package app.tickle.ui.today

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.tickle.R
import app.tickle.ui.icons.TickleIcons
import app.tickle.ui.theme.TickleTheme
import kotlinx.coroutines.launch

/** Bottom sheet for today's short note on an item, e.g. "did 120". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteSheet(title: String, initial: String?, onSave: (String?) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TickleTheme.colors.card,
    ) {
        NoteForm(
            title = title,
            initial = initial,
            onSave = { note ->
                onSave(note)
                scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
            },
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

/** The content of [NoteSheet]: the item's title as context, then the note field. */
@Composable
fun NoteForm(title: String, initial: String?, onSave: (String?) -> Unit, modifier: Modifier = Modifier) {
    val colors = TickleTheme.colors
    val focus = remember { FocusRequester() }
    var note by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        val text = initial.orEmpty()
        mutableStateOf(TextFieldValue(text, selection = TextRange(text.length)))
    }

    Column(modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text(stringResource(R.string.note_hint)) },
                maxLines = 3,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onSave(note.text) }),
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
                    .weight(1f)
                    .focusRequester(focus),
            )
            FilledIconButton(
                onClick = { onSave(note.text) },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
            ) {
                Icon(TickleIcons.Check, contentDescription = stringResource(R.string.cd_save))
            }
        }
    }

    LaunchedEffect(Unit) { focus.requestFocus() }
}
