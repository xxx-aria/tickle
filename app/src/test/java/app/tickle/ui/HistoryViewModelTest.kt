package app.tickle.ui

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.tickle.data.ItemDraft
import app.tickle.data.Repository
import app.tickle.data.TickleDb
import app.tickle.ui.history.HistoryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class HistoryViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var db: TickleDb
    private lateinit var repo: Repository
    private val today = LocalDate.of(2026, 12, 31)
    private val jan5 = LocalDate.of(2027, 1, 5)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TickleDb::class.java)
            .setQueryCoroutineContext(dispatcher)
            .allowMainThreadQueries()
            .build()
        repo = Repository(db)
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun withViewModel(block: suspend TestScope.(HistoryViewModel) -> Unit) = runTest(dispatcher) {
        repo.addItem(ItemDraft("Brush teeth"), today)
        val vm = HistoryViewModel(repo, today)
        val collecting = launch { vm.state.collect {} }
        runCurrent()
        block(vm)
        collecting.cancel()
    }

    @Test
    fun comingDayShowsEverydayItemsAndCanBePlanned() = withViewModel { vm ->
        vm.showMonth(YearMonth.of(2027, 1))
        vm.select(jan5)
        runCurrent()
        assertTrue(vm.state.value.planning)
        assertEquals(listOf("Brush teeth"), vm.state.value.plan.map { it.title })

        vm.addPlanned(ItemDraft("Dentist"))
        runCurrent()
        assertEquals(listOf("Brush teeth", "Dentist"), vm.state.value.plan.map { it.title })
        assertEquals(setOf(jan5), vm.state.value.plannedDates)

        val dentist = vm.state.value.plan.last().id
        vm.updatePlanned(dentist, ItemDraft("Dentist", time = 600))
        runCurrent()
        assertEquals(600, vm.state.value.plan.last().time)

        vm.deletePlanned(dentist)
        runCurrent()
        assertEquals(listOf("Brush teeth"), vm.state.value.plan.map { it.title })
        assertTrue(vm.state.value.plannedDates.isEmpty())
    }

    @Test
    fun planningDoesNotTouchToday() = withViewModel { vm ->
        vm.select(jan5)
        vm.addPlanned(ItemDraft("Dentist"))
        vm.select(today)
        runCurrent()

        assertFalse(vm.state.value.planning)
        assertEquals(listOf("Brush teeth"), vm.state.value.entries.map { it.title })
        assertTrue(vm.state.value.plan.isEmpty())
    }

    @Test
    fun todayAndPastDaysCannotBePlanned() = withViewModel { vm ->
        listOf(today, today.minusDays(1)).forEach { date ->
            vm.select(date)
            vm.addPlanned(ItemDraft("Too late"))
            runCurrent()
        }

        assertEquals(listOf("Brush teeth"), db.dao().allItems().map { it.title })
    }
}
