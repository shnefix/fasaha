package app.fasaha

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fasaha.data.CatalogState
import app.fasaha.data.Repository
import app.fasaha.platform.Prefs
import app.fasaha.platform.Updater
import app.fasaha.platform.nowMillis
import app.fasaha.platform.writeAppFile
import app.fasaha.ui.BottomNav
import app.fasaha.ui.screens.AddScriptScreen
import app.fasaha.ui.screens.GetStoriesScreen
import app.fasaha.ui.screens.HighlightsScreen
import app.fasaha.ui.screens.LibraryScreen
import app.fasaha.ui.screens.ManageScreen
import app.fasaha.ui.screens.ReaderScreen
import app.fasaha.ui.screens.SearchScreen
import app.fasaha.ui.screens.SettingsScreen
import app.fasaha.ui.screens.StatsScreen
import app.fasaha.ui.screens.WordsScreen
import app.fasaha.ui.theme.FasahaTheme
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.theme.ThemeState
import app.fasaha.ui.update.UpdateCenter
import app.fasaha.ui.update.UpdateSheetHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext

sealed interface Screen {
    data object Library : Screen

    data object Highlights : Screen

    data object Words : Screen

    data object Settings : Screen

    data object Add : Screen

    data object Stats : Screen

    data object Search : Screen

    data object Manage : Screen

    data object GetStories : Screen

    data class Reader(
        val scriptId: Long,
        val chapter: Int? = null,
        val paragraph: Int? = null,
    ) : Screen
}

enum class Move { Forward, Back, Tab }

private val tabs = setOf(Screen.Library, Screen.Highlights, Screen.Words, Screen.Settings)

/** The back stack, shared by every screen. */
class Nav {
    val stack = mutableStateListOf<Screen>(Screen.Library)
    val current: Screen get() = stack.last()

    /** How the last move happened, so the screen change can slide the right way. */
    var move by mutableStateOf(Move.Tab)
        private set

    fun go(s: Screen) {
        move = Move.Forward
        stack += s
    }

    /** Bottom-nav tabs replace the stack instead of piling up. */
    fun tab(s: Screen) {
        if (current == s) return
        move = Move.Tab
        stack.clear()
        stack += s
    }

    fun back(): Boolean =
        if (stack.size > 1) {
            move = Move.Back
            stack.removeAt(stack.lastIndex)
            true
        } else {
            false
        }
}

@Composable
fun App(
    repo: Repository,
    theme: ThemeState,
    nav: Nav = remember { Nav() },
) {
    val scope = rememberCoroutineScope()
    // The story list, so the home page can say when stories have new versions.
    LaunchedEffect(Unit) {
        CatalogState
            .refresh()
    }
    // A newer version on GitHub: offer it once per launch (unless that version was skipped).
    LaunchedEffect(Unit) {
        if (Updater.supported) {
            delay(2_000)
            Updater.check().getOrNull()?.let {
                UpdateCenter
                    .show(it, manual = false)
            }
        }
    }
    // A daily automatic backup in the app's own folder (the newest one only), just in case.
    LaunchedEffect(Unit) {
        val last = Prefs.get("backup.autoAt")?.toLongOrNull() ?: 0
        if (nowMillis() - last > 24 * 3600_000L) {
            withContext(Dispatchers.Default) {
                runCatching { writeAppFile("backup-auto.json", repo.backup.export()) }
                    .onSuccess { Prefs.set("backup.autoAt", nowMillis().toString()) }
            }
        }
    }
    // Sync on start: bring in what other phones changed.
    LaunchedEffect(Unit) { repo.sync.sync() }
    // Learned words come back from Mnemo (for the learned colour and stats).
    LaunchedEffect(Unit) { repo.learn.refreshLearned() }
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
            AnimatedContent(
                targetState = nav.current,
                transitionSpec = { screenTransition(nav.move) },
                label = "screen",
            ) { s ->
                Box(Modifier.fillMaxSize().background(LocalColors.current.background)) {
                    when (s) {
                        Screen.Library -> LibraryScreen(repo, nav)
                        Screen.Highlights -> HighlightsScreen(repo, nav)
                        Screen.Words -> WordsScreen(repo, nav)
                        Screen.Settings -> SettingsScreen(repo, nav, theme)
                        Screen.Add -> AddScriptScreen(repo, nav)
                        Screen.Stats -> StatsScreen(repo, nav)
                        Screen.Search -> SearchScreen(repo, nav)
                        Screen.Manage -> ManageScreen(repo, nav)
                        Screen.GetStories ->
                            GetStoriesScreen(repo, nav)
                        is Screen.Reader -> ReaderScreen(repo, nav, theme, s.scriptId, s.chapter, s.paragraph)
                    }
                }
            }
            // The nav stays in place while the tabs fade under it, and slides away on inner screens.
            AnimatedVisibility(
                visible = nav.current in tabs,
                enter = fadeIn(tween(220)) + slideInVertically(tween(260, easing = EaseOut)) { it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically(tween(200)) { it / 2 },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                BottomNav(nav, Modifier.widthIn(max = 480.dp).fillMaxWidth())
            }
            UpdateSheetHost()
        }
    }
}

/**
 * Tabs cross-fade with a slight lift; opening a screen slides it in from the right over the
 * old one, and Back slides it out again. Short and eased so it feels quick, not showy.
 */
private fun AnimatedContentTransitionScope<Screen>.screenTransition(move: Move): ContentTransform {
    val ease = FastOutSlowInEasing
    return when (move) {
        Move.Tab ->
            (fadeIn(tween(220, delayMillis = 60, easing = ease)) + slideInVertically(tween(260, easing = ease)) { it / 40 })
                .togetherWith(fadeOut(tween(120)))
        Move.Forward ->
            (slideInHorizontally(tween(300, easing = ease)) { it / 4 } + fadeIn(tween(220, easing = ease)))
                .togetherWith(slideOutHorizontally(tween(300, easing = ease)) { -it / 10 } + fadeOut(tween(200)))
                .apply { targetContentZIndex = 1f }
        Move.Back ->
            (slideInHorizontally(tween(300, easing = ease)) { -it / 10 } + fadeIn(tween(220, easing = ease)))
                .togetherWith(slideOutHorizontally(tween(260, easing = ease)) { it / 4 } + fadeOut(tween(180)))
                .apply { targetContentZIndex = -1f }
    }
}
