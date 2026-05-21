package edu.sibau.lostandfound.utils

data class UiState<T>(
    val isLoading: Boolean = false,
    val data: T? = null,
    val message: String? = null
)
