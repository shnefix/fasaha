package app.fasaha

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.fasaha.data.Repository
import app.fasaha.platform.AppUpdate
import app.fasaha.platform.Prefs
import app.fasaha.platform.Updater
import app.fasaha.platform.nowMillis
import app.fasaha.ui.screens.AddScriptScreen
import app.fasaha.ui.screens.HighlightsScreen
import app.fasaha.ui.screens.LibraryScreen
import app.fasaha.ui.screens.ReaderScreen
import app.fasaha.ui.screens.SettingsScreen
import app.fasaha.ui.screens.WordsScreen
import app.fasaha.ui.theme.FasahaTheme
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.theme.ThemeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Library : Screen

    data object Highlights : Screen

    data object Words : Screen

    data object Settings : Screen

    data object Add : Screen

    data class Reader(
        val scriptId: Long,
        val chapter: Int? = null,
        val paragraph: Int? = null,
    ) : Screen
}

/** Back stack and the pending update, shared by every screen. */
class Nav {
    val stack = mutableStateListOf<Screen>(Screen.Library)
    val current: Screen get() = stack.last()

    fun go(s: Screen) {
        stack += s
    }

    /** Bottom-nav tabs replace the stack instead of piling up. */
    fun tab(s: Screen) {
        stack.clear()
        stack += s
    }

    fun back(): Boolean =
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            true
        } else {
            false
        }

    var update by mutableStateOf<AppUpdate?>(null)
}

@Composable
fun App(
    repo: Repository,
    theme: ThemeState,
    nav: Nav = remember { Nav() },
) {
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        // At most once a day on start; Settings has a button for a check right now.
        val last = Prefs.get(Prefs.UPDATE_CHECKED_AT)?.toLongOrNull() ?: 0
        if (Updater.supported && nowMillis() - last > 24 * 3600_000L) {
            scope.launch {
                nav.update = Updater.check()
                Prefs.set(Prefs.UPDATE_CHECKED_AT, nowMillis().toString())
            }
        }
    }
    // Hard-word marking runs in the background: on start, after a script is added or a key is
    // set, and every 10 minutes for chapters that failed offline.
    LaunchedEffect(Unit) {
        repo.words.scanRequests.collectLatest {
            while (true) {
                repo.words.scanPending()
                delay(10 * 60_000L)
            }
        }
    }
    FasahaTheme(theme) {
        Box(Modifier.fillMaxSize().background(LocalColors.current.background).safeDrawingPadding()) {
            when (val s = nav.current) {
                Screen.Library -> LibraryScreen(repo, nav)
                Screen.Highlights -> HighlightsScreen(repo, nav)
                Screen.Words -> WordsScreen(repo, nav)
                Screen.Settings -> SettingsScreen(repo, nav, theme)
                Screen.Add -> AddScriptScreen(repo, nav)
                is Screen.Reader -> ReaderScreen(repo, nav, theme, s.scriptId, s.chapter, s.paragraph)
            }
        }
    }
}
