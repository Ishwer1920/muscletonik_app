package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SavedWebAccount
import com.example.ui.components.MuscleTonikLogoMark
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.DarkGraphite
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElectricLimeContainer
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.InkBlack
import com.example.ui.theme.PureWhite

/**
 * Explicit user consent dialog displayed before accessing Android's Password Manager
 * (Google Password Manager / mobile browser saved credentials) for muscletonik.com.
 */
@Composable
fun WebLoginSyncConsentDialog(
    savedAccountsCount: Int,
    onConfirmFetch: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkGraphite,
        titleContentColor = PureWhite,
        textContentColor = CoolGrey,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MuscleTonikLogoMark(size = 38.dp, cornerRadius = 10.dp)
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ElectricLimeContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = null,
                        tint = ElectricLime,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = "Access Saved Muscle Tonik Web Logins?",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = PureWhite
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Allow Muscle Tonik to securely check your Android Password Manager (mobile web browser saved logins) for muscletonik.com?",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite
                )
                Text(
                    text = "If saved accounts are found, Android will show how many logins you have and let you pick which account to sign in with.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey
                )
                if (savedAccountsCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ElectricLimeContainer,
                        border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "$savedAccountsCount previously synced Muscle Tonik account(s) also ready on this device.",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricLime,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = FreshGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Protected by Android Credential Manager — passwords stay encrypted.",
                        style = MaterialTheme.typography.labelSmall,
                        color = FreshGreen
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmFetch,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("web_sync_consent_yes")
            ) {
                Text("Yes, Fetch Logins", color = InkBlack, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("web_sync_consent_cancel")
            ) {
                Text("Not Now", color = CoolGrey)
            }
        }
    )
}

/**
 * Displays synced Muscle Tonik accounts and lets the user choose which account to log in with,
 * or explains how to link saved Google Password Manager web logins when none are returned yet.
 */
@Composable
fun SavedAccountsPickerDialog(
    savedAccounts: List<SavedWebAccount>,
    statusMessage: String?,
    onChooseAccount: (SavedWebAccount) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onRetryPasswordManager: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkGraphite,
        titleContentColor = PureWhite,
        textContentColor = CoolGrey,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (savedAccounts.isNotEmpty()) {
                        "${savedAccounts.size} Saved Muscle Tonik Login${if (savedAccounts.size == 1) "" else "s"}"
                    } else {
                        "No Saved Web Logins Found Yet"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = PureWhite
                )
                Text(
                    text = if (savedAccounts.isNotEmpty()) {
                        "Choose an account below to continue"
                    } else {
                        "Sign in once to save & sync across web and Android"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!statusMessage.isNullOrBlank()) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
                }

                if (savedAccounts.isNotEmpty()) {
                    savedAccounts.forEachIndexed { idx, account ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DeepCharcoal,
                            border = BorderStroke(1.dp, GraphiteBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onChooseAccount(account) }
                                .testTag("saved_account_item_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(ElectricLimeContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PersonOutline,
                                        contentDescription = null,
                                        tint = ElectricLime,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = account.fullName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = account.identifier,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ElectricLime,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = account.roleLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CoolGrey
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveAccount(account.identifier) },
                                    modifier = Modifier.testTag("remove_saved_account_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove saved account",
                                        tint = CoolGrey,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DeepCharcoal,
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "How web-to-app login sync works:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite
                            )
                            Text(
                                text = "1. Sign in once below with 'Save login to Google Password Manager' enabled.\n2. Android securely saves your email & password so next time one tap signs you in.\n3. Once muscletonik.com hosts /.well-known/assetlinks.json, logins saved in Chrome will also appear automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                OutlinedButton(
                    onClick = onRetryPasswordManager,
                    border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Check Google Password Manager Again", color = ElectricLime, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Enter Login Manually", color = InkBlack, fontWeight = FontWeight.Black)
            }
        }
    )
}
