package app.tickle.ui.today

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.tickle.R
import app.tickle.data.DayEntry
import app.tickle.ui.icons.TickleIcons
import app.tickle.ui.theme.TickleTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DateFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("uk"))

@Composable
fun TodayScreen(
    state: TodayState,
    onToggle: (DayEntry) -> Unit,
    onAdd: (String) -> Unit,
) {
    val colors = TickleTheme.colors
    var adding by rememberSaveable { mutableStateOf(false) }
    var scrollToEnd by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(state.entries.size) {
        if (scrollToEnd && state.entries.isNotEmpty()) {
            listState.animateScrollToItem(state.entries.lastIndex)
            scrollToEnd = false
        }
    }

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { adding = true },
                shape = CircleShape,
                containerColor = colors.accent,
                contentColor = colors.onAccent,
                elevation = FloatingActionButtonDefaults.elevation(2.dp, 2.dp, 2.dp, 2.dp),
            ) {
                Icon(TickleIcons.Plus, contentDescription = stringResource(R.string.cd_add))
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            state.date?.let { DateHeader(it) }
            when {
                !state.loaded -> Unit
                state.entries.isEmpty() -> EmptyState(Modifier.weight(1f).fillMaxSize())
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(state.entries, key = { it.itemId }) { entry ->
                        ItemRow(
                            entry = entry,
                            onToggle = { onToggle(entry) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }

    if (adding) {
        ItemSheet(
            onSave = { onAdd(it); scrollToEnd = true },
            onDismiss = { adding = false },
        )
    }
}

@Composable
private fun DateHeader(date: LocalDate) {
    Text(
        text = date.format(DateFormat),
        style = MaterialTheme.typography.titleMedium,
        color = TickleTheme.colors.muted,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp),
    )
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
