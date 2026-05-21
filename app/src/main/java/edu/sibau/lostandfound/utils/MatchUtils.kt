package edu.sibau.lostandfound.utils

import edu.sibau.lostandfound.data.model.ItemModel
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.absoluteValue

data class ItemMatch(
    val item: ItemModel,
    val score: Int,
    val reasons: List<String>
)

object MatchUtils {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val ignoredWords = setOf(
        "a",
        "an",
        "and",
        "at",
        "found",
        "i",
        "in",
        "item",
        "lost",
        "my",
        "near",
        "of",
        "the",
        "with"
    )

    fun findMatches(target: ItemModel, items: List<ItemModel>, limit: Int = 5): List<ItemMatch> {
        if (target.itemId.isBlank()) return emptyList()

        return items.asSequence()
            .filter { candidate ->
                candidate.itemId != target.itemId &&
                    candidate.type != target.type &&
                    candidate.status == Constants.STATUS_ACTIVE &&
                    candidate.isApproved
            }
            .mapNotNull { candidate ->
                val match = scoreMatch(target, candidate)
                match.takeIf { it.score >= 35 }
            }
            .sortedWith(compareByDescending<ItemMatch> { it.score }.thenByDescending { it.item.createdAt })
            .take(limit)
            .toList()
    }

    private fun scoreMatch(target: ItemModel, candidate: ItemModel): ItemMatch {
        var score = 0
        val reasons = mutableListOf<String>()

        if (target.category.equals(candidate.category, ignoreCase = true)) {
            score += 40
            reasons += "same category"
        }

        val locationOverlap = tokenOverlap(target.location, candidate.location)
        if (locationOverlap >= 2) {
            score += 20
            reasons += "similar location"
        } else if (locationOverlap == 1) {
            score += 10
            reasons += "nearby location keyword"
        }

        val textOverlap = tokenOverlap(
            "${target.title} ${target.description}",
            "${candidate.title} ${candidate.description}"
        )
        if (textOverlap >= 3) {
            score += 25
            reasons += "similar description"
        } else if (textOverlap == 2) {
            score += 16
            reasons += "matching keywords"
        } else if (textOverlap == 1) {
            score += 8
            reasons += "one shared keyword"
        }

        val daysApart = daysApart(target.date, candidate.date)
        when {
            daysApart == null -> Unit
            daysApart <= 1 -> {
                score += 15
                reasons += "same date range"
            }
            daysApart <= 7 -> {
                score += 9
                reasons += "same week"
            }
        }

        return ItemMatch(
            item = candidate,
            score = score.coerceAtMost(100),
            reasons = reasons
        )
    }

    private fun tokenOverlap(first: String, second: String): Int {
        val firstTokens = tokens(first)
        val secondTokens = tokens(second)
        return firstTokens.intersect(secondTokens).size
    }

    private fun tokens(value: String): Set<String> {
        return value
            .lowercase()
            .split(Regex("[^a-z0-9]+"))
            .map { it.trim() }
            .filter { it.length >= 3 && it !in ignoredWords }
            .toSet()
    }

    private fun daysApart(first: String, second: String): Long? {
        val firstDate = runCatching { dateFormat.parse(first) }.getOrNull() ?: return null
        val secondDate = runCatching { dateFormat.parse(second) }.getOrNull() ?: return null
        val diff = firstDate.time - secondDate.time
        return TimeUnit.MILLISECONDS.toDays(diff).absoluteValue
    }
}
