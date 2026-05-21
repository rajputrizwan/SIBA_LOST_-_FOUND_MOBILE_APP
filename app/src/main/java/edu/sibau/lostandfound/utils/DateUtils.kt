package edu.sibau.lostandfound.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateUtils {
    private val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val displayFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    fun todayInput(): String = inputFormat.format(Date())

    fun formatMillis(millis: Long): String = inputFormat.format(Date(millis))

    fun prettyDate(value: String): String {
        return runCatching {
            val parsed = inputFormat.parse(value)
            if (parsed == null) value else displayFormat.format(parsed)
        }.getOrDefault(value)
    }
}
