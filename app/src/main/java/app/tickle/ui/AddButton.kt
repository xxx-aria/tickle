package app.tickle.ui

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.tickle.R
import app.tickle.ui.icons.TickleIcons
import app.tickle.ui.theme.TickleTheme

/** The round floating plus. */
@Composable
fun AddButton(onClick: () -> Unit) {
    val colors = TickleTheme.colors
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = colors.accent,
        contentColor = colors.onAccent,
        elevation = FloatingActionButtonDefaults.elevation(2.dp, 2.dp, 2.dp, 2.dp),
    ) {
        Icon(TickleIcons.Plus, contentDescription = stringResource(R.string.cd_add))
    }
}
