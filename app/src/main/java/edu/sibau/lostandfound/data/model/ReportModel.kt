package edu.sibau.lostandfound.data.model

data class ReportModel(
    val reportId: String = "",
    val itemId: String = "",
    val reportedByUserId: String = "",
    val reason: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
