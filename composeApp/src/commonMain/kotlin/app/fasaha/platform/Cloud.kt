package app.fasaha.platform

/**
 * The online account: Google sign-in and Firestore on Android, in the same Firebase project as
 * Mnemo. Fasaha keeps its data at `users/{uid}/fasaha/…`, apart from Mnemo's, readable only by
 * that user. Desktop has no account: [supported] is false.
 */
interface CloudStore {
    val supported: Boolean

    /** Email of the signed-in account, or null. */
    fun userEmail(): String?

    suspend fun signIn(): Result<String>

    suspend fun signOut()

    /** Hash of the snapshot in the cloud, or null when there is none yet. */
    suspend fun remoteHash(): String?

    suspend fun download(): String?

    suspend fun upload(
        json: String,
        hash: String,
    )

    /** Stores story texts in the cloud, each named by its hash (see SyncBlobs). */
    suspend fun putBlobs(blobs: Map<String, String>)

    /** The texts for [hashes] that the cloud has. */
    suspend fun getBlobs(hashes: Collection<String>): Map<String, String>

    fun hash(text: String): String
}

/** No cloud here (desktop, tests). */
object NoCloud : CloudStore {
    override val supported = false

    override fun userEmail(): String? = null

    override suspend fun signIn(): Result<String> = Result.failure(IllegalStateException("Sync works in the phone app only."))

    override suspend fun signOut() {}

    override suspend fun remoteHash(): String? = null

    override suspend fun download(): String? = null

    override suspend fun upload(
        json: String,
        hash: String,
    ) {}

    override suspend fun putBlobs(blobs: Map<String, String>) {}

    override suspend fun getBlobs(hashes: Collection<String>): Map<String, String> = emptyMap()

    override fun hash(text: String) = text.hashCode().toString()
}

expect fun cloudStore(): CloudStore
