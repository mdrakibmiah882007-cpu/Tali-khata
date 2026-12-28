package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BusinessProfile
import com.example.ui.theme.TaliKhataThemeTokens
import com.example.util.BengaliFormat

@Composable
fun SettingsScreen(
    profile: BusinessProfile,
    userEmail: String?,
    onSaveProfile: (
        businessName: String,
        ownerName: String,
        phone: String,
        address: String,
        openingCash: Double,
        reminderTemplate: String,
        useBengaliDigits: Boolean,
    ) -> Unit,
    onToggleBengaliDigits: (Boolean) -> Unit,
    onSignOutClick: () -> Unit,
) {
    val ledger = TaliKhataThemeTokens.ledger
    val useBn = profile.useBengaliDigits
    var showEditShop by remember { mutableStateOf(false) }
    var showEditReminder by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "header") {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "সেটিংস ও ব্যবসা",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
            }
        }

        // Business Profile Card
        item(key = "shop_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(16.dp),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Store,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.businessName.ifBlank { "আমার দোকান" },
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (profile.ownerName.isNotBlank()) {
                                Text(
                                    text = profile.ownerName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        TextButton(
                            onClick = { showEditShop = true },
                            modifier = Modifier.testTag("edit_profile_button"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("বদল")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = ledger.subtleDivider)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = ledger.receivable,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.cloud_synced),
                                style = MaterialTheme.typography.labelLarge,
                                color = ledger.receivable,
                            )
                        }
                        Text(
                            text = "প্রারম্ভিক ক্যাশ: ${BengaliFormat.formatTaka(profile.openingCash, useBn)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Preferences Group
        item(key = "preferences") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "বাংলা সংখ্যা ব্যবহার করুন",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (useBn) "উদাহরণ: ৳১,২৫০" else "উদাহরণ: ৳1,250",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = useBn,
                            onCheckedChange = onToggleBengaliDigits,
                            modifier = Modifier.testTag("bengali_digits_switch"),
                        )
                    }
                    HorizontalDivider(color = ledger.subtleDivider)
                    SettingsActionRow(
                        icon = Icons.Rounded.Message,
                        title = "তাগাদা মেসেজ টেমপ্লেট",
                        subtitle = "কাস্টমারকে বাকি জানানোর বার্তা সাজান",
                        onClick = { showEditReminder = true },
                        modifier = Modifier.testTag("edit_reminder_template_row"),
                    )
                    HorizontalDivider(color = ledger.subtleDivider)
                    SettingsActionRow(
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        title = stringResource(R.string.logout),
                        subtitle = "অ্যাকাউন্ট থেকে নিরাপদে বের হন",
                        tint = MaterialTheme.colorScheme.error,
                        onClick = { showLogoutConfirm = true },
                        modifier = Modifier.testTag("logout_row"),
                    )
                }
            }
        }
    }

    if (showEditShop) {
        EditShopDialog(
            profile = profile,
            onDismiss = { showEditShop = false },
            onSave = { name, owner, phone, address, openingCash ->
                onSaveProfile(
                    name, owner, phone, address, openingCash,
                    profile.reminderTemplate, profile.useBengaliDigits,
                )
                showEditShop = false
            },
        )
    }

    if (showEditReminder) {
        EditReminderTemplateDialog(
            currentTemplate = profile.reminderTemplate.ifBlank {
                stringResource(R.string.default_reminder_template)
            },
            onDismiss = { showEditReminder = false },
            onSave = { newTemplate ->
                onSaveProfile(
                    profile.businessName.ifBlank { "আমার দোকান" },
                    profile.ownerName,
                    profile.phone,
                    profile.address,
                    profile.openingCash,
                    newTemplate,
                    profile.useBengaliDigits,
                )
                showEditReminder = false
            },
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("লগ আউট করবেন?", style = MaterialTheme.typography.titleLarge) },
            text = { Text("আপনার সব হিসাব ক্লাউডে নিরাপদ আছে। পুনরায় লগ ইন করলে সব তথ্য ফিরে পাবেন।") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onSignOutClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("confirm_logout_button"),
                ) {
                    Text(stringResource(R.string.logout))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EditShopDialog(
    profile: BusinessProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Double) -> Unit,
) {
    var shopName by remember { mutableStateOf(profile.businessName.ifBlank { "আমার দোকান" }) }
    var ownerName by remember { mutableStateOf(profile.ownerName) }
    var phone by remember { mutableStateOf(profile.phone) }
    var address by remember { mutableStateOf(profile.address) }
    var openingCashText by remember {
        mutableStateOf(
            if (profile.openingCash == 0.0) "" else profile.openingCash.toLong().toString()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("দোকানের তথ্য", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it.take(60) },
                    label = { Text("দোকানের নাম *") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it.take(60) },
                    label = { Text("মালিকের নাম") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(20) },
                    label = { Text("মোবাইল নম্বর") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it.take(150) },
                    label = { Text("ঠিকানা") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = openingCashText,
                    onValueChange = { openingCashText = it.take(12) },
                    label = { Text("প্রারম্ভিক ক্যাশ (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = shopName.trim().ifEmpty { "আমার দোকান" }
                    val opening = BengaliFormat.parseAmount(openingCashText)?.coerceAtLeast(0.0) ?: 0.0
                    onSave(cleanName, ownerName.trim(), phone.trim(), address.trim(), opening)
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun EditReminderTemplateDialog(
    currentTemplate: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var template by remember { mutableStateOf(currentTemplate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("তাগাদা মেসেজ", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "নাম: {name}, দোকান: {shop}, বাকি টাকা: {amount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = template,
                    onValueChange = { template = it.take(300) },
                    label = { Text("মেসেজ") },
                    minLines = 3,
                    maxLines = 5,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(template.trim()) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
