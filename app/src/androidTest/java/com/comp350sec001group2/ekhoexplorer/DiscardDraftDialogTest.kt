package com.comp350sec001group2.ekhoexplorer

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.comp350sec001group2.ekhoexplorer.ui.components.DiscardDraftDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DiscardDraftDialogTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun keepEditingAndDiscardInvokeTheirOwnActions() {
        var action = ""
        compose.setContent {
            MaterialTheme {
                DiscardDraftDialog(
                    onKeepEditing = { action = "keep" },
                    onDiscard = { action = "discard" },
                )
            }
        }

        compose.onNodeWithText("Keep editing").performClick()
        compose.runOnIdle { assertEquals("keep", action) }

        compose.onNodeWithText("Discard").performClick()
        compose.runOnIdle { assertEquals("discard", action) }
    }
}
