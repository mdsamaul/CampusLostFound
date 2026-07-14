package com.campus.lostfound.data.model

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName

enum class ItemType { LOST, FOUND }
enum class ItemStatus { ACTIVE, RESOLVED }

/**
 * Firestore document: items/{itemId}
 */
data class Item(
    @get:Exclude var id: String = "",
    var title: String = "",
    var description: String = "",
    var category: String = "",
    var color: String = "",
    var type: String = ItemType.LOST.name,       // "LOST" or "FOUND"
    var status: String = ItemStatus.ACTIVE.name, // "ACTIVE" or "RESOLVED"
    var building: String = "",
    var imageUrls: List<String> = emptyList(),
    var ownerUid: String = "",
    var ownerName: String = "",
    var ownerPhotoUrl: String = "",
    var contactInfo: String = "",
    var createdAt: Long = System.currentTimeMillis(),
    var eventDate: Long = System.currentTimeMillis(),

    // Lower-cased tokens of title/description/category/color used for simple keyword search
    var searchKeywords: List<String> = emptyList()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "title" to title,
        "description" to description,
        "category" to category,
        "color" to color,
        "type" to type,
        "status" to status,
        "building" to building,
        "imageUrls" to imageUrls,
        "ownerUid" to ownerUid,
        "ownerName" to ownerName,
        "ownerPhotoUrl" to ownerPhotoUrl,
        "contactInfo" to contactInfo,
        "createdAt" to createdAt,
        "eventDate" to eventDate,
        "searchKeywords" to searchKeywords
    )

    /**
     * Simple, explainable similarity score against another item (0.0 - 1.0).
     * Used to suggest matching Lost items when a Found item is posted, and vice versa.
     * Weighted keyword overlap - no external AI API, fully deterministic.
     */
    fun similarityTo(other: Item): Double {
        var score = 0.0

        if (category.isNotBlank() && category.equals(other.category, ignoreCase = true)) {
            score += 0.35
        }
        if (color.isNotBlank() && color.equals(other.color, ignoreCase = true)) {
            score += 0.15
        }
        if (building.isNotBlank() && building.equals(other.building, ignoreCase = true)) {
            score += 0.10
        }

        val mySet = searchKeywords.toSet()
        val otherSet = other.searchKeywords.toSet()
        if (mySet.isNotEmpty() && otherSet.isNotEmpty()) {
            val intersection = mySet.intersect(otherSet).size.toDouble()
            val union = mySet.union(otherSet).size.toDouble()
            val jaccard = if (union > 0) intersection / union else 0.0
            score += jaccard * 0.40
        }

        return score.coerceIn(0.0, 1.0)
    }

    companion object {
        /** Builds normalized keyword tokens from title/description/category/color for search & matching. */
        fun buildKeywords(title: String, description: String, category: String, color: String): List<String> {
            val text = "$title $description $category $color".lowercase()
            return text.split(Regex("[^a-z0-9]+"))
                .filter { it.length > 2 }
                .distinct()
        }
    }
}
