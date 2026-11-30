package app.fasaha

import app.fasaha.data.Backup
import app.fasaha.data.DriverFactory
import app.fasaha.data.Repository
import app.fasaha.data.Sync
import app.fasaha.db.FasahaDatabase
import app.fasaha.domain.SplitChapter
import app.fasaha.platform.CloudStore
import app.fasaha.platform.Prefs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.security.MessageDigest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** One cloud account shared by the fake phones. */
private class FakeAccount {
    var json: String? = null
    var hash: String? = null
}

private class FakeCloud(
    private val account: FakeAccount,
) : CloudStore {
    var signedIn = true
    override val supported = true

    override fun userEmail() = if (signedIn) "me@example.com" else null

    override suspend fun signIn(): Result<String> {
        signedIn = true
        return Result.success("me@example.com")
    }

    override suspend fun signOut() {
        signedIn = false
    }

    override suspend fun remoteHash() = account.hash

    override suspend fun download() = account.json

    override suspend fun upload(
        json: String,
        hash: String,
    ) {
        account.json = json
        account.hash = hash
    }

    override fun hash(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
}

/**
 * Two phones on one account. Prefs are one file on desktop, so each phone's "last sync" memory
 * is swapped in and out around its turn, like two separate installs.
 */
class SyncTest {
    private class Phone(
        account: FakeAccount,
    ) {
        val driver = DriverFactory().create(null)
        val repo = Repository(driver)
        val sync = Sync(Backup(driver, FasahaDatabase(driver)), FakeCloud(account))
        val memory = mutableMapOf<String, String>()
    }

    private val keys = listOf("sync.localHash", "sync.remoteHash")
    private val account = FakeAccount()

    private suspend fun Phone.syncNow(): Sync.Outcome {
        keys.forEach { Prefs.set(it, memory[it] ?: "") }
        val out = sync.sync()
        keys.forEach { k -> memory[k] = Prefs.get(k).orEmpty() }
        return out
    }

    private suspend fun Phone.addScript(
        title: String,
        body: String,
    ): Long {
        val topic =
            repo
                .topics()
                .first()
                .firstOrNull()
                ?.id ?: repo.addTopic("Space")
        return repo.addScript(topic, title, "paste", body, listOf(SplitChapter("One", body)))
    }

    @BeforeTest
    fun reset() = keys.forEach { Prefs.set(it, "") }

    @Test
    fun secondPhoneGetsTheFirstPhonesLibraryAndKeepsItsOwn() =
        runBlocking<Unit> {
            val a = Phone(account)
            val b = Phone(account)
            a.addScript("Rockets", "The first rocket rose.")
            b.addScript("Oceans", "Deep water is cold.")
            assertEquals(Sync.Outcome.Uploaded, a.syncNow())
            assertEquals(Sync.Outcome.Merged, b.syncNow())
            assertEquals(Sync.Outcome.Downloaded, a.syncNow())
            for (p in listOf(a, b)) {
                assertEquals(
                    setOf("Rockets", "Oceans"),
                    p.repo
                        .scripts()
                        .first()
                        .map { it.title }
                        .toSet(),
                )
                assertEquals(
                    1,
                    p.repo
                        .topics()
                        .first()
                        .size,
                    "the topic with the same name is one topic",
                )
            }
            assertEquals(Sync.Outcome.Nothing, a.syncNow())
            assertEquals(Sync.Outcome.Nothing, b.syncNow())
        }

    @Test
    fun aDeletionOnOnePhoneReachesTheOther() =
        runBlocking<Unit> {
            val a = Phone(account)
            val b = Phone(account)
            val id = a.addScript("Rockets", "The first rocket rose.")
            val ch = a.repo.chapters(id).first()
            a.repo.addHighlight(ch.id, 0, 9, "The first")
            a.syncNow()
            b.syncNow()
            assertEquals(
                1,
                b.repo
                    .highlights()
                    .first()
                    .size,
            )

            a.repo.deleteHighlight(
                a.repo
                    .highlights()
                    .first()
                    .single()
                    .id,
            )
            assertEquals(Sync.Outcome.Uploaded, a.syncNow())
            assertEquals(Sync.Outcome.Downloaded, b.syncNow())
            assertTrue(
                b.repo
                    .highlights()
                    .first()
                    .isEmpty(),
            )
        }

    @Test
    fun bothChangedMergesAndTheNewestReadingPlaceWins() =
        runBlocking<Unit> {
            val a = Phone(account)
            val b = Phone(account)
            val idA = a.addScript("Rockets", "The first rocket rose.\n\nThen another.")
            a.syncNow()
            b.syncNow()
            val idB =
                b.repo
                    .scripts()
                    .first()
                    .single()
                    .id

            // Both phones change something before syncing again.
            a.repo.savePosition(idA, 0, 0)
            a.repo.words.save(
                "rocket",
                "rocket",
                "word",
                "The first rocket rose.",
                idA,
                a.repo
                    .chapters(idA)
                    .first()
                    .id,
                "b2",
            )
            Thread.sleep(5)
            b.repo.savePosition(idB, 0, 1)
            a.syncNow()
            assertEquals(Sync.Outcome.Merged, b.syncNow())

            val s = b.repo.script(idB)!!
            assertEquals(1, s.last_paragraph, "b opened it last, so its place wins")
            assertEquals(
                listOf("rocket"),
                b.repo.words
                    .savedLemmas()
                    .first(),
            )
        }
}
