package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.formatTeacherIdForDisplay
import com.example.notifications.LocalAlertStatus
import com.example.ui.theme.HeritageGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnSoftGoldTint
import com.example.ui.theme.OnSoftNavyTint
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SoftGoldTint
import com.example.ui.theme.SoftNavyTint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessRolesSheet(
    currentUserEmail: String,
    @Suppress("UNUSED_PARAMETER") currentUserId: String,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit,
    isSendingTestNotification: Boolean = false,
    onTestNotification: () -> Unit = {},
    localAlertStatus: LocalAlertStatus? = null,
    onToggleDailyReminders: (Boolean) -> Unit = {},
    onTogglePeriodAlerts: (Boolean) -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val displayUserId = formatTeacherIdForDisplay(currentUserEmail).ifBlank { "Signed-in account" }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Account",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Signed-in username/ID only (no role subtitle, no Account UID)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_user_id_card"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(RoyalNavy),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = "Signed-in User ID",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Text(
                        text = displayUserId,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("account_display_id"),
                    )
                }
            }

            // School Details Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SoftNavyTint.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, RoyalNavy.copy(alpha = 0.22f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("school_details_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = RoyalNavy,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "School Details",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = OnSoftNavyTint,
                        )
                    }

                    InfoDetailRow(
                        icon = Icons.Rounded.School,
                        label = "School Name",
                        value = "Govt Urdu HSS",
                        accent = RoyalNavy,
                    )
                    InfoDetailRow(
                        icon = Icons.Rounded.Badge,
                        label = "DISE Code",
                        value = "23440148121",
                        accent = RoyalNavy,
                        useMono = true,
                    )
                    InfoDetailRow(
                        icon = Icons.Rounded.LocationOn,
                        label = "Address",
                        value = "Near Bus Stand, Seoni, M.P. 480661",
                        accent = RoyalNavy,
                    )
                    InfoDetailRow(
                        icon = Icons.Rounded.Email,
                        label = "Email ID",
                        value = "urduseoni123@gmail.com",
                        accent = RoyalNavy,
                    )
                }
            }

            // Principal Details Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SoftGoldTint.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, HeritageGold.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("principal_details_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = HeritageGold,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Principal Details",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = OnSoftGoldTint,
                        )
                    }

                    InfoDetailRow(
                        icon = Icons.Rounded.Person,
                        label = "Principal Name",
                        value = "Mr. Nasir Mohammad Siddiqui",
                        accent = HeritageGold,
                    )
                    InfoDetailRow(
                        icon = Icons.Rounded.Call,
                        label = "Mobile Number",
                        value = "8770449902",
                        accent = HeritageGold,
                        useMono = true,
                    )
                }
            }

            // Local Reminders & Period Alerts Card (All Users)
            if (localAlertStatus != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("local_alerts_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = RoyalNavy,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Reminders & Period Alerts",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Daily reminders (IST)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "10:20 AM & 4:20 PM every day",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = localAlertStatus.dailyRemindersEnabled,
                                onCheckedChange = onToggleDailyReminders,
                                modifier = Modifier.testTag("toggle_daily_reminders"),
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Period change alerts",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Periods I–VI start times (Mon–Sat)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = localAlertStatus.periodAlertsEnabled,
                                onCheckedChange = onTogglePeriodAlerts,
                                modifier = Modifier.testTag("toggle_period_alerts"),
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (localAlertStatus.needsNotificationSettings) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                            } else {
                                SoftNavyTint.copy(alpha = 0.55f)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = if (localAlertStatus.needsNotificationSettings) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            RoyalNavy
                                        },
                                        modifier = Modifier.size(15.dp).padding(top = 1.dp),
                                    )
                                    Text(
                                        text = localAlertStatus.statusMessage,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (localAlertStatus.needsNotificationSettings) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            OnSoftNavyTint
                                        },
                                    )
                                }
                                if (localAlertStatus.needsNotificationSettings || localAlertStatus.needsExactAlarmSettings) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (localAlertStatus.needsNotificationSettings) {
                                            TextButton(
                                                onClick = onOpenNotificationSettings,
                                                modifier = Modifier.testTag("open_notification_settings_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Settings,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("Enable Notifications", style = MaterialTheme.typography.labelSmall)
                                            }
                                        } else if (localAlertStatus.needsExactAlarmSettings) {
                                            TextButton(
                                                onClick = onOpenExactAlarmSettings,
                                                modifier = Modifier.testTag("open_exact_alarm_settings_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Settings,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("Allow Exact Alarms", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isAdmin) {
                FilledTonalButton(
                    onClick = onTestNotification,
                    enabled = !isSendingTestNotification,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = SoftNavyTint,
                        contentColor = RoyalNavy,
                    ),
                    border = BorderStroke(1.dp, RoyalNavy.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("account_test_notification_button"),
                ) {
                    if (isSendingTestNotification) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = RoyalNavy,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isSendingTestNotification) "Sending…" else stringResource(R.string.action_test_notification),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("logout_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Log out", color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun InfoDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    useMono: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.14f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = value,
                    style = if (useMono) {
                        MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
