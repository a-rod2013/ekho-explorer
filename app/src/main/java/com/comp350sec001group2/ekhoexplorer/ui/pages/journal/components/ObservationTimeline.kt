package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalObservation
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.ObservationText
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.PlaceNames
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import kotlinx.coroutines.CancellationException
import java.text.DateFormat
import java.util.Date

internal fun formatTime(millis: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(millis))

@Composable
fun ObservationTimelineRow(
    observation: JournalObservation,
    placeNames: PlaceNames,
    isFirst: Boolean,
    isLast: Boolean,
    canIdentify: Boolean,
    onDelete: () -> Unit,
    onIdentify: () -> Unit,
    modifier: Modifier = Modifier,
    gapBelow: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val d = AppStyle.dimens
    val c = AppStyle.colors
    val lat = observation.latitude
    val lon = observation.longitude
    val place by produceState<String?>(null, observation.id, lat, lon) {
        value = if (lat == null || lon == null) null else try {
            placeNames.nameFor(lat, lon) ?: ObservationText.coordinates(lat, lon)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ObservationText.coordinates(lat, lon)
        }
    }
    val line = ObservationText.line(formatDate(observation.observedAt), formatTime(observation.observedAt), place)
    val lineColor = c.divider
    val dotColor = c.accent

    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min).testTag("observation-${observation.id}"),
        horizontalArrangement = Arrangement.spacedBy(d.md),
    ) {
        Box(
            modifier = Modifier
                .width(16.dp)
                .fillMaxHeight()
                .drawBehind {
                    val x = size.width / 2f
                    val dotY = 12.dp.toPx()
                    val top = if (isFirst) dotY else 0f
                    val bottom = if (isLast) dotY else size.height + gapBelow.toPx()
                    drawLine(lineColor, Offset(x, top), Offset(x, bottom), strokeWidth = 2.dp.toPx())
                    drawCircle(dotColor, radius = 5.dp.toPx(), center = Offset(x, dotY))
                },
        )
        Column(
            modifier = Modifier.weight(1f).padding(bottom = d.md),
            verticalArrangement = Arrangement.spacedBy(d.xs),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f).padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(line, style = AppStyle.type.caption, color = c.textPrimary, modifier = Modifier.testTag("observation-line-${observation.id}"))
                    Text(
                        text = (if (observation.isPublic) "Public" else "Private") + if (observation.hasPin) "" else ", no map pin",
                        style = AppStyle.type.count,
                        color = c.textSecondary,
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp).testTag("delete-observation-${observation.id}")) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete observation", tint = c.textSecondary, modifier = Modifier.size(20.dp))
                }
            }
            if (canIdentify) {
                TextButton(onClick = onIdentify, modifier = Modifier.testTag("identify-${observation.id}")) { Text("Identify") }
            }
        }
    }
}
