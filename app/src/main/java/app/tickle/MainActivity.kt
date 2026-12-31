package app.tickle

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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
                val vm = viewModel { TodayViewModel(app.repo, app.time) }
                val state by vm.state.collectAsStateWithLifecycle()
                TodayScreen(state = state, onToggle = vm::toggle, onAdd = vm::add)
            }
        }
    }
}
