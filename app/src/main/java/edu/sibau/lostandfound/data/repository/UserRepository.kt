package edu.sibau.lostandfound.data.repository

import android.net.Uri
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.storageMetadata
import edu.sibau.lostandfound.data.firebase.FirebaseService
import edu.sibau.lostandfound.data.model.UserModel
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.utils.Resource
import kotlinx.coroutines.tasks.await

class UserRepository {
    suspend fun createUser(user: UserModel): Resource<UserModel> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())

        return try {
            FirebaseService.firestore
                .collection(Constants.USERS_COLLECTION)
                .document(user.userId)
                .set(user)
                .await()
            Resource.Success(user)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not create user profile")
        }
    }

    suspend fun getUser(userId: String): Resource<UserModel?> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())

        return try {
            val snapshot = FirebaseService.firestore
                .collection(Constants.USERS_COLLECTION)
                .document(userId)
                .get()
                .await()
            Resource.Success(snapshot.toObject(UserModel::class.java))
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not load user profile")
        }
    }

    suspend fun updateUser(user: UserModel, profileImageUri: Uri? = null): Resource<UserModel> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (user.userId.isBlank()) return Resource.Error("User id is missing")

        return try {
            val authUserId = FirebaseService.auth.currentUser?.uid
                ?: return Resource.Error("Please log in again before updating your profile.")
            if (authUserId != user.userId) {
                return Resource.Error("You can only update your own profile.")
            }

            val profileImageUrl = if (profileImageUri == null) {
                user.profileImageUrl
            } else {
                uploadProfilePhoto(user.userId, profileImageUri)
            }
            val updatedUser = user.copy(profileImageUrl = profileImageUrl)

            FirebaseService.firestore
                .collection(Constants.USERS_COLLECTION)
                .document(updatedUser.userId)
                .set(updatedUser)
                .await()
            Resource.Success(updatedUser)
        } catch (exception: Exception) {
            Resource.Error(profileUpdateMessage(exception))
        }
    }

    private suspend fun uploadProfilePhoto(userId: String, imageUri: Uri): String {
        val reference = FirebaseService.storage.reference
            .child("profile_images/$userId/profile_${System.currentTimeMillis()}.jpg")
        val metadata = storageMetadata {
            contentType = "image/jpeg"
        }

        reference.putFile(imageUri, metadata).await()
        return reference.downloadUrl.await().toString()
    }

    private fun profileUpdateMessage(exception: Exception): String {
        val message = exception.localizedMessage.orEmpty()
        return if (exception is StorageException) {
            "Could not upload profile photo. Publish firebase/storage.rules and try again."
        } else if (message.contains("PERMISSION_DENIED", ignoreCase = true) ||
            message.contains("permission", ignoreCase = true)
        ) {
            "Could not update profile. Firestore or Storage denied the request. Make sure you are logged in and publish the latest Firebase rules."
        } else {
            message.ifBlank { "Could not update profile." }
        }
    }
}
