package app.tickle.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.tickle.R
import app.tickle.ui.icons.TickleIcons
import app.tickle.ui.theme.TickleTheme
import java.time.LocalTime

/** A 24-hour clock dial with icon-only cancel / confirm buttons. */
@Composable
fun TimePickerDialog(initial: Int?, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        TimePickerCard(initial, onPick, onDismiss)
    }
}

/** The content of [TimePickerDialog]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerCard(initial: Int?, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val colors = TickleTheme.colors
    val start = initial ?: (LocalTime.now().hour * 60)
    val state = rememberTimePickerState(initialHour = start / 60, initialMinute = start % 60, is24Hour = true)

    Surface(shape = RoundedCornerShape(28.dp), color = colors.card) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp),
        ) {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = colors.background,
                    selectorColor = colors.accent,
                    clockDialSelectedContentColor = colors.onAccent,
                    clockDialContentColor = colors.text,
                    containerColor = colors.card,
                    timeSelectorSelectedContainerColor = colors.accent.copy(alpha = 0.25f),
                    timeSelectorContainerColor = colors.background,
                    timeSelectorSelectedContentColor = colors.text,
                    timeSelectorContentColor = colors.text,
                ),
            )
            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(TickleIcons.Close, stringResource(R.string.cd_cancel), tint = colors.muted)
                }
                FilledIconButton(
                    onClick = { onPick(state.hour * 60 + state.minute) },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                ) {
                    Icon(TickleIcons.Check, stringResource(R.string.cd_save))
                }
            }
        }
    }
}
