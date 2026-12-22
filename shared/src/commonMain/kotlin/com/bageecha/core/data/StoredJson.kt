package com.bageecha.core.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

/** How documents turn into Kotlin classes and back. Unknown fields are skipped, nulls are written. */
val StoredJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = true
    coerceInputValues = true
}

inline fun <reified T> StoredDocument.decode(): T = StoredJson.decodeFromJsonElement(fields)

inline fun <reified T> T.toFields(): JsonObject = StoredJson.encodeToJsonElement(this).jsonObject

/** Reads an enum by name, falling back to [default] for a name this version doesn't know. */
inline fun <reified E : Enum<E>> enumOrDefault(name: String?, default: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: default
