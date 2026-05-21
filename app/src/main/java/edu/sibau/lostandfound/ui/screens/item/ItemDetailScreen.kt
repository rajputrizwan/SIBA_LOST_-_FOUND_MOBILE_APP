package edu.sibau.lostandfound.ui.screens.item

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import edu.sibau.lostandfound.data.model.ItemModel
import edu.sibau.lostandfound.data.model.UserModel
import edu.sibau.lostandfound.ui.components.EmptyState
import edu.sibau.lostandfound.ui.components.ErrorMessage
import edu.sibau.lostandfound.ui.components.ItemCard
import edu.sibau.lostandfound.ui.components.LoadingDialog
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.utils.DateUtils
import edu.sibau.lostandfound.utils.ItemFilterUtils
import edu.sibau.lostandfound.utils.ItemMatch
import edu.sibau.lostandfound.utils.Resource
import edu.sibau.lostandfound.viewmodel.ItemViewModel
import edu.sibau.lostandfound.viewmodel.SavedItemViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailScreen(
    itemId: String,
    currentUser: UserModel?,
    currentUserId: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onMatchClick: (String) -> Unit,
    onPostChanged: () -> Unit = {},
    itemViewModel: ItemViewModel = viewModel(),
    savedItemViewModel: SavedItemViewModel = viewModel()
) {
    val itemState by itemViewModel.selectedItemState.collectAsState()
    val operationState by itemViewModel.operationState.collectAsState()
    val operationMessage by itemViewModel.operationMessage.collectAsState()
    val reportState by itemViewModel.reportState.collectAsState()
    val possibleMatchesState by itemViewModel.possibleMatchesState.collectAsState()
    val posterProfileState by itemViewModel.posterProfileState.collectAsState()
    val isSaved by savedItemViewModel.isSaved.collectAsState()
    val savedMessage by savedItemViewModel.message.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("") }
    var showResolveDialog by remember { mutableStateOf(false) }
    val effectiveUserId = currentUser?.userId?.takeIf { it.isNotBlank() } ?: currentUserId

    LaunchedEffect(itemId, effectiveUserId) {
        itemViewModel.loadItem(itemId)
        if (effectiveUserId.isNotBlank()) savedItemViewModel.checkSaved(effectiveUserId, itemId)
    }

    LaunchedEffect(operationState) {
        if (operationState is Resource.Success) {
            onPostChanged()
            itemViewModel.clearOperationState()
        }
    }

    LaunchedEffect(operationMessage) {
        operationMessage?.let {
            snackbarHostState.showSnackbar(it)
            itemViewModel.clearOperationMessage()
        }
    }

    LaunchedEffect(reportState) {
        if (reportState is Resource.Success) {
            snackbarHostState.showSnackbar("Report submitted")
            itemViewModel.clearReportState()
            showReportDialog = false
            reportReason = ""
        }
    }

    LaunchedEffect(savedMessage) {
        savedMessage?.let {
            snackbarHostState.showSnackbar(it)
            savedItemViewModel.clearMessage()
        }
    }

    if (operationState is Resource.Loading) {
        LoadingDialog(
            message = "Updating post",
            supportingText = "Saving the latest post status."
        )
    }

    if (reportState is Resource.Loading) {
        LoadingDialog(
            message = "Submitting report",
            supportingText = "Sending your report to the admin panel."
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Item details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val item = (itemState as? Resource.Success)?.data
                    if (item != null && effectiveUserId == item.postedByUserId) {
                        IconButton(onClick = { onEdit(item.itemId) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        when (itemState) {
            Resource.Loading, null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            is Resource.Error -> ErrorMessage(
                (itemState as Resource.Error).message,
                modifier = Modifier
                    .padding(padding)
                    .padding(16.dp)
            )
            is Resource.Success -> {
                val item = (itemState as Resource.Success<ItemModel?>).data
                if (item == null) {
                    EmptyState("Item not found", "This post may have been deleted.")
                } else {
                    val posterProfile = posterProfileState.data
                        ?: currentUser?.takeIf { it.userId == item.postedByUserId }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ItemImage(item.imageUrl)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "${ItemFilterUtils.displayType(item)} - ${ItemFilterUtils.normalizedStatus(item)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (effectiveUserId.isNotBlank()) {
                                        savedItemViewModel.toggleSaved(effectiveUserId, item.itemId)
                                    }
                                },
                                enabled = effectiveUserId.isNotBlank()
                            ) {
                                Icon(
                                    if (isSaved) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "Save item",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(item.description, style = MaterialTheme.typography.bodyLarge)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DetailRow("Category", item.category)
                                DetailRow("Location", item.location)
                                DetailRow("Date", DateUtils.prettyDate(item.date))
                                DetailRow("Posted by", item.postedByName)
                                DetailRow(
                                    "Department",
                                    posterProfile?.department
                                        ?: if (posterProfileState.isLoading) "Loading..." else ""
                                )
                                DetailRow(
                                    "Semester",
                                    posterProfile?.semester
                                        ?: if (posterProfileState.isLoading) "Loading..." else ""
                                )
                                DetailRow("Contact", item.contactNumber)
                            }
                        }
                        if (posterProfileState.message != null) {
                            ErrorMessage(posterProfileState.message.orEmpty())
                        }
                        PossibleMatchesSection(
                            matches = possibleMatchesState.data.orEmpty(),
                            isLoading = possibleMatchesState.isLoading,
                            onMatchClick = { matchedItem -> onMatchClick(matchedItem.itemId) }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { uriHandler.openUri("tel:${item.contactNumber}") },
                                modifier = Modifier.weight(1f),
                                enabled = item.contactNumber.isNotBlank()
                            ) {
                                Icon(Icons.Outlined.Phone, contentDescription = null)
                                Text("Contact", modifier = Modifier.padding(start = 6.dp))
                            }
                            FilledTonalButton(
                                onClick = { showReportDialog = true },
                                modifier = Modifier.weight(1f),
                                enabled = effectiveUserId.isNotBlank()
                            ) {
                                Icon(Icons.Outlined.Report, contentDescription = null)
                                Text("Report", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                        if (effectiveUserId == item.postedByUserId) {
                            ResolveButton(
                                itemType = item.type,
                                isResolved = item.status.equals(Constants.STATUS_RESOLVED, ignoreCase = true),
                                isLoading = operationState is Resource.Loading,
                                onClick = { showResolveDialog = true }
                            )
                        }
                        if (operationState is Resource.Error) {
                            ErrorMessage((operationState as Resource.Error).message)
                        }
                        if (reportState is Resource.Error) {
                            ErrorMessage((reportState as Resource.Error).message)
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report post") },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    label = { Text("Reason") },
                    minLines = 3
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        itemViewModel.reportItem(
                            itemId = itemId,
                            userId = effectiveUserId,
                            reason = reportReason
                        )
                    }
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showResolveDialog) {
        val item = (itemState as? Resource.Success)?.data
        val isLostPost = item?.type.equals(Constants.TYPE_LOST, ignoreCase = true)
        AlertDialog(
            onDismissRequest = { showResolveDialog = false },
            title = { Text(if (isLostPost) "Mark item as found?" else "Mark post as resolved?") },
            text = {
                Text(
                    if (isLostPost) {
                        "This will move the post from Lost to Found so it appears under the Found card on Home."
                    } else {
                        "This will move the post out of the active lost and found list."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResolveDialog = false
                        itemViewModel.markResolved(itemId)
                    }
                ) {
                    Text(if (isLostPost) "Mark found" else "Mark resolved")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResolveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ResolveButton(
    itemType: String,
    isResolved: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    val isLostPost = itemType.equals(Constants.TYPE_LOST, ignoreCase = true)
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        enabled = !isResolved && !isLoading
    ) {
        Icon(Icons.Outlined.TaskAlt, contentDescription = null)
        Text(
            text = when {
                isResolved -> "Post resolved"
                isLostPost -> "Mark as found"
                else -> "Mark as resolved"
            },
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun ItemImage(imageUrl: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrl.isBlank()) {
            Icon(
                Icons.Outlined.Image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            AsyncImage(
                model = imageUrl,
                contentDescription = "Item image",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            modifier = Modifier.weight(0.38f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value.ifBlank { "Not provided" },
            modifier = Modifier.weight(0.62f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PossibleMatchesSection(
    matches: List<ItemMatch>,
    isLoading: Boolean,
    onMatchClick: (ItemModel) -> Unit
) {
    if (isLoading) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.height(22.dp))
                Text("Checking possible matches")
            }
        }
        return
    }

    if (matches.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Possible matches", style = MaterialTheme.typography.titleMedium)
        matches.forEach { match ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ItemCard(
                    item = match.item,
                    onClick = { onMatchClick(match.item) }
                )
                Text(
                    text = "${match.score}% match - ${match.reasons.joinToString()}",
                    modifier = Modifier.padding(horizontal = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
