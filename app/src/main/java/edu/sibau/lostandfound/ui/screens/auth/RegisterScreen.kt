package edu.sibau.lostandfound.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import edu.sibau.lostandfound.ui.components.DropdownTextField
import edu.sibau.lostandfound.ui.components.ErrorMessage
import edu.sibau.lostandfound.ui.components.LoadingDialog
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.utils.Resource
import edu.sibau.lostandfound.viewmodel.AuthViewModel

private const val OtherOption = "Other"

private val CampusOptions = listOf(
    "Main Campus",
    "Khairpur Campus",
    "Kandhkot Campus",
    "Mirpurkhas Campus",
    "Dadu Campus",
    OtherOption
)

private val DegreeOptions = listOf(
    "BBA",
    "BS",
    "BE",
    "B.Ed",
    "MS",
    "ME",
    "M.Phil",
    OtherOption
)

private val ProgramOptions = listOf(
    "Accounting & Finance",
    "Actuarial & Risk Management",
    "Artificial Intelligence",
    "Business Administration",
    "Computer Science",
    "Computer Systems Engineering",
    "Data Science",
    "Economics",
    "Education",
    "Electrical Engineering",
    "Electronics and Communication",
    "Finance",
    "Human Resource Management",
    "Management Science",
    "Marketing",
    "Mathematics",
    "Media & Communication",
    "Physical Education & Sports Sciences",
    "Power",
    "Software Engineering",
    "Telecommunication",
    OtherOption
)

private val SpecializationOptions = listOf(
    "Finance",
    "Marketing",
    "Human Resource Management",
    "Power",
    "Electronics",
    "Telecommunication",
    "Data Science",
    "Actuarial & Risk Management",
    "HRM",
    OtherOption
)

