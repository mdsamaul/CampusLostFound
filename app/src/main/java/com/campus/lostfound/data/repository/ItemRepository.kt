package com.campus.lostfound.data.repository

import android.net.Uri
import com.campus.lostfound.data.firebase.FirestorePaths
import com.campus.lostfound.data.firebase.StoragePaths
import com.campus.lostfound.data.model.Item
import com.campus.lostfound.data.model.ItemStatus
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ItemRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    private val itemsRef get() = db.collection(FirestorePaths.ITEMS)

    /** Uploads a single image to Firebase Storage and returns its download URL. */
    suspend fun uploadImage(localUri: Uri, ownerUid: String): Result<String> {
        return try {
            val fileName = "${UUID.randomUUID()}.jpg"
            val ref = storage.reference.child("${StoragePaths.ITEM_IMAGES}/$ownerUid/$fileName")
            ref.putFile(localUri).await()
            val url = ref.downloadUrl.await().toString()
            Result.success(url)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadImages(localUris: List<Uri>, ownerUid: String): Result<List<String>> {
        return try {
            val urls = mutableListOf<String>()
            for (uri in localUris) {
                val result = uploadImage(uri, ownerUid)
                result.getOrNull()?.let { urls.add(it) } ?: return Result.failure(
                    result.exceptionOrNull() ?: Exception("Image upload failed")
                )
            }
            Result.success(urls)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Creates a new item document. Returns the created item with its generated id. */
    suspend fun createItem(item: Item): Result<Item> {
        return try {
            val keywords = Item.buildKeywords(item.title, item.description, item.category, item.color)
            val toSave = item.copy(searchKeywords = keywords)
            val docRef = itemsRef.document()
            val withId = toSave.copy(id = docRef.id)
            docRef.set(withId.toMap()).await()
            Result.success(withId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateItem(item: Item): Result<Unit> {
        return try {
            val keywords = Item.buildKeywords(item.title, item.description, item.category, item.color)
            val toSave = item.copy(searchKeywords = keywords)
            itemsRef.document(item.id).set(toSave.toMap()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteItem(itemId: String): Result<Unit> {
        return try {
            itemsRef.document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markResolved(itemId: String): Result<Unit> {
        return try {
            itemsRef.document(itemId).update("status", ItemStatus.RESOLVED.name).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getItem(itemId: String): Result<Item> {
        return try {
            val snap = itemsRef.document(itemId).get().await()
            val item = snap.toObject(Item::class.java)?.copy(id = snap.id)
                ?: return Result.failure(Exception("Item not found"))
            Result.success(item)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Returns the most recent active items, newest first. */
    suspend fun getRecentItems(limit: Long = 50): Result<List<Item>> {
        return try {
            val snap = itemsRef
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .await()
            Result.success(snap.documents.mapNotNull { it.toObject(Item::class.java)?.copy(id = it.id) })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getItemsByOwner(uid: String): Result<List<Item>> {
        return try {
            val snap = itemsRef.whereEqualTo("ownerUid", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .await()
            Result.success(snap.documents.mapNotNull { it.toObject(Item::class.java)?.copy(id = it.id) })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Client-side keyword + filter search over recent items.
     * Firestore doesn't support full-text search natively, so we fetch a bounded
     * recent window and filter/rank in-memory using the same keyword tokens
     * used for similarity matching. Fine for a campus-scale dataset.
     */
    suspend fun searchItems(
        query: String,
        type: String? = null,       // "LOST" / "FOUND" / null = both
        category: String? = null,
        building: String? = null,
        status: String? = ItemStatus.ACTIVE.name
    ): Result<List<Item>> {
        return try {
            var q: Query = itemsRef
            if (status != null) q = q.whereEqualTo("status", status)
            if (type != null) q = q.whereEqualTo("type", type)

            val snap = q.orderBy("createdAt", Query.Direction.DESCENDING).limit(200).get().await()
            var items = snap.documents.mapNotNull { it.toObject(Item::class.java)?.copy(id = it.id) }

            if (!category.isNullOrBlank()) {
                items = items.filter { it.category.equals(category, ignoreCase = true) }
            }
            if (!building.isNullOrBlank()) {
                items = items.filter { it.building.equals(building, ignoreCase = true) }
            }
            if (query.isNotBlank()) {
                val tokens = Item.buildKeywords(query, "", "", "")
                items = items.filter { item ->
                    tokens.any { token -> item.searchKeywords.any { it.contains(token) } } ||
                        item.title.contains(query, ignoreCase = true)
                }
            }
            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Finds candidate matches for [item] from the opposite type (LOST<->FOUND),
     * ranked by the deterministic similarity algorithm defined on Item.
     * No external AI API - pure keyword/category/color scoring.
     */
    suspend fun findSimilarItems(item: Item, minScore: Double = 0.3, limit: Int = 10): Result<List<Pair<Item, Double>>> {
        return try {
            val oppositeType = if (item.type == "LOST") "FOUND" else "LOST"
            val snap = itemsRef
                .whereEqualTo("type", oppositeType)
                .whereEqualTo("status", ItemStatus.ACTIVE.name)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .get()
                .await()

            val candidates = snap.documents.mapNotNull { it.toObject(Item::class.java)?.copy(id = it.id) }
            val ranked = candidates
                .map { it to item.similarityTo(it) }
                .filter { it.second >= minScore }
                .sortedByDescending { it.second }
                .take(limit)

            Result.success(ranked)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
