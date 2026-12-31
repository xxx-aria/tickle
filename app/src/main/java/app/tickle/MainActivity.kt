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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.tickle.ui.history.HistoryScreen
import app.tickle.ui.history.HistoryViewModel
import app.tickle.ui.settings.SettingsScreen
import app.tickle.ui.settings.SettingsViewModel
import app.tickle.ui.theme.Accent
import app.tickle.ui.theme.TickleTheme
import app.tickle.ui.theme.tickleColors
import app.tickle.ui.today.TodayScreen
import app.tickle.ui.today.TodayViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val app = container
        // Read once up front so a dark-theme user doesn't see a flash of cream on launch.
        val startDark = runBlocking { app.settings.darkTheme.first() }
        val startAccent = runBlocking { app.settings.accent.first() }
        applySystemBars(startDark, startAccent)
        super.onCreate(savedInstanceState)
        setContent {
            val dark by app.settings.darkTheme.collectAsStateWithLifecycle(startDark)
            val accent by app.settings.accent.collectAsStateWithLifecycle(startAccent)
            LaunchedEffect(dark, accent) { applySystemBars(dark, accent) }
            TickleTheme(dark = dark, accent = accent) {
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
                            onOpenSettings = { screen = Screen.Settings },
                        )
                        Screen.History -> {
                            val date = today.date ?: return@AnimatedContent
                            val historyVm = viewModel(key = "history-$date") { HistoryViewModel(app.repo, date) }
                            val history by historyVm.state.collectAsStateWithLifecycle()
                            BackHandler { screen = Screen.Today }
                            HistoryScreen(history, historyVm, onBack = { screen = Screen.Today })
                        }
                        Screen.Settings -> {
                            val settingsVm = viewModel {
                                SettingsViewModel(app.settings, app.backup, app.time, contentResolver)
                            }
                            val settings by settingsVm.state.collectAsStateWithLifecycle()
                            BackHandler { screen = Screen.Today }
                            SettingsScreen(settings, settingsVm, onBack = { screen = Screen.Today })
                        }
                    }
                }
            }
        }
    }

    private fun applySystemBars(dark: Boolean, accent: Accent) {
        val style = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        val background = tickleColors(dark, accent).background
        window.setBackgroundDrawable(background.toArgb().toDrawable())
    }
}

private enum class Screen { Today, History, Settings }
