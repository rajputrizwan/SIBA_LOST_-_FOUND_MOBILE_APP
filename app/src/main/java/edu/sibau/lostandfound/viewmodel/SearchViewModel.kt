package edu.sibau.lostandfound.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.sibau.lostandfound.data.model.ItemModel
import edu.sibau.lostandfound.data.repository.ItemRepository
import edu.sibau.lostandfound.di.AppModule
import edu.sibau.lostandfound.utils.ItemFilterUtils
import edu.sibau.lostandfound.utils.Resource
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object SearchDateFilter {
    const val ALL = "Any date"
    const val TODAY = "Today"
    const val THIS_WEEK = "This week"
    const val THIS_MONTH = "This month"

    val options = listOf(ALL, TODAY, THIS_WEEK, THIS_MONTH)
}

data class SearchUiState(
    val isLoading: Boolean = false,
    val items: List<ItemModel> = emptyList(),
    val filteredItems: List<ItemModel> = emptyList(),
    val query: String = "",
    val type: String = "All",
    val category: String = "All",
    val location: String = "All",
    val dateFilter: String = SearchDateFilter.ALL,
    val status: String = "All",
    val hasActiveFilters: Boolean = false,
    val message: String? = null
)

class SearchViewModel(
    private val itemRepository: ItemRepository = AppModule.itemRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private var loadItemsJob: Job? = null

    fun loadItems(userId: String = "") {
        loadItemsJob?.cancel()
        loadItemsJob = viewModelScope.launch {
            updateState { it.copy(isLoading = true, message = null) }
            when (val result = itemRepository.getSearchItems(userId)) {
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

    fun updateQuery(value: String) {
        updateState { it.copy(query = value) }
    }

    fun updateType(value: String) {
        updateState { it.copy(type = value) }
    }

    fun updateCategory(value: String) {
        updateState {
            it.copy(category = value).clearConflictingLocation()
        }
    }

    fun updateLocation(value: String) {
        updateState {
            it.copy(location = value).clearConflictingCategory()
        }
    }

    fun updateDateFilter(value: String) {
        updateState { it.copy(dateFilter = value) }
    }

    fun updateStatus(value: String) {
        updateState { it.copy(status = value) }
    }

    fun clearFilters() {
        updateState {
            it.copy(
                query = "",
                type = "All",
                category = "All",
                location = "All",
                dateFilter = SearchDateFilter.ALL,
                status = "All"
            )
        }
    }

    fun hasActiveFilters(): Boolean {
        return _uiState.value.hasActiveFilters
    }

    fun countForType(type: String): Int {
        val state = _uiState.value.copy(type = type)
        return filterItems(state).size
    }

    fun countForStatus(status: String): Int {
        val state = _uiState.value.copy(status = status)
        return filterItems(state).size
    }

    fun countForCategory(category: String): Int {
        val state = _uiState.value.copy(category = category)
        return filterItems(state).size
    }

    fun countForLocation(location: String): Int {
        val state = _uiState.value.copy(location = location)
        return filterItems(state).size
    }

    fun filteredItems(): List<ItemModel> {
        return _uiState.value.filteredItems
    }

    private fun updateState(transform: (SearchUiState) -> SearchUiState) {
        _uiState.value = transform(_uiState.value).withDerivedValues()
    }

    private fun SearchUiState.withDerivedValues(): SearchUiState {
        val filtersActive = query.isNotBlank() ||
            !ItemFilterUtils.isAllFilter(type) ||
            !ItemFilterUtils.isAllFilter(category) ||
            !ItemFilterUtils.isAllFilter(location) ||
            dateFilter != SearchDateFilter.ALL ||
            !ItemFilterUtils.isAllFilter(status)

        return copy(
            filteredItems = filterItems(this),
            hasActiveFilters = filtersActive
        )
    }

    private fun filterItems(state: SearchUiState): List<ItemModel> {
        return state.items.filter { item ->
            ItemFilterUtils.matchesQuery(item, state.query) &&
                ItemFilterUtils.matchesLocation(item, state.location) &&
                ItemFilterUtils.matchesType(item, state.type) &&
                ItemFilterUtils.matchesCategory(item, state.category) &&
                ItemFilterUtils.matchesStatus(item, state.status) &&
                matchesDateFilter(item.date, state.dateFilter)
        }.sortedByDescending { it.createdAt }
    }

    private fun SearchUiState.clearConflictingLocation(): SearchUiState {
        if (ItemFilterUtils.isAllFilter(category) || ItemFilterUtils.isAllFilter(location)) return this
        if (filterItems(this).isNotEmpty()) return this

        val withoutLocation = copy(location = "All")
        return if (filterItems(withoutLocation).isNotEmpty()) withoutLocation else this
    }

    private fun SearchUiState.clearConflictingCategory(): SearchUiState {
        if (ItemFilterUtils.isAllFilter(category) || ItemFilterUtils.isAllFilter(location)) return this
        if (filterItems(this).isNotEmpty()) return this

        val withoutCategory = copy(category = "All")
        return if (filterItems(withoutCategory).isNotEmpty()) withoutCategory else this
    }

    private fun matchesDateFilter(itemDate: String, filter: String): Boolean {
        if (filter == SearchDateFilter.ALL) return true

        val parsedDate = runCatching { dateFormat.parse(itemDate) }.getOrNull() ?: return false
        val itemCalendar = Calendar.getInstance().apply {
            time = parsedDate
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        return when (filter) {
            SearchDateFilter.TODAY -> sameDay(itemCalendar, today)
            SearchDateFilter.THIS_WEEK -> {
                val weekStart = today.clone() as Calendar
                weekStart.add(Calendar.DAY_OF_YEAR, -6)
                !itemCalendar.before(weekStart) && !itemCalendar.after(today)
            }
            SearchDateFilter.THIS_MONTH ->
                itemCalendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                    itemCalendar.get(Calendar.MONTH) == today.get(Calendar.MONTH)
            else -> true
        }
    }

    private fun sameDay(first: Calendar, second: Calendar): Boolean {
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR) &&
            first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR)
    }
}
