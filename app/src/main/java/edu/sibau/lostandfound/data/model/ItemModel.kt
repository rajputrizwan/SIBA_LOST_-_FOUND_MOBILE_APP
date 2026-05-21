package edu.sibau.lostandfound.data.model

data class ItemModel(
    val itemId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val type: String = "",
    val location: String = "",
    val date: String = "",
    val imageUrl: String = "",
    val postedByUserId: String = "",
    val postedByName: String = "",
    val contactNumber: String = "",
    val status: String = "Active",
    val isApproved: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
