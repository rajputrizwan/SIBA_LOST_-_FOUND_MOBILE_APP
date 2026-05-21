package edu.sibau.lostandfound.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.sibau.lostandfound.data.model.UserModel
import edu.sibau.lostandfound.data.repository.UserRepository
import edu.sibau.lostandfound.di.AppModule
import edu.sibau.lostandfound.utils.Resource
import edu.sibau.lostandfound.utils.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val userRepository: UserRepository = AppModule.userRepository
) : ViewModel() {
    private val _profileState = MutableStateFlow(UiState<UserModel>())
    val profileState: StateFlow<UiState<UserModel>> = _profileState.asStateFlow()

    private val _operationState = MutableStateFlow<Resource<Unit>?>(null)
    val operationState: StateFlow<Resource<Unit>?> = _operationState.asStateFlow()

    fun loadProfile(userId: String) {
        viewModelScope.launch {
            _profileState.value = _profileState.value.copy(isLoading = true, message = null)
            when (val result = userRepository.getUser(userId)) {
                is Resource.Success -> _profileState.value = UiState(data = result.data)
                is Resource.Error -> _profileState.value = UiState(message = result.message)
                Resource.Loading -> _profileState.value = _profileState.value.copy(isLoading = true)
            }
        }
    }

    fun updateProfile(user: UserModel, profileImageUri: Uri? = null) {
        viewModelScope.launch {
            _operationState.value = Resource.Loading
            _operationState.value = when (val result = userRepository.updateUser(user, profileImageUri)) {
                is Resource.Success -> {
                    _profileState.value = UiState(data = result.data)
                    Resource.Success(Unit)
                }
                is Resource.Error -> result
                Resource.Loading -> Resource.Loading
            }
        }
    }

    fun clearOperationState() {
        _operationState.value = null
    }
}
