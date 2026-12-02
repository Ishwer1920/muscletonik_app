package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SealVerificationResult
import com.example.ui.MuscleTonikUiState
import com.example.ui.components.MuscleTonikQrCanvas
import com.example.ui.components.ScallopedMemberAvatar
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.DarkGraphite
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.DiscountOrange
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElectricLimeContainer
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedBlue
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun MuscleHubScreen(
    uiState: MuscleTonikUiState,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onRefreshPass: () -> Unit,
    onVerifySeal: suspend (String) -> SealVerificationResult,
    onUpdateProfile: (String, String, String, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var batchInput by remember { mutableStateOf("") }
    var isCheckingSeal by remember { mutableStateOf(false) }
    var sealResult by remember { mutableStateOf<SealVerificationResult?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }

    val hours = uiState.passRemainingSeconds / 3600
    val minutes = (uiState.passRemainingSeconds % 3600) / 60
    val seconds = uiState.passRemainingSeconds % 60
    val formattedTimer = String.format(Locale.US, "%02d : %02d : %02d", hours, minutes, seconds)

    val displayName = uiState.memberProfile.fullName.ifBlank { "Muscle Tonik Guest" }
    val initials = displayName
        .split(" ")
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifEmpty { "MT" }

    val darkFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricLime,
        unfocusedBorderColor = GraphiteBorder,
        focusedTextColor = PureWhite,
        unfocusedTextColor = PureWhite,
        focusedLabelColor = ElectricLime,
        unfocusedLabelColor = CoolGrey,
        focusedContainerColor = DeepCharcoal,
        unfocusedContainerColor = DeepCharcoal
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DeepCharcoal)
            .testTag("muscle_hub_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with Verified Blue Accent
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = VerifiedBlue,
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text(
                            text = "MUSCLE HUB",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                            color = PureWhite
                        )
                        Text(
                            text = "Account • Seal Verifier • Digital QR Pass",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGrey
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkGraphite,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showEditDialog = true }
                        .testTag("hub_edit_profile_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit Saved Address",
                            tint = ElectricLime,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("Address", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                    }
                }
            }
        }

        // Unified muscletonik.com Account Sync Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = DarkGraphite,
                border = BorderStroke(
                    1.dp,
                    if (uiState.memberProfile.isSignedIn) FreshGreen.copy(alpha = 0.65f) else GraphiteBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (uiState.memberProfile.isSignedIn) FreshGreen.copy(alpha = 0.16f)
                                        else ElectricLimeContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (uiState.memberProfile.isSignedIn) {
                                        Icons.Outlined.CloudDone
                                    } else {
                                        Icons.Outlined.CloudSync
                                    },
                                    contentDescription = null,
                                    tint = if (uiState.memberProfile.isSignedIn) FreshGreen else ElectricLime
                                )
                            }
                            Column {
                                Text(
                                    text = if (uiState.memberProfile.isSignedIn) {
                                        displayName
                                    } else {
                                        "Sign in with muscletonik.com"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite
                                )
                                Text(
                                    text = if (uiState.memberProfile.isSignedIn) {
                                        uiState.memberProfile.email.ifBlank { uiState.memberProfile.phone }
                                    } else {
                                        "Shared web & app account • Android Keystore encrypted"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey
                                )
                            }
                        }

                        if (uiState.memberProfile.isSignedIn) {
                            TextButton(onClick = onSignOut) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                                    contentDescription = null,
                                    tint = DiscountOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Logout", color = DiscountOrange, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = onOpenAuth,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("profile_signin_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Login,
                                    contentDescription = null,
                                    tint = InkBlack,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sign In", color = InkBlack, fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    // Account Quick Actions Row: My Orders, Saved Addresses, Account Settings
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HubQuickTile(
                            icon = Icons.Outlined.LocalShipping,
                            label = "My Orders (${uiState.orders.size})",
                            onClick = onOpenOrders,
                            modifier = Modifier.weight(1f)
                        )
                        HubQuickTile(
                            icon = Icons.Outlined.LocationOn,
                            label = "Saved Address",
                            onClick = { showEditDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        HubQuickTile(
                            icon = Icons.Outlined.Settings,
                            label = "Account",
                            onClick = { if (uiState.memberProfile.isSignedIn) showEditDialog = true else onOpenAuth() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Administrator-Only Entry Point (Strictly shown ONLY when backend verifies an Admin role)
        if (uiState.memberProfile.isAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = DarkGraphite,
                    border = BorderStroke(1.5.dp, ElectricLime),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_entry_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ElectricLimeContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AdminPanelSettings,
                                    contentDescription = "Administrator Mode",
                                    tint = ElectricLime
                                )
                            }
                            Column {
                                Text(
                                    text = "MOBILE ADMIN PANEL",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = ElectricLime
                                )
                                Text(
                                    text = "Verified Role: ${uiState.memberProfile.role.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey
                                )
                            }
                        }
                        Button(
                            onClick = onOpenAdminDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("open_admin_dashboard_button")
                        ) {
                            Text("Open", color = InkBlack, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }

        // Administrator-Only Entry Point (Strictly shown ONLY when backend verifies an Admin role)
        if (uiState.memberProfile.isAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = DarkGraphite,
                    border = BorderStroke(1.5.dp, ElectricLime),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_entry_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ElectricLimeContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AdminPanelSettings,
                                    contentDescription = "Administrator Mode",
                                    tint = ElectricLime
                                )
                            }
                            Column {
                                Text(
                                    text = "MOBILE ADMIN PANEL",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = ElectricLime
                                )
                                Text(
                                    text = "Verified Role: ${uiState.memberProfile.role.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey
                                )
                            }
                        }
                        Button(
                            onClick = onOpenAdminDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("open_admin_dashboard_button")
                        ) {
                            Text("Open", color = InkBlack, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }

        // Dedicated Authenticity Seal Verifier (Strictly Backend-Authoritative!)
        item {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = ElectricLime
                        )
                        Text(
                            text = "AUTHENTICITY SEAL VERIFIER",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = PureWhite
                        )
                    }
                    Text(
                        text = "Enter your product batch or authenticity seal code to verify live against the muscletonik.com registry.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = batchInput,
                            onValueChange = {
                                batchInput = it.uppercase()
                                sealResult = null
                            },
                            singleLine = true,
                            placeholder = { Text("Enter batch / seal code", color = MutedGrey) },
                            colors = darkFieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("seal_batch_input")
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    isCheckingSeal = true
                                    sealResult = onVerifySeal(batchInput)
                                    isCheckingSeal = false
                                }
                            },
                            enabled = !isCheckingSeal,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("seal_verify_button")
                        ) {
                            if (isCheckingSeal) {
                                CircularProgressIndicator(
                                    color = InkBlack,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text("Verify", color = InkBlack, fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    sealResult?.let { result ->
                        val bgColor = if (result.isAuthentic) FreshGreen.copy(alpha = 0.14f) else DiscountOrange.copy(alpha = 0.14f)
                        val borderColor = if (result.isAuthentic) FreshGreen else DiscountOrange
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bgColor,
                            border = BorderStroke(1.dp, borderColor.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (result.isAuthentic) "VERIFIED AUTHENTIC" else "NOT VERIFIED",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = borderColor
                                )
                                if (result.productName.isNotBlank()) {
                                    Text(
                                        text = "Product: ${result.productName}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = PureWhite
                                    )
                                }
                                if (result.batchDetails.isNotBlank()) {
                                    Text(
                                        text = "Batch: ${result.batchDetails}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolGrey
                                    )
                                }
                                if (result.verifiedAt.isNotBlank()) {
                                    Text(
                                        text = "Verified at: ${result.verifiedAt}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CoolGrey
                                    )
                                }
                                Text(
                                    text = result.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite
                                )
                            }
                        }
                    }
                }
            }
        }

        // Stylish Digital QR Membership Pass (Uses opaque backend token only — never private PII!)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = DarkGraphite,
                border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ScallopedMemberAvatar(initials = initials, size = 46.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite
                                )
                                if (uiState.memberProfile.isSignedIn) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Verified Member",
                                        tint = VerifiedBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (uiState.memberProfile.isSignedIn) {
                                    "${uiState.memberProfile.memberId.ifBlank { "Synced Member" }} • ${uiState.memberProfile.tier}"
                                } else {
                                    "Sign in to activate your digital QR membership pass"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey
                            )
                        }
                        if (uiState.memberProfile.isSignedIn && uiState.memberProfile.memberId.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ElevatedGraphite)
                                    .clickable {
                                        val shareText =
                                            "Muscle Tonik Membership\nMember: $displayName\nID: ${uiState.memberProfile.memberId}\nhttps://muscletonik.com"
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Member ID"))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.IosShare,
                                    contentDescription = stringResource(R.string.cd_share_pass),
                                    tint = ElectricLime,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    val opaqueQrToken = uiState.memberProfile.passToken
                    if (uiState.memberProfile.isSignedIn && !opaqueQrToken.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = PureWhite,
                            modifier = Modifier.size(196.dp)
                        ) {
                            MuscleTonikQrCanvas(
                                opaqueToken = opaqueQrToken,
                                nonce = uiState.passSeedNonce,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DeepCharcoal,
                            border = BorderStroke(1.dp, GraphiteBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.pass_active_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CoolGrey
                                    )
                                    Text(
                                        text = "$formattedTimer",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.5.sp
                                        ),
                                        color = ElectricLime
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, ElectricLime, CircleShape)
                                        .clickable(onClick = onRefreshPass),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Timer,
                                        contentDescription = stringResource(R.string.cd_refresh_pass),
                                        tint = ElectricLime,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = DeepCharcoal,
                            border = BorderStroke(1.dp, GraphiteBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.QrCode2,
                                    contentDescription = null,
                                    tint = ElectricLime,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = if (uiState.memberProfile.isSignedIn) {
                                        "Backend QR Pass Token Pending"
                                    } else {
                                        "Sign In Required for QR Pass"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite
                                )
                                Text(
                                    text = "For your privacy, QR codes encode only a backend-issued opaque pass token from /api/v1/member-pass—never your private contact info.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(
                                    onClick = if (uiState.memberProfile.isSignedIn) onRefreshPass else onOpenAuth,
                                    border = BorderStroke(1.dp, ElectricLime),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = if (uiState.memberProfile.isSignedIn) "Fetch Pass Token" else "Sign In to Activate",
                                        color = ElectricLime,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = CoolGrey,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.pass_scan_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGrey
                        )
                    }
                }
            }
        }

        // Saved Address & Flagship Hub Info
        item {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = ElectricLime
                        )
                        Column {
                            Text(
                                text = "Saved Delivery Address (PIN ${uiState.memberProfile.pincode})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite
                            )
                            Text(
                                text = listOf(
                                    uiState.memberProfile.addressLine,
                                    uiState.memberProfile.city,
                                    uiState.memberProfile.state
                                ).filter { it.isNotBlank() }.joinToString(", ")
                                    .ifBlank { "Tap Address above to save your shipping address" },
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = FreshGreen
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.profile_store_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite
                            )
                            Text(
                                text = stringResource(R.string.profile_store_address),
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey
                            )
                            Text(
                                text = stringResource(R.string.profile_cod_note),
                                style = MaterialTheme.typography.labelSmall,
                                color = FreshGreen
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        HubEditProfileDialog(
            uiState = uiState,
            onDismiss = { showEditDialog = false },
            onSave = { name, phone, email, address, city, state, pin ->
                onUpdateProfile(name, phone, email, address, city, state, pin)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun HubQuickTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DeepCharcoal,
        border = BorderStroke(1.dp, GraphiteBorder),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ElectricLime,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = PureWhite,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HubEditProfileDialog(
    uiState: MuscleTonikUiState,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(uiState.memberProfile.fullName) }
    var phone by remember { mutableStateOf(uiState.memberProfile.phone) }
    var email by remember { mutableStateOf(uiState.memberProfile.email) }
    var address by remember { mutableStateOf(uiState.memberProfile.addressLine) }
    var city by remember { mutableStateOf(uiState.memberProfile.city) }
    var state by remember { mutableStateOf(uiState.memberProfile.state) }
    var pincode by remember { mutableStateOf(uiState.memberProfile.pincode) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricLime,
        unfocusedBorderColor = GraphiteBorder,
        focusedTextColor = PureWhite,
        unfocusedTextColor = PureWhite,
        focusedLabelColor = ElectricLime,
        unfocusedLabelColor = CoolGrey
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkGraphite,
        titleContentColor = PureWhite,
        textContentColor = PureWhite,
        title = { Text("Saved Address & Profile", fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, colors = fieldColors)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile") }, singleLine = true, colors = fieldColors)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, colors = fieldColors)
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Street Address") }, singleLine = true, colors = fieldColors)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = pincode,
                    onValueChange = { pincode = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("6-Digit PIN Code") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, email, address, city, state, pincode) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime)
            ) {
                Text("Save", color = InkBlack, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = CoolGrey) }
        }
    )
}
