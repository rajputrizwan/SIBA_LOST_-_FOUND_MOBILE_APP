package edu.sibau.lostandfound.ui.screens.saved

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.sibau.lostandfound.ui.components.BottomNavigationBar
import edu.sibau.lostandfound.ui.components.EmptyState
import edu.sibau.lostandfound.ui.components.ErrorMessage
import edu.sibau.lostandfound.ui.components.ItemCard
import edu.sibau.lostandfound.viewmodel.SavedItemViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedItemsScreen(
    userId: String,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onItemClick: (String) -> Unit,
    viewModel: SavedItemViewModel = viewModel()
) {
    val state by viewModel.savedItemsState.collectAsState()

    LaunchedEffect(userId) {
        if (userId.isNotBlank()) viewModel.loadSavedItems(userId)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Saved items") }) },
        bottomBar = { BottomNavigationBar(currentRoute = currentRoute, onNavigate = onNavigate) }
    ) { padding ->
        when {
            userId.isBlank() -> ErrorMessage(
                "Log in to save and view posts.",
                modifier = Modifier
                    .padding(padding)
                    .padding(16.dp)
            )
            state.isLoading -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(padding)
                    .padding(32.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
            }
            state.message != null -> ErrorMessage(
                state.message.orEmpty(),
                modifier = Modifier
                    .padding(padding)
                    .padding(16.dp)
            )
            state.data.orEmpty().isEmpty() -> EmptyState(
                title = "No saved posts",
                message = "Tap the bookmark icon on item details to keep posts here.",
                modifier = Modifier.padding(padding)
            )
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.data.orEmpty(), key = { it.itemId }) { item ->
                    ItemCard(item = item, onClick = { onItemClick(item.itemId) })
                }
            }
        }
    }
}
