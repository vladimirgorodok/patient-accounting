package com.mypractice.patients.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.google.firebase.firestore.FirebaseFirestore

object Db {
    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    fun newId(collectionPath: String): String = db.collection(collectionPath).document().id

    /** path = "coll/id" or "coll/id/sub/id" */
    fun set(path: String, data: Map<String, Any?>) {
        val p = path.split("/")
        db.collection(p.dropLast(1).joinToString("/")).document(p.last()).set(data)
    }

    fun delete(path: String) {
        val p = path.split("/")
        db.collection(p.dropLast(1).joinToString("/")).document(p.last()).delete()
    }
}

/** Live list of a collection (or subcollection) path, sorted in memory — data is small. */
@Composable
fun <T> useList(path: String, parse: (String, Map<String, Any?>) -> T): List<T> {
    var items by remember(path) { mutableStateOf<List<T>>(emptyList()) }
    DisposableEffect(path) {
        val reg = FirebaseFirestore.getInstance().collection(path)
            .addSnapshotListener { snap, _ ->
                items = snap?.documents?.mapNotNull { doc ->
                    @Suppress("UNCHECKED_CAST")
                    doc.data?.let { parse(doc.id, it as Map<String, Any?>) }
                } ?: emptyList()
            }
        onDispose { reg.remove() }
    }
    return items
}

/** Live single document; null while missing. Blank/invalid path yields null (new entity). */
@Composable
fun <T> useDoc(path: String, parse: (String, Map<String, Any?>) -> T): T? {
    var item by remember(path) { mutableStateOf<T?>(null) }
    val parts = path.split("/")
    val valid = parts.size % 2 == 0 && parts.all { it.isNotBlank() }
    DisposableEffect(path) {
        if (!valid) return@DisposableEffect onDispose { }
        val reg = FirebaseFirestore.getInstance()
            .collection(parts.dropLast(1).joinToString("/")).document(parts.last())
            .addSnapshotListener { doc, _ ->
                @Suppress("UNCHECKED_CAST")
                item = if (doc?.exists() == true) doc.data?.let { parse(doc.id, it as Map<String, Any?>) } else null
            }
        onDispose { reg.remove() }
    }
    return item
}
