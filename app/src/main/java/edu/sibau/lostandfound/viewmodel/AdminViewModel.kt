package edu.sibau.lostandfound.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.sibau.lostandfound.data.model.ItemModel
import edu.sibau.lostandfound.data.model.ReportModel
import edu.sibau.lostandfound.data.repository.ItemRepository
import edu.sibau.lostandfound.data.repository.ReportRepository
import edu.sibau.lostandfound.di.AppModule
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.utils.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AdminStats(
    val totalLost: Int = 0,
    val totalFound: Int = 0,
    val totalActive: Int = 0,
    val totalResolved: Int = 0,
    val totalReports: Int = 0
)

data class AdminUiState(
    val isLoading: Boolean = false,
    val items: List<ItemModel> = emptyList(),
    val reports: List<ReportModel> = emptyList(),
    val stats: AdminStats = AdminStats(),
    val message: String? = null
)

class AdminViewModel(
    private val itemRepository: ItemRepository = AppModule.itemRepository,
    private val reportRepository: ReportRepository = AppModule.reportRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, message = null)
            val itemsResult = itemRepository.getAllItems(includeUnapproved = true)
            val reportsResult = reportRepository.getReports()

            val items = (itemsResult as? Resource.Success)?.data.orEmpty()
            val reports = (reportsResult as? Resource.Success)?.data.orEmpty()
            val message = listOfNotNull(
                (itemsResult as? Resource.Error)?.message,
                (reportsResult as? Resource.Error)?.message
            ).firstOrNull()

            _uiState.value = AdminUiState(
                isLoading = false,
                items = items,
                reports = reports,
                stats = AdminStats(
                    totalLost = items.count { it.type == Constants.TYPE_LOST },
                    totalFound = items.count { it.type == Constants.TYPE_FOUND },
                    totalActive = items.count { it.status == Constants.STATUS_ACTIVE },
                    totalResolved = items.count { it.status == Constants.STATUS_RESOLVED },
                    totalReports = reports.size
                ),
                message = message
            )
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            when (val result = itemRepository.deleteItem(itemId)) {
                is Resource.Success -> {
                    _uiState.value = _uiState.value.copy(message = "Post deleted")
                    loadDashboard()
                }
                is Resource.Error -> _uiState.value = _uiState.value.copy(message = result.message)
                Resource.Loading -> Unit
            }
        }
    }

    fun setApproval(itemId: String, approved: Boolean) {
        viewModelScope.launch {
            when (val result = itemRepository.setApproval(itemId, approved)) {
                is Resource.Success -> {
                    _uiState.value = _uiState.value.copy(
                        message = if (approved) "Post approved" else "Post hidden"
                    )
                    loadDashboard()
                }
                is Resource.Error -> _uiState.value = _uiState.value.copy(message = result.message)
                Resource.Loading -> Unit
            }
        }
    }

    fun deleteReport(reportId: String) {
        viewModelScope.launch {
            when (val result = reportRepository.deleteReport(reportId)) {
                is Resource.Success -> {
                    _uiState.value = _uiState.value.copy(message = "Report cleared")
                    loadDashboard()
                }
                is Resource.Error -> _uiState.value = _uiState.value.copy(message = result.message)
                Resource.Loading -> Unit
            }
        }
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }
}
