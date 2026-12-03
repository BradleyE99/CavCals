package com.example.cavcals.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cavcals.R
import com.example.cavcals.ui.components.Banner
import com.example.cavcals.ui.components.PillButton
import com.example.cavcals.ui.theme.cav
import com.example.cavcals.ui.theme.CavCalsTheme

/**
 * Connects the login form to [LoginViewModel]. This wrapper is the only part that knows about
 * the ViewModel; [LoginForm] below just draws state and reports events, which keeps it easy to
 * preview.
 */
@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    loginViewModel: LoginViewModel = viewModel(),
) {
    // Collect the ViewModel's StateFlow as Compose state. Each new LoginUiState triggers a
    // recomposition, and collection pauses while the app is in the background.
    val uiState by loginViewModel.uiState.collectAsStateWithLifecycle()
    // Inside an Activity's setContent, LocalContext is that Activity. Google's account picker
    // needs it to draw on top of the app.
    val context = LocalContext.current

    // Pass function references instead of the ViewModel itself: the form sends events up and
    // the ViewModel decides what they mean.
    LoginForm(
        uiState = uiState,
        onEmailChange = loginViewModel::onEmailChange,
        onPasswordChange = loginViewModel::onPasswordChange,
        onConfirmPasswordChange = loginViewModel::onConfirmPasswordChange,
        onSubmitClick = loginViewModel::onSubmitClick,
        onToggleModeClick = loginViewModel::onToggleModeClick,
        onGoogleSignInClick = { loginViewModel.onGoogleSignInClick(context) },
        modifier = modifier,
    )
}

@Composable
fun LoginForm(
    uiState: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onSubmitClick: () -> Unit,
    onToggleModeClick: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCreate = uiState.isCreateAccountMode
    val cav = MaterialTheme.cav

    // Whether the password is shown is purely visual, so it lives here rather than in the
    // ViewModel. It starts as false so the password is masked by default, and rememberSaveable
    // keeps the choice across rotation.
    var isPasswordVisible by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        // Navy brand header that runs up behind the status bar.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cav.heroGradient)
                .statusBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(cav.scanGradient),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = Color.White, modifier = Modifier.size(42.dp))
            }
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayMedium,
                color = cav.onHero,
            )
            Text(
                stringResource(R.string.login_tagline),
                style = MaterialTheme.typography.titleMedium,
                color = cav.calories,
            )
        }

        // The form sits on a rounded sheet that overlaps the bottom of the header.
        Column(
            modifier = Modifier
                .offset(y = (-32).dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(if (isCreate) R.string.signup_title else R.string.login_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = uiState.email,
                onValueChange = onEmailChange,
                label = { Text(stringResource(R.string.login_email_label)) },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                isError = uiState.emailError != null,
                supportingText = uiState.emailError?.let { { Text(stringResource(it)) } },
                singleLine = true,
                enabled = !uiState.isLoading,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = uiState.password,
                onValueChange = onPasswordChange,
                label = { Text(stringResource(R.string.login_password_label)) },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                isError = uiState.passwordError != null,
                supportingText = uiState.passwordError?.let { { Text(stringResource(it)) } },
                singleLine = true,
                enabled = !uiState.isLoading,
                shape = MaterialTheme.shapes.medium,
                // Masking is a display transformation only; the real text still goes to the ViewModel.
                visualTransformation = if (isPasswordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                        Icon(
                            if (isPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = stringResource(
                                if (isPasswordVisible) R.string.login_hide_password_description
                                else R.string.login_show_password_description
                            ),
                        )
                    }
                },
                // In create mode the keyboard moves on to Confirm password; otherwise Done submits.
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = if (isCreate) ImeAction.Next else ImeAction.Done,
                ),
                // Pressing Done on the keyboard sends the same event as tapping Log in.
                keyboardActions = KeyboardActions(onDone = { onSubmitClick() }),
                modifier = Modifier.fillMaxWidth(),
            )

            if (isCreate) {
                OutlinedTextField(
                    value = uiState.confirmPassword,
                    onValueChange = onConfirmPasswordChange,
                    label = { Text(stringResource(R.string.signup_confirm_password_label)) },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    isError = uiState.confirmPasswordError != null,
                    supportingText = uiState.confirmPasswordError?.let { { Text(stringResource(it)) } },
                    singleLine = true,
                    enabled = !uiState.isLoading,
                    shape = MaterialTheme.shapes.medium,
                    // Follows the same Show/Hide toggle as the password field above.
                    visualTransformation = if (isPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSubmitClick() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // The Firebase error is announced by screen readers when it appears (live region).
            uiState.loginError?.let { messageId ->
                Banner(text = stringResource(messageId), icon = Icons.Rounded.ErrorOutline)
            }

            // Disabled while loading so one tap sends exactly one Firebase request. It re-enables
            // when the request fails, which is how the user retries.
            val loadingDescription = stringResource(
                if (isCreate) R.string.signup_in_progress else R.string.login_in_progress
            )
            PillButton(
                text = stringResource(if (isCreate) R.string.signup_button else R.string.login_button),
                onClick = onSubmitClick,
                loading = uiState.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { if (uiState.isLoading) contentDescription = loadingDescription },
            )

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.login_or),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                HorizontalDivider(Modifier.weight(1f))
            }

            // Same isLoading guard as the email button, so only one sign-in runs at a time.
            OutlinedButton(
                onClick = onGoogleSignInClick,
                enabled = !uiState.isLoading,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text(stringResource(R.string.login_google_button), style = MaterialTheme.typography.labelLarge)
            }

            TextButton(
                onClick = onToggleModeClick,
                enabled = !uiState.isLoading,
            ) {
                Text(
                    stringResource(
                        if (isCreate) R.string.signup_switch_to_login else R.string.login_switch_to_signup
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginFormPreview() {
    CavCalsTheme {
        LoginForm(
            uiState = LoginUiState(
                email = "student@example.com",
                loginError = R.string.login_error_invalid_credentials,
            ),
            onEmailChange = {},
            onPasswordChange = {},
            onConfirmPasswordChange = {},
            onSubmitClick = {},
            onToggleModeClick = {},
            onGoogleSignInClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CreateAccountFormPreview() {
    CavCalsTheme {
        LoginForm(
            uiState = LoginUiState(
                email = "student@example.com",
                isCreateAccountMode = true,
                confirmPasswordError = R.string.signup_error_password_mismatch,
            ),
            onEmailChange = {},
            onPasswordChange = {},
            onConfirmPasswordChange = {},
            onSubmitClick = {},
            onToggleModeClick = {},
            onGoogleSignInClick = {},
        )
    }
}
