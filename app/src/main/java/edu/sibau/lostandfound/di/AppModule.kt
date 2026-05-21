package edu.sibau.lostandfound.di

import edu.sibau.lostandfound.data.repository.AuthRepository
import edu.sibau.lostandfound.data.repository.ItemRepository
import edu.sibau.lostandfound.data.repository.ReportRepository
import edu.sibau.lostandfound.data.repository.SavedItemRepository
import edu.sibau.lostandfound.data.repository.UserRepository

object AppModule {
    val userRepository: UserRepository by lazy { UserRepository() }
    val authRepository: AuthRepository by lazy { AuthRepository(userRepository) }
    val itemRepository: ItemRepository by lazy { ItemRepository() }
    val savedItemRepository: SavedItemRepository by lazy { SavedItemRepository(itemRepository) }
    val reportRepository: ReportRepository by lazy { ReportRepository() }
}
