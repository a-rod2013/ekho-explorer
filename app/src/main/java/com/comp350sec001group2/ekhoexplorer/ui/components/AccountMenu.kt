package com.comp350sec001group2.ekhoexplorer.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache

data class JournalMenuSettings(
    val journalPrivate: Boolean,
    val busy: Boolean,
    val message: String?,
    val onSetPrivate: (Boolean) -> Unit,
    val onClearPins: () -> Unit,
    val onMessageShown: () -> Unit,
)

data class DevMenuSettings(
    val busy: Boolean,
    val status: String?,
    val message: String?,
    val onReset: () -> Unit,
    val onClear: () -> Unit,
    val onMessageShown: () -> Unit,
)

@Composable
fun AccountMenu(
    username: String,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    onChangePassword: (() -> Unit)? = null,
    onRequestUsernameChange: (() -> Unit)? = null,
    journal: JournalMenuSettings? = null,
    onAdminDashboard: (() -> Unit)? = null,
) {
    val activeUser by EhkoCache.activeUserFlow.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    var confirmingClear by remember { mutableStateOf(false) }

    Box(modifier) {
        IconButton(onClick = { expanded = true }, modifier = Modifier.testTag("account-button")) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Settings",
                tint = AppStyle.colors.textSecondary,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (username.isNotBlank()) {
                DropdownMenuItem(
                    text = { Text("Signed in as $username") },
                    onClick = {},
                    enabled = false,
                )
            }
            if (onChangePassword != null) {
                DropdownMenuItem(
                    text = { Text("Change password") },
                    onClick = { expanded = false; onChangePassword() },
                    modifier = Modifier.testTag("change-password-item"),
                )
            }
            if (onRequestUsernameChange != null) {
                DropdownMenuItem(
                    text = { Text("Request username change") },
                    onClick = { expanded = false; onRequestUsernameChange() },
                    modifier = Modifier.testTag("username-change-item"),
                )
            }

            if (journal != null) {
                val canChangePrivacy = !journal.busy &&
                    (activeUser.canInteract || !journal.journalPrivate)
                DropdownMenuItem(
                    text = { Text("Journal is private") },
                    trailingIcon = {
                        androidx.compose.material3.Switch(
                            checked = journal.journalPrivate,
                            onCheckedChange = null,
                            enabled = canChangePrivacy,
                        )
                    },
                    enabled = canChangePrivacy,
                    onClick = { journal.onSetPrivate(!journal.journalPrivate) },
                    modifier = Modifier.testTag("journal-private-item"),
                )
                DropdownMenuItem(
                    text = { Text("Clear public pins") },
                    enabled = !journal.busy,
                    onClick = { expanded = false; confirmingClear = true },
                    modifier = Modifier.testTag("clear-pins-item"),
                )
            }

            if (onAdminDashboard != null) {
                DropdownMenuItem(
                    text = { Text("Admin Dashboard") },
                    onClick = {
                        expanded = false
                        onAdminDashboard()
                    },
                    modifier = Modifier.testTag("admin-dashboard-item")
                )
            }

            DropdownMenuItem(
                text = { Text("Sign out") },
                onClick = { expanded = false; confirming = true },
                modifier = Modifier.testTag("sign-out-item"),
            )
        }
    }

    if (confirmingClear && journal != null) {
        AlertDialog(
            onDismissRequest = { confirmingClear = false },
            title = { Text("Clear public pins?") },
            text = { Text("This removes your public pins from the map for everyone. Your private pins and your journal stay.") },
            confirmButton = {
                TextButton(
                    onClick = { confirmingClear = false; journal.onClearPins() },
                    modifier = Modifier.testTag("clear-pins-confirm"),
                ) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirmingClear = false }) { Text("Cancel") } },
        )
    }
    if (journal?.message != null) {
        AlertDialog(
            onDismissRequest = journal.onMessageShown,
            text = { Text(journal.message, modifier = Modifier.testTag("journal-settings-message")) },
            confirmButton = { TextButton(onClick = journal.onMessageShown) { Text("OK") } },
        )
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Sign out?") },
            text = { Text("You will need to sign in again to use Ekho Explorer.") },
            confirmButton = {
                TextButton(
                    onClick = { confirming = false; onSignOut() },
                    modifier = Modifier.testTag("sign-out-confirm"),
                ) { Text("Sign out") }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text("Cancel") }
            },
        )
    }
}
