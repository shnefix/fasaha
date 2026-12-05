package app.fasaha.platform

import android.app.Activity
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.lang.ref.WeakReference
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** The visible activity, needed to show the Google account picker. Set by MainActivity. */
var currentActivity: WeakReference<Activity>? = null

/**
 * Firestore at `users/{uid}/fasaha/…`: a `meta2` document (hash, number of pieces), the snapshot's
 * pieces `snap_<n>`, and one `text_<hash>` document per story text. Older versions kept the whole
 * snapshot in `meta` and `chunk_<n>`; that copy is still read until this version first uploads.
 */
private object FirebaseCloud : CloudStore {
    /** Firestore documents max out at 1 MiB; the gzipped snapshot is cut into smaller pieces. */
    private const val CHUNK = 700_000

    private fun res(name: String): String? {
        val ctx = appContext
        val id = ctx.resources.getIdentifier(name, "string", ctx.packageName)
        return if (id == 0) null else ctx.getString(id)
    }

    private val app: FirebaseApp? by lazy {
        if (res("google_app_id") == null) null else FirebaseApp.getApps(appContext).firstOrNull() ?: FirebaseApp.initializeApp(appContext)
    }

    override val supported: Boolean get() = app != null && res("default_web_client_id") != null

    private fun auth(): FirebaseAuth? = app?.let { FirebaseAuth.getInstance(it) }

    private fun db(): FirebaseFirestore = FirebaseFirestore.getInstance(app!!)

    private fun dir(): CollectionReference {
        val uid = auth()?.currentUser?.uid ?: error("Not signed in")
        return db().collection("users").document(uid).collection("fasaha")
    }

    private fun meta() = dir().document("meta2")

    private fun legacyMeta() = dir().document("meta")

    private fun gzip(text: String): String =
        Base64.encodeToString(
            ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(text.encodeToByteArray()) } }.toByteArray(),
            Base64.NO_WRAP,
        )

    private fun gunzip(data: String): String =
        GZIPInputStream(ByteArrayInputStream(Base64.decode(data, Base64.NO_WRAP))).use { it.readBytes().decodeToString() }

    override fun userEmail(): String? = if (app == null) null else auth()?.currentUser?.email

    override suspend fun signIn(): Result<String> =
        runCatching {
            val activity = currentActivity?.get() ?: error("The app isn't open.")
            val webClientId = res("default_web_client_id") ?: error("Sync isn't set up in this build.")
            val request =
                GetCredentialRequest
                    .Builder()
                    .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
                    .build()
            val credential = CredentialManager.create(activity).getCredential(activity, request).credential
            check(credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                "Unexpected sign-in result"
            }
            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val result = auth()!!.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
            result.user?.email ?: "signed in"
        }

    override suspend fun signOut() {
        auth()?.signOut()
        runCatching { currentActivity?.get()?.let { CredentialManager.create(it).clearCredentialState(ClearCredentialStateRequest()) } }
    }

    override suspend fun remoteHash(): String? =
        meta().get(Source.SERVER).await().getString("hash")
            ?: legacyMeta().get(Source.SERVER).await().getString("hash")

    override suspend fun download(): String? {
        val current = meta().get(Source.SERVER).await()
        val (m, prefix) = if (current.exists()) current to "snap_" else legacyMeta().get(Source.SERVER).await() to "chunk_"
        val chunks = (m.getLong("chunks") ?: return null).toInt()
        val parts =
            (0 until chunks).map { i ->
                dir()
                    .document("$prefix$i")
                    .get(Source.SERVER)
                    .await()
                    .getString("data") ?: return null
            }
        return gunzip(parts.joinToString(""))
    }

    override suspend fun upload(
        json: String,
        hash: String,
    ) {
        val parts = gzip(json).chunked(CHUNK)
        val batch = db().batch()
        parts.forEachIndexed { i, p -> batch.set(dir().document("snap_$i"), mapOf("data" to p)) }
        batch.set(meta(), mapOf("hash" to hash, "chunks" to parts.size, "updatedAt" to System.currentTimeMillis()))
        batch.commit().await()
    }

    override suspend fun putBlobs(blobs: Map<String, String>) {
        // Batches stay well under Firestore's limits (500 writes, 10 MiB a request).
        var batch = db().batch()
        var writes = 0
        var bytes = 0

        suspend fun commit() {
            if (writes > 0) batch.commit().await()
            batch = db().batch()
            writes = 0
            bytes = 0
        }
        for ((h, text) in blobs) {
            val parts = gzip(text).chunked(CHUNK)
            if (writes + parts.size > 400 || bytes + parts.sumOf { it.length } > 6_000_000) commit()
            parts.forEachIndexed { i, p ->
                val doc = if (i == 0) "text_$h" else "text_${h}_$i"
                batch.set(dir().document(doc), if (i == 0) mapOf("data" to p, "parts" to parts.size) else mapOf("data" to p))
            }
            writes += parts.size
            bytes += parts.sumOf { it.length }
        }
        commit()
    }

    override suspend fun getBlobs(hashes: Collection<String>): Map<String, String> =
        coroutineScope {
            hashes
                .map { h ->
                    async {
                        val first = dir().document("text_$h").get(Source.SERVER).await()
                        val data = first.getString("data") ?: return@async null
                        val n = (first.getLong("parts") ?: 1).toInt()
                        val rest =
                            (1 until n).map { i ->
                                dir()
                                    .document("text_${h}_$i")
                                    .get(Source.SERVER)
                                    .await()
                                    .getString("data") ?: return@async null
                            }
                        h to gunzip(data + rest.joinToString(""))
                    }
                }.awaitAll()
                .filterNotNull()
                .toMap()
        }

    override fun hash(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
}

actual fun cloudStore(): CloudStore = FirebaseCloud
