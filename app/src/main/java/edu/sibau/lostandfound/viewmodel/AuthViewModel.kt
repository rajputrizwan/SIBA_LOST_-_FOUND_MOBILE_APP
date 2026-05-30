package edu.sibau.lostandfound.viewmodel

import com.google.firebase.auth.FirebaseAuth
import edu.sibau.lostandfound.data.firebase.FirebaseService
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.sibau.lostandfound.data.model.UserModel
import edu.sibau.lostandfound.data.repository.AuthRepository
import edu.sibau.lostandfound.di.AppModule
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.utils.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository = AppModule.authRepository
) : ViewModel() {
    private val _authState = MutableStateFlow<Resource<UserModel?>?>(null)
    val authState: StateFlow<Resource<UserModel?>?> = _authState.asStateFlow()

    private val _resetState = MutableStateFlow<Resource<Unit>?>(null)
    val resetState: StateFlow<Resource<Unit>?> = _resetState.asStateFlow()

    private val _currentUser = MutableStateFlow<UserModel?>(null)
    val currentUser: StateFlow<UserModel?> = _currentUser.asStateFlow()

    private val _currentUserId = MutableStateFlow(authRepository.currentUserId().orEmpty())
    val currentUserIdState: StateFlow<String> = _currentUserId.asStateFlow()

    private val _authReady = MutableStateFlow(false)
    val authReadyState: StateFlow<Boolean> = _authReady.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        val userId = auth.currentUser
            ?.takeIf { it.isEmailVerified }
            ?.uid
            .orEmpty()
        _currentUserId.value = userId
        _authReady.value = true
        if (userId.isBlank()) {
            _currentUser.value = null
        } else if (_currentUser.value?.userId != userId) {
            checkAuth()
        }
    }

    init {
        if (FirebaseService.isConfigured()) {
            FirebaseService.auth.addAuthStateListener(authStateListener)
        }
    }

    fun isLoggedIn(): Boolean = authRepository.isLoggedIn()

    fun currentUserId(): String {
        val userId = _currentUserId.value.ifBlank { authRepository.currentUserId().orEmpty() }
        _currentUserId.value = userId
        return userId
    }

    fun checkAuth() {
        val userId = authRepository.currentUserId().orEmpty()
        _currentUserId.value = userId
        _authReady.value = true

        if (!authRepository.isLoggedIn()) {
            _currentUser.value = null
            return
        }

        viewModelScope.launch {
            when (val result = authRepository.getCurrentUserProfile()) {
                is Resource.Success -> _currentUser.value = result.data
                is Resource.Error -> _authState.value = result
                Resource.Loading -> Unit
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authState.value = Resource.Loading
            when (val result = authRepository.loginUser(email, password)) {
                is Resource.Success -> {
                    _currentUser.value = result.data
                    _currentUserId.value = result.data?.userId?.takeIf { it.isNotBlank() } ?: currentUserId()
                    _authState.value = result
                }
                is Resource.Error -> _authState.value = result
                Resource.Loading -> _authState.value = Resource.Loading
            }
        }
    }

    fun register(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
        cmsId: String,
        phoneNumber: String,
        campus: String,
        degree: String,
        program: String,
        specialization: String,
        semester: String,
        role: String = Constants.ROLE_STUDENT
    ) {
        viewModelScope.launch {
            _authState.value = Resource.Loading
            when (val result = authRepository.registerUser(
                fullName = fullName,
                email = email,
                password = password,
                confirmPassword = confirmPassword,
                cmsId = cmsId,
                phoneNumber = phoneNumber,
                campus = campus,
                degree = degree,
                program = program,
                specialization = specialization,
                semester = semester,
                role = role
            )) {
                is Resource.Success -> {
                    _currentUser.value = null
                    _currentUserId.value = ""
                    _authState.value = Resource.Success(result.data)
                }
                is Resource.Error -> _authState.value = result
                Resource.Loading -> _authState.value = Resource.Loading
            }
        }
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            _resetState.value = Resource.Loading
            _resetState.value = authRepository.resetPassword(email)
        }
    }

    fun logout() {
        authRepository.logout()
        _currentUser.value = null
        _currentUserId.value = ""
        _authState.value = null
    }

    fun clearAuthState() {
        _authState.value = null
    }

    fun clearResetState() {
        _resetState.value = null
    }

    override fun onCleared() {
        if (FirebaseService.isConfigured()) {
            FirebaseService.auth.removeAuthStateListener(authStateListener)
        }
        super.onCleared()
    }
}
