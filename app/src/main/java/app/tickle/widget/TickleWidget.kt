package app.tickle.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import app.tickle.MainActivity
import app.tickle.R
import app.tickle.container
import app.tickle.data.DayEntry
import app.tickle.time.Highlight
import app.tickle.ui.formatTime
import app.tickle.ui.theme.Accent
import app.tickle.ui.theme.TickleColors
import app.tickle.ui.theme.tagColor
import app.tickle.ui.theme.tickleColors

/** Home-screen widget listing today's unchecked items; tapping one checks it. */
class TickleWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { LiveContent() }

    override suspend fun providePreview(context: Context, widgetCategory: Int) = provideContent { LiveContent() }

    companion object {
        /** Bumped by [WidgetUpdater] so a running widget session reloads time-dependent data. */
        val RefreshKey = longPreferencesKey("refresh")
    }
}

@Composable
private fun LiveContent() {
    val app = LocalContext.current.container
    val refresh = currentState(TickleWidget.RefreshKey)
    val snapshot by remember(refresh) { WidgetSnapshot.observe(app) }.collectAsState(initial = null)
    WidgetContent(snapshot)
}

@Composable
fun WidgetContent(
    snapshot: WidgetSnapshot?,
    colors: TickleColors = tickleColors(snapshot?.dark == true, snapshot?.accent ?: Accent.Pink),
) {
    WidgetFrame(colors) {
        when {
            snapshot == null -> Unit
            snapshot.pending.isEmpty() -> Image(
                provider = ImageProvider(R.drawable.widget_tulip),
                contentDescription = null,
                colorFilter = ColorFilter.tint(ColorProvider(colors.accent)),
                modifier = GlanceModifier.size(44.dp),
            )
            else -> LazyColumn(GlanceModifier.fillMaxSize()) {
                items(snapshot.pending, itemId = { it.itemId }) { entry ->
                    WidgetRow(entry, snapshot.highlight(entry), colors)
                }
            }
        }
    }
}

/** Rounded cream background; tapping anywhere outside a row opens the app. */
@Composable
internal fun WidgetFrame(colors: TickleColors, content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(colors.background)
            .cornerRadius(24.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(8.dp),
        content = content,
    )
}

@Composable
internal fun WidgetRow(entry: DayEntry, highlight: Highlight, colors: TickleColors) {
    val background = when (highlight) {
        Highlight.None -> colors.card
        Highlight.Now -> colors.now
        Highlight.Missed -> colors.missed
    }
    val accent = when (highlight) {
        Highlight.None -> colors.muted
        Highlight.Now -> colors.nowText
        Highlight.Missed -> colors.missedText
    }
    val check = actionRunCallback<CheckAction>(
        actionParametersOf(CheckAction.ItemId to entry.itemId, CheckAction.Date to entry.date.toString()),
    )
    // The circle checks the item; the rest of the row opens the app, as the list
    // otherwise covers the whole widget and leaves nowhere to tap for that.
    Box(GlanceModifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(background)
                .cornerRadius(16.dp)
                .clickable(actionStartActivity<MainActivity>())
                .padding(start = 2.dp, end = 12.dp, top = 2.dp, bottom = 2.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = GlanceModifier.size(40.dp).cornerRadius(20.dp).clickable(check),
            ) {
                Image(
                    provider = ImageProvider(R.drawable.widget_ring),
                    contentDescription = LocalContext.current.getString(R.string.cd_not_done),
                    // Pre-blended: some launchers drop alpha from RemoteViews tints.
                    colorFilter = ColorFilter.tint(
                        ColorProvider(
                            if (highlight == Highlight.None) colors.ring else accent.copy(alpha = 0.5f).compositeOver(background),
                        ),
                    ),
                    modifier = GlanceModifier.size(20.dp),
                )
            }
            Spacer(GlanceModifier.width(2.dp))
            tagColor(entry.color)?.let { tag ->
                Image(
                    provider = ImageProvider(R.drawable.widget_dot),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(ColorProvider(tag)),
                    modifier = GlanceModifier.size(8.dp),
                )
                Spacer(GlanceModifier.width(8.dp))
            }
            Text(
                text = entry.title,
                maxLines = 1,
                style = TextStyle(color = ColorProvider(colors.text), fontSize = 15.sp),
                modifier = GlanceModifier.defaultWeight(),
            )
            entry.time?.let { time ->
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    text = formatTime(time),
                    style = TextStyle(
                        color = ColorProvider(accent),
                        fontSize = 13.sp,
                        fontWeight = if (highlight == Highlight.None) FontWeight.Normal else FontWeight.Medium,
                    ),
                )
            }
        }
    }
}
