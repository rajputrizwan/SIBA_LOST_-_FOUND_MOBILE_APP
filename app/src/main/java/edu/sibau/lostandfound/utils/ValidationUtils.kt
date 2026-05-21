package edu.sibau.lostandfound.utils

object ValidationUtils {
    fun isValidEmail(email: String): Boolean {
        return email.trim().lowercase().endsWith("@iba-suk.edu.pk")
    }

    fun isValidPassword(password: String): Boolean {
        return password.length >= 6
    }

    fun isValidPhone(phone: String): Boolean {
        val digits = phone.filter { it.isDigit() }
        return digits.length in 10..13
    }

    fun required(value: String, fieldName: String): String? {
        return if (value.isBlank()) "$fieldName is required" else null
    }
}
