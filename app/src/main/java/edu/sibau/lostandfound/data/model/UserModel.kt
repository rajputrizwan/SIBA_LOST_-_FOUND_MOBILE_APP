package edu.sibau.lostandfound.data.model

data class UserModel(
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val cmsId: String = "",
    val phoneNumber: String = "",
    val campus: String = "",
    val degree: String = "",
    val program: String = "",
    val specialization: String = "",
    val department: String = "",
    val degreeProgram: String = "",
    val semester: String = "",
    val role: String = "student",
    val profileImageUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
