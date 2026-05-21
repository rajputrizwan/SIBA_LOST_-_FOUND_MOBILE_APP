package edu.sibau.lostandfound.ui.screens.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.sibau.lostandfound.ui.components.BottomNavigationBar
import edu.sibau.lostandfound.ui.components.CategoryChip
import edu.sibau.lostandfound.ui.components.EmptyState
import edu.sibau.lostandfound.ui.components.ErrorMessage
import edu.sibau.lostandfound.ui.components.ItemCard
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.viewmodel.SearchDateFilter
import edu.sibau.lostandfound.viewmodel.SearchViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    currentUserId: String,
    isAuthReady: Boolean,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onItemClick: (String) -> Unit,
    viewModel: SearchViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val results = uiState.filteredItems
    val hasFilters = uiState.hasActiveFilters
    val lifecycleOwner = LocalLifecycleOwner.current
    var isBootstrapping by remember { mutableStateOf(true) }

    LaunchedEffect(isAuthReady, currentUserId) {
        if (!isAuthReady) {
            isBootstrapping = true
            return@LaunchedEffect
        }

        isBootstrapping = true
        viewModel.loadItems(currentUserId)
        delay(550)
        viewModel.loadItems(currentUserId)
        delay(950)
        viewModel.loadItems(currentUserId)
        delay(350)
        isBootstrapping = false
    }

    DisposableEffect(lifecycleOwner, isAuthReady, currentUserId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && isAuthReady) {
                viewModel.loadItems(currentUserId)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search posts") },
                actions = {
                    IconButton(onClick = { viewModel.loadItems(currentUserId) }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh posts")
                    }
                }
            )
        },
        bottomBar = { BottomNavigationBar(currentRoute = currentRoute, onNavigate = onNavigate) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SearchInput(
                    value = uiState.query,
                    onValueChange = viewModel::updateQuery,
                    onClear = { viewModel.updateQuery("") }
                )
            }
            item {
                SearchResultHeader(
                    resultCount = results.size,
                    totalCount = uiState.items.size,
                    hasFilters = hasFilters,
                    onClear = viewModel::clearFilters
                )
            }
            item {
                FilterRow(
                    title = "Type",
                    options = listOf("All", Constants.TYPE_LOST, Constants.TYPE_FOUND),
                    selected = uiState.type,
                    labelFor = { "${it} (${viewModel.countForType(it)})" },
                    onSelect = viewModel::updateType
                )
            }
            item {
                FilterRow(
                    title = "Status",
                    options = listOf("All", Constants.STATUS_ACTIVE, Constants.STATUS_RESOLVED),
                    selected = uiState.status,
                    labelFor = { "${it} (${viewModel.countForStatus(it)})" },
                    onSelect = viewModel::updateStatus
                )
            }
            item {
                FilterRow(
                    title = "Category",
                    options = listOf("All") + Constants.categories,
                    selected = uiState.category,
                    labelFor = { "${it} (${viewModel.countForCategory(it)})" },
                    onSelect = viewModel::updateCategory
                )
            }
            item {
                FilterRow(
                    title = "Location",
                    options = listOf("All") + Constants.locations,
                    selected = uiState.location,
                    labelFor = { option ->
                        if (option == "All") "All" else "$option (${viewModel.countForLocation(option)})"
                    },
                    onSelect = viewModel::updateLocation
                )
            }
            item {
                FilterRow(
                    title = "Date",
                    options = SearchDateFilter.options,
                    selected = uiState.dateFilter,
                    labelFor = { it },
                    onSelect = viewModel::updateDateFilter
                )
            }

            if (uiState.message != null) {
                item {
                    ErrorMessage(uiState.message.orEmpty())
                }
            }

            when {
                !isAuthReady || uiState.isLoading || (isBootstrapping && uiState.items.isEmpty()) -> item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                results.isEmpty() -> item {
                    EmptyState(
                        title = if (hasFilters) "No matching posts" else "No posts available",
                        message = if (hasFilters) {
                            "Try changing the keyword, category, location, date, or status filters."
                        } else {
                            "Lost and found posts will appear here after they are added."
                        }
                    )
                }
                else -> items(results, key = { it.itemId }) { item ->
                    ItemCard(item = item, onClick = { onItemClick(item.itemId) })
                }
            }
        }
    }
}

@Composable
private fun SearchInput(
    value: String,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isBlank()) {
                            Text(
                                text = "Search title, location, category, or poster",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )
            if (value.isNotBlank()) {
                IconButton(onClick = onClear, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear search",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultHeader(
    resultCount: Int,
    totalCount: Int,
    hasFilters: Boolean,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Tune,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp)
        ) {
            Text(
                text = "Results",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (hasFilters) "$resultCount of $totalCount posts match" else "$totalCount searchable posts",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (hasFilters) {
            TextButton(onClick = onClear) {
                Text("Clear")
            }
        }
    }
}

@Composable
private fun FilterRow(
    title: String,
    options: List<String>,
    selected: String,
    labelFor: (String) -> String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { option ->
                CategoryChip(
                    label = labelFor(option),
                    selected = selected == option,
                    onClick = { onSelect(option) }
                )
            }
        }
    }
}
