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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.AuthUiState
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

@Composable
fun AuthOverlay(
    authUi: AuthUiState,
    onClose: () -> Unit,
    onSignInPassword: (String, String) -> Unit,
    onRegister: (String, String, String, String) -> Unit,
    onRequestOtp: (String) -> Unit,
    onVerifyOtp: (String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    // 0 = Login, 1 = OTP, 2 = Register, 3 = Forgot Password
    var mode by remember { mutableIntStateOf(0) }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }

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
                    .size(46.dp)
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
            Column {
                Text(
                    text = "MUSCLE TONIK ACCOUNT",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = PureWhite
                )
                Text(
                    text = "Shared identity with muscletonik.com",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = DarkGraphite,
            border = BorderStroke(1.dp, GraphiteBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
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
                Column {
                    Text(
                        text = "One Login for Web & Android",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite
                    )
                    Text(
                        text = "Authenticates directly against https://muscletonik.com/api/v1/ with Android Keystore token encryption.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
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
                            .clickable { mode = index }
                            .testTag("auth_tab_$index")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = if (selected) InkBlack else CoolGrey,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 11.dp)
                        )
                    }
                }
            }
        }

        authUi.errorMessage?.let { err ->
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

        authUi.statusNotice?.let { notice ->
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
                            onValueChange = { identifier = it },
                            label = { Text("Email or 10-digit Mobile") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_identifier_input")
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            singleLine = true,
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { mode = 3 }) {
                                Text("Forgot password?", color = ElectricLime, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = { onSignInPassword(identifier, password) },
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
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10) },
                            label = { Text("Mobile Number (+91)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (authUi.otpSentToPhone != null) {
                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { otpCode = it.filter { ch -> ch.isDigit() }.take(6) },
                                label = { Text("6-Digit OTP") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onVerifyOtp(phone, otpCode) },
                                enabled = !authUi.isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                if (authUi.isLoading) {
                                    CircularProgressIndicator(color = InkBlack, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                } else {
                                    Text("Verify OTP & Sign In", color = InkBlack, fontWeight = FontWeight.Black)
                                }
                            }
                        } else {
                            Button(
                                onClick = { onRequestOtp(phone) },
                                enabled = !authUi.isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                if (authUi.isLoading) {
                                    CircularProgressIndicator(color = InkBlack, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                } else {
                                    Text("Send Verification OTP", color = InkBlack, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }

                    2 -> {
                        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, colors = fieldColors, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), colors = fieldColors, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = phone, onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) }, label = { Text("10-Digit Mobile Number") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), colors = fieldColors, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Create Password (8+ chars)") }, singleLine = true, visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(), colors = fieldColors, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = { onRegister(fullName, email, phone, password) },
                            enabled = !authUi.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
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
                            text = "Reset Your Password",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite
                        )
                        Text(
                            text = "Enter your registered muscletonik.com email or mobile number to receive reset instructions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGrey
                        )
                        OutlinedTextField(
                            value = identifier,
                            onValueChange = { identifier = it },
                            label = { Text("Email or Mobile Number") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onForgotPassword(identifier) },
                            enabled = !authUi.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            if (authUi.isLoading) {
                                CircularProgressIndicator(color = InkBlack, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Text("Send Reset Link", color = InkBlack, fontWeight = FontWeight.Black)
                            }
                        }
                        TextButton(
                            onClick = { mode = 0 },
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
                text = "HTTPS TLS encrypted • Passwords are never stored locally • Session tokens encrypted via Android Keystore.",
                style = MaterialTheme.typography.bodySmall,
                color = CoolGrey
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
