package edu.sibau.lostandfound.ui.screens.item

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import edu.sibau.lostandfound.ui.components.ErrorMessage
import edu.sibau.lostandfound.ui.components.LoadingDialog
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.utils.DateUtils
import edu.sibau.lostandfound.utils.Resource
import edu.sibau.lostandfound.viewmodel.ItemViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemScreen(
    currentUser: UserModel?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: ItemViewModel = viewModel()
) {
    var type by remember { mutableStateOf(Constants.TYPE_LOST) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(DateUtils.todayInput()) }
    var contactNumber by remember { mutableStateOf(currentUser?.phoneNumber.orEmpty()) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    val operationState by viewModel.operationState.collectAsState()
    val isSubmitting = operationState is Resource.Loading

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { imageUri = it }
    )

    LaunchedEffect(operationState) {
        if (operationState is Resource.Success) {
            viewModel.clearOperationState()
            onSaved()
        }
    }

    if (isSubmitting) {
        LoadingDialog(
            message = if (imageUri == null) "Saving post" else "Uploading post",
            supportingText = if (imageUri == null) {
                "Saving your item details."
            } else {
                "Uploading the image and saving your item details."
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add item") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (currentUser == null) {
                ErrorMessage("Please log in before posting an item.")
            }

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
            CustomTextField(
                value = location,
                onValueChange = { location = it },
                label = if (type == Constants.TYPE_LOST) "Last seen location" else "Found location",
                modifier = Modifier.fillMaxWidth()
            )
            DateTextField(
                value = date,
                onValueChange = { date = it },
                label = if (type == Constants.TYPE_LOST) "Date lost" else "Date found"
            )
            CustomTextField(
                value = contactNumber,
                onValueChange = { contactNumber = it },
                label = "Contact number",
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
                Text("Choose image", modifier = Modifier.padding(start = 8.dp))
            }
            imageUri?.let { uri ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    AsyncImage(
                        model = uri,
                        contentDescription = "Selected item image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val user = currentUser ?: return@Button
                    viewModel.addItem(
                        item = ItemModel(
                            title = title.trim(),
                            description = description.trim(),
                            category = category.trim(),
                            type = type,
                            location = location.trim(),
                            date = date.trim(),
                            postedByUserId = user.userId,
                            postedByName = user.fullName,
                            contactNumber = contactNumber.trim(),
                            status = Constants.STATUS_ACTIVE,
                            isApproved = true
                        ),
                        imageUri = imageUri
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = currentUser != null && !isSubmitting
            ) {
                Text(if (isSubmitting) "Submitting..." else "Submit Post")
            }
        }
    }
}
