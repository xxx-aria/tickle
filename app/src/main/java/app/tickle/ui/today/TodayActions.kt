package app.tickle.ui.today

import app.tickle.data.DayEntry
import app.tickle.data.ItemDraft

/** Everything the today screen can ask for; no-op defaults keep test fakes short. */
interface TodayActions {
    fun toggle(entry: DayEntry) {}
    fun setNote(entry: DayEntry, note: String?) {}
    fun add(draft: ItemDraft) {}
    fun update(itemId: Long, draft: ItemDraft) {}
    fun delete(itemId: Long) {}
    fun reorder(itemIds: List<Long>) {}
}
