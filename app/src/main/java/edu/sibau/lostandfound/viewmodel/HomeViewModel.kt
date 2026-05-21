package edu.sibau.lostandfound.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.sibau.lostandfound.data.model.ItemModel
import edu.sibau.lostandfound.data.repository.ItemRepository
import edu.sibau.lostandfound.di.AppModule
import edu.sibau.lostandfound.utils.ItemFilterUtils
import edu.sibau.lostandfound.utils.Resource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = false,
    val items: List<ItemModel> = emptyList(),
    val filteredItems: List<ItemModel> = emptyList(),
    val searchQuery: String = "",
    val selectedType: String = "All",
    val selectedCategory: String = "All",
    val activeItemCount: Int = 0,
    val hasActiveFilters: Boolean = false,
    val message: String? = null
)

class HomeViewModel(
    private val itemRepository: ItemRepository = AppModule.itemRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    private var loadItemsJob: Job? = null

    fun loadItems(userId: String = "") {
        loadItemsJob?.cancel()
        loadItemsJob = viewModelScope.launch {
            updateState { it.copy(isLoading = true, message = null) }
            when (val result = itemRepository.getHomeItems(userId)) {
                is Resource.Success -> updateState {
                    it.copy(
                        isLoading = false,
                        items = result.data,
                        message = null
                    )
                }
                is Resource.Error -> updateState {
                    it.copy(
                        isLoading = false,
                        message = result.message
                    )
                }
                Resource.Loading -> updateState { it.copy(isLoading = true) }
            }
        }
    }

    fun updateSearch(query: String) {
        updateState { it.copy(searchQuery = query) }
    }

    fun updateType(type: String) {
        updateState {
            it.copy(
                selectedType = type,
                selectedCategory = "All"
            )
        }
    }

    fun updateCategory(category: String) {
        updateState { it.copy(selectedCategory = category) }
    }

    fun clearFilters() {
        updateState {
            it.copy(
                searchQuery = "",
                selectedType = "All",
                selectedCategory = "All"
            )
        }
    }

    fun hasActiveFilters(): Boolean {
        return _uiState.value.hasActiveFilters
    }

    fun activeItems(): List<ItemModel> {
        return homeVisibleItems("All")
    }

    fun activeItemCount(): Int {
        return _uiState.value.activeItemCount
    }

    fun countForType(type: String): Int {
        return homeVisibleItems(type).count { item -> ItemFilterUtils.matchesType(item, type) }
    }

    fun countForCategory(category: String): Int {
        val state = _uiState.value
        return homeVisibleItems(state.selectedType).count { item ->
            val matchesType = ItemFilterUtils.matchesType(item, state.selectedType)
            val matchesCategory = ItemFilterUtils.matchesCategory(item, category)
            matchesType && matchesCategory
        }
    }

    fun filteredItems(): List<ItemModel> {
        return _uiState.value.filteredItems
    }

    fun clearMessage() {
        updateState { it.copy(message = null) }
    }

    private fun updateState(transform: (HomeUiState) -> HomeUiState) {
        _uiState.value = transform(_uiState.value).withDerivedValues()
    }

    private fun HomeUiState.withDerivedValues(): HomeUiState {
        val activeItems = items.filter { item -> ItemFilterUtils.isVisibleOnHome(item) }
        val visibleHomeItems = items.filter { item ->
            ItemFilterUtils.isVisibleOnHome(item, selectedType)
        }
        val filtersActive = searchQuery.isNotBlank() ||
            !ItemFilterUtils.isAllFilter(selectedType) ||
            !ItemFilterUtils.isAllFilter(selectedCategory)
        val visibleItems = visibleHomeItems.filter { item ->
            ItemFilterUtils.matchesQuery(item, searchQuery) &&
                ItemFilterUtils.matchesType(item, selectedType) &&
                ItemFilterUtils.matchesCategory(item, selectedCategory)
        }.sortedByDescending { it.createdAt }

        return copy(
            filteredItems = visibleItems,
            activeItemCount = activeItems.size,
            hasActiveFilters = filtersActive
        )
    }

    private fun homeVisibleItems(type: String): List<ItemModel> {
        return _uiState.value.items.filter { item -> ItemFilterUtils.isVisibleOnHome(item, type) }
    }
}
