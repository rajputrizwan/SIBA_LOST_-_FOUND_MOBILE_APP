package edu.sibau.lostandfound.data.repository

import com.google.firebase.auth.FirebaseAuthException
import edu.sibau.lostandfound.data.firebase.FirebaseService
import edu.sibau.lostandfound.data.model.UserModel
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.utils.Resource
import edu.sibau.lostandfound.utils.ValidationUtils
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val userRepository: UserRepository = UserRepository()
) {
    fun isLoggedIn(): Boolean {
        if (!FirebaseService.isConfigured()) return false
        return runCatching {
            val user = FirebaseService.auth.currentUser
            if (user != null && !user.isEmailVerified) {
                FirebaseService.auth.signOut()
                false
            } else {
                user != null
            }
        }.getOrDefault(false)
    }

    fun currentUserId(): String? {
        if (!FirebaseService.isConfigured()) return null
        return runCatching {
            val user = FirebaseService.auth.currentUser
            if (user != null && !user.isEmailVerified) {
                FirebaseService.auth.signOut()
                null
            } else {
                user?.uid
            }
        }.getOrNull()
    }

    suspend fun registerUser(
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
    ): Resource<UserModel> {
        val cleanEmail = email.trim().lowercase()
        val cleanCmsId = cmsId.trim()
        val cleanCampus = campus.trim()
        val cleanDegree = degree.trim()
        val cleanProgram = program.trim()
        val cleanSpecialization = specialization.trim()

        if (fullName.isBlank()) return Resource.Error("Enter your full name.")
        if (cleanEmail.isBlank()) return Resource.Error("Enter your university email.")
        if (!ValidationUtils.isValidEmail(cleanEmail)) {
            return Resource.Error("Use your Sukkur IBA email ending with @iba-suk.edu.pk.")
        }
        if (password.isBlank()) return Resource.Error("Enter your password.")
        if (confirmPassword.isBlank()) return Resource.Error("Confirm your password.")
        if (password != confirmPassword) return Resource.Error("Passwords do not match.")
        if (!ValidationUtils.isValidPassword(password)) {
            return Resource.Error("Password must be at least 6 characters.")
        }
        if (cleanCmsId.isBlank()) return Resource.Error("Please enter your CMS ID.")
        if (!ValidationUtils.isValidPhone(phoneNumber)) {
            return Resource.Error("Enter a valid phone number.")
        }
        if (cleanCampus.isBlank()) return Resource.Error("Select your campus.")
        if (cleanDegree.isBlank()) return Resource.Error("Select your degree.")
        if (cleanProgram.isBlank()) return Resource.Error("Select your program.")
        if (semester.isBlank()) return Resource.Error("Enter your semester or designation.")
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())

        return try {
            val result = FirebaseService.auth
                .createUserWithEmailAndPassword(cleanEmail, password)
                .await()
            val authUser = result.user ?: return Resource.Error("Registration failed")
            val userId = authUser.uid
            val user = UserModel(
                userId = userId,
                fullName = fullName.trim(),
                email = cleanEmail,
                cmsId = cleanCmsId,
                phoneNumber = phoneNumber.trim(),
                campus = cleanCampus,
                degree = cleanDegree,
                program = cleanProgram,
                specialization = cleanSpecialization,
                department = cleanProgram,
                degreeProgram = formatDegreeProgram(cleanDegree, cleanProgram, cleanSpecialization),
                semester = semester.trim(),
                role = role
            )

            try {
                authUser.sendEmailVerification().await()
            } catch (exception: Exception) {
                runCatching { authUser.delete().await() }
                runCatching { FirebaseService.auth.signOut() }
                return Resource.Error(verificationEmailMessage(exception))
            }

            when (val profileResult = userRepository.createUser(user)) {
                is Resource.Success -> {
                    FirebaseService.auth.signOut()
                    Resource.Success(profileResult.data)
                }
                is Resource.Error -> {
                    runCatching { authUser.delete().await() }
                    runCatching { FirebaseService.auth.signOut() }
                    profileResult
                }
                Resource.Loading -> {
                    runCatching { authUser.delete().await() }
                    runCatching { FirebaseService.auth.signOut() }
                    Resource.Error("Registration is still loading")
                }
            }
        } catch (exception: Exception) {
            runCatching { FirebaseService.auth.signOut() }
            Resource.Error(registerErrorMessage(exception))
        }
    }

    suspend fun loginUser(email: String, password: String): Resource<UserModel?> {
        val cleanEmail = email.trim().lowercase()

        if (cleanEmail.isBlank()) return Resource.Error("Enter your university email.")
        if (!ValidationUtils.isValidEmail(cleanEmail)) {
            return Resource.Error("Use your Sukkur IBA email ending with @iba-suk.edu.pk.")
        }
        if (password.isBlank()) return Resource.Error("Enter your password.")
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())

        return try {
            val result = FirebaseService.auth
                .signInWithEmailAndPassword(cleanEmail, password)
                .await()
            val authUser = result.user ?: return Resource.Error("Login failed")
            authUser.reload().await()
            val refreshedUser = FirebaseService.auth.currentUser ?: authUser
            if (!refreshedUser.isEmailVerified) {
                FirebaseService.auth.signOut()
                return Resource.Error("Please verify your email before logging in.")
            }
            val userId = refreshedUser.uid
            userRepository.getUser(userId)
        } catch (exception: Exception) {
            Resource.Error(loginErrorMessage(exception))
        }
    }

    suspend fun resetPassword(email: String): Resource<Unit> {
        val cleanEmail = email.trim().lowercase()

        if (cleanEmail.isBlank()) return Resource.Error("Enter your university email.")
        if (!ValidationUtils.isValidEmail(cleanEmail)) {
            return Resource.Error("Use your Sukkur IBA email ending with @iba-suk.edu.pk.")
        }
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())

        return try {
            FirebaseService.auth.sendPasswordResetEmail(cleanEmail).await()
            Resource.Success(Unit)
        } catch (exception: Exception) {
            Resource.Error(resetPasswordErrorMessage(exception))
        }
    }

    suspend fun getCurrentUserProfile(): Resource<UserModel?> {
        val userId = currentUserId() ?: return Resource.Success(null)
        return userRepository.getUser(userId)
    }

    fun logout(): Resource<Unit> {
        if (!FirebaseService.isConfigured()) return Resource.Success(Unit)
        return try {
            FirebaseService.auth.signOut()
            Resource.Success(Unit)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not log out")
        }
    }

    private fun loginErrorMessage(exception: Exception): String {
        return when ((exception as? FirebaseAuthException)?.errorCode) {
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_WRONG_PASSWORD",
            "ERROR_USER_NOT_FOUND",
            "ERROR_INVALID_EMAIL" -> "Incorrect email or password. Please check your credentials and try again."
            "ERROR_USER_DISABLED" -> "This account has been disabled. Please contact the app administrator."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many failed login attempts. Please wait a few minutes and try again."
            "ERROR_NETWORK_REQUEST_FAILED" -> "Network error. Check your internet connection and try again."
            else -> fallbackAuthMessage(
                exception = exception,
                fallback = "Could not log in. Please try again."
            )
        }
    }

    private fun registerErrorMessage(exception: Exception): String {
        return when ((exception as? FirebaseAuthException)?.errorCode) {
            "ERROR_EMAIL_ALREADY_IN_USE" -> "An account already exists for this university email. Please log in instead."
            "ERROR_INVALID_EMAIL" -> "Enter a valid Sukkur IBA university email address."
            "ERROR_WEAK_PASSWORD" -> "Choose a stronger password with at least 6 characters."
            "ERROR_OPERATION_NOT_ALLOWED" -> "Email/password sign up is not enabled in Firebase Authentication."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many signup attempts. Please wait a few minutes and try again."
            "ERROR_NETWORK_REQUEST_FAILED" -> "Network error. Check your internet connection and try again."
            else -> fallbackAuthMessage(
                exception = exception,
                fallback = "Could not create your account. Please try again."
            )
        }
    }

    private fun resetPasswordErrorMessage(exception: Exception): String {
        return when ((exception as? FirebaseAuthException)?.errorCode) {
            "ERROR_USER_NOT_FOUND" -> "No account was found for this university email."
            "ERROR_INVALID_EMAIL" -> "Enter a valid Sukkur IBA university email address."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many reset requests. Please wait a few minutes and try again."
            "ERROR_NETWORK_REQUEST_FAILED" -> "Network error. Check your internet connection and try again."
            else -> fallbackAuthMessage(
                exception = exception,
                fallback = "Could not send the password reset email. Please try again."
            )
        }
    }

    private fun verificationEmailMessage(exception: Exception): String {
        return when ((exception as? FirebaseAuthException)?.errorCode) {
            "ERROR_TOO_MANY_REQUESTS" -> "Too many verification email requests. Please wait a few minutes and try again."
            "ERROR_NETWORK_REQUEST_FAILED" -> "Verification email failed to send. Check your internet connection and try again."
            else -> fallbackAuthMessage(
                exception = exception,
                fallback = "Verification email failed to send. Please try again."
            )
        }
    }

    private fun fallbackAuthMessage(exception: Exception, fallback: String): String {
        val message = exception.localizedMessage.orEmpty()
        return when {
            message.contains("auth credential", ignoreCase = true) ||
                message.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ->
                "Incorrect email or password. Please check your credentials and try again."
            message.contains("network", ignoreCase = true) ->
                "Network error. Check your internet connection and try again."
            message.contains("too many", ignoreCase = true) ->
                "Too many attempts. Please wait a few minutes and try again."
            message.contains("already", ignoreCase = true) && message.contains("email", ignoreCase = true) ->
                "An account already exists for this university email. Please log in instead."
            message.contains("password", ignoreCase = true) && message.contains("weak", ignoreCase = true) ->
                "Choose a stronger password with at least 6 characters."
            else -> fallback
        }
    }

    private fun formatDegreeProgram(degree: String, program: String, specialization: String): String {
        val base = "$degree $program".trim()
        return if (specialization.isBlank()) base else "$base - $specialization"
    }
}
