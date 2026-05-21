package edu.sibau.lostandfound.ui.screens.item

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import edu.sibau.lostandfound.data.model.ItemModel
import edu.sibau.lostandfound.data.model.UserModel
import edu.sibau.lostandfound.ui.components.CustomTextField
import edu.sibau.lostandfound.ui.components.DateTextField
import edu.sibau.lostandfound.ui.components.DropdownTextField
import edu.sibau.lostandfound.ui.components.EmptyState
import edu.sibau.lostandfound.ui.components.ErrorMessage
import edu.sibau.lostandfound.ui.components.LoadingDialog
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.utils.Resource
import edu.sibau.lostandfound.viewmodel.ItemViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditItemScreen(
    itemId: String,
    currentUser: UserModel?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: ItemViewModel = viewModel()
) {
    val selectedItemState by viewModel.selectedItemState.collectAsState()
    val operationState by viewModel.operationState.collectAsState()
    var originalItem by remember { mutableStateOf<ItemModel?>(null) }
    var initialized by remember { mutableStateOf(false) }
    var type by remember { mutableStateOf(Constants.TYPE_LOST) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var contactNumber by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { imageUri = it }
    )

    LaunchedEffect(itemId) {
        viewModel.loadItem(itemId)
    }

    LaunchedEffect(selectedItemState) {
        val item = (selectedItemState as? Resource.Success)?.data
        if (item != null && !initialized) {
            originalItem = item
            type = item.type
            title = item.title
            category = item.category
            description = item.description
            location = item.location
            date = item.date
            contactNumber = item.contactNumber
            initialized = true
        }
    }

    LaunchedEffect(operationState) {
        if (operationState is Resource.Success) {
            viewModel.clearOperationState()
            onSaved()
        }
    }

    if (operationState is Resource.Loading) {
        LoadingDialog("Saving changes")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit item") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        when (selectedItemState) {
            Resource.Loading, null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is Resource.Error -> {
                ErrorMessage(
                    (selectedItemState as Resource.Error).message,
                    modifier = Modifier
                        .padding(padding)
                        .padding(16.dp)
                )
            }
            is Resource.Success -> {
                val item = originalItem
                if (item == null) {
                    EmptyState("Item not found", "This post may have been deleted.")
                } else if (currentUser?.userId != item.postedByUserId) {
                    ErrorMessage(
                        "Only the post owner can edit this item.",
                        modifier = Modifier
                            .padding(padding)
                            .padding(16.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (operationState is Resource.Error) {
                            ErrorMessage((operationState as Resource.Error).message)
                        }
                        DropdownTextField(
                            value = type,
                            label = "Post type",
                            options = listOf(Constants.TYPE_LOST, Constants.TYPE_FOUND),
                            onValueChange = { type = it }
                        )
                        CustomTextField(title, { title = it }, "Item title", modifier = Modifier.fillMaxWidth())
                        DropdownTextField(
                            value = category,
                            label = "Category",
                            options = Constants.categories,
                            onValueChange = { category = it }
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Description") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 4
                        )
                        CustomTextField(location, { location = it }, "Location", modifier = Modifier.fillMaxWidth())
                        DateTextField(date, { date = it }, label = "Date")
                        CustomTextField(
                            contactNumber,
                            { contactNumber = it },
                            "Contact number",
                            modifier = Modifier.fillMaxWidth(),
                            keyboardType = KeyboardType.Phone
                        )
                        TextButton(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
                            Text("Change image", modifier = Modifier.padding(start = 8.dp))
                        }
                        val previewModel: Any? = imageUri ?: item.imageUrl.takeIf { it.isNotBlank() }
                        previewModel?.let {
                            AsyncImage(
                                model = it,
                                contentDescription = "Item image",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Button(
                            onClick = {
                                viewModel.updateItem(
                                    item.copy(
                                        title = title.trim(),
                                        description = description.trim(),
                                        category = category.trim(),
                                        type = type,
                                        location = location.trim(),
                                        date = date.trim(),
                                        contactNumber = contactNumber.trim()
                                    ),
                                    imageUri
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save changes")
                        }
                    }
                }
            }
        }
    }
}
