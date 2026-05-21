package edu.sibau.lostandfound.data.repository

import android.net.Uri
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.storageMetadata
import edu.sibau.lostandfound.data.firebase.FirebaseService
import edu.sibau.lostandfound.data.model.ItemModel
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.utils.ItemMatch
import edu.sibau.lostandfound.utils.MatchUtils
import edu.sibau.lostandfound.utils.Resource
import kotlinx.coroutines.tasks.await

class ItemRepository {
    suspend fun addItem(item: ItemModel, imageUri: Uri? = null): Resource<ItemModel> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())

        val authUser = FirebaseService.auth.currentUser
            ?: return Resource.Error("Could not add item. Please log in again before posting.")

        if (item.title.isBlank()) return Resource.Error("Item title is required")
        if (item.category.isBlank()) return Resource.Error("Choose an item category")
        if (item.description.isBlank()) return Resource.Error("Description is required")
        if (item.location.isBlank()) return Resource.Error("Location is required")
        if (item.contactNumber.isBlank()) return Resource.Error("Contact number is required")

        return try {
            val document = FirebaseService.firestore.collection(Constants.ITEMS_COLLECTION).document()
            val now = System.currentTimeMillis()
            val imageUrl = if (imageUri == null) {
                ""
            } else {
                uploadItemImage(authUser.uid, document.id, imageUri)
            }
            val itemToSave = item.copy(
                itemId = document.id,
                imageUrl = imageUrl,
                postedByUserId = authUser.uid,
                postedByName = item.postedByName.ifBlank { authUser.email.orEmpty() },
                isApproved = true,
                createdAt = now,
                updatedAt = now
            )

            document.set(itemToSave).await()
            Resource.Success(itemToSave)
        } catch (exception: Exception) {
            Resource.Error(permissionMessage(exception, "Could not add item"))
        }
    }

    suspend fun getAllItems(includeUnapproved: Boolean = false): Resource<List<ItemModel>> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())

        return try {
            val collection = FirebaseService.firestore.collection(Constants.ITEMS_COLLECTION)
            val query = if (includeUnapproved) {
                collection
            } else {
                collection.whereEqualTo("isApproved", true)
            }

            val snapshot = query
                .get()
                .await()

            val items = snapshot.documents.mapNotNull { document ->
                document.toObject(ItemModel::class.java)?.let { item ->
                    if (item.itemId.isBlank()) item.copy(itemId = document.id) else item
                }
            }.sortedByDescending { it.createdAt }

            Resource.Success(if (includeUnapproved) items else items.filter { it.isApproved })
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not load items")
        }
    }

    suspend fun getActiveItems(): Resource<List<ItemModel>> {
        return when (val result = getAllItems()) {
            is Resource.Success -> Resource.Success(
                result.data.filter { it.isActivePost() && it.isApproved }
            )
            is Resource.Error -> result
            Resource.Loading -> Resource.Loading
        }
    }

    suspend fun getHomeItems(userId: String): Resource<List<ItemModel>> {
        val effectiveUserId = userId.ifBlank {
            runCatching { FirebaseService.auth.currentUser?.uid.orEmpty() }.getOrDefault("")
        }

        return when (val result = getAllItems(includeUnapproved = true)) {
            is Resource.Success -> {
                val visibleHomeItems = result.data
                    .filter { item ->
                        item.isApproved || item.postedByUserId == effectiveUserId
                    }
                    .sortedByDescending { it.createdAt }
                Resource.Success(visibleHomeItems)
            }
            is Resource.Error -> getHomeItemsWithLegacyRules(effectiveUserId, result.message)
            Resource.Loading -> Resource.Loading
        }
    }

    suspend fun getSearchItems(userId: String): Resource<List<ItemModel>> {
        val effectiveUserId = userId.ifBlank {
            runCatching { FirebaseService.auth.currentUser?.uid.orEmpty() }.getOrDefault("")
        }

        return when (val result = getAllItems(includeUnapproved = true)) {
            is Resource.Success -> {
                val visibleSearchItems = result.data
                    .filter { item -> item.isApproved || item.postedByUserId == effectiveUserId }
                    .sortedByDescending { it.createdAt }
                Resource.Success(visibleSearchItems)
            }
            is Resource.Error -> getSearchItemsWithLegacyRules(effectiveUserId, result.message)
            Resource.Loading -> Resource.Loading
        }
    }

    private suspend fun getSearchItemsWithLegacyRules(
        effectiveUserId: String,
        originalError: String
    ): Resource<List<ItemModel>> {
        val publicItemsResult = getAllItems()
        val ownItemsResult = if (effectiveUserId.isBlank()) {
            Resource.Success(emptyList())
        } else {
            getItemsByUser(effectiveUserId)
        }

        val publicItems = (publicItemsResult as? Resource.Success)?.data.orEmpty()
        val ownItems = (ownItemsResult as? Resource.Success)?.data.orEmpty()
        val merged = (ownItems + publicItems)
            .distinctBy { it.itemId }
            .sortedByDescending { it.createdAt }

        return when {
            merged.isNotEmpty() -> Resource.Success(merged)
            effectiveUserId.isNotBlank() && ownItemsResult is Resource.Error -> Resource.Error(ownItemsResult.message)
            publicItemsResult is Resource.Error -> Resource.Error(publicItemsResult.message)
            else -> Resource.Error(originalError)
        }
    }

    private suspend fun getHomeItemsWithLegacyRules(
        effectiveUserId: String,
        originalError: String
    ): Resource<List<ItemModel>> {
        val publicItemsResult = getAllItems()
        val ownItemsResult = if (effectiveUserId.isBlank()) {
            Resource.Success(emptyList())
        } else {
            getItemsByUser(effectiveUserId)
        }

        val publicItems = (publicItemsResult as? Resource.Success)?.data.orEmpty()
        val ownItems = (ownItemsResult as? Resource.Success)
            ?.data
            .orEmpty()

        val merged = (ownItems + publicItems)
            .distinctBy { it.itemId }
            .sortedByDescending { it.createdAt }

        return when {
            merged.isNotEmpty() -> Resource.Success(merged)
            effectiveUserId.isNotBlank() && ownItemsResult is Resource.Error -> Resource.Error(ownItemsResult.message)
            publicItemsResult is Resource.Error -> Resource.Error(publicItemsResult.message)
            else -> Resource.Error(originalError)
        }
    }

    suspend fun getItemById(itemId: String): Resource<ItemModel?> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (itemId.isBlank()) return Resource.Error("Item id is missing")

        return try {
            val snapshot = FirebaseService.firestore
                .collection(Constants.ITEMS_COLLECTION)
                .document(itemId)
                .get()
                .await()
            val item = snapshot.toObject(ItemModel::class.java)
            Resource.Success(item?.let { if (it.itemId.isBlank()) it.copy(itemId = snapshot.id) else it })
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not load item")
        }
    }

    suspend fun getPossibleMatches(item: ItemModel): Resource<List<ItemMatch>> {
        return when (val result = getAllItems()) {
            is Resource.Success -> Resource.Success(MatchUtils.findMatches(item, result.data))
            is Resource.Error -> result
            Resource.Loading -> Resource.Loading
        }
    }

    suspend fun getItemsByUser(userId: String): Resource<List<ItemModel>> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (userId.isBlank()) return Resource.Error("User id is missing")

        return try {
            val snapshot = FirebaseService.firestore
                .collection(Constants.ITEMS_COLLECTION)
                .whereEqualTo("postedByUserId", userId)
                .get()
                .await()
            val items = snapshot.documents.mapNotNull { document ->
                document.toObject(ItemModel::class.java)?.let { item ->
                    if (item.itemId.isBlank()) item.copy(itemId = document.id) else item
                }
            }.sortedByDescending { it.createdAt }
            Resource.Success(items)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not load your posts")
        }
    }

    suspend fun updateItem(item: ItemModel, imageUri: Uri? = null): Resource<ItemModel> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (item.itemId.isBlank()) return Resource.Error("Item id is missing")
        if (item.title.isBlank()) return Resource.Error("Item title is required")
        if (item.category.isBlank()) return Resource.Error("Choose an item category")
        if (item.description.isBlank()) return Resource.Error("Description is required")
        if (item.location.isBlank()) return Resource.Error("Location is required")
        if (item.contactNumber.isBlank()) return Resource.Error("Contact number is required")

        return try {
            val authUser = FirebaseService.auth.currentUser
                ?: return Resource.Error("Could not update item. Please log in again.")
            val imageUrl = if (imageUri == null) item.imageUrl else uploadItemImage(authUser.uid, item.itemId, imageUri)
            val updated = item.copy(imageUrl = imageUrl, updatedAt = System.currentTimeMillis())
            FirebaseService.firestore
                .collection(Constants.ITEMS_COLLECTION)
                .document(item.itemId)
                .set(updated)
                .await()
            Resource.Success(updated)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not update item")
        }
    }

    suspend fun deleteItem(itemId: String): Resource<Unit> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (itemId.isBlank()) return Resource.Error("Item id is missing")

        return try {
            FirebaseService.firestore
                .collection(Constants.ITEMS_COLLECTION)
                .document(itemId)
                .delete()
                .await()
            Resource.Success(Unit)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not delete item")
        }
    }

    suspend fun markItemResolved(itemId: String): Resource<Unit> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (itemId.isBlank()) return Resource.Error("Item id is missing")

        return try {
            val document = FirebaseService.firestore
                .collection(Constants.ITEMS_COLLECTION)
                .document(itemId)
            val snapshot = document.get().await()
            val existingItem = snapshot.toObject(ItemModel::class.java)
                ?: return Resource.Error("Could not find this post")
            val authUser = FirebaseService.auth.currentUser
                ?: return Resource.Error("Please log in again before marking a post resolved")

            if (existingItem.postedByUserId != authUser.uid) {
                return Resource.Error("Only the post owner can mark this post as resolved")
            }

            if (existingItem.status.equals(Constants.STATUS_RESOLVED, ignoreCase = true)) {
                return Resource.Success(Unit)
            }

            val updates = mutableMapOf<String, Any>(
                "itemId" to itemId,
                "updatedAt" to System.currentTimeMillis()
            )
            if (existingItem.type.equals(Constants.TYPE_LOST, ignoreCase = true)) {
                updates["type"] = Constants.TYPE_FOUND
                updates["status"] = Constants.STATUS_ACTIVE
            } else {
                updates["status"] = Constants.STATUS_RESOLVED
            }

            document.update(updates).await()
            Resource.Success(Unit)
        } catch (exception: Exception) {
            Resource.Error(permissionMessage(exception, "Could not mark item as resolved"))
        }
    }

    suspend fun reopenItem(itemId: String): Resource<Unit> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (itemId.isBlank()) return Resource.Error("Item id is missing")

        return try {
            val document = FirebaseService.firestore
                .collection(Constants.ITEMS_COLLECTION)
                .document(itemId)
            val snapshot = document.get().await()
            val existingItem = snapshot.toObject(ItemModel::class.java)
                ?: return Resource.Error("Could not find this post")
            val authUser = FirebaseService.auth.currentUser
                ?: return Resource.Error("Please log in again before reopening a post")

            if (existingItem.postedByUserId != authUser.uid) {
                return Resource.Error("Only the post owner can reopen this post")
            }

            document.update(
                mapOf(
                    "itemId" to itemId,
                    "status" to Constants.STATUS_ACTIVE,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
                .await()
            Resource.Success(Unit)
        } catch (exception: Exception) {
            Resource.Error(permissionMessage(exception, "Could not reopen item"))
        }
    }

    suspend fun setApproval(itemId: String, approved: Boolean): Resource<Unit> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (itemId.isBlank()) return Resource.Error("Item id is missing")

        return try {
            FirebaseService.firestore
                .collection(Constants.ITEMS_COLLECTION)
                .document(itemId)
                .update(
                    mapOf(
                        "isApproved" to approved,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
                .await()
            Resource.Success(Unit)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not update approval status")
        }
    }

    private suspend fun uploadItemImage(userId: String, itemId: String, imageUri: Uri): String {
        val reference = FirebaseService.storage.reference
            .child("item_images/$userId/$itemId/${System.currentTimeMillis()}.jpg")
        val metadata = storageMetadata {
            contentType = "image/jpeg"
        }

        reference.putFile(imageUri, metadata).await()
        return reference.downloadUrl.await().toString()
    }

    private fun permissionMessage(exception: Exception, fallback: String): String {
        val message = exception.localizedMessage ?: fallback
        return if (exception is StorageException) {
            "$fallback. Firebase Storage denied the image upload. Publish firebase/storage.rules, enable Firebase Storage, and try again."
        } else if (message.contains("PERMISSION_DENIED", ignoreCase = true) ||
            message.contains("permission", ignoreCase = true)
        ) {
            "$fallback. Firestore denied the write. Publish firebase/firestore.rules and make sure you are logged in."
        } else {
            message
        }
    }

    private fun ItemModel.isActivePost(): Boolean {
        return status.isBlank() || status.equals(Constants.STATUS_ACTIVE, ignoreCase = true)
    }
}
