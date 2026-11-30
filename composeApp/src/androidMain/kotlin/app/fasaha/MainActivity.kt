package app.fasaha

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.fasaha.platform.appContext
import app.fasaha.platform.refreshWidgets
import app.fasaha.ui.theme.ThemeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val nav = Nav()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appContext = applicationContext
        app.fasaha.platform.currentActivity = java.lang.ref.WeakReference(this)
        if (savedInstanceState == null) open(intent)
        val theme = ThemeState.fromPrefs()
        setContent {
            var repo by remember { mutableStateOf(RepoHolder.repo) }
            LaunchedEffect(Unit) {
                if (repo == null) {
                    repo = withContext(Dispatchers.IO) { RepoHolder.get(applicationContext).also { it.seedIfNeeded() } }
                }
            }
            // Listen shows a media notification: ask for it once, the first time Listen starts.
            repo?.let { r ->
                LaunchedEffect(r) {
                    r.listener.state.collect { st ->
                        if (st.playing &&
                            android.os.Build.VERSION.SDK_INT >= 33 &&
                            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                            android.content.pm.PackageManager.PERMISSION_GRANTED &&
                            app.fasaha.platform.Prefs
                                .get("notif.asked") == null
                        ) {
                            app.fasaha.platform.Prefs
                                .set("notif.asked", "1")
                            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
                        }
                    }
                }
            }
            BackHandler(enabled = nav.stack.size > 1) { nav.back() }
            repo?.let { App(it, theme, nav) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        open(intent)
    }

    override fun onStop() {
        super.onStop()
        // Reading progress or the library may have changed.
        refreshWidgets()
        // Leaving the app: send this phone's changes (your reading place too) to the cloud.
        RepoHolder.repo?.let { r -> kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch { r.sync.sync() } }
    }

    override fun onResume() {
        super.onResume()
        app.fasaha.platform.currentActivity = java.lang.ref.WeakReference(this)
    }

    /** Widget taps: open a script where you stopped, or the Add screen. */
    private fun open(intent: Intent?) {
        val id = intent?.getLongExtra(EXTRA_SCRIPT, -1L) ?: -1L
        when {
            id > 0 -> {
                nav.tab(Screen.Library)
                nav.go(Screen.Reader(id))
            }
            intent?.getBooleanExtra(EXTRA_ADD, false) == true -> {
                nav.tab(Screen.Library)
                nav.go(Screen.Add)
            }
            intent?.getBooleanExtra(EXTRA_STATS, false) == true -> {
                nav.tab(Screen.Settings)
                nav.go(Screen.Stats)
            }
        }
    }

    companion object {
        const val EXTRA_SCRIPT = "app.fasaha.SCRIPT"
        const val EXTRA_ADD = "app.fasaha.ADD"
        const val EXTRA_STATS = "app.fasaha.STATS"
    }
}
