package com.mascomow.ui.screens.register

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mascomow.R
import com.mascomow.data.local.entity.DogSize
import com.mascomow.ui.components.FormTextField
import com.mascomow.ui.components.labelRes
import com.mascomow.ui.theme.MascomowTheme
import org.koin.androidx.compose.koinViewModel

/** "Screen" del registro: conoce el ViewModel y avisa a la navegación al terminar. */
@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RegisterViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.registerSuccess) {
        if (uiState.registerSuccess) onRegisterSuccess()
    }

    RegisterContent(
        uiState = uiState,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onDogNameChange = viewModel::onDogNameChange,
        onDogBreedChange = viewModel::onDogBreedChange,
        onDogSizeChange = viewModel::onDogSizeChange,
        onRegisterClick = viewModel::onRegisterClick,
        onBackToLogin = onBackToLogin,
        modifier = modifier,
    )
}

/** "Content" del registro: solo estado + lambdas. */
@Composable
fun RegisterContent(
    uiState: RegisterUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onDogNameChange: (String) -> Unit,
    onDogBreedChange: (String) -> Unit,
    onDogSizeChange: (DogSize) -> Unit,
    onRegisterClick: () -> Unit,
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.screen_register), style = MaterialTheme.typography.headlineMedium)

            // --- Datos de la persona ---
            Text(
                stringResource(R.string.register_section_user),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            FormTextField(uiState.name, onNameChange, R.string.field_name, errorRes = uiState.nameError)
            FormTextField(
                uiState.email, onEmailChange, R.string.field_email,
                errorRes = uiState.emailError, keyboardType = KeyboardType.Email,
            )
            FormTextField(
                uiState.password, onPasswordChange, R.string.field_password,
                errorRes = uiState.passwordError, isPassword = true,
            )

            // --- Datos de su perro ---
            Text(
                stringResource(R.string.register_section_dog),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            FormTextField(uiState.dogName, onDogNameChange, R.string.field_dog_name, errorRes = uiState.dogNameError)
            FormTextField(uiState.dogBreed, onDogBreedChange, R.string.field_dog_breed, errorRes = uiState.dogBreedError)

            Text(stringResource(R.string.field_dog_size), style = MaterialTheme.typography.bodyMedium)
            DogSizeSelector(selected = uiState.dogSize, onSelected = onDogSizeChange)

            Button(
                onClick = onRegisterClick,
                enabled = !uiState.isLoading,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth(),
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.action_register))
                }
            }
            TextButton(onClick = onBackToLogin, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.register_go_to_login))
            }
        }
    }
}

/** Selector de una sola opción entre los tres tamaños. */
@Composable
private fun DogSizeSelector(selected: DogSize, onSelected: (DogSize) -> Unit) {
    val sizes = DogSize.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        sizes.forEachIndexed { index, size ->
            SegmentedButton(
                selected = size == selected,
                onClick = { onSelected(size) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = sizes.size),
            ) {
                Text(stringResource(size.labelRes()))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterContentPreview() {
    MascomowTheme {
        RegisterContent(
            uiState = RegisterUiState(name = "Ana", dogName = "Kira", emailError = R.string.error_email_invalid),
            onNameChange = {}, onEmailChange = {}, onPasswordChange = {},
            onDogNameChange = {}, onDogBreedChange = {}, onDogSizeChange = {},
            onRegisterClick = {}, onBackToLogin = {},
        )
    }
}
