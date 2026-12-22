package com.bageecha.platform

import android.content.Context
import com.bageecha.core.data.DocumentStore
import com.bageecha.core.data.SaveProblems
import com.bageecha.core.data.StoredDocument
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Cloud Firestore on Android. Firestore keeps its copy on the phone (on by default on Android), so
 * listeners answer from it at once and writes wait there while offline. Each write also schedules
 * [SyncWorker], which sends waiting writes once the phone is online, even if the app is closed.
 */
internal class FirestoreDocumentStore(
    private val context: Context,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : DocumentStore, SaveProblems {
    private val refused = mutableListOf<() -> Task<Void>>()
    override val failures = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun observeCollection(path: String): Flow<List<StoredDocument>> = callbackFlow {
        val registration = firestore.collection(path).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else if (snapshot != null) {
                trySend(snapshot.documents.map { it.toStored() })
            }
        }
        awaitClose { registration.remove() }
    }

    override fun observeDocument(path: String): Flow<StoredDocument?> = callbackFlow {
        val registration = firestore.document(path).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else {
                trySend(snapshot?.takeIf { it.exists() }?.toStored())
            }
        }
        awaitClose { registration.remove() }
    }

    override fun merge(path: String, fields: JsonObject) {
        @Suppress("UNCHECKED_CAST")
        val data = fields.toFirestore() as Map<String, Any?>
        write { firestore.document(path).set(data, SetOptions.merge()) }
    }

    override fun delete(path: String) = write { firestore.document(path).delete() }

    override fun newId(): String = firestore.collection(ID_COLLECTION).document().id

    override fun retry() {
        val again = synchronized(refused) { refused.toList().also { refused.clear() } }
        again.forEach { write(it) }
    }

    /** The phone's copy changes at once; the task finishes only when the cloud has the change. */
    private fun write(operation: () -> Task<Void>) {
        operation().addOnFailureListener {
            synchronized(refused) { refused += operation }
            failures.tryEmit(Unit)
        }
        SyncWorker.schedule(context)
    }

    private companion object {
        /** Only used to make ids; nothing is written there. */
        const val ID_COLLECTION = "ids"
    }
}

private fun DocumentSnapshot.toStored() = StoredDocument(id, data.orEmpty().toJson() as JsonObject)

private fun JsonElement.toFirestore(): Any? = when (this) {
    JsonNull -> null

    is JsonPrimitive -> when {
        isString -> content
        booleanOrNull != null -> booleanOrNull
        longOrNull != null -> longOrNull
        else -> doubleOrNull
    }

    is JsonArray -> map { it.toFirestore() }

    is JsonObject -> mapValues { it.value.toFirestore() }
}

private fun Any?.toJson(): JsonElement = when (this) {
    null -> JsonNull
    is String -> JsonPrimitive(this)
    is Boolean -> JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    is Timestamp -> JsonPrimitive(toDate().time)
    is Map<*, *> -> JsonObject(entries.associate { (key, value) -> key.toString() to value.toJson() })
    is List<*> -> JsonArray(map { it.toJson() })
    else -> JsonPrimitive(toString())
}
