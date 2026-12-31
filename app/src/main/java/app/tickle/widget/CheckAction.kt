package app.tickle.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import app.tickle.container
import java.time.LocalDate

/** Checks an item from the widget. Ignores taps on a stale widget still showing yesterday. */
class CheckAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val itemId = parameters[ItemId] ?: return
        val date = parameters[Date]?.let(LocalDate::parse) ?: return
        val app = context.container
        if (date == app.today()) app.repo.setDone(date, itemId, true)
        WidgetUpdater.refresh(context)
    }

    companion object {
        val ItemId = ActionParameters.Key<Long>("itemId")
        val Date = ActionParameters.Key<String>("date")
    }
}
