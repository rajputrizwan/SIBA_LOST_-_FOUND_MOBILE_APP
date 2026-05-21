package edu.sibau.lostandfound.utils

object Constants {
    const val USERS_COLLECTION = "users"
    const val ITEMS_COLLECTION = "items"
    const val REPORTS_COLLECTION = "reports"
    const val SAVED_ITEMS_COLLECTION = "saved_items"

    const val TYPE_LOST = "Lost"
    const val TYPE_FOUND = "Found"

    const val STATUS_ACTIVE = "Active"
    const val STATUS_RESOLVED = "Resolved"

    const val ROLE_STUDENT = "student"
    const val ROLE_FACULTY = "faculty"
    const val ROLE_STAFF = "staff"
    const val ROLE_ADMIN = "admin"

    val categories = listOf(
        "ID Card",
        "Wallet",
        "Mobile",
        "Keys",
        "Books",
        "Electronics",
        "Bag",
        "Documents",
        "Other"
    )

    val locations = listOf(
        "Main Cafeteria",
        "Central Library",
        "Academic Block",
        "Computer Lab",
        "Auditorium",
        "Sports Complex",
        "Hostel",
        "Security Office",
        "Main Gate",
        "Other"
    )
}
