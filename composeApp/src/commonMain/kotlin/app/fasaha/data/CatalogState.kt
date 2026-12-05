package app.fasaha.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The story list from GitHub, fetched once per launch (and again on the Get stories page), with its covers. */
object CatalogState {
    private val _index = MutableStateFlow<CatalogIndex?>(null)
    val index: StateFlow<CatalogIndex?> = _index.asStateFlow()

    private val covers = mutableMapOf<String, ByteArray>()

    /** Fetches the list; false when it could not be loaded (the last one stays). */
    suspend fun refresh(): Boolean =
        runCatching { Catalog.fetchIndex() }
            .onSuccess { _index.value = it }
            .isSuccess

    suspend fun cover(entry: CatalogEntry): ByteArray? {
        val key = "${entry.id}@${entry.version}"
        covers[key]?.let { return it }
        return Catalog.fetchImage(entry)?.also { covers[key] = it }
    }

    /** Installed stories with a newer version in the list. */
    fun updates(installed: Map<String, Int>): List<CatalogEntry> =
        index.value
            ?.stories
            .orEmpty()
            .filter { (installed[it.id] ?: return@filter false) < it.version }
}
