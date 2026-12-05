package app.fasaha.platform

actual object Updater {
    actual val supported: Boolean = false

    actual fun currentVersionName(): String = "desktop"

    actual suspend fun check(): Result<AppUpdate?> = Result.success(null)

    actual suspend fun install(
        update: AppUpdate,
        onProgress: (done: Long, total: Long) -> Unit,
    ): Result<Unit> = Result.failure(UnsupportedOperationException())
}