@Composable
fun RegisterScreen(
    authViewModel: AuthViewModel,
    onRegisterSuccess: () -> Unit,
    onLoginClick: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var cmsId by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var campusSelection by remember { mutableStateOf("") }
    var customCampus by remember { mutableStateOf("") }
    var degreeSelection by remember { mutableStateOf("") }
    var customDegree by remember { mutableStateOf("") }
    var programSelection by remember { mutableStateOf("") }
    var customProgram by remember { mutableStateOf("") }
    var specializationSelection by remember { mutableStateOf("") }
    var customSpecialization by remember { mutableStateOf("") }
    var semester by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var role by remember { mutableStateOf(Constants.ROLE_STUDENT) }
    val authState by authViewModel.authState.collectAsState()
    val isLoading = authState is Resource.Loading
    val passwordsMismatch = password.isNotBlank() &&
        confirmPassword.isNotBlank() &&
        password != confirmPassword

    LaunchedEffect(Unit) {
        authViewModel.clearAuthState()
    }

    LaunchedEffect(authState) {
        if (authState is Resource.Success) {
            authViewModel.clearAuthState()
            onRegisterSuccess()
        }
    }

    if (isLoading) {
        LoadingDialog("Sending verification email")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Create account", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Register with your official Sukkur IBA email.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))

        if (authState is Resource.Error) {
            ErrorMessage((authState as Resource.Error).message)
            Spacer(Modifier.height(12.dp))
        }
        if (formError != null) {
            ErrorMessage(formError.orEmpty())
            Spacer(Modifier.height(12.dp))
        }

        OutlinedTextField(fullName, { fullName = it }, label = { Text("Full name") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            email,
            { email = it },
            label = { Text("University email") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = cmsId,
            onValueChange = {
                cmsId = it
                formError = null
            },
            label = { Text("CMS ID") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            phone,
            { phone = it },
            label = { Text("Phone number") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true
        )
        Spacer(Modifier.height(10.dp))
        DropdownTextField(
            value = campusSelection,
            label = "Campus",
            options = CampusOptions,
            onValueChange = {
                campusSelection = it
                formError = null
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (campusSelection == OtherOption) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = customCampus,
                onValueChange = {
                    customCampus = it
                    formError = null
                },
                label = { Text("Enter campus") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        Spacer(Modifier.height(10.dp))
        DropdownTextField(
            value = degreeSelection,
            label = "Degree",
            options = DegreeOptions,
            onValueChange = {
                degreeSelection = it
                formError = null
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (degreeSelection == OtherOption) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = customDegree,
                onValueChange = {
                    customDegree = it
                    formError = null
                },
                label = { Text("Enter degree") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        Spacer(Modifier.height(10.dp))
        DropdownTextField(
            value = programSelection,
            label = "Program / specialization",
            options = ProgramOptions,
            onValueChange = {
                programSelection = it
                formError = null
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (programSelection == OtherOption) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = customProgram,
                onValueChange = {
                    customProgram = it
                    formError = null
                },
                label = { Text("Enter program / specialization") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        Spacer(Modifier.height(10.dp))
        DropdownTextField(
            value = specializationSelection,
            label = "Specialization (optional)",
            options = SpecializationOptions,
            onValueChange = {
                specializationSelection = it
                formError = null
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (specializationSelection == OtherOption) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = customSpecialization,
                onValueChange = {
                    customSpecialization = it
                    formError = null
                },
                label = { Text("Enter specialization") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(semester, { semester = it }, label = { Text("Semester / designation") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            password,
            {
                password = it
                formError = null
            },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            confirmPassword,
            {
                confirmPassword = it
                formError = null
            },
            label = { Text("Confirm password") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation(),
            isError = passwordsMismatch,
            supportingText = {
                if (passwordsMismatch) {
                    Text("Passwords do not match.")
                }
            },
            singleLine = true
        )
        Spacer(Modifier.height(12.dp))
        Text("Role", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Constants.ROLE_STUDENT, Constants.ROLE_FACULTY, Constants.ROLE_STAFF).forEach { option ->
                FilterChip(
                    selected = role == option,
                    onClick = { role = option },
                    label = { Text(option.replaceFirstChar { it.uppercase() }) }
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                val selectedCampus = resolveSelection(campusSelection, customCampus)
                val selectedDegree = resolveSelection(degreeSelection, customDegree)
                val selectedProgram = resolveSelection(programSelection, customProgram)
                val selectedSpecialization = resolveOptionalSelection(
                    specializationSelection,
                    customSpecialization
                )
                formError = validateRegistrationForm(
                    cmsId = cmsId,
                    campusSelection = campusSelection,
                    customCampus = customCampus,
                    degreeSelection = degreeSelection,
                    customDegree = customDegree,
                    programSelection = programSelection,
                    customProgram = customProgram,
                    specializationSelection = specializationSelection,
                    customSpecialization = customSpecialization,
                    password = password,
                    confirmPassword = confirmPassword
                )
                if (formError == null) {
                    authViewModel.register(
                        fullName = fullName,
                        email = email,
                        password = password,
                        confirmPassword = confirmPassword,
                        cmsId = cmsId,
                        phoneNumber = phone,
                        campus = selectedCampus,
                        degree = selectedDegree,
                        program = selectedProgram,
                        specialization = selectedSpecialization,
                        semester = semester,
                        role = role
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        ) {
            Text("Create Account")
        }
        TextButton(onClick = onLoginClick, modifier = Modifier.fillMaxWidth()) {
            Text("Already have an account? Log in")
        }
    }
}

private fun resolveSelection(selection: String, customValue: String): String {
    return if (selection == OtherOption) customValue.trim() else selection.trim()
}

private fun resolveOptionalSelection(selection: String, customValue: String): String {
    return if (selection.isBlank()) "" else resolveSelection(selection, customValue)
}

private fun validateRegistrationForm(
    cmsId: String,
    campusSelection: String,
    customCampus: String,
    degreeSelection: String,
    customDegree: String,
    programSelection: String,
    customProgram: String,
    specializationSelection: String,
    customSpecialization: String,
    password: String,
    confirmPassword: String
): String? {
    return when {
        cmsId.isBlank() -> "Please enter your CMS ID."
        campusSelection.isBlank() -> "Select your campus."
        campusSelection == OtherOption && customCampus.isBlank() -> "Enter your campus."
        degreeSelection.isBlank() -> "Select your degree."
        degreeSelection == OtherOption && customDegree.isBlank() -> "Enter your degree."
        programSelection.isBlank() -> "Select your program."
        programSelection == OtherOption && customProgram.isBlank() -> "Enter your program."
        specializationSelection == OtherOption && customSpecialization.isBlank() -> "Enter your specialization."
        password.isBlank() -> "Enter your password."
        confirmPassword.isBlank() -> "Confirm your password."
        password != confirmPassword -> "Passwords do not match."
        else -> null
    }
}
