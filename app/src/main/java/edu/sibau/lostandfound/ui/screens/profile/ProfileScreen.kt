package edu.sibau.lostandfound.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import edu.sibau.lostandfound.ui.components.BottomNavigationBar
import edu.sibau.lostandfound.ui.components.ErrorMessage
import edu.sibau.lostandfound.viewmodel.AuthViewModel
import edu.sibau.lostandfound.viewmodel.ProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    authViewModel: AuthViewModel,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onEditProfile: () -> Unit,
    onLoggedOut: () -> Unit,
    profileViewModel: ProfileViewModel = viewModel()
) {
    val currentUser by authViewModel.currentUser.collectAsState()
    val profileState by profileViewModel.profileState.collectAsState()
    val userId = authViewModel.currentUserId()
    val user = profileState.data ?: currentUser
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(userId) {
        if (userId.isNotBlank()) profileViewModel.loadProfile(userId)
    }

    DisposableEffect(lifecycleOwner, userId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && userId.isNotBlank()) {
                profileViewModel.loadProfile(userId)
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
                title = { Text("Profile") },
                actions = {
                    IconButton(onClick = onEditProfile, enabled = user != null) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit profile")
                    }
                }
            )
        },
        bottomBar = { BottomNavigationBar(currentRoute = currentRoute, onNavigate = onNavigate) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (profileState.message != null) {
                ErrorMessage(profileState.message.orEmpty())
            }
            ProfileAvatar(imageUrl = user?.profileImageUrl.orEmpty())
            Text(
                text = user?.fullName ?: "Not logged in",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = user?.email ?: "Use Login to access your SIBAU account",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileRow("Phone", user?.phoneNumber.orEmpty())
                    ProfileRow("CMS ID", user?.cmsId.orEmpty())
                    ProfileRow("Campus", user?.campus.orEmpty())
                    ProfileRow("Degree", user?.degree.orEmpty().ifBlank { user?.degreeProgram.orEmpty() })
                    ProfileRow("Program", user?.program.orEmpty().ifBlank { user?.department.orEmpty() })
                    ProfileRow("Specialization", user?.specialization.orEmpty())
                    ProfileRow("Semester", user?.semester.orEmpty())
                    ProfileRow("Role", user?.role.orEmpty())
                }
            }
            FilledTonalButton(
                onClick = { onNavigate("about") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null)
                Text("About app", modifier = Modifier.padding(start = 8.dp))
            }
            Button(
                onClick = {
                    authViewModel.logout()
                    onLoggedOut()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = user != null
            ) {
                Icon(Icons.Outlined.Logout, contentDescription = null)
                Text("Log out", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun ProfileAvatar(imageUrl: String) {
    Box(
        modifier = Modifier
            .padding(top = 16.dp)
            .size(112.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrl.isBlank()) {
            Icon(
                Icons.Outlined.Person,
                contentDescription = null,
                modifier = Modifier.size(52.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        } else {
            AsyncImage(
                model = imageUrl,
                contentDescription = "Profile photo",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            modifier = Modifier.weight(0.45f),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value.ifBlank { "Not provided" },
            modifier = Modifier.weight(0.55f),
            fontWeight = FontWeight.SemiBold
        )
    }
}
