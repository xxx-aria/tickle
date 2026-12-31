package app.tickle

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.tickle.ui.history.HistoryScreen
import app.tickle.ui.history.HistoryViewModel
import app.tickle.ui.theme.TickleTheme
import app.tickle.ui.today.TodayScreen
import app.tickle.ui.today.TodayViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val app = container
        setContent {
            TickleTheme {
                val todayVm = viewModel { TodayViewModel(app.repo, app.time, app.settings.resetHour) }
                val today by todayVm.state.collectAsStateWithLifecycle()
                var screen by rememberSaveable { mutableStateOf(Screen.Today) }

                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (slideInHorizontally { it * dir / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it * dir / 3 } + fadeOut())
                    },
                    label = "screen",
                ) { target ->
                    when (target) {
                        Screen.Today -> TodayScreen(
                            state = today,
                            actions = todayVm,
                            onOpenHistory = { screen = Screen.History },
                        )
                        Screen.History -> {
                            val date = today.date ?: return@AnimatedContent
                            val historyVm = viewModel(key = "history-$date") { HistoryViewModel(app.repo, date) }
                            val history by historyVm.state.collectAsStateWithLifecycle()
                            BackHandler { screen = Screen.Today }
                            HistoryScreen(history, historyVm, onBack = { screen = Screen.Today })
                        }
                    }
                }
            }
        }
    }
}

private enum class Screen { Today, History }
