package edu.sibau.lostandfound.data.model

data class SavedItemModel(
    val savedId: String = "",
    val userId: String = "",
    val itemId: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
