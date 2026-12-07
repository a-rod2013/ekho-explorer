package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.views

import android.net.Uri
import com.comp350sec001group2.ekhoexplorer.ui.components.DiscardDraftDialog
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalCategory
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.LocationResult
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.SpeciesChoice
import com.comp350sec001group2.ekhoexplorer.ui.components.rememberLocationPermissionRequester
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.LocationWarningBanner
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.SpeciesPickerSheet
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.SpeciesSearch
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components.categoryLabel
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.rememberSpeciesSearch
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.MAX_OBSERVATION_PICTURES
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.ObservationComposerViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels.observationComposerViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import java.io.File
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache

internal fun speciesRowText(choice: SpeciesChoice?): String = when (choice) {
    null -> "What did you see?"
    is SpeciesChoice.Species -> choice.result.commonName ?: choice.result.scientificName
    is SpeciesChoice.Unknown -> "Not sure (${categoryLabel(choice.category).lowercase()})"
}

@Composable
fun ObservationComposerScreen(
    onSaved: (cardId: String) -> Unit,
    onBack: () -> Unit,
    initialPhotos: List<Uri> = emptyList(),
    viewModel: ObservationComposerViewModel = viewModel(factory = observationComposerViewModelFactory),
    search: SpeciesSearch = rememberSpeciesSearch(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activeUser by EhkoCache.activeUserFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val d = AppStyle.dimens
    val c = AppStyle.colors
    var showPicker by remember { mutableStateOf(false) }
    var cameraMessage by remember { mutableStateOf<String?>(null) }

    // The camera's pending file survives the screen being recreated while the camera app is open.
    var pendingUri by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }
    // Camera files this screen made, so unused ones can be deleted.
    val cameraFiles = remember { mutableMapOf<Uri, String>() }

    LaunchedEffect(Unit) { if (initialPhotos.isNotEmpty()) viewModel.onPhotosAdded(initialPhotos) }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingUri
        val path = pendingPath
        if (success && uri != null && path != null) {
            val parsed = Uri.parse(uri)
            cameraFiles[parsed] = path
            viewModel.onPhotosAdded(listOf(parsed))
        } else {
            path?.let { File(it).delete() }
        }
        pendingUri = null
        pendingPath = null
    }
    val pickPictures = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_OBSERVATION_PICTURES)
    ) { uris -> if (uris.isNotEmpty()) viewModel.onPhotosAdded(uris) }

    val permission = rememberLocationPermissionRequester { viewModel.checkLocation() }

    // Look for the position now and every time the screen comes back (after the permission prompt or the settings page).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) viewModel.checkLocation() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.savedCardId) { state.savedCardId?.let { onSaved(it) } }

    // Leaving without saving deletes camera files that were never used.
    DisposableEffect(Unit) {
        onDispose { if (viewModel.state.value.savedCardId == null) cameraFiles.values.forEach { File(it).delete() } }
    }

    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    BackHandler {
        if (!state.isSaving) {
            if (state.photos.isNotEmpty() || state.choice != null || state.category != null || state.isPublic) {
                confirmDiscard = true
            } else onBack()
        }
    }
    if (confirmDiscard) DiscardDraftDialog(onKeepEditing = { confirmDiscard = false }, onDiscard = onBack)

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(d.lg).testTag("composer"),
        verticalArrangement = Arrangement.spacedBy(d.md),
    ) {
        Text("Pictures", style = AppStyle.type.username, color = c.textPrimary)
        if (state.photos.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(d.sm)) {
                itemsIndexed(state.photos, key = { _, uri -> uri.toString() }) { index, uri ->
                    Box(modifier = Modifier.testTag("picture-$index")) {
                        AsyncImage(model = uri, contentDescription = "Picture ${index + 1}", contentScale = ContentScale.Crop, modifier = Modifier.size(96.dp))
                        IconButton(
                            onClick = {
                                viewModel.onPhotoRemoved(uri)
                                cameraFiles.remove(uri)?.let { File(it).delete() }
                            },
                            modifier = Modifier.align(Alignment.TopEnd).size(32.dp).testTag("remove-picture-$index"),
                        ) { Icon(Icons.Filled.Close, contentDescription = "Remove picture ${index + 1}") }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(d.sm)) {
            OutlinedButton(
                enabled = state.photos.size < MAX_OBSERVATION_PICTURES && !state.isSaving,
                onClick = {
                    try {
                        val dir = File(context.filesDir, "observations")
                        check(dir.isDirectory || dir.mkdirs())
                        val file = File.createTempFile("observation_", ".jpg", dir)
                        pendingPath = file.absolutePath
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        pendingUri = uri.toString()
                        takePicture.launch(uri)
                    } catch (e: Exception) {
                        pendingPath?.let { File(it).delete() }
                        pendingUri = null
                        pendingPath = null
                        cameraMessage = "Could not open the camera."
                    }
                },
                modifier = Modifier.testTag("take-picture"),
            ) { Text("Take a picture") }
            OutlinedButton(
                enabled = state.photos.size < MAX_OBSERVATION_PICTURES && !state.isSaving,
                onClick = { pickPictures.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.testTag("choose-pictures"),
            ) { Text("Choose from device") }
        }
        cameraMessage?.let { Text(it, style = AppStyle.type.caption, color = c.accent) }

        Text("Species", style = AppStyle.type.username, color = c.textPrimary)
        Text(
            text = speciesRowText(state.choice),
            style = AppStyle.type.caption,
            color = if (state.choice == null) c.textSecondary else c.textPrimary,
            modifier = Modifier.fillMaxWidth().clickable(enabled = !state.isSaving) { showPicker = true }.padding(vertical = d.sm).testTag("species-row"),
        )
        if (state.needsCategory) {
            Text("What kind is it?", style = AppStyle.type.caption, color = c.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(d.sm)) {
                JournalCategory.entries.forEach { category ->
                    FilterChip(
                        selected = state.category == category,
                        onClick = { viewModel.onCategoryChosen(category) },
                        label = { Text(categoryLabel(category)) },
                        modifier = Modifier.testTag("category-${category.name}"),
                    )
                }
            }
        }

        Text("Visibility", style = AppStyle.type.username, color = c.textPrimary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Show on the public map", style = AppStyle.type.caption, color = c.textPrimary, modifier = Modifier.weight(1f))
            Switch(
                checked = state.isPublic && activeUser.canInteract,
                onCheckedChange = viewModel::onPublicChanged,
                enabled = activeUser.canInteract && !state.isSaving,
                modifier = Modifier.testTag("public-switch")
            )
        }
        Text(
            if (activeUser.isSuspended)
                "Public sharing is unavailable while your account is suspended."
            else
                "Private observations stay in your journal and only you see their pin",
            style = AppStyle.type.count,
            color = c.textSecondary,
        )

        Text("Location", style = AppStyle.type.username, color = c.textPrimary)
        Box(modifier = Modifier.testTag("location-status")) {
            when {
                state.checkingLocation -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(d.sm)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Looking for your location", style = AppStyle.type.caption, color = c.textSecondary)
                }
                state.location is LocationResult.Found -> Text("Location found", style = AppStyle.type.caption, color = c.textPrimary)
                else -> LocationWarningBanner(
                    text = state.locationWarning ?: "",
                    canAllow = state.location is LocationResult.NoPermission,
                    onAllowLocation = permission::request,
                    onOpenSettings = permission::openSettings,
                )
            }
        }

        state.message?.let {
            Text(it, style = AppStyle.type.caption, color = c.accent, modifier = Modifier.testTag("composer-error"))
            state.messageDetail?.let { detail ->
                Text(detail, style = AppStyle.type.count, color = c.textSecondary, modifier = Modifier.testTag("composer-error-detail"))
            }
        }
        Button(
            onClick = viewModel::onSave,
            enabled = state.canSave,
            modifier = Modifier.fillMaxWidth().testTag("composer-save"),
        ) {
            if (state.isSaving) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = c.onAccent) else Text("Save observation")
        }
    }

    if (showPicker) {
        SpeciesPickerSheet(
            search = search,
            onDismiss = { showPicker = false },
            onChosen = { choice -> viewModel.onSpeciesChosen(choice); showPicker = false },
        )
    }
}
