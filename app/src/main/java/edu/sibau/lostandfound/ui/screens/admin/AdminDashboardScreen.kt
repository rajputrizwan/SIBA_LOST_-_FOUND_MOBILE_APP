package edu.sibau.lostandfound.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.sibau.lostandfound.data.model.ItemModel
import edu.sibau.lostandfound.ui.components.EmptyState
import edu.sibau.lostandfound.ui.components.ErrorMessage
import edu.sibau.lostandfound.ui.components.ItemCard
import edu.sibau.lostandfound.viewmodel.AdminStats
import edu.sibau.lostandfound.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    onBack: () -> Unit,
    onReportedPosts: () -> Unit,
    onItemClick: (String) -> Unit,
    viewModel: AdminViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadDashboard()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin dashboard") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onReportedPosts) {
                        Icon(Icons.Outlined.Flag, contentDescription = "Reported posts")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                StatsRow(uiState.stats)
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(onClick = { viewModel.loadDashboard() }, modifier = Modifier.weight(1f)) {
                        Text("Refresh")
                    }
                    FilledTonalButton(onClick = onReportedPosts, modifier = Modifier.weight(1f)) {
                        Text("Reports (${uiState.reports.size})")
                    }
                }
            }
            uiState.message?.let { message ->
                item { ErrorMessage(message) }
            }
            if (uiState.items.isEmpty()) {
                item {
                    EmptyState("No posts", "Items posted by users will appear here.")
                }
            } else {
                items(uiState.items, key = { it.itemId }) { item ->
                    AdminItemRow(
                        item = item,
                        onItemClick = { onItemClick(item.itemId) },
                        onApprovalClick = { viewModel.setApproval(item.itemId, !item.isApproved) },
                        onDeleteClick = { viewModel.deleteItem(item.itemId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsRow(stats: AdminStats) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(
            listOf(
                "Lost" to stats.totalLost,
                "Found" to stats.totalFound,
                "Active" to stats.totalActive,
                "Resolved" to stats.totalResolved,
                "Reports" to stats.totalReports
            )
        ) { (label, value) ->
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(value.toString(), style = MaterialTheme.typography.headlineMedium)
                    Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AdminItemRow(
    item: ItemModel,
    onItemClick: () -> Unit,
    onApprovalClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ItemCard(item = item, onClick = onItemClick)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = if (item.isApproved) "Approved" else "Pending / hidden",
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp, top = 12.dp),
                color = if (item.isApproved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = onApprovalClick) {
                Icon(
                    if (item.isApproved) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = "Toggle approval"
                )
            }
            IconButton(onClick = onDeleteClick) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete post")
            }
        }
    }
}
