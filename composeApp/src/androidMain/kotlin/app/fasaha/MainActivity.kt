package app.fasaha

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
import app.fasaha.data.DriverFactory
import app.fasaha.data.Repository
import app.fasaha.platform.appContext
import app.fasaha.ui.theme.ThemeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One database for the whole process, opened off the main thread. */
private object RepoHolder {
    @Volatile var repo: Repository? = null

    @Synchronized
    fun get(ctx: android.content.Context): Repository = repo ?: Repository(DriverFactory(ctx).create("fasaha.db")).also { repo = it }
}

class MainActivity : ComponentActivity() {
    private val nav = Nav()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appContext = applicationContext
        val theme = ThemeState.fromPrefs()
        setContent {
            var repo by remember { mutableStateOf(RepoHolder.repo) }
            LaunchedEffect(Unit) {
                if (repo == null) {
                    repo =
                        withContext(Dispatchers.IO) {
                            RepoHolder.get(applicationContext).also { it.seedIfNeeded() }
                        }
                }
            }
            BackHandler(enabled = nav.stack.size > 1) { nav.back() }
            repo?.let { App(it, theme, nav) }
        }
    }
}
