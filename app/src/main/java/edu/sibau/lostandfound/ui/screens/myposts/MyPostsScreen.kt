package edu.sibau.lostandfound.ui.screens.myposts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.sibau.lostandfound.data.model.ItemModel
import edu.sibau.lostandfound.ui.components.BottomNavigationBar
import edu.sibau.lostandfound.ui.components.EmptyState
import edu.sibau.lostandfound.ui.components.ErrorMessage
import edu.sibau.lostandfound.ui.components.ItemCard
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.utils.Resource
import edu.sibau.lostandfound.viewmodel.ItemViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPostsScreen(
    userId: String,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onItemClick: (String) -> Unit,
    onEditClick: (String) -> Unit,
    viewModel: ItemViewModel = viewModel()
) {
    val state by viewModel.userItemsState.collectAsState()
    val operationState by viewModel.operationState.collectAsState()
    val operationMessage by viewModel.operationMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var itemToDelete by remember { mutableStateOf<ItemModel?>(null) }

    LaunchedEffect(userId) {
        if (userId.isNotBlank()) viewModel.loadUserItems(userId)
    }

    LaunchedEffect(operationState) {
        if (operationState is Resource.Success) {
            viewModel.clearOperationState()
            if (userId.isNotBlank()) viewModel.loadUserItems(userId)
        }
    }

    LaunchedEffect(operationMessage) {
        operationMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearOperationMessage()
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("My posts") }) },
        bottomBar = { BottomNavigationBar(currentRoute = currentRoute, onNavigate = onNavigate) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        when {
            userId.isBlank() -> ErrorMessage(
                "Log in to manage your posts.",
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
                title = "No posts yet",
                message = "Use Add Item to report something lost or found.",
                modifier = Modifier.padding(padding)
            )
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (operationState is Resource.Error) {
                    item {
                        ErrorMessage((operationState as Resource.Error).message)
                    }
                }
                items(state.data.orEmpty(), key = { it.itemId }) { item ->
                    MyPostCard(
                        item = item,
                        onItemClick = { onItemClick(item.itemId) },
                        onEditClick = { onEditClick(item.itemId) },
                        onResolveClick = { viewModel.markResolved(item.itemId) },
                        onDeleteClick = { itemToDelete = item }
                    )
                }
            }
        }
    }

    itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Delete post?") },
            text = { Text("This will remove ${item.title} from Firestore.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteItem(item.itemId)
                        itemToDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MyPostCard(
    item: ItemModel,
    onItemClick: () -> Unit,
    onEditClick: () -> Unit,
    onResolveClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            ItemCard(item = item, onClick = onItemClick)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onEditClick) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                }
                IconButton(
                    onClick = onResolveClick,
                    enabled = item.status != Constants.STATUS_RESOLVED
                ) {
                    Icon(Icons.Outlined.TaskAlt, contentDescription = "Resolve")
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                }
            }
        }
    }
}
