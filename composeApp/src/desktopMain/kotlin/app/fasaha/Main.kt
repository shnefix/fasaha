package app.fasaha

import androidx.compose.ui.Alignment
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.fasaha.data.DriverFactory
import app.fasaha.data.Repository
import app.fasaha.platform.appDataDir
import app.fasaha.ui.theme.ThemeState
import kotlinx.coroutines.runBlocking

fun main() {
    val repo = Repository(DriverFactory().create(System.getenv("FASAHA_DB") ?: (appDataDir() + "/fasaha.db")))
    runBlocking { repo.seedIfNeeded() }
    val theme = ThemeState.fromPrefs()
    val nav = Nav()
    application {
        val state = rememberWindowState(size = DpSize(440.dp, 900.dp), position = WindowPosition.Aligned(Alignment.Center))
        Window(
            onCloseRequest = ::exitApplication,
            title = "Fasaha",
            state = state,
            onPreviewKeyEvent = { e -> e.type == KeyEventType.KeyUp && e.key == Key.Escape && nav.back() },
        ) {
            App(repo, theme, nav)
        }
    }
}
