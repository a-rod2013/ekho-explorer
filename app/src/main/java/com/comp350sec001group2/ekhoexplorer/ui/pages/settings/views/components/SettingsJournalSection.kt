
package com.comp350sec001group2.ekhoexplorer.ui.pages.settings.views.components

import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.comp350sec001group2.ekhoexplorer.ui.components.JournalMenuSettings
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle

@Composable
fun SettingsJournalSection(
    journal: JournalMenuSettings,
    accountPrivate: Boolean,
    isSavingAccountPrivacy: Boolean,
    onAccountPrivacyChange: (Boolean) -> Unit,
    accountPrivacyError: String? = null,
    onRetryAccountPrivacy: (() -> Unit)? = null,
    onOpenBlockedUsers: () -> Unit = {}
) {
    var showClearPinsConfirmation by remember {
        mutableStateOf(false)
    }

    val colors = AppStyle.colors

    // Journal and privacy section heading.
    HorizontalDivider(
        color = colors.divider
    )

    SettingsSectionTitle("Journal & Privacy")


    // Controls whether the user's account is public or private
    SettingsToggleItem(
        title = "Private account",
        description = "Require approval before people can follow you and view your profile",
        checked = accountPrivate,
        onCheckedChange = onAccountPrivacyChange,
        enabled = !isSavingAccountPrivacy
    )

    // Displays an error if the account privacy update fails
    accountPrivacyError?.let { message ->
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }

    if (onRetryAccountPrivacy != null && accountPrivacyError != null) {
        TextButton(onClick = onRetryAccountPrivacy, enabled = !isSavingAccountPrivacy) {
            Text("Retry privacy update")
        }
    }

    // Controls journal visibility using the existing privacy preference.
    SettingsToggleItem(
        title = "Private journal",
        description = "Control who can view your journal entries",
        checked = journal.journalPrivate,
        onCheckedChange = journal.onSetPrivate,
        enabled = !journal.busy
    )

    // Opens the list of blocked accounts.
    SettingsItem(
        title = "Blocked accounts",
        icon = Icons.Filled.Block,
        onClick = onOpenBlockedUsers
    )

    // Opens the confirmation dialog before clearing saved map pins.
    SettingsItem(
        title = "Clear map pins",
        icon = Icons.Filled.DeleteOutline,
        onClick = {
            if (!journal.busy) {
                showClearPinsConfirmation = true
            }
        },
        showChevron = false
    )

    // Displays feedback from journal privacy operations.
    journal.message?.let { message ->
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )

        TextButton(
            onClick = journal.onMessageShown
        ) {
            Text("Dismiss")
        }
    }

    // Confirms the user's request before clearing map pins.
    if (showClearPinsConfirmation) {
        AlertDialog(
            onDismissRequest = {
                showClearPinsConfirmation = false
            },
            title = {
                Text("Clear map pins?")
            },
            text = {
                Text(
                    "Are you sure you want to clear your saved map pins?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearPinsConfirmation = false
                        journal.onClearPins()
                    },
                    enabled = !journal.busy
                ) {
                    Text(
                        text = "Clear pins",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showClearPinsConfirmation = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
