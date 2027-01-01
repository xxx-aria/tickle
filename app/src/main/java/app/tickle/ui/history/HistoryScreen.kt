package app.tickle.ui.history

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.tickle.R
import app.tickle.data.DayEntry
import app.tickle.data.DaySummary
import app.tickle.data.Item
import app.tickle.data.ItemDraft
import app.tickle.ui.AddButton
import app.tickle.ui.formatFullDate
import app.tickle.ui.formatMonth
import app.tickle.ui.formatTime
import app.tickle.ui.icons.TickleIcons
import app.tickle.ui.theme.TickleTheme
import app.tickle.ui.theme.tagColor
import app.tickle.ui.today.ItemSheet
import java.time.LocalDate
import java.time.YearMonth

private val CardShape = RoundedCornerShape(24.dp)

/** Sheet target meaning "new item" rather than an existing item id. */
private const val NEW_ITEM = 0L

/**
 * A month calendar and, below it, the selected day: what happened if it is today or earlier, or
 * the plan if it is still to come. Plans list the everyday items too, and one-time items can be
 * added, edited and removed ahead of time.
 */
@Composable
fun HistoryScreen(state: HistoryState, actions: HistoryActions, onBack: () -> Unit) {
    val colors = TickleTheme.colors
    var sheetFor by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            AnimatedVisibility(
                visible = state.planning,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                AddButton(onClick = { sheetFor = NEW_ITEM })
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 96.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp)) {
                Icon(TickleIcons.ChevronLeft, stringResource(R.string.cd_back), tint = colors.muted)
            }
            Calendar(state, actions)
            Spacer(Modifier.height(20.dp))
            Text(
                text = formatFullDate(state.selected),
                style = MaterialTheme.typography.titleMedium,
                color = colors.muted,
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
            )
            if (state.entries.isNotEmpty() || state.plan.isNotEmpty()) {
                Column(
                    Modifier
                        .clip(CardShape)
                        .background(colors.card)
                        .padding(vertical = 6.dp),
                ) {
                    state.entries.forEach { HistoryRow(it) }
                    state.plan.forEach { item -> PlanRow(item, onEdit = { sheetFor = item.id }) }
                }
            }
        }
    }

    sheetFor?.let { target ->
        val item = state.plan.firstOrNull { it.id == target }
        ItemSheet(
            initial = item?.let { ItemDraft(it.title, it.time, it.color, repeats = false) },
            onSave = { draft ->
                if (item == null) actions.addPlanned(draft) else actions.updatePlanned(item.id, draft)
            },
            onDelete = item?.let { { actions.deletePlanned(it.id) } },
            onDismiss = { sheetFor = null },
            canRepeat = false,
        )
    }
}

@Composable
private fun Calendar(state: HistoryState, actions: HistoryActions) {
    val colors = TickleTheme.colors
    Column(
        Modifier
            .clip(CardShape)
            .background(colors.card)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { actions.showMonth(state.month.minusMonths(1)) }) {
                Icon(TickleIcons.ChevronLeft, stringResource(R.string.cd_prev_month), tint = colors.muted)
            }
            Text(
                text = formatMonth(state.month),
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { actions.showMonth(state.month.plusMonths(1)) }) {
                Icon(TickleIcons.ChevronRight, stringResource(R.string.cd_next_month), tint = colors.muted)
            }
        }
        Row(Modifier.padding(top = 4.dp, bottom = 4.dp)) {
            stringArrayResource(R.array.weekdays_short).forEach { day ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        AnimatedContent(
            targetState = state.month,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally { it * dir / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it * dir / 4 } + fadeOut())
            },
            label = "month",
        ) { month ->
            MonthGrid(month, state, actions)
        }
    }
}

