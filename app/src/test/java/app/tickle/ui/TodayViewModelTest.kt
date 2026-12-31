package app.tickle.ui

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.tickle.data.ItemDraft
import app.tickle.data.Repository
import app.tickle.data.TickleDb
import app.tickle.ui.today.TodayViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class TodayViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var db: TickleDb
    private lateinit var repo: Repository
    private var now = LocalDateTime.of(2026, 12, 31, 4, 59)
    private val resetHour = MutableStateFlow(5)
    private val dec30 = LocalDate.of(2026, 12, 30)
    private val dec31 = LocalDate.of(2026, 12, 31)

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

    @Test
    fun rollsOverToAFreshDayAtTheResetHour() = runTest(dispatcher) {
        repo.addItem(ItemDraft("Brush teeth"), dec30)
        val vm = TodayViewModel(repo, { now }, resetHour)
        val collecting = launch { vm.state.collect {} }
        runCurrent()

        assertEquals(dec30, vm.state.value.date)
        vm.toggle(vm.state.value.entries.single())
        runCurrent()
        assertTrue(vm.state.value.entries.single().done)

        now = LocalDateTime.of(2026, 12, 31, 5, 0)
        advanceTimeBy(60_001)
        runCurrent()

        assertEquals(dec31, vm.state.value.date)
        assertFalse(vm.state.value.entries.single().done)
        collecting.cancel()
    }

    @Test
    fun changingResetHourMovesTheDay() = runTest(dispatcher) {
        now = LocalDateTime.of(2026, 12, 31, 4, 0)
        val vm = TodayViewModel(repo, { now }, resetHour)
        val collecting = launch { vm.state.collect {} }
        runCurrent()
        assertEquals(dec30, vm.state.value.date)

        resetHour.value = 3
        runCurrent()

        assertEquals(dec31, vm.state.value.date)
        assertEquals(3, vm.state.value.resetHour)
        collecting.cancel()
    }
}
