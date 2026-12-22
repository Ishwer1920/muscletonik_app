package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.auth.WebCredentialFetchResult
import com.example.auth.WebCredentialSyncHelper
import com.example.data.SavedWebAccount
import com.example.ui.AuthUiState
import com.example.ui.components.MuscleTonikLogoMark
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.DarkGraphite
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.DiscountOrange
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElectricLimeContainer
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.InkBlack
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.launch

@Composable
fun AuthOverlay(
    authUi: AuthUiState,
    savedAccounts: List<SavedWebAccount>,
    onClose: () -> Unit,
    onSignInPassword: (String, String, Boolean) -> Unit,
    onRegister: (String, String, String, String, Boolean) -> Unit,
    onRequestOtp: (String, String) -> Unit,
    onVerifyOtp: (String, String, String) -> Unit,
    onResetOtpFlow: () -> Unit,
    onForgotPassword: (String) -> Unit,
    onVerifyForgotOtp: (String) -> Unit,
    onConfirmForgotReset: (String, String) -> Unit,
    onResetForgotFlow: () -> Unit,
    onRemoveSavedAccount: (String) -> Unit,
    onClearFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 0 = Login, 1 = OTP, 2 = Register, 3 = Forgot Password
    var mode by remember { mutableIntStateOf(0) }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var saveToPasswordManager by remember { mutableStateOf(true) }
    var localValidationError by remember { mutableStateOf<String?>(null) }
    var localSyncNotice by remember { mutableStateOf<String?>(null) }

    var isFetchingWebCreds by remember { mutableStateOf(false) }
    var showWebSyncConsentDialog by remember { mutableStateOf(false) }
    var showSavedAccountsDialog by remember { mutableStateOf(false) }
    var pickerStatusMessage by remember { mutableStateOf<String?>(null) }

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    var otpIdentifier by remember { mutableStateOf("") }
    var otpFullName by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }

    var forgotIdentifierInput by remember { mutableStateOf("") }
    var forgotOtpCode by remember { mutableStateOf("") }
    var newResetPassword by remember { mutableStateOf("") }
    var confirmResetPassword by remember { mutableStateOf("") }

    fun launchWebPasswordFetch(allowedIds: Set<String> = emptySet()) {
        scope.launch {
            isFetchingWebCreds = true
            localValidationError = null
            localSyncNotice = null
            val result = WebCredentialSyncHelper.fetchSavedWebPassword(
                activityContext = context,
                allowedUserIds = allowedIds
            )
            isFetchingWebCreds = false
            when (result) {
                is WebCredentialFetchResult.PasswordFound -> {
                    identifier = result.username
                    password = result.password
                    localSyncNotice = "Fetched saved login for ${result.username} — signing you in..."
                    mode = 0
                    showSavedAccountsDialog = false
                    onSignInPassword(result.username, result.password, false)
                }
                is WebCredentialFetchResult.Cancelled -> {
                    if (savedAccounts.isNotEmpty()) {
                        pickerStatusMessage = "Choose from your ${savedAccounts.size} synced Muscle Tonik account(s) below."
                        showSavedAccountsDialog = true
                    }
                }
                is WebCredentialFetchResult.NoSavedCredentials -> {
                    pickerStatusMessage = if (savedAccounts.isNotEmpty()) {
                        "Google Password Manager had no linked browser password yet, so here are your ${savedAccounts.size} synced Muscle Tonik account(s)."
                    } else {
                        "No saved muscletonik.com login was returned by Google Password Manager yet."
                    }
                    showSavedAccountsDialog = true
                }
                is WebCredentialFetchResult.Error -> {
                    pickerStatusMessage = result.message
                    if (savedAccounts.isNotEmpty()) {
                        showSavedAccountsDialog = true
                    } else {
                        localValidationError = result.message
                    }
                }
            }
        }
    }

    LaunchedEffect(authUi.otpDevCode) {
        val code = authUi.otpDevCode
        if (!code.isNullOrBlank()) {
            otpCode = code.filter { it.isDigit() }.take(6)
        }
    }

    LaunchedEffect(authUi.forgotStep, authUi.statusNotice) {
        if (mode == 3 &&
            authUi.forgotStep == 1 &&
            authUi.statusNotice?.contains("Password updated", ignoreCase = true) == true
        ) {
            forgotOtpCode = ""
            newResetPassword = ""
            confirmResetPassword = ""
            mode = 0
        }
    }

    if (showWebSyncConsentDialog) {
        WebLoginSyncConsentDialog(
            savedAccountsCount = savedAccounts.size,
            onConfirmFetch = {
                showWebSyncConsentDialog = false
                launchWebPasswordFetch()
            },
            onDismiss = { showWebSyncConsentDialog = false }
        )
    }

    if (showSavedAccountsDialog) {
        SavedAccountsPickerDialog(
            savedAccounts = savedAccounts,
            statusMessage = pickerStatusMessage,
            onChooseAccount = { acct ->
                showSavedAccountsDialog = false
                identifier = acct.identifier
                mode = 0
                launchWebPasswordFetch(allowedIds = setOf(acct.identifier))
            },
            onRemoveAccount = onRemoveSavedAccount,
            onRetryPasswordManager = {
                showSavedAccountsDialog = false
                launchWebPasswordFetch()
            },
            onDismiss = { showSavedAccountsDialog = false }
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricLime,
        unfocusedBorderColor = GraphiteBorder,
        focusedTextColor = PureWhite,
        unfocusedTextColor = PureWhite,
        focusedLabelColor = ElectricLime,
        unfocusedLabelColor = CoolGrey,
        focusedContainerColor = DeepCharcoal,
        unfocusedContainerColor = DeepCharcoal
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeepCharcoal)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("auth_overlay"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(DarkGraphite)
                    .clickable(onClick = onClose)
                    .testTag("auth_back_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = PureWhite
                )
            }
            MuscleTonikLogoMark(size = 40.dp, cornerRadius = 11.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MUSCLE TONIK ACCOUNT",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = PureWhite
                )
                Text(
                    text = "Shared identity with muscletonik.com",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey
                )
            }
        }

        // Sync Saved Login from Mobile Web Browser Banner Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = DarkGraphite,
            border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElectricLimeContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudSync,
                            contentDescription = null,
                            tint = ElectricLime
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sync Saved Web Login",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite
                        )
                        Text(
                            text = if (savedAccounts.isNotEmpty()) {
                                "${savedAccounts.size} saved login(s) synced • Tap to check browser Password Manager & pick your account."
                            } else {
                                "Saved your muscletonik.com email & password in your mobile browser? Fetch & choose your account securely."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGrey
                        )
                    }
                }
                OutlinedButton(
                    onClick = { showWebSyncConsentDialog = true },
                    enabled = !authUi.isLoading && !isFetchingWebCreds,
                    border = BorderStroke(1.2.dp, ElectricLime),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("auth_sync_web_login_button")
                ) {
                    if (isFetchingWebCreds) {
                        CircularProgressIndicator(
                            color = ElectricLime,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = null,
                            tint = ElectricLime,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Fetch Saved Login from Web Browser",
                            color = ElectricLime,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        // Mode Switcher Tabs
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = DarkGraphite,
            border = BorderStroke(1.dp, GraphiteBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Login", "OTP", "Register").forEachIndexed { index, label ->
                    val selected = mode == index
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ElectricLime else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                mode = index
                                localValidationError = null
                                localSyncNotice = null
                                onClearFeedback()
                            }
                            .testTag("auth_tab_$index")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = if (selected) InkBlack else CoolGrey,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }

        val visibleError = localValidationError ?: authUi.errorMessage
        visibleError?.let { err ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DiscountOrange.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, DiscountOrange.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = PureWhite,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        val visibleNotice = localSyncNotice ?: authUi.statusNotice
        visibleNotice?.let { notice ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = FreshGreen.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, FreshGreen.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = notice,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = FreshGreen,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = DarkGraphite,
            border = BorderStroke(1.dp, GraphiteBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (mode) {
                    0 -> {
                        OutlinedTextField(
                            value = identifier,
                            onValueChange = {
                                identifier = it
                                localValidationError = null
                            },
                            label = { Text("Email or 10-digit Mobile") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_identifier_input")
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                localValidationError = null
                            },
                            label = { Text("Password") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Toggle password visibility",
                                        tint = CoolGrey
                                    )
                                }
                            },
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { saveToPasswordManager = !saveToPasswordManager },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = saveToPasswordManager,
                                onCheckedChange = { saveToPasswordManager = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = ElectricLime,
                                    checkmarkColor = InkBlack,
                                    uncheckedColor = CoolGrey
                                )
                            )
                            Text(
                                text = "Save login to Google Password Manager (syncs with web)",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    forgotIdentifierInput = identifier
                                    localValidationError = null
                                    localSyncNotice = null
                                    onResetForgotFlow()
                                    mode = 3
                                },
                                modifier = Modifier.testTag("auth_forgot_password_button")
                            ) {
                                Text("Forgot password?", color = ElectricLime, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = {
                                localValidationError = null
                                localSyncNotice = null
                                onSignInPassword(identifier, password, saveToPasswordManager)
                            },
                            enabled = !authUi.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("auth_submit_login")
                        ) {
                            if (authUi.isLoading) {
                                CircularProgressIndicator(color = InkBlack, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Text("Sign In to Muscle Tonik", color = InkBlack, fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    1 -> {
                        Text(
                            text = "Sign In with 6-Digit Email OTP",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite
                        )
                        Text(
                            text = "Enter your email address to get a 6-digit login code from muscletonik.com.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGrey
                        )
                        OutlinedTextField(
                            value = otpIdentifier,
                            onValueChange = {
                                otpIdentifier = it
                                localValidationError = null
                            },
                            enabled = authUi.otpSentToPhone == null,
                            label = { Text("Email Address (or 10-digit Mobile)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_otp_identifier_input")
                        )
                        if (authUi.otpSentToPhone != null) {
                            if (authUi.otpPurpose == "signup") {
                                OutlinedTextField(
                                    value = otpFullName,
                                    onValueChange = { otpFullName = it },
                                    label = { Text("Full Name (for new account)") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_otp_name_input")
                                )
                            }
                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { otpCode = it.filter { ch -> ch.isDigit() }.take(6) },
                                label = { Text("6-Digit OTP") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_otp_code_input")
                            )
                            Button(
                                onClick = {
                                    onVerifyOtp(authUi.otpSentToPhone, otpCode, otpFullName)
                                },
                                enabled = !authUi.isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("auth_verify_otp_button")
                            ) {
                                if (authUi.isLoading) {
                                    CircularProgressIndicator(color = InkBlack, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                } else {
                                    Text("Verify OTP & Sign In", color = InkBlack, fontWeight = FontWeight.Black)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = {
                                        otpCode = ""
                                        onResetOtpFlow()
                                    },
                                    enabled = !authUi.isLoading
                                ) {
                                    Text("Change Email", color = CoolGrey)
                                }
                                TextButton(
                                    onClick = { onRequestOtp(authUi.otpSentToPhone, otpFullName) },
                                    enabled = !authUi.isLoading
                                ) {
                                    Text("Resend OTP", color = ElectricLime, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Button(
                                onClick = { onRequestOtp(otpIdentifier, otpFullName) },
                                enabled = !authUi.isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("auth_send_otp_button")
                            ) {
                                if (authUi.isLoading) {
                                    CircularProgressIndicator(color = InkBlack, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                } else {
                                    Text("Send Verification OTP", color = InkBlack, fontWeight = FontWeight.Black)
                                }
                            }
                            HorizontalDivider(color = GraphiteBorder)
                            TextButton(
                                onClick = {
                                    mode = 0
                                    showWebSyncConsentDialog = true
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(
                                    text = "Prefer instant login? Use Saved Web Login",
                                    color = ElectricLime,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    2 -> {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it
                                localValidationError = null
                            },
                            label = { Text("Full Name") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_register_name_input")
                        )
                        OutlinedTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                localValidationError = null
                            },
                            label = { Text("Email Address") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_register_email_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = {
                                phone = it.filter { c -> c.isDigit() }.take(10)
                                localValidationError = null
                            },
                            label = { Text("10-Digit Mobile Number") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_register_phone_input")
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                localValidationError = null
                            },
                            label = { Text("Create Password") },
                            supportingText = {
                                Text(
                                    text = "Minimum 8 characters with both letters & numbers",
                                    color = CoolGrey
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Toggle password visibility",
                                        tint = CoolGrey
                                    )
                                }
                            },
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_register_password_input")
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                localValidationError = null
                            },
                            label = { Text("Confirm Password") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_register_confirm_password_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { saveToPasswordManager = !saveToPasswordManager },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = saveToPasswordManager,
                                onCheckedChange = { saveToPasswordManager = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = ElectricLime,
                                    checkmarkColor = InkBlack,
                                    uncheckedColor = CoolGrey
                                )
                            )
                            Text(
                                text = "Save new login to Google Password Manager",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = {
                                if (password != confirmPassword) {
                                    localValidationError = "Passwords do not match. Please re-enter the same password."
                                } else {
                                    localValidationError = null
                                    onRegister(fullName, email, phone, password, saveToPasswordManager)
                                }
                            },
                            enabled = !authUi.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("auth_submit_register")
                        ) {
                            if (authUi.isLoading) {
                                CircularProgressIndicator(color = InkBlack, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Text("Create Unified Account", color = InkBlack, fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = when (authUi.forgotStep) {
                                2 -> "Verify Reset OTP"
                                3 -> "Set New Password"
                                else -> "Reset Your Password"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite
                        )
                        when (authUi.forgotStep) {
                            1 -> {
                                Text(
                                    text = "Enter your registered mobile number or email from muscletonik.com to receive a 6-digit verification code.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey
                                )
                                OutlinedTextField(
                                    value = forgotIdentifierInput,
                                    onValueChange = { forgotIdentifierInput = it },
                                    label = { Text("Mobile Number or Email") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_forgot_identifier_input")
                                )
                                Button(
                                    onClick = { onForgotPassword(forgotIdentifierInput) },
                                    enabled = !authUi.isLoading,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("auth_forgot_send_otp_button")
                                ) {
                                    if (authUi.isLoading) {
                                        CircularProgressIndicator(color = InkBlack, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                    } else {
                                        Text("Send Verification Code", color = InkBlack, fontWeight = FontWeight.Black)
                                    }
                                }
                            }

                            2 -> {
                                Text(
                                    text = "Enter the 6-digit code sent to ${authUi.forgotDestination.ifBlank { authUi.forgotIdentifier }}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey
                                )
                                OutlinedTextField(
                                    value = forgotOtpCode,
                                    onValueChange = { forgotOtpCode = it.filter { ch -> ch.isDigit() }.take(6) },
                                    label = { Text("6-Digit Verification Code") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_forgot_otp_input")
                                )
                                Button(
                                    onClick = { onVerifyForgotOtp(forgotOtpCode) },
                                    enabled = !authUi.isLoading,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("auth_forgot_verify_button")
                                ) {
                                    if (authUi.isLoading) {
                                        CircularProgressIndicator(color = InkBlack, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                    } else {
                                        Text("Verify Code", color = InkBlack, fontWeight = FontWeight.Black)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(
                                        onClick = {
                                            forgotOtpCode = ""
                                            onResetForgotFlow()
                                        },
                                        enabled = !authUi.isLoading
                                    ) {
                                        Text("Change Account", color = CoolGrey)
                                    }
                                    TextButton(
                                        onClick = { onForgotPassword(authUi.forgotIdentifier) },
                                        enabled = !authUi.isLoading
                                    ) {
                                        Text("Resend Code", color = ElectricLime, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            else -> {
                                Text(
                                    text = "Choose a strong new password (8+ characters with letters and numbers). It will sync immediately with muscletonik.com.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey
                                )
                                OutlinedTextField(
                                    value = newResetPassword,
                                    onValueChange = { newResetPassword = it },
                                    label = { Text("New Password") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                            Icon(
                                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                contentDescription = "Toggle password visibility",
                                                tint = CoolGrey
                                            )
                                        }
                                    },
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_forgot_new_password_input")
                                )
                                OutlinedTextField(
                                    value = confirmResetPassword,
                                    onValueChange = { confirmResetPassword = it },
                                    label = { Text("Confirm New Password") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_forgot_confirm_password_input")
                                )
                                Button(
                                    onClick = { onConfirmForgotReset(newResetPassword, confirmResetPassword) },
                                    enabled = !authUi.isLoading,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("auth_forgot_update_password_button")
                                ) {
                                    if (authUi.isLoading) {
                                        CircularProgressIndicator(color = InkBlack, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                    } else {
                                        Text("Update Password", color = InkBlack, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }

                        TextButton(
                            onClick = {
                                forgotOtpCode = ""
                                newResetPassword = ""
                                confirmResetPassword = ""
                                onResetForgotFlow()
                                mode = 0
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Back to Login", color = CoolGrey)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = FreshGreen,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "HTTPS encrypted • Passwords managed only by Android Credential Manager • Sessions encrypted with Android Keystore.",
                style = MaterialTheme.typography.bodySmall,
                color = CoolGrey
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
