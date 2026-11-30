package app.fasaha

import android.content.Context
import app.fasaha.data.DriverFactory
import app.fasaha.data.Repository
import app.fasaha.platform.appContext

/** One database for the whole process (app and widgets), opened off the main thread. */
object RepoHolder {
    @Volatile var repo: Repository? = null

    @Synchronized
    fun get(ctx: Context): Repository {
        appContext = ctx.applicationContext
        return repo ?: Repository(DriverFactory(ctx.applicationContext).create("fasaha.db")).also { repo = it }
    }
}
