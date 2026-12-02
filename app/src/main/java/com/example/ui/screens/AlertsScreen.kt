package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MuscleTonikCatalog
import com.example.ui.MuscleTonikUiState
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.DarkGraphite
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElectricLimeContainer
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.PureWhite

@Composable
fun AlertsScreen(
    uiState: MuscleTonikUiState,
    onRefreshAlerts: () -> Unit,
    onAlertClick: (alertId: String, linkedProductId: String?, linkedOrderNumber: String?) -> Unit,
    onToggleIntakeSlot: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val completedCount = uiState.completedIntakeSlotIds.size
    val totalSlots = MuscleTonikCatalog.dailyStackSlots.size

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DeepCharcoal)
            .testTag("alerts_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "NOTIFICATION CENTER",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                        color = PureWhite
                    )
                    Text(
                        text = "Order updates, deals, restocks & account alerts",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DarkGraphite,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onRefreshAlerts)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh notifications",
                            tint = ElectricLime,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        if (uiState.notifications.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = DarkGraphite,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ElectricLimeContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = null,
                                tint = ElectricLime,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = "You're all caught up",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite
                        )
                        Text(
                            text = "Real order updates, back-in-stock alerts, and official muscletonik.com campaigns will appear here once pushed from the backend.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGrey,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(uiState.notifications, key = { it.id }) { alert ->
                val unread = alert.isUnread && alert.id !in uiState.readAlertIds
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (unread) ElectricLimeContainer.copy(alpha = 0.65f) else DarkGraphite,
                    border = BorderStroke(
                        1.dp,
                        if (unread) ElectricLime.copy(alpha = 0.5f) else GraphiteBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onAlertClick(alert.id, alert.linkedProductId, alert.linkedOrderNumber)
                        }
                        .testTag("alert_card_${alert.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ElectricLimeContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = ElectricLime,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ElectricLime
                                ) {
                                    Text(
                                        text = alert.categoryTag.uppercase(),
                                        color = InkBlack,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = alert.timestampLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedGrey
                                )
                            }

                            Text(
                                text = alert.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite
                            )
                            Text(
                                text = alert.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey
                            )
                        }
                    }
                }
            }
        }

        // Personal Daily Stack Routine Checklist
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = DarkGraphite,
                border = BorderStroke(1.dp, GraphiteBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "DAILY STACK CHECKLIST",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = PureWhite
                            )
                            Text(
                                text = "Personal local tracker for today's routine",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (completedCount == totalSlots) FreshGreen else ElectricLime
                        ) {
                            Text(
                                text = "$completedCount / $totalSlots",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                color = InkBlack,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    MuscleTonikCatalog.dailyStackSlots.forEach { slot ->
                        val isDone = slot.id in uiState.completedIntakeSlotIds
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DeepCharcoal,
                            border = BorderStroke(
                                1.dp,
                                if (isDone) FreshGreen.copy(alpha = 0.65f) else GraphiteBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleIntakeSlot(slot.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isDone) {
                                        Icons.Filled.CheckCircle
                                    } else {
                                        Icons.Outlined.RadioButtonUnchecked
                                    },
                                    contentDescription = if (isDone) "Completed" else "Mark done",
                                    tint = if (isDone) FreshGreen else MutedGrey,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = slot.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = PureWhite
                                    )
                                    Text(
                                        text = "${slot.timeLabel} • ${slot.dosage}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolGrey
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
