package com.comp350sec001group2.ekhoexplorer.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.ContentReportFields

@Composable
fun ReportPostDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit,
    isSubmitting: Boolean = false,
    error: String? = null
) {
    var reason by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = {
            if (!isSubmitting) onDismiss()
        },
        title = { Text("Report Post") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Why are you reporting this post?")

                ContentReportFields.reasons.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = reason == option,
                            onClick = { reason = option },
                            enabled = !isSubmitting
                        )
                        Text(option)
                    }
                }

                OutlinedTextField(
                    value = details,
                    onValueChange = {
                        if (it.length <= 300) details = it
                    },
                    label = { Text("Additional details (optional)") },
                    supportingText = {
                        Text("${details.length}/300")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    enabled = !isSubmitting
                )

                Text(
                    "Your identity will not be disclosed to the reported user.",
                    style = MaterialTheme.typography.bodySmall
                )

                error?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(reason, details.trim()) },
                enabled = reason.isNotBlank() && !isSubmitting
            ) {
                Text(
                    if (isSubmitting) "Submitting..."
                    else "Submit Report"
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) {
                Text("Cancel")
            }
        }
    )
}