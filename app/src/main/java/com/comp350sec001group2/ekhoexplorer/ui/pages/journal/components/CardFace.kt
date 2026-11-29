package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.CardPhoto
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalCard
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import java.text.DateFormat
import java.util.Date

internal fun formatDate(millis: Long): String =
    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))

internal fun seenText(count: Int): String = if (count == 1) "Seen 1 time" else "Seen $count times"

@Composable
fun CardFace(
    card: JournalCard,
    photos: List<CardPhoto>,
    ownerId: String,
    onOpen: (() -> Unit)?,
    modifier: Modifier = Modifier,
    waitingToSync: Boolean = false,
) {
    val d = AppStyle.dimens
    val c = AppStyle.colors
    val shape = RoundedCornerShape(d.md)
    val border = androidx.compose.foundation.BorderStroke(1.dp, c.divider)
    val cardModifier = modifier.fillMaxWidth().testTag("card-${card.id}")
    val content: @Composable () -> Unit = {
        Column {
            Box {
                when {
                    card.referencePhotoUrl != null -> AsyncImage(
                        model = card.referencePhotoUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                    )
                    photos.isNotEmpty() -> CardPhotoPager(photos, "card:$ownerId:${card.id}")
                    else -> Box(
                        modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).background(c.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (card.isUnknown) Icons.Filled.Help else Icons.Filled.Eco,
                            contentDescription = null,
                            tint = c.textSecondary,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(d.sm),
                    horizontalArrangement = Arrangement.spacedBy(d.xs),
                ) {
                    if (card.pinned) {
                        Icon(
                            Icons.Filled.PushPin,
                            contentDescription = "Pinned",
                            tint = c.accent,
                            modifier = Modifier.size(22.dp).testTag("card-pinned-${card.id}"),
                        )
                    }
                    if (card.verified && !card.isUnknown) {
                        Icon(
                            Icons.Filled.Verified,
                            contentDescription = "Verified",
                            tint = c.accent,
                            modifier = Modifier.size(22.dp).testTag("card-verified-${card.id}"),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(d.md),
                verticalArrangement = Arrangement.spacedBy(d.xs),
            ) {
                Text(
                    text = if (card.isUnknown) "Unidentified" else card.commonName.ifBlank { card.scientificName },
                    style = AppStyle.type.username,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (card.scientificName.isNotBlank() && !card.isUnknown) {
                    Text(
                        text = card.scientificName,
                        style = AppStyle.type.caption,
                        fontStyle = FontStyle.Italic,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (card.description.isNotBlank()) {
                    Text(
                        text = card.description,
                        style = AppStyle.type.caption,
                        color = c.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "First seen ${formatDate(card.firstObservedAt)}",
                    style = AppStyle.type.count,
                    color = c.textSecondary,
                )
                Text(text = seenText(card.observationCount), style = AppStyle.type.count, color = c.textSecondary)
                if (waitingToSync) {
                    Text(text = "Waiting to sync", style = AppStyle.type.count, color = c.accent, modifier = Modifier.testTag("card-waiting-${card.id}"))
                }
            }
        }
    }

    Surface(
        modifier = if (onOpen != null) cardModifier.clip(shape).clickable(onClick = onOpen) else cardModifier,
        shape = shape,
        color = c.surface,
        border = border,
    ) { content() }
}
