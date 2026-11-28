package com.telegramfeed.feature.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * Root auth composable. It observes [AuthViewModel.uiState] and uses
 * [AnimatedContent] to transition between individual sub-screens.
 *
 * @param viewModel Provided by Hilt via [hiltViewModel].
 * @param onAuthorized Callback invoked when [AuthUiState.Authorized] is reached.
 */
@Composable
fun AuthScreen(
    onAuthorized: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Surface errors from every state as a Snackbar
    val errorMessage = when (val s = uiState) {
        is AuthUiState.WaitPhone -> s.error
        is AuthUiState.WaitCode -> s.error
        is AuthUiState.WaitPassword -> s.error
        is AuthUiState.Error -> s.message
        else -> null
    }
    LaunchedEffect(errorMessage) {
        if (!errorMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(
                message = errorMessage,
                duration = SnackbarDuration.Short,
            )
        }
    }

    // Navigate out of auth as soon as we're authorised
    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Authorized) {
            onAuthorized()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(snackbarData = data)
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AnimatedContent(
                targetState = uiState,
                transitionSpec = {
                    // Slide in from right, slide out to left
                    (slideInHorizontally { it } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it } + fadeOut())
                },
                contentKey = { state ->
                    // Use class name as key so transitions fire between distinct states
                    state::class.simpleName
                },
                label = "AuthScreenTransition",
            ) { state ->
                when (state) {
                    AuthUiState.Idle -> {
                        /* Empty; ViewModel immediately moves to WelcomeDisclaimer */
                    }

                    AuthUiState.WelcomeDisclaimer -> {
                        WelcomeDisclaimerScreen(
                            onContinue = { viewModel.onDisclaimerAccepted() },
                        )
                    }

                    is AuthUiState.WaitPhone -> {
                        PhoneInputScreen(
                            isLoading = state.isLoading,
                            onSendCode = { phone -> viewModel.onPhoneSubmit(phone) },
                        )
                    }

                    is AuthUiState.WaitCode -> {
                        CodeInputScreen(
                            phoneNumber = state.phoneNumber,
                            codeInfo = state.codeInfo,
                            isLoading = state.isLoading,
                            onVerify = { code -> viewModel.onCodeSubmit(code) },
                            onResend = { viewModel.onRetry() },
                        )
                    }

                    is AuthUiState.WaitPassword -> {
                        PasswordScreen(
                            hint = state.hint,
                            isLoading = state.isLoading,
                            onSignIn = { password -> viewModel.onPasswordSubmit(password) },
                        )
                    }

                    AuthUiState.Authorized -> {
                        /* Navigation handled by LaunchedEffect above */
                    }

                    is AuthUiState.Error -> {
                        // Generic error state — show retry option via PhoneInputScreen
                        PhoneInputScreen(
                            isLoading = false,
                            onSendCode = { phone -> viewModel.onPhoneSubmit(phone) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PhoneInputScreen(
    isLoading: Boolean,
    onSendCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var phone by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Вход в Telegram",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Введите ваш номер телефона в международном формате",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(24.dp))
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Номер телефона (+...)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = { onSendCode(phone.trim()) },
            modifier = Modifier.fillMaxWidth(),
            enabled = phone.isNotBlank() && !isLoading,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text("Продолжить")
            }
        }
    }
}

@Composable
fun CodeInputScreen(
    phoneNumber: String,
    codeInfo: String?,
    isLoading: Boolean,
    onVerify: (String) -> Unit,
    onResend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var code by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Код подтверждения",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Код отправлен на номер $phoneNumber",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!codeInfo.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = codeInfo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            label = { Text("Код из Telegram") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = { onVerify(code.trim()) },
            modifier = Modifier.fillMaxWidth(),
            enabled = code.isNotBlank() && !isLoading,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text("Подтвердить")
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(
            onClick = onResend,
            enabled = !isLoading,
        ) {
            Text("Отправить повторно")
        }
    }
}

@Composable
fun PasswordScreen(
    hint: String?,
    isLoading: Boolean,
    onSignIn: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var password by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Облачный пароль",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Для вашего аккаунта включена двухфакторная аутентификация",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!hint.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Подсказка: $hint",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Пароль") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = { onSignIn(password) },
            modifier = Modifier.fillMaxWidth(),
            enabled = password.isNotBlank() && !isLoading,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text("Войти")
            }
        }
    }
}
