package com.bageecha.platform

import com.bageecha.core.data.DocumentStore
import com.bageecha.core.data.SaveProblems
import com.bageecha.core.data.StoredDocument
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Cloud Firestore on iOS, through the Swift [FirestoreBridge]. */
internal class IosDocumentStore(
    private val bridge: FirestoreBridge,
) : DocumentStore, SaveProblems {
    private val refused = mutableListOf<() -> Unit>()
    override val failures = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun observeCollection(path: String): Flow<List<StoredDocument>> = callbackFlow {
        val listener = bridge.listenCollection(path) { json, error ->
            when {
                error != null -> close(IllegalStateException(error))
                json != null -> trySend(Json.parseToJsonElement(json).jsonArray.map { it.jsonObject.toStored() })
            }
        }
        awaitClose { listener.remove() }
    }

    override fun observeDocument(path: String): Flow<StoredDocument?> = callbackFlow {
        val listener = bridge.listenDocument(path) { json, error ->
            if (error != null) {
                close(IllegalStateException(error))
            } else {
                trySend(json?.let { Json.parseToJsonElement(it).jsonObject.toStored() })
            }
        }
        awaitClose { listener.remove() }
    }

    override fun merge(path: String, fields: JsonObject) {
        val json = fields.toString()
        write { onFailed -> bridge.mergeDocument(path, json, onFailed) }
    }

    override fun delete(path: String) = write { onFailed -> bridge.deleteDocument(path, onFailed) }

    override fun newId(): String = bridge.makeId()

    override fun retry() {
        val again = refused.toList()
        refused.clear()
        again.forEach { it() }
    }

    private fun write(operation: ((String) -> Unit) -> Unit) {
        lateinit var attempt: () -> Unit
        attempt = {
            operation { _ ->
                refused += attempt
                failures.tryEmit(Unit)
            }
        }
        attempt()
    }
}

private fun JsonObject.toStored() = StoredDocument(
    id = getValue("id").jsonPrimitive.content,
    fields = get("fields")?.jsonObject ?: JsonObject(emptyMap()),
)
