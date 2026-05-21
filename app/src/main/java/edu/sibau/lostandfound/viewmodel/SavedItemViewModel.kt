package edu.sibau.lostandfound.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.sibau.lostandfound.data.model.ItemModel
import edu.sibau.lostandfound.data.repository.SavedItemRepository
import edu.sibau.lostandfound.di.AppModule
import edu.sibau.lostandfound.utils.Resource
import edu.sibau.lostandfound.utils.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SavedItemViewModel(
    private val savedItemRepository: SavedItemRepository = AppModule.savedItemRepository
) : ViewModel() {
    private val _savedItemsState = MutableStateFlow(UiState<List<ItemModel>>())
    val savedItemsState: StateFlow<UiState<List<ItemModel>>> = _savedItemsState.asStateFlow()

    private val _isSaved = MutableStateFlow(false)
    val isSaved: StateFlow<Boolean> = _isSaved.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun loadSavedItems(userId: String) {
        viewModelScope.launch {
            _savedItemsState.value = UiState(isLoading = true)
            when (val result = savedItemRepository.getSavedItems(userId)) {
                is Resource.Success -> _savedItemsState.value = UiState(data = result.data)
                is Resource.Error -> _savedItemsState.value = UiState(message = result.message)
                Resource.Loading -> _savedItemsState.value = UiState(isLoading = true)
            }
        }
    }

    fun checkSaved(userId: String, itemId: String) {
        viewModelScope.launch {
            when (val result = savedItemRepository.isSaved(userId, itemId)) {
                is Resource.Success -> _isSaved.value = result.data
                is Resource.Error -> _message.value = result.message
                Resource.Loading -> Unit
            }
        }
    }

    fun toggleSaved(userId: String, itemId: String) {
        viewModelScope.launch {
            when (val result = savedItemRepository.toggleSavedItem(userId, itemId)) {
                is Resource.Success -> {
                    _isSaved.value = result.data
                    _message.value = if (result.data) "Item saved" else "Item removed from saved"
                    loadSavedItems(userId)
                }
                is Resource.Error -> _message.value = result.message
                Resource.Loading -> Unit
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
