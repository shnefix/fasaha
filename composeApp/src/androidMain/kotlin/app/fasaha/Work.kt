package app.fasaha

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.fasaha.data.Sync
import java.util.concurrent.TimeUnit

/**
 * Sends this phone's changes to the cloud after you leave the app. WorkManager runs it even when
 * Android closes the app right away, waits for a connection, and tries again later if it fails.
 */
class SyncWorker(
    ctx: Context,
    params: WorkerParameters,
) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val sync = RepoHolder.get(applicationContext).sync
        if (!sync.signedIn) return Result.success()
        sync.sync()
        return if (sync.status.value is Sync.Status.Failed && runAttemptCount < 5) Result.retry() else Result.success()
    }

    companion object {
        fun enqueue(ctx: Context) {
            val request =
                OneTimeWorkRequestBuilder<SyncWorker>()
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                    .build()
            // After a sync that is running now, not instead of it.
            WorkManager.getInstance(ctx).enqueueUniqueWork("sync", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }
    }
}

/** Redraws the home-screen widgets, also when the app is closed right after asking. */
class WidgetsWorker(
    ctx: Context,
    params: WorkerParameters,
) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        updateWidgets(applicationContext)
        return Result.success()
    }

    companion object {
        fun enqueue(ctx: Context) {
            WorkManager
                .getInstance(ctx)
                .enqueueUniqueWork("widgets", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<WidgetsWorker>().build())
        }
    }
}
