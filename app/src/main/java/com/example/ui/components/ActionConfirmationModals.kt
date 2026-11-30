package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import com.example.ui.theme.CallEnd
import com.example.ui.theme.Contacts
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.call.IncomingCallEvent
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.PendingAction

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActionConfirmationDialogs(
    pendingAction: PendingAction?,
    onSelectWhatsAppContact: (com.example.automation.ContactMatch) -> Unit,
    onUpdateWhatsAppMessage: (String) -> Unit,
    onConfirmWhatsApp: () -> Unit,
    onSelectPhoneContact: (com.example.automation.ContactMatch) -> Unit,
    onConfirmCall: (String?) -> Unit,
    onRefreshContacts: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onRefreshContacts()
    }

    when (pendingAction) {
        is PendingAction.WhatsAppConfirmation -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = CosmicCard,
                title = {
                    Text("Confirm WhatsApp Message", style = MaterialTheme.typography.titleLarge)
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Recipient query: ${pendingAction.contactQuery.ifBlank { "Any contact" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        if (pendingAction.missingContactsPermission) {
                            OutlinedButton(
                                onClick = { contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                                modifier = Modifier.testTag("grant_contacts_whatsapp_btn")
                            ) {
                                Icon(Icons.Filled.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Allow Contacts Lookup")
                            }
                        } else if (pendingAction.matchedContacts.isNotEmpty()) {
                            Text("Select matching contact:", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pendingAction.matchedContacts.forEach { contact ->
                                    FilterChip(
                                        selected = pendingAction.selectedContact?.phoneNumber == contact.phoneNumber,
                                        onClick = { onSelectWhatsAppContact(contact) },
                                        label = { Text("${contact.name} (${contact.phoneNumber})") }
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "No matching saved contact found — WhatsApp will let you pick recipient or send directly.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }

                        OutlinedTextField(
                            value = pendingAction.messageBody,
                            onValueChange = onUpdateWhatsAppMessage,
                            label = { Text("Prepared Message") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("whatsapp_message_input"),
                            minLines = 2
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onConfirmWhatsApp,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow, contentColor = CosmicObsidian),
                        modifier = Modifier.testTag("confirm_whatsapp_send_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Approve & Send")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
            )
        }

        is PendingAction.PhoneCallConfirmation -> {
            var manualNumber by remember(pendingAction) {
                mutableStateOf(pendingAction.selectedContact?.phoneNumber.orEmpty())
            }
            val callPermLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                onConfirmCall(manualNumber)
            }

            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = CosmicCard,
                title = {
                    Text("Confirm Voice Call", style = MaterialTheme.typography.titleLarge)
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Requested contact: ${pendingAction.contactQuery}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        if (pendingAction.missingContactsPermission) {
                            OutlinedButton(
                                onClick = { contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                                modifier = Modifier.testTag("grant_contacts_call_btn")
                            ) {
                                Icon(Icons.Filled.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Allow Contacts Access")
                            }
                        } else if (pendingAction.matchedContacts.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pendingAction.matchedContacts.forEach { contact ->
                                    FilterChip(
                                        selected = pendingAction.selectedContact?.phoneNumber == contact.phoneNumber,
                                        onClick = {
                                            onSelectPhoneContact(contact)
                                            manualNumber = contact.phoneNumber
                                        },
                                        label = { Text("${contact.name} (${contact.phoneNumber})") }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = manualNumber,
                            onValueChange = { manualNumber = it },
                            label = { Text("Phone Number") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("call_number_input"),
                            singleLine = true
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val hasCallPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CALL_PHONE
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!hasCallPerm) {
                                callPermLauncher.launch(Manifest.permission.CALL_PHONE)
                            } else {
                                onConfirmCall(manualNumber)
                            }
                        },
                        enabled = manualNumber.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = CosmicObsidian),
                        modifier = Modifier.testTag("confirm_phone_call_btn")
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Call Now")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
            )
        }

        null -> {}
    }
}

@Composable
fun IncomingCallOverlayDialog(
    callEvent: IncomingCallEvent?,
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    if (callEvent == null) return
    AlertDialog(
        onDismissRequest = onDecline,
        containerColor = CosmicCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Call, contentDescription = null, tint = EmeraldGlow)
                Text("Incoming Call Assistant", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = callEvent.callerName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = CoralAccent
                )
                Text(
                    text = callEvent.maskedNumber,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CosmicObsidian.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MintSoft.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "\"${callEvent.announcementText}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(14.dp))
                    Text(
                        text = "Privacy mode: Say \"Yes\" to answer or \"No\" to decline. No call audio is recorded.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAnswer,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow, contentColor = CosmicObsidian),
                modifier = Modifier.testTag("incoming_call_answer_btn")
            ) {
                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Answer")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDecline,
                border = BorderStroke(1.dp, CrimsonAlert),
                modifier = Modifier.testTag("incoming_call_decline_btn")
            ) {
                Icon(Icons.Filled.CallEnd, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Decline", color = CrimsonAlert)
            }
        }
    )
}
