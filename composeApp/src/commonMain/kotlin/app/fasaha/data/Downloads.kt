package app.fasaha.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Story downloads from the catalog. They run in the app's own scope, so leaving the Get stories
 * page doesn't stop them, and the page shows where they are when you come back.
 */
class Downloads(
    private val catalog: Catalog,
) {
    data class State(
        /** The story downloading now, or null. */
        val busy: String? = null,
        val status: String? = null,
        /** Bumped after each story, so the page re-reads what is installed. */
        val installs: Int = 0,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state

    /** Downloads (or updates) [list], one story at a time; [installed] tells new from updated. */
    fun get(
        list: List<CatalogEntry>,
        installed: Map<String, Int>,
    ) {
        if (_state.value.busy != null || list.isEmpty()) return
        val updates = list.count { installed.containsKey(it.id) }
        _state.update { it.copy(busy = list.first().id) }
        scope.launch {
            val failed = mutableListOf<String>()
            var error: String? = null
            for ((i, e) in list.withIndex()) {
                _state.update {
                    it.copy(busy = e.id, status = if (list.size > 1) "Downloading ${i + 1} of ${list.size}…" else "Downloading ${e.name}…")
                }
                runCatching { catalog.download(e) }.onFailure {
                    failed += e.name
                    if (error == null) error = it.message
                }
                _state.update { it.copy(installs = it.installs + 1) }
            }
            _state.update { it.copy(busy = null, status = summary(list, updates, failed, error)) }
        }
    }

    companion object {
        /** What happened, in plain words, failures included. */
        internal fun summary(
            list: List<CatalogEntry>,
            updates: Int,
            failed: List<String>,
            error: String?,
        ): String {
            val done = list.size - failed.size
            if (list.size == 1) {
                val name = list[0].name
                return when {
                    failed.isNotEmpty() -> "Couldn't download $name ($error). Check your connection and try again."
                    updates == 1 -> "$name is updated."
                    else -> "$name is on your shelf."
                }
            }
            if (failed.isEmpty()) {
                return when (updates) {
                    list.size -> "$done stories updated."
                    0 -> "$done stories added to your shelf."
                    else -> "$done stories downloaded."
                }
            }
            val names = failed.take(3).joinToString(", ") + if (failed.size > 3) " and ${failed.size - 3} more" else ""
            return "$done of ${list.size} done. Couldn't get $names ($error). Check your connection and try again."
        }
    }
}
