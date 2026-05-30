package edu.sibau.lostandfound.ui.screens.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Person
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import edu.sibau.lostandfound.data.model.UserModel
import edu.sibau.lostandfound.ui.components.CustomTextField
import edu.sibau.lostandfound.ui.components.ErrorMessage
import edu.sibau.lostandfound.ui.components.LoadingDialog
import edu.sibau.lostandfound.utils.Resource
import edu.sibau.lostandfound.viewmodel.AuthViewModel
import edu.sibau.lostandfound.viewmodel.ProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    profileViewModel: ProfileViewModel = viewModel()
) {
    val currentUser by authViewModel.currentUser.collectAsState()
    val profileState by profileViewModel.profileState.collectAsState()
    val operationState by profileViewModel.operationState.collectAsState()
    val userId = authViewModel.currentUserId()
    val loadedUser = profileState.data ?: currentUser
    var initialized by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var cmsId by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var campus by remember { mutableStateOf("") }
    var degree by remember { mutableStateOf("") }
    var program by remember { mutableStateOf("") }
    var specialization by remember { mutableStateOf("") }
    var semester by remember { mutableStateOf("") }
    var profileImageUri by remember { mutableStateOf<Uri?>(null) }
    val isSaving = operationState is Resource.Loading

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { profileImageUri = it }
    )

    LaunchedEffect(userId) {
        if (userId.isNotBlank()) profileViewModel.loadProfile(userId)
    }

    LaunchedEffect(loadedUser) {
        val user = loadedUser
        if (user != null && !initialized) {
            fullName = user.fullName
            cmsId = user.cmsId
            phone = user.phoneNumber
            campus = user.campus
            degree = user.degree.ifBlank { user.degreeProgram }
            program = user.program.ifBlank { user.department }
            specialization = user.specialization
            semester = user.semester
            initialized = true
        }
    }

    LaunchedEffect(operationState) {
        if (operationState is Resource.Success) {
            profileViewModel.clearOperationState()
            authViewModel.checkAuth()
            onSaved()
        }
    }

    if (isSaving) {
        LoadingDialog(
            message = if (profileImageUri == null) "Saving profile" else "Uploading photo",
            supportingText = if (profileImageUri == null) {
                "Updating your profile details."
            } else {
                "Uploading your profile photo and saving changes."
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit profile") },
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
            if (operationState is Resource.Error) {
                ErrorMessage((operationState as Resource.Error).message)
            }
            if (loadedUser == null) {
                ErrorMessage("Profile is not available. Please log in again.")
            }
            ProfilePhotoPicker(
                imageUri = profileImageUri,
                imageUrl = loadedUser?.profileImageUrl.orEmpty(),
                onChoosePhoto = {
                    imagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )
            CustomTextField(fullName, { fullName = it }, "Full name", modifier = Modifier.fillMaxWidth())
            CustomTextField(
                phone,
                { phone = it },
                "Phone number",
                modifier = Modifier.fillMaxWidth(),
                keyboardType = KeyboardType.Phone
            )
            CustomTextField(cmsId, { cmsId = it }, "CMS ID", modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = loadedUser?.email.orEmpty(),
                onValueChange = {},
                label = { Text("Email") },
                modifier = Modifier.fillMaxWidth(),
                enabled = false
            )
            CustomTextField(campus, { campus = it }, "Campus", modifier = Modifier.fillMaxWidth())
            CustomTextField(
                degree,
                { degree = it },
                "Degree",
                modifier = Modifier.fillMaxWidth()
            )
            CustomTextField(
                program,
                { program = it },
                "Program",
                modifier = Modifier.fillMaxWidth()
            )
            CustomTextField(
                specialization,
                { specialization = it },
                "Specialization",
                modifier = Modifier.fillMaxWidth()
            )
            CustomTextField(
                semester,
                { semester = it },
                "Semester / designation",
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val user = loadedUser ?: return@Button
                    val cleanDegree = degree.trim()
                    val cleanProgram = program.trim()
                    val cleanSpecialization = specialization.trim()
                    profileViewModel.updateProfile(
                        UserModel(
                            userId = user.userId,
                            fullName = fullName.trim(),
                            email = user.email,
                            cmsId = cmsId.trim(),
                            phoneNumber = phone.trim(),
                            campus = campus.trim(),
                            degree = cleanDegree,
                            program = cleanProgram,
                            specialization = cleanSpecialization,
                            department = cleanProgram,
                            degreeProgram = formatDegreeProgram(cleanDegree, cleanProgram, cleanSpecialization),
                            semester = semester.trim(),
                            role = user.role,
                            profileImageUrl = user.profileImageUrl,
                            createdAt = user.createdAt
                        ),
                        profileImageUri = profileImageUri
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = loadedUser != null && !isSaving
            ) {
                Text(if (isSaving) "Saving..." else "Save profile")
            }
        }
    }
}

private fun formatDegreeProgram(degree: String, program: String, specialization: String): String {
    val base = "$degree $program".trim()
    return if (specialization.isBlank()) base else "$base - $specialization"
}

@Composable
private fun ProfilePhotoPicker(
    imageUri: Uri?,
    imageUrl: String,
    onChoosePhoto: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            when {
                imageUri != null -> AsyncImage(
                    model = imageUri,
                    contentDescription = "Selected profile photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                imageUrl.isNotBlank() -> AsyncImage(
                    model = imageUrl,
                    contentDescription = "Current profile photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                else -> Icon(
                    Icons.Outlined.Person,
                    contentDescription = null,
                    modifier = Modifier.size(54.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        TextButton(onClick = onChoosePhoto) {
            Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
            Text("Choose profile photo", modifier = Modifier.padding(start = 8.dp))
        }
    }
}
