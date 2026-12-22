package com.bageecha.testing

import com.bageecha.core.data.DocumentStore
import com.bageecha.core.data.SaveProblems
import com.bageecha.core.data.StoredDocument
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.JsonObject

/** Firestore stand-in for tests: documents by path, merged the way Firestore merges top-level fields. */
class InMemoryDocumentStore : DocumentStore, SaveProblems {
    private val documents = MutableStateFlow<Map<String, JsonObject>>(emptyMap())
    private var nextId = 0

    /** Makes every read fail, as Firestore does when its rules refuse the owner. */
    var failReads = false

    override val failures = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    var retries = 0
        private set

    override fun observeCollection(path: String): Flow<List<StoredDocument>> = guarded(
        documents.map { all ->
            all.filterKeys { it.substringBeforeLast('/') == path }
                .map { (key, fields) -> StoredDocument(key.substringAfterLast('/'), fields) }
        },
    )

    override fun observeDocument(path: String): Flow<StoredDocument?> = guarded(
        documents.map { all -> all[path]?.let { StoredDocument(path.substringAfterLast('/'), it) } },
    )

    override fun merge(path: String, fields: JsonObject) = documents.update { all ->
        all + (path to JsonObject(all[path].orEmpty() + fields))
    }

    override fun delete(path: String) = documents.update { it - path }

    override fun newId(): String = "doc-${++nextId}"

    override fun retry() {
        retries++
    }

    fun document(path: String): JsonObject? = documents.value[path]

    /** Every stored document's path. */
    fun paths(): Set<String> = documents.value.keys

    private fun <T> guarded(source: Flow<T>): Flow<T> = flow {
        check(!failReads) { "PERMISSION_DENIED" }
        source.distinctUntilChanged().collect { emit(it) }
    }
}
