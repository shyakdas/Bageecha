package com.bageecha.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonObject

/** One stored document: its id and its fields. */
data class StoredDocument(
    val id: String,
    val fields: JsonObject,
)

/**
 * The owner's cloud database (Cloud Firestore on Android and iOS). Firestore keeps a copy of the
 * owner's documents on the phone, so reads work offline and writes are kept on the phone until it
 * is back online. Paths are slash-separated, such as `users/abc/plants`.
 *
 * Fields are plain JSON values: strings, whole numbers, decimals, booleans, null, lists and objects.
 * Times are stored as epoch milliseconds.
 */
interface DocumentStore {
    /** Every document in a collection, again each time one changes. */
    fun observeCollection(path: String): Flow<List<StoredDocument>>

    /** One document, or null while it doesn't exist. */
    fun observeDocument(path: String): Flow<StoredDocument?>

    /**
     * Writes [fields] into the document, creating it if needed and keeping fields not named here.
     * Returns at once: the phone's copy changes straight away and the cloud catches up.
     */
    fun merge(path: String, fields: JsonObject)

    /** Deletes the document. Returns at once, like [merge]. */
    fun delete(path: String)

    /** A new random document id, made on the phone. */
    fun newId(): String
}
