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
    dev: DevMenuSettings? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    var confirmingReset by remember { mutableStateOf(false) }
    var confirmingWipe by remember { mutableStateOf(false) }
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
                DropdownMenuItem(
                    text = { Text("Journal is private") },
                    trailingIcon = {
                        androidx.compose.material3.Switch(
                            checked = journal.journalPrivate,
                            onCheckedChange = null,
                            enabled = !journal.busy,
                        )
                    },
                    enabled = !journal.busy,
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

            if (dev != null) {
                DropdownMenuItem(
                    text = { Text("Debug: reset with sample data") },
                    enabled = !dev.busy,
                    onClick = { expanded = false; confirmingReset = true },
                    modifier = Modifier.testTag("dev-reset-item"),
                )
                DropdownMenuItem(
                    text = { Text("Debug: clear my data") },
                    enabled = !dev.busy,
                    onClick = { expanded = false; confirmingWipe = true },
                    modifier = Modifier.testTag("dev-clear-item"),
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

    if (dev != null) {
        if (confirmingReset) {
            AlertDialog(
                onDismissRequest = { confirmingReset = false },
                title = { Text("Reset with sample data?") },
                text = { Text("This deletes all of your cards, observations, notes, map pins and posts, then adds sample ones. It needs internet and takes about a minute.") },
                confirmButton = {
                    TextButton(
                        onClick = { confirmingReset = false; dev.onReset() },
                        modifier = Modifier.testTag("dev-reset-confirm"),
                    ) { Text("Reset") }
                },
                dismissButton = { TextButton(onClick = { confirmingReset = false }) { Text("Cancel") } },
            )
        }
        if (confirmingWipe) {
            AlertDialog(
                onDismissRequest = { confirmingWipe = false },
                title = { Text("Clear your data?") },
                text = { Text("This deletes all of your cards, observations, notes, map pins and posts. Nothing is added back.") },
                confirmButton = {
                    TextButton(
                        onClick = { confirmingWipe = false; dev.onClear() },
                        modifier = Modifier.testTag("dev-clear-confirm"),
                    ) { Text("Clear") }
                },
                dismissButton = { TextButton(onClick = { confirmingWipe = false }) { Text("Cancel") } },
            )
        }
        if (dev.busy) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Working") },
                text = { Text(dev.status ?: "", modifier = Modifier.testTag("dev-status")) },
                confirmButton = {},
            )
        } else if (dev.message != null) {
            AlertDialog(
                onDismissRequest = dev.onMessageShown,
                text = { Text(dev.message, modifier = Modifier.testTag("dev-message")) },
                confirmButton = { TextButton(onClick = dev.onMessageShown) { Text("OK") } },
            )
        }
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
