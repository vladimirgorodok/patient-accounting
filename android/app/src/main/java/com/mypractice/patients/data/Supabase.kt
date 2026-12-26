package com.mypractice.patients.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.util.UUID

// Supabase-backed data layer over the single `records` table (kind, data jsonb).
// Owns the same API the screens were using with Firestore.

private val json = Json { ignoreUnknownKeys = true }
private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

private data class PathInfo(val kind: String, val id: String?, val parentId: String?)

/**
 * App paths (unchanged from the Firestore layout):
 *   patients, patients/{id}
 *   patients/{patientId}/photos, patients/{patientId}/photos/{id}
 *   patients/{patientId}/requests, patients/{patientId}/requests/{id}
 *   sessions, sessions/{id}, methods, methods/{id}, requests, requests/{id}
 */
private fun parsePath(path: String): PathInfo? {
    val parts = path.trim('/').split('/').filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> null
        parts.size == 1 -> PathInfo(parts[0], null, null)
        parts.size == 2 -> PathInfo(parts[0], parts[1], null)
        parts.size == 3 && parts[0] == "patients" && parts[2] == "photos" ->
            PathInfo("patient_photos", null, parts[1])
        parts.size == 4 && parts[0] == "patients" && parts[2] == "photos" ->
            PathInfo("patient_photos", parts[3], parts[1])
        parts.size == 3 && parts[0] == "patients" && parts[2] == "requests" ->
            PathInfo("patient_requests", null, parts[1])
        parts.size == 4 && parts[0] == "patients" && parts[2] == "requests" ->
            PathInfo("patient_requests", parts[3], parts[1])
        else -> null
    }
}

private fun Any?.toJson(): JsonElement = when (this) {
    null -> JsonNull
    is JsonElement -> this
    is String -> JsonPrimitive(this)
    is Boolean -> JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    is Map<*, *> -> buildJsonObject { forEach { (k, v) -> put(k.toString(), v.toJson()) } }
    is Iterable<*> -> buildJsonArray { forEach { add(it.toJson()) } }
    else -> JsonPrimitive(toString())
}

private fun JsonElement?.toAny(): Any? = when (this) {
    null, is JsonNull -> null
    is JsonObject -> mapValues { it.value.toAny() }
    is JsonArray -> map { it.toAny() }
    is JsonPrimitive -> when {
        isString -> content
        booleanOrNull != null -> booleanOrNull
        longOrNull != null -> longOrNull
        doubleOrNull != null -> doubleOrNull
        else -> content
    }
}

private suspend fun fetchRows(info: PathInfo): List<Pair<String, Map<String, Any?>>> =
    withContext(Dispatchers.IO) {
        val id = info.id
        val res = supabase.from("records").select(Columns.list("id", "data")) {
            filter {
                eq("kind", info.kind)
                if (id != null) eq("id", id)
            }
        }
        val arr = json.parseToJsonElement(res.data).jsonArray
        arr.mapNotNull { el ->
            val o = el.jsonObject
            val rowId = o["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
            @Suppress("UNCHECKED_CAST")
            val data = (o["data"] as? JsonObject)?.toAny() as? Map<String, Any?> ?: emptyMap()
            rowId to data
        }.filter { (_, d) ->
            info.parentId == null || d["patientId"] == info.parentId
        }
    }

object Db {
    fun newId(collectionPath: String): String = UUID.randomUUID().toString()

    /** path = "coll/id" or "patients/{pid}/photos/{id}" (same paths as before). */
    fun set(path: String, data: Map<String, Any?>) {
        val info = parsePath(path) ?: return
        val id = info.id ?: newId(path)
        val full = if (info.parentId != null) data + mapOf("patientId" to info.parentId) else data
        ioScope.launch {
            runCatching {
                // Merge with the stored document so partial updates (e.g. methodIds)
                // never wipe fields written by another screen or by the web app.
                val existing = fetchRows(PathInfo(info.kind, id, null)).firstOrNull()?.second
                val merged: Map<String, Any?> = (existing ?: emptyMap()) + full
                val row = buildJsonObject {
                    put("id", id)
                    put("kind", info.kind)
                    put("data", merged.toJson())
                }
                supabase.from("records").upsert(row, onConflict = "id")
            }
        }
    }

    fun delete(path: String) {
        val info = parsePath(path) ?: return
        val id = info.id ?: return
        ioScope.launch {
            runCatching {
                supabase.from("records").delete {
                    filter { eq("id", id) }
                }
            }
        }
    }
}

/** Polling list of a collection (or subcollection) path; data is small. */
@Composable
fun <T> useList(path: String, parse: (String, Map<String, Any?>) -> T): List<T> {
    var items by remember(path) { mutableStateOf<List<T>>(emptyList()) }
    val info = remember(path) { parsePath(path) }
    LaunchedEffect(path) {
        if (info == null) return@LaunchedEffect
        while (isActive) {
            runCatching { fetchRows(info) }.onSuccess { rows ->
                items = rows.mapNotNull { (id, m) ->
                    runCatching { parse(id, m) }.getOrNull()
                }
            }
            delay(2000)
        }
    }
    return items
}

/** Polling single document; null while missing. Blank/invalid path yields null. */
@Composable
fun <T> useDoc(path: String, parse: (String, Map<String, Any?>) -> T): T? {
    var item by remember(path) { mutableStateOf<T?>(null) }
    val info = remember(path) { if (path.isBlank()) null else parsePath(path) }
    LaunchedEffect(path) {
        if (info == null || info.id == null) return@LaunchedEffect
        while (isActive) {
            runCatching { fetchRows(info) }.onSuccess { rows ->
                val first = rows.firstOrNull()
                if (first != null) {
                    runCatching { parse(first.first, first.second) }.onSuccess { item = it }
                } else {
                    item = null
                }
            }
            delay(2000)
        }
    }
    return item
}
