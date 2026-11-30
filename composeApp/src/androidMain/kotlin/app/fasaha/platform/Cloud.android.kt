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
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.lang.ref.WeakReference
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** The visible activity, needed to show the Google account picker. Set by MainActivity. */
var currentActivity: WeakReference<Activity>? = null

/** Firestore at `users/{uid}/fasaha/…`: a `meta` document (hash, number of pieces) and the pieces. */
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

    private fun meta() = dir().document("meta")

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
        meta()
            .get(Source.SERVER)
            .await()
            .getString("hash")

    override suspend fun download(): String? {
        val m = meta().get(Source.SERVER).await()
        val chunks = (m.getLong("chunks") ?: return null).toInt()
        val parts =
            (0 until chunks).map { i ->
                dir()
                    .document("chunk_$i")
                    .get(Source.SERVER)
                    .await()
                    .getString("data") ?: return null
            }
        val bytes = Base64.decode(parts.joinToString(""), Base64.NO_WRAP)
        return GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes().decodeToString() }
    }

    override suspend fun upload(
        json: String,
        hash: String,
    ) {
        val gz = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(json.encodeToByteArray()) } }.toByteArray()
        val parts = Base64.encodeToString(gz, Base64.NO_WRAP).chunked(CHUNK)
        val batch = db().batch()
        parts.forEachIndexed { i, p -> batch.set(dir().document("chunk_$i"), mapOf("data" to p)) }
        batch.set(meta(), mapOf("hash" to hash, "chunks" to parts.size, "updatedAt" to System.currentTimeMillis()))
        batch.commit().await()
    }

    override fun hash(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
}

actual fun cloudStore(): CloudStore = FirebaseCloud
