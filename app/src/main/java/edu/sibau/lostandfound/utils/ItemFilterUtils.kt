package edu.sibau.lostandfound.utils

import edu.sibau.lostandfound.data.model.ItemModel
import java.util.Locale

object ItemFilterUtils {
    const val ALL_FILTER = "All"

    fun isAllFilter(value: String): Boolean {
        return normalize(value) == normalize(ALL_FILTER)
    }

    fun isActivePost(item: ItemModel): Boolean {
        return normalizedStatus(item).equals(Constants.STATUS_ACTIVE, ignoreCase = true)
    }

    fun isResolvedPost(item: ItemModel): Boolean {
        return normalizedStatus(item).equals(Constants.STATUS_RESOLVED, ignoreCase = true)
    }

    fun isFoundPost(item: ItemModel): Boolean {
        val normalizedType = normalize(item.type)
        val normalizedStatus = normalize(normalizedStatus(item))
        return normalizedType.contains("found") ||
            normalizedStatus.contains("found") ||
            isResolvedPost(item)
    }

    fun isVisibleOnHome(item: ItemModel, selectedType: String = ALL_FILTER): Boolean {
        return if (isFoundFilter(selectedType)) {
            isActivePost(item) || isFoundPost(item)
        } else {
            isActivePost(item)
        }
    }

    fun normalizedStatus(item: ItemModel): String {
        return item.status.ifBlank { Constants.STATUS_ACTIVE }.trim()
    }

    fun displayType(item: ItemModel): String {
        return when {
            isFoundPost(item) -> Constants.TYPE_FOUND
            normalize(item.type) == normalize(Constants.TYPE_LOST) -> Constants.TYPE_LOST
            item.type.isNotBlank() -> item.type.trim()
            else -> "Item"
        }
    }

    fun matchesQuery(item: ItemModel, query: String): Boolean {
        val tokens = query
            .trim()
            .split(Regex("\\s+"))
            .map(::normalize)
            .filter { it.isNotBlank() }

        if (tokens.isEmpty()) return true

        val searchableText = listOf(
            item.title,
            item.description,
            item.category,
            item.type,
            displayType(item),
            item.location,
            item.date,
            DateUtils.prettyDate(item.date),
            normalizedStatus(item),
            item.postedByName,
            item.contactNumber
        ).joinToString(" ").let(::normalize)

        return tokens.all { token -> searchableText.contains(token) }
    }

    fun matchesType(item: ItemModel, selectedType: String): Boolean {
        if (isAllFilter(selectedType)) return true

        val normalizedSelectedType = normalize(selectedType)
        val normalizedItemType = normalize(item.type)

        return when {
            isFoundFilter(selectedType) -> isFoundPost(item)
            normalizedSelectedType == normalize(Constants.TYPE_LOST) ->
                normalizedItemType.contains("lost") && !isResolvedPost(item)
            normalizedItemType.isBlank() -> false
            else -> normalizedItemType == normalizedSelectedType ||
                normalizedItemType.contains(normalizedSelectedType) ||
                normalizedSelectedType.contains(normalizedItemType)
        }
    }

    fun matchesStatus(item: ItemModel, selectedStatus: String): Boolean {
        return matchesExactFilter(normalizedStatus(item), selectedStatus)
    }

    fun matchesCategory(item: ItemModel, selectedCategory: String): Boolean {
        return matchesLooseFilter(item.category, selectedCategory)
    }

    fun matchesLocation(item: ItemModel, selectedLocation: String): Boolean {
        return matchesLooseFilter(item.location, selectedLocation)
    }

    private fun matchesExactFilter(value: String, selectedValue: String): Boolean {
        return isAllFilter(selectedValue) || normalize(value) == normalize(selectedValue)
    }

    private fun isFoundFilter(value: String): Boolean {
        return normalize(value) == normalize(Constants.TYPE_FOUND)
    }

    private fun matchesLooseFilter(value: String, selectedValue: String): Boolean {
        if (isAllFilter(selectedValue)) return true

        val normalizedValue = normalize(value)
        val normalizedSelectedValue = normalize(selectedValue)

        if (normalizedValue.isBlank() || normalizedSelectedValue.isBlank()) return false

        return normalizedValue == normalizedSelectedValue ||
            normalizedValue.contains(normalizedSelectedValue) ||
            normalizedSelectedValue.contains(normalizedValue)
    }

    private fun normalize(value: String): String {
        return value.trim().lowercase(Locale.ROOT)
    }
}
