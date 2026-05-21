package edu.sibau.lostandfound.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.sibau.lostandfound.data.model.ItemModel
import edu.sibau.lostandfound.data.model.UserModel
import edu.sibau.lostandfound.data.repository.ItemRepository
import edu.sibau.lostandfound.data.repository.ReportRepository
import edu.sibau.lostandfound.data.repository.UserRepository
import edu.sibau.lostandfound.di.AppModule
import edu.sibau.lostandfound.utils.ItemMatch
import edu.sibau.lostandfound.utils.Resource
import edu.sibau.lostandfound.utils.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ItemViewModel(
    private val itemRepository: ItemRepository = AppModule.itemRepository,
    private val reportRepository: ReportRepository = AppModule.reportRepository,
    private val userRepository: UserRepository = AppModule.userRepository
) : ViewModel() {
    private val _selectedItemState = MutableStateFlow<Resource<ItemModel?>?>(null)
    val selectedItemState: StateFlow<Resource<ItemModel?>?> = _selectedItemState.asStateFlow()

    private val _operationState = MutableStateFlow<Resource<Unit>?>(null)
    val operationState: StateFlow<Resource<Unit>?> = _operationState.asStateFlow()

    private val _operationMessage = MutableStateFlow<String?>(null)
    val operationMessage: StateFlow<String?> = _operationMessage.asStateFlow()

    private val _reportState = MutableStateFlow<Resource<Unit>?>(null)
    val reportState: StateFlow<Resource<Unit>?> = _reportState.asStateFlow()

    private val _userItemsState = MutableStateFlow(UiState<List<ItemModel>>())
    val userItemsState: StateFlow<UiState<List<ItemModel>>> = _userItemsState.asStateFlow()

    private val _possibleMatchesState = MutableStateFlow(UiState<List<ItemMatch>>())
    val possibleMatchesState: StateFlow<UiState<List<ItemMatch>>> = _possibleMatchesState.asStateFlow()

    private val _posterProfileState = MutableStateFlow(UiState<UserModel>())
    val posterProfileState: StateFlow<UiState<UserModel>> = _posterProfileState.asStateFlow()

    fun loadItem(itemId: String) {
        viewModelScope.launch {
            _selectedItemState.value = Resource.Loading
            _possibleMatchesState.value = UiState()
            _posterProfileState.value = UiState()
            val itemResult = itemRepository.getItemById(itemId)
            _selectedItemState.value = itemResult
            val item = (itemResult as? Resource.Success)?.data ?: return@launch
            loadPosterProfile(item.postedByUserId)
            loadPossibleMatches(item)
        }
    }

    private suspend fun loadPosterProfile(userId: String) {
        if (userId.isBlank()) {
            _posterProfileState.value = UiState()
            return
        }

        _posterProfileState.value = UiState(isLoading = true)
        _posterProfileState.value = when (val result = userRepository.getUser(userId)) {
            is Resource.Success -> UiState(data = result.data)
            is Resource.Error -> UiState(message = result.message)
            Resource.Loading -> UiState(isLoading = true)
        }
    }

    private suspend fun loadPossibleMatches(item: ItemModel) {
        _possibleMatchesState.value = UiState(isLoading = true)
        _possibleMatchesState.value = when (val result = itemRepository.getPossibleMatches(item)) {
            is Resource.Success -> UiState(data = result.data)
            is Resource.Error -> UiState(message = result.message)
            Resource.Loading -> UiState(isLoading = true)
        }
    }

    fun loadUserItems(userId: String) {
        viewModelScope.launch {
            _userItemsState.value = UiState(isLoading = true)
            when (val result = itemRepository.getItemsByUser(userId)) {
                is Resource.Success -> _userItemsState.value = UiState(data = result.data)
                is Resource.Error -> _userItemsState.value = UiState(message = result.message)
                Resource.Loading -> _userItemsState.value = UiState(isLoading = true)
            }
        }
    }

    fun addItem(item: ItemModel, imageUri: Uri? = null) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading
            _operationState.value = when (val result = itemRepository.addItem(item, imageUri)) {
                is Resource.Success -> Resource.Success(Unit)
                is Resource.Error -> result
                Resource.Loading -> Resource.Loading
            }
        }
    }

    fun updateItem(item: ItemModel, imageUri: Uri? = null) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading
            _operationState.value = when (val result = itemRepository.updateItem(item, imageUri)) {
                is Resource.Success -> {
                    _selectedItemState.value = Resource.Success(result.data)
                    loadPossibleMatches(result.data)
                    Resource.Success(Unit)
                }
                is Resource.Error -> result
                Resource.Loading -> Resource.Loading
            }
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading
            _operationState.value = itemRepository.deleteItem(itemId)
        }
    }

    fun markResolved(itemId: String) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading
            _operationState.value = when (val result = itemRepository.markItemResolved(itemId)) {
                is Resource.Success -> {
                    loadItem(itemId)
                    _operationMessage.value = "Post updated."
                    Resource.Success(Unit)
                }
                is Resource.Error -> result
                Resource.Loading -> Resource.Loading
            }
        }
    }

    fun reopenItem(itemId: String) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading
            _operationState.value = when (val result = itemRepository.reopenItem(itemId)) {
                is Resource.Success -> {
                    loadItem(itemId)
                    _operationMessage.value = "Post moved back to active."
                    Resource.Success(Unit)
                }
                is Resource.Error -> result
                Resource.Loading -> Resource.Loading
            }
        }
    }

    fun reportItem(itemId: String, userId: String, reason: String) {
        viewModelScope.launch {
            _reportState.value = Resource.Loading
            _reportState.value = when (val result = reportRepository.reportItem(itemId, userId, reason)) {
                is Resource.Success -> Resource.Success(Unit)
                is Resource.Error -> result
                Resource.Loading -> Resource.Loading
            }
        }
    }

    fun clearOperationState() {
        _operationState.value = null
    }

    fun clearOperationMessage() {
        _operationMessage.value = null
    }

    fun clearReportState() {
        _reportState.value = null
    }
}
