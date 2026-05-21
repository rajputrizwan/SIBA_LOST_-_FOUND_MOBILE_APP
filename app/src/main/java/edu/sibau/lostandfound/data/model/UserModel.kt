package edu.sibau.lostandfound.data.model

data class UserModel(
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val department: String = "",
    val semester: String = "",
    val role: String = "student",
    val profileImageUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
