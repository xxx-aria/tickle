package app.tickle.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.tickle.R
import app.tickle.ui.Swatch
import app.tickle.ui.formatTime
import app.tickle.ui.icons.TickleIcons
import app.tickle.ui.theme.Accent
import app.tickle.ui.theme.TickleTheme
import app.tickle.ui.theme.tickleColors
import kotlinx.coroutines.delay
import java.time.LocalDate

private val CardShape = RoundedCornerShape(24.dp)

/** Icon-only settings: light or dark, theme color, day reset hour, and backup to / from a file. */
@Composable
fun SettingsScreen(state: SettingsState, actions: SettingsActions, onBack: () -> Unit) {
    val colors = TickleTheme.colors
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(actions::exportTo)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(actions::importFrom)
    }

    Scaffold(containerColor = colors.background) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp)) {
                    Icon(TickleIcons.ChevronLeft, stringResource(R.string.cd_back), tint = colors.muted)
                }
                ThemeCard(dark = state.darkTheme, onChange = actions::setDarkTheme)
                AccentCard(dark = state.darkTheme, selected = state.accent, onSelect = actions::setAccent)
                ResetHourCard(hour = state.resetHour, onChange = actions::setResetHour)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BackupButton(TickleIcons.Export, stringResource(R.string.cd_export)) {
                        exportLauncher.launch("tickle-${LocalDate.now()}.json")
                    }
                    BackupButton(TickleIcons.Import, stringResource(R.string.cd_import)) {
                        importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
                    }
                }
            }
            FeedbackBubble(state.feedback, onShown = actions::clearFeedback, modifier = Modifier.align(Alignment.Center))
        }
    }

    if (state.pendingImport != null) {
        Dialog(onDismissRequest = actions::cancelImport) {
            ConfirmImportCard(onConfirm = actions::confirmImport, onCancel = actions::cancelImport)
        }
    }
}

@Composable
private fun SettingCard(content: @Composable RowScope.() -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(TickleTheme.colors.card)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        content = content,
    )
}

/** Sun — switch — moon. */
@Composable
private fun ThemeCard(dark: Boolean, onChange: (Boolean) -> Unit) {
    val colors = TickleTheme.colors
    val sun by animateColorAsState(if (dark) colors.muted else colors.nowText, label = "sun")
    val moon by animateColorAsState(if (dark) colors.accent else colors.muted, label = "moon")
    val label = stringResource(R.string.cd_dark_theme)
    SettingCard {
        Spacer(Modifier.weight(1f))
        Icon(TickleIcons.Sun, null, tint = sun)
        Spacer(Modifier.width(20.dp))
        Switch(
            checked = dark,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.card,
                uncheckedTrackColor = colors.ring,
                uncheckedBorderColor = colors.ring,
            ),
            modifier = Modifier.semantics { contentDescription = label },
        )
        Spacer(Modifier.width(20.dp))
        Icon(TickleIcons.Moon, null, tint = moon)
        Spacer(Modifier.weight(1f))
    }
}

/** A row of theme colors. */
@Composable
private fun AccentCard(dark: Boolean, selected: Accent, onSelect: (Accent) -> Unit) {
    val names = stringArrayResource(R.array.cd_accents)
    SettingCard {
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            Accent.entries.forEach { accent ->
                Swatch(
                    color = tickleColors(dark, accent).accent,
                    selected = accent == selected,
                    label = names[accent.ordinal],
                    onClick = { onSelect(accent) },
                )
            }
        }
    }
}

/** Sunrise icon with an hour stepper; wraps around midnight. */
@Composable
private fun ResetHourCard(hour: Int, onChange: (Int) -> Unit) {
    val colors = TickleTheme.colors
    val label = stringResource(R.string.cd_reset_hour)
    SettingCard {
        Icon(TickleIcons.Sunrise, null, tint = colors.accent)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = { onChange(hour - 1) }) {
            Icon(TickleIcons.ChevronLeft, stringResource(R.string.cd_earlier), tint = colors.muted)
        }
        Text(
            text = formatTime(hour * 60),
            style = MaterialTheme.typography.titleLarge,
            color = colors.text,
            modifier = Modifier.semantics { contentDescription = "$label ${formatTime(hour * 60)}" },
        )
        IconButton(onClick = { onChange(hour + 1) }) {
            Icon(TickleIcons.ChevronRight, stringResource(R.string.cd_later), tint = colors.muted)
        }
    }
}

@Composable
private fun RowScope.BackupButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colors = TickleTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .weight(1f)
            .height(76.dp)
            .clip(CardShape)
            .background(colors.card)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
    ) {
        Icon(icon, label, tint = colors.accent, modifier = Modifier.size(28.dp))
    }
}

/** Pops a tick (or a cross) for a moment after export or import. */
@Composable
private fun FeedbackBubble(feedback: Feedback?, onShown: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TickleTheme.colors
    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(1_400)
            onShown()
        }
    }
    AnimatedVisibility(
        visible = feedback != null,
        enter = scaleIn(spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
        exit = scaleOut() + fadeOut(),
        modifier = modifier,
    ) {
        val ok = feedback != Feedback.Failure
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
                .background(if (ok) colors.accent else colors.danger, CircleShape),
        ) {
            Icon(
                imageVector = if (ok) TickleIcons.Check else TickleIcons.Close,
                contentDescription = stringResource(if (ok) R.string.cd_success else R.string.cd_failure),
                tint = colors.onAccent,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}

/** "Replace all data?" with icon-only cancel / confirm. */
@Composable
fun ConfirmImportCard(onConfirm: () -> Unit, onCancel: () -> Unit) {
    val colors = TickleTheme.colors
    Surface(shape = RoundedCornerShape(28.dp), color = colors.card) {
        Column(Modifier.padding(start = 24.dp, end = 16.dp, top = 24.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(TickleIcons.Import, null, tint = colors.accent)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.import_confirm),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onCancel) {
                    Icon(TickleIcons.Close, stringResource(R.string.cd_cancel), tint = colors.muted)
                }
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = onConfirm,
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
