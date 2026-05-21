package edu.sibau.lostandfound.data.repository

import edu.sibau.lostandfound.data.firebase.FirebaseService
import edu.sibau.lostandfound.data.model.ItemModel
import edu.sibau.lostandfound.data.model.SavedItemModel
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.utils.Resource
import kotlinx.coroutines.tasks.await

class SavedItemRepository(
    private val itemRepository: ItemRepository = ItemRepository()
) {
    suspend fun saveItem(userId: String, itemId: String): Resource<Unit> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (userId.isBlank() || itemId.isBlank()) return Resource.Error("User or item is missing")

        return try {
            val existing = savedQuery(userId, itemId).get().await()
            if (!existing.isEmpty) return Resource.Success(Unit)

            val document = FirebaseService.firestore.collection(Constants.SAVED_ITEMS_COLLECTION).document()
            val savedItem = SavedItemModel(
                savedId = document.id,
                userId = userId,
                itemId = itemId
            )
            document.set(savedItem).await()
            Resource.Success(Unit)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not save item")
        }
    }

    suspend fun removeSavedItem(userId: String, itemId: String): Resource<Unit> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (userId.isBlank() || itemId.isBlank()) return Resource.Error("User or item is missing")

        return try {
            val snapshot = savedQuery(userId, itemId).get().await()
            snapshot.documents.forEach { it.reference.delete().await() }
            Resource.Success(Unit)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not remove saved item")
        }
    }

    suspend fun toggleSavedItem(userId: String, itemId: String): Resource<Boolean> {
        return when (val saved = isSaved(userId, itemId)) {
            is Resource.Success -> {
                if (saved.data) {
                    when (val result = removeSavedItem(userId, itemId)) {
                        is Resource.Success -> Resource.Success(false)
                        is Resource.Error -> result
                        Resource.Loading -> Resource.Loading
                    }
                } else {
                    when (val result = saveItem(userId, itemId)) {
                        is Resource.Success -> Resource.Success(true)
                        is Resource.Error -> result
                        Resource.Loading -> Resource.Loading
                    }
                }
            }
            is Resource.Error -> saved
            Resource.Loading -> Resource.Loading
        }
    }

    suspend fun isSaved(userId: String, itemId: String): Resource<Boolean> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (userId.isBlank() || itemId.isBlank()) return Resource.Success(false)

        return try {
            val snapshot = savedQuery(userId, itemId).get().await()
            Resource.Success(!snapshot.isEmpty)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not check saved item")
        }
    }

    suspend fun getSavedItems(userId: String): Resource<List<ItemModel>> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (userId.isBlank()) return Resource.Error("User id is missing")

        return try {
            val snapshot = FirebaseService.firestore
                .collection(Constants.SAVED_ITEMS_COLLECTION)
                .whereEqualTo("userId", userId)
                .get()
                .await()
            val itemIds = snapshot.documents.mapNotNull { document ->
                document.toObject(SavedItemModel::class.java)?.itemId
            }

            val items = itemIds.mapNotNull { itemId ->
                when (val result = itemRepository.getItemById(itemId)) {
                    is Resource.Success -> result.data
                    else -> null
                }
            }.filter { it.isApproved }

            Resource.Success(items)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not load saved items")
        }
    }

    private fun savedQuery(userId: String, itemId: String) =
        FirebaseService.firestore
            .collection(Constants.SAVED_ITEMS_COLLECTION)
            .whereEqualTo("userId", userId)
            .whereEqualTo("itemId", itemId)
}