@Composable
private fun MonthGrid(month: YearMonth, state: HistoryState, actions: HistoryActions) {
    val leadingBlanks = month.atDay(1).dayOfWeek.value - 1
    val days = List(leadingBlanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    Column {
        days.chunked(7).forEach { week ->
            Row {
                week.forEach { date ->
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                summary = state.summaries[date],
                                isToday = date == state.today,
                                isSelected = date == state.selected,
                                isFuture = date.isAfter(state.today),
                                hasPlans = date in state.plannedDates,
                                onClick = { actions.select(date) },
                            )
                        }
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * A day number in a circle: filled pink when everything was done, a pink tint that deepens
 * with progress when some was, plain otherwise. Coming days are muted, with a little dot when
 * something is planned just for them.
 */
@Composable
private fun DayCell(
    date: LocalDate,
    summary: DaySummary?,
    isToday: Boolean,
    isSelected: Boolean,
    isFuture: Boolean,
    hasPlans: Boolean,
    onClick: () -> Unit,
) {
    val colors = TickleTheme.colors
    val fraction = summary?.takeIf { it.total > 0 }?.let { it.done.toFloat() / it.total } ?: 0f
    val fill = when {
        summary?.complete == true -> colors.accent
        fraction > 0f -> colors.accent.copy(alpha = 0.15f + 0.3f * fraction)
        else -> Color.Transparent
    }
    val textColor = when {
        summary?.complete == true -> colors.onAccent
        isFuture -> colors.muted
        else -> colors.text
    }
    val outline by animateColorAsState(
        when {
            isSelected -> colors.text.copy(alpha = 0.6f)
            isToday -> colors.accent
            else -> Color.Transparent
        },
        label = "outline",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(3.dp)
            .fillMaxSize()
            .clip(CircleShape)
            .border(2.dp, outline, CircleShape)
            .padding(3.dp)
            .background(fill, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                selected = isSelected
                contentDescription = formatFullDate(date)
            },
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday) FontWeight.Bold else null,
            color = textColor,
        )
        if (hasPlans) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
                    .size(5.dp)
                    .background(colors.accent, CircleShape),
            )
        }
    }
}

/**
 * An item on a coming day. Loop: an everyday item, shown for the whole picture and edited from
 * the main list. Sparkle: planned for this day only; tap to edit.
 */
@Composable
private fun PlanRow(item: Item, onEdit: () -> Unit) {
    val colors = TickleTheme.colors
    val everyDay = item.onlyDate == null
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (everyDay) Modifier else Modifier.clickable(role = Role.Button, onClick = onEdit))
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Icon(
            imageVector = if (everyDay) TickleIcons.Repeat else TickleIcons.Sparkle,
            contentDescription = stringResource(if (everyDay) R.string.cd_every_day else R.string.cd_just_today),
            tint = if (everyDay) colors.muted else colors.accent,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        tagColor(item.color)?.let { tag ->
            Box(Modifier.size(8.dp).background(tag, CircleShape))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.text,
            modifier = Modifier.weight(1f),
        )
        item.time?.let {
            Spacer(Modifier.width(8.dp))
            Text(formatTime(it), style = MaterialTheme.typography.labelLarge, color = colors.muted)
        }
    }
}

/** A read-only row: done or not, title, tag, time and the day's note. */
@Composable
private fun HistoryRow(entry: DayEntry) {
    val colors = TickleTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        if (entry.done) {
            Box(Modifier.size(20.dp).background(colors.accent, CircleShape), contentAlignment = Alignment.Center) {
                Icon(TickleIcons.Check, null, tint = colors.onAccent, modifier = Modifier.size(14.dp))
            }
        } else {
            Box(Modifier.size(20.dp).border(2.dp, colors.ring, CircleShape))
        }
        Spacer(Modifier.width(12.dp))
        tagColor(entry.color)?.let { tag ->
            Box(Modifier.size(8.dp).background(tag, CircleShape))
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (entry.done) colors.text else colors.muted,
            )
            entry.note?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.muted)
            }
        }
        entry.time?.let {
            Spacer(Modifier.width(8.dp))
            Text(formatTime(it), style = MaterialTheme.typography.labelLarge, color = colors.muted)
        }
    }
}
