package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.UserRole
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.state.EduSphereDashboardData
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.Crimson600
import com.example.ui.theme.Emerald100
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Gold100
import com.example.ui.theme.Gold700
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Violet100
import com.example.ui.theme.Violet600
import com.example.ui.theme.Violet700

@Composable
fun SettingsScreen(
    data: EduSphereDashboardData,
    isBusy: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSaveEmailConfig: (String, String, String, String, String) -> Unit,
    onSaveSmsConfig: (String, String, String, String) -> Unit,
    onSaveCloudConfig: (String, String) -> Unit,
    onToggleFeatureFlag: (String, Boolean) -> Unit,
    onCreateBackupCheck: () -> Unit,
    onSyncBackend: () -> Unit,
    onLogout: () -> Unit
) {
    val user = data.currentUser
    val school = data.activeSchool
    val isSuperAdmin = user?.role == UserRole.SUPER_ADMIN

    var emailProvider by remember(data.integrationConfig.emailProvider) { mutableStateOf(data.integrationConfig.emailProvider) }
    var emailEndpoint by remember(data.integrationConfig.emailEndpointUrl) { mutableStateOf(data.integrationConfig.emailEndpointUrl) }
    var senderEmail by remember(data.integrationConfig.senderEmail) { mutableStateOf(data.integrationConfig.senderEmail) }
    var senderName by remember(data.integrationConfig.senderName) { mutableStateOf(data.integrationConfig.senderName) }
    var emailApiKey by remember { mutableStateOf("") }

    var smsProvider by remember(data.integrationConfig.smsProvider) { mutableStateOf(data.integrationConfig.smsProvider) }
    var smsEndpoint by remember(data.integrationConfig.smsEndpointUrl) { mutableStateOf(data.integrationConfig.smsEndpointUrl) }
    var smsSenderId by remember(data.integrationConfig.smsSenderId) { mutableStateOf(data.integrationConfig.smsSenderId) }
    var smsApiKey by remember { mutableStateOf("") }

    var apiUrlInput by remember(data.apiBaseUrl, data.integrationConfig.cloudEndpointUrl) {
        mutableStateOf(data.apiBaseUrl.ifBlank { data.integrationConfig.cloudEndpointUrl })
    }
    var cloudApiKey by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = Violet600)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Account & Active School", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("User: ${user?.fullName ?: "—"} (${user?.role?.displayName ?: "—"})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Login ID: ${user?.loginId?.ifBlank { user.email } ?: "—"} • Email: ${user?.email ?: "—"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("School: ${school?.name ?: "Platform"} • ID: ${school?.schoolCode ?: user?.schoolCode ?: "PLATFORM"}", style = MaterialTheme.typography.bodySmall, color = Violet700)
                }
            }
        }

        // Theme & Multi-Language
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = Navy900)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Dark Navy Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Switch crisp white & deep navy palette", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = data.darkModeEnabled, onCheckedChange = onToggleDarkMode, modifier = Modifier.testTag("switch_dark_mode"))
                    }
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = Violet600)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("App Language", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = data.preferredLanguageCode == lang.code,
                                onClick = { onSetLanguage(lang.code) },
                                label = { Text(lang.displayName) }
                            )
                        }
                    }
                }
            }
        }

        // Encrypted Email & SMS Gateways (Super Admin)
        if (isSuperAdmin) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Email, contentDescription = null, tint = Violet600)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Encrypted Email Gateway", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            StatusPill(
                                text = if (data.integrationConfig.hasEmailApiKey) "Key Encrypted" else "Not Configured",
                                containerColor = if (data.integrationConfig.hasEmailApiKey) Emerald100 else Gold100,
                                contentColor = if (data.integrationConfig.hasEmailApiKey) Emerald600 else Gold700
                            )
                        }
                        Text(
                            "Credentials are encrypted in Android Keystore AES-256-GCM. Never stored in plain text.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("RESEND", "SENDGRID", "CUSTOM_WEBHOOK").forEach { prov ->
                                FilterChip(selected = emailProvider == prov, onClick = {
                                    emailProvider = prov
                                    emailEndpoint = when (prov) {
                                        "RESEND" -> "https://api.resend.com/emails"
                                        "SENDGRID" -> "https://api.sendgrid.com/v3/mail/send"
                                        else -> emailEndpoint
                                    }
                                }, label = { Text(prov) })
                            }
                        }
                        OutlinedTextField(value = emailEndpoint, onValueChange = { emailEndpoint = it }, label = { Text("Email API Endpoint URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = senderEmail, onValueChange = { senderEmail = it }, label = { Text("Verified Sender Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = senderName, onValueChange = { senderName = it }, label = { Text("Sender Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = emailApiKey,
                            onValueChange = { emailApiKey = it },
                            label = { Text(if (data.integrationConfig.hasEmailApiKey) "New API Key (leave blank to keep existing)" else "Email Provider API Key / Bearer Token") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSaveEmailConfig(emailProvider, emailEndpoint, senderEmail, senderName, emailApiKey)
                                emailApiKey = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Navy900),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Encrypt & Save Email Provider", color = PureWhite) }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Sms, contentDescription = null, tint = Violet600)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Encrypted SMS Gateway", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            StatusPill(
                                text = if (data.integrationConfig.hasSmsApiKey) "Key Encrypted" else "Optional",
                                containerColor = if (data.integrationConfig.hasSmsApiKey) Emerald100 else Violet100,
                                contentColor = if (data.integrationConfig.hasSmsApiKey) Emerald600 else Violet700
                            )
                        }
                        OutlinedTextField(value = smsEndpoint, onValueChange = { smsEndpoint = it }, label = { Text("SMS Webhook / Twilio Endpoint URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = smsSenderId, onValueChange = { smsSenderId = it }, label = { Text("Sender ID / From Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = smsApiKey,
                            onValueChange = { smsApiKey = it },
                            label = { Text("SMS Bearer Token (encrypted)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                onSaveSmsConfig(smsProvider, smsEndpoint, smsSenderId, smsApiKey)
                                smsApiKey = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Encrypt & Save SMS Provider") }
                    }
                }
            }
        }

        // Cloud REST API Sync
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = Violet600)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Backend REST API Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(value = apiUrlInput, onValueChange = { apiUrlInput = it }, label = { Text("Cloud REST Endpoint (HTTPS)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = cloudApiKey,
                        onValueChange = { cloudApiKey = it },
                        label = { Text("Cloud X-Api-Key (optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (data.lastSyncedAt > 0L) {
                        Text("Last synced: ${formatTimestamp(data.lastSyncedAt)}", style = MaterialTheme.typography.labelSmall, color = Emerald600)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onSaveCloudConfig(apiUrlInput, cloudApiKey); cloudApiKey = "" }, modifier = Modifier.weight(1f)) { Text("Save Endpoint") }
                        Button(onClick = onSyncBackend, enabled = !isBusy, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Violet600)) {
                            Text("Sync Now", color = PureWhite)
                        }
                    }
                }
            }
        }

        // Feature Flags & Update Compatibility Manager
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, tint = Gold700)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Feature Flags & Rollout Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    data.featureFlags.forEach { flag ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(flag.featureTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(flag.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = flag.isEnabled, enabled = isSuperAdmin, onCheckedChange = { onToggleFeatureFlag(flag.id, it) })
                        }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Violet600)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Backup, Updates & Compatibility", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onCreateBackupCheck,
                        modifier = Modifier.fillMaxWidth().testTag("create_backup_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900)
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create JSON Backup & Compatibility Check", color = PureWhite)
                    }
                    data.updateHistory.take(3).forEach { upd ->
                        Column {
                            Text("v${upd.versionName} (Schema v${upd.schemaVersion}) • ${upd.compatibilityStatus}", style = MaterialTheme.typography.labelLarge, color = Emerald600, fontWeight = FontWeight.Bold)
                            Text(upd.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Security & Activity Audit Log Preview
        if (data.auditLogs.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = Violet600)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Recent Security & Audit Trail (${data.auditLogs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        data.auditLogs.take(6).forEach { log ->
                            Column {
                                Text("${log.action} • ${log.userEmail}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text("${log.details} • ${formatTimestamp(log.timestamp)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("logout_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Crimson600)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = PureWhite)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out & Switch Account", color = PureWhite)
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = Violet600, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(stringResource(id = R.string.app_name), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(stringResource(id = R.string.app_tagline), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(id = R.string.developed_by), style = MaterialTheme.typography.labelMedium, color = Violet700, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
