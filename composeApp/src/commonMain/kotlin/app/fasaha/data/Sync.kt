package app.fasaha.data

import app.fasaha.platform.CloudStore
import app.fasaha.platform.Prefs
import app.fasaha.platform.cloudStore
import app.fasaha.platform.nowMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Keeps every phone signed in to the same Google account on one library. Each sync compares
 * this phone and the cloud with how they were at the last sync:
 * - only one side changed: that side wins whole (so deletions carry over too);
 * - both changed: the two are merged ([SyncMerge]) and the result goes both ways;
 * - nothing changed: nothing is sent.
 * Your reading place travels with the script, so another phone opens where you stopped.
 */
class Sync(
    private val backup: Backup,
    private val cloud: CloudStore = cloudStore(),
) {
    sealed interface Status {
        data object Off : Status

        data object Syncing : Status

        data class Done(
            val at: Long,
        ) : Status

        data class Failed(
            val message: String,
        ) : Status
    }

    private val mutex = Mutex()
    private val _status = MutableStateFlow<Status>(Status.Off)
    val status: StateFlow<Status> = _status

    val supported get() = cloud.supported

    val signedIn get() = cloud.supported && cloud.userEmail() != null

    fun email(): String? = cloud.userEmail()

    /** What happened in the last sync (for tests and the status line). */
    enum class Outcome { Nothing, Uploaded, Downloaded, Merged }

    suspend fun sync(): Outcome =
        withContext(Dispatchers.Default) {
            if (!signedIn) {
                _status.value = Status.Off
                return@withContext Outcome.Nothing
            }
            if (mutex.isLocked) return@withContext Outcome.Nothing
            mutex.withLock {
                _status.value = Status.Syncing
                runCatching { run() }
                    .onSuccess { _status.value = Status.Done(nowMillis()) }
                    .onFailure { _status.value = Status.Failed(it.message ?: "Sync failed.") }
                    .getOrDefault(Outcome.Nothing)
            }
        }

    /** One sync; done again (up to 3 times) when the library changed while it ran. */
    private suspend fun run(): Outcome {
        repeat(2) {
            try {
                return runOnce()
            } catch (e: Backup.LocalChanged) {
                // Something was saved here during the sync: start again from the new state.
            }
        }
        return runOnce()
    }

    private suspend fun runOnce(): Outcome {
        val local = backup.export()
        val localHash = cloud.hash(local)
        val remoteHash = cloud.remoteHash()
        val localChanged = localHash != Prefs.get(LAST_LOCAL)
        val remoteChanged = remoteHash != null && remoteHash != Prefs.get(LAST_REMOTE)
        // A restore only goes ahead if nothing was saved here since [local] was read.
        val unchanged = { current: String -> cloud.hash(current) == localHash }
        val outcome =
            when {
                remoteHash == null -> {
                    // An empty cloud (new account, or cleared): every text goes up again.
                    SentBlobs.clear()
                    upload(local, localHash)
                    Prefs.set(LAST_REMOTE, localHash)
                    Outcome.Uploaded
                }
                !localChanged && !remoteChanged -> Outcome.Nothing
                !localChanged -> {
                    backup.restore(download(local), unchanged)
                    Prefs.set(LAST_REMOTE, remoteHash)
                    Outcome.Downloaded
                }
                !remoteChanged -> {
                    upload(local, localHash)
                    Prefs.set(LAST_REMOTE, localHash)
                    Outcome.Uploaded
                }
                else -> {
                    val merged = SyncMerge.merge(local, download(local))
                    backup.restore(merged, unchanged)
                    val h = cloud.hash(merged)
                    upload(merged, h)
                    Prefs.set(LAST_REMOTE, h)
                    Outcome.Merged
                }
            }
        // How this phone looks now, so the next sync can tell what changed here.
        Prefs.set(LAST_LOCAL, if (outcome == Outcome.Uploaded || outcome == Outcome.Nothing) localHash else cloud.hash(backup.export()))
        return outcome
    }

    /** Sends the snapshot, with the story texts the cloud doesn't have yet. */
    private suspend fun upload(
        full: String,
        hash: String,
    ) {
        val packed = SyncBlobs.pack(full, cloud::hash)
        val missing = packed.blobs.filterKeys { it !in SentBlobs.all() }
        if (missing.isNotEmpty()) cloud.putBlobs(missing)
        SentBlobs.add(missing.keys)
        cloud.upload(packed.json, hash)
    }

    /** The cloud's snapshot with its texts filled in: from this phone where it has them, else downloaded. */
    private suspend fun download(local: String): String {
        val packed = cloud.download() ?: error("The cloud copy could not be read.")
        val need = SyncBlobs.hashesIn(packed)
        if (need.isEmpty()) return packed
        val have = SyncBlobs.texts(local, cloud::hash).filterKeys { it in need }
        val fetched = if (need.size > have.size) cloud.getBlobs(need - have.keys) else emptyMap()
        SentBlobs.add(need)
        return SyncBlobs.unpack(packed, have + fetched)
    }

    suspend fun signIn(): Result<String> {
        val r = cloud.signIn()
        if (r.isSuccess) {
            // A new account or a fresh phone: treat both sides as changed, so they're merged first.
            SentBlobs.clear()
            Prefs.set(LAST_LOCAL, "")
            Prefs.set(LAST_REMOTE, "")
            sync()
        }
        return r
    }

    suspend fun signOut() {
        cloud.signOut()
        SentBlobs.clear()
        Prefs.set(LAST_LOCAL, "")
        Prefs.set(LAST_REMOTE, "")
        _status.value = Status.Off
    }

    companion object {
        private const val LAST_LOCAL = "sync.localHash"
        private const val LAST_REMOTE = "sync.remoteHash"
    }
}
