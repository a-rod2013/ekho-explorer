package com.comp350sec001group2.ekhoexplorer.ui.pages.createPost.views

import androidx.activity.compose.BackHandler
import com.comp350sec001group2.ekhoexplorer.ui.components.DiscardDraftDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.comp350sec001group2.ekhoexplorer.ui.pages.createPost.viewmodels.NewPostViewModel
import com.comp350sec001group2.ekhoexplorer.ui.pages.createPost.viewmodels.newPostViewModelFactory
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.launch
import java.io.File

/**
 * creates a feed post with a caption and up to 5 photos
 */
@Composable
fun NewPostScreen(
    onBack: () -> Unit,
    initialCaption: String = "",
    viewModel: NewPostViewModel = viewModel(factory = newPostViewModelFactory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activeUser by EhkoCache.activeUserFlow.collectAsStateWithLifecycle()
    var captionApplied by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!captionApplied && initialCaption.isNotEmpty() && viewModel.state.value.caption.isEmpty()) {
            viewModel.onCaptionChange(initialCaption)
        }
        captionApplied = true
    }

    val snackbar = remember { SnackbarHostState() }
    val d = AppStyle.dimens
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showMediaChoice by rememberSaveable {
        mutableStateOf(initialCaption.isBlank() && state.photos.isEmpty())
    }

    var pendingUri by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var pendingPath by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(viewModel.photoLimit),
    ) { uris -> viewModel.onPhotosPicked(uris) }

    val camera = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingUri

        if (success && uri != null) {
            viewModel.onPhotosPicked(listOf(Uri.parse(uri)))
        } else {
            pendingPath?.let { File(it).delete() }
        }

        pendingUri = null
        pendingPath = null
    }

    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val requestBack: () -> Unit = {
        if (!state.isPosting) {
            if (state.caption.isNotBlank() || state.photos.isNotEmpty()) confirmDiscard = true
            else onBack()
        }
    }
    BackHandler(onBack = requestBack)
    if (confirmDiscard) DiscardDraftDialog(onKeepEditing = { confirmDiscard = false }, onDiscard = onBack)

    LaunchedEffect(state.posted) { if (state.posted) onBack() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = AppStyle.colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppStyle.colors.background)
                    .statusBarsPadding()
                    .padding(horizontal = d.sm, vertical = d.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = requestBack, enabled = !state.isPosting) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        "Back",
                        tint = AppStyle.colors.textPrimary
                    )
                }
                Text(
                    "New post",
                    style = AppStyle.type.username,
                    color = AppStyle.colors.textPrimary
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().padding(d.lg),
            verticalArrangement = Arrangement.spacedBy(d.md),
        ) {
            OutlinedTextField(
                value = state.caption,
                onValueChange = viewModel::onCaptionChange,
                label = { Text("Caption") },
                enabled = !state.isPosting,
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedButton(
                onClick = { showMediaChoice = true },
                enabled = !state.isPosting && state.photos.size < viewModel.photoLimit,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Add photos (${state.photos.size} of ${viewModel.photoLimit})")
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(d.sm)) {
                items(state.photos, key = { it.toString() }) { uri ->
                    Box(modifier = Modifier.size(96.dp).clip(RoundedCornerShape(d.radiusSm))) {
                        AsyncImage(
                            model = uri,
                            contentDescription = "Chosen photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        IconButton(
                            onClick = { viewModel.onRemovePhoto(uri) },
                            enabled = !state.isPosting,
                            modifier = Modifier.align(Alignment.TopEnd).size(32.dp),
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                "Remove photo",
                                tint = AppStyle.colors.onAccent
                            )
                        }
                    }
                }
            }

            Button(
                onClick = viewModel::onPost,
                enabled = state.canPost && activeUser.canInteract,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.isPosting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Post")
                }
            }
        }
    }

    if (showMediaChoice) {
        AlertDialog(
            onDismissRequest = { showMediaChoice = false },
            title = { Text("Add a photo") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(d.sm)
                ) {
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            showMediaChoice = false

                            try {
                                val directory = File(
                                    context.filesDir,
                                    "observations"
                                )
                                check(
                                    directory.isDirectory ||
                                        directory.mkdirs()
                                )

                                val file = File.createTempFile(
                                    "feed_photo_",
                                    ".jpg",
                                    directory
                                )

                                pendingPath = file.absolutePath

                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )

                                pendingUri = uri.toString()
                                camera.launch(uri)
                            } catch (e: Exception) {
                                pendingPath?.let { File(it).delete() }
                                pendingPath = null
                                pendingUri = null

                                scope.launch {
                                    snackbar.showSnackbar(
                                        "Could not open the camera."
                                    )
                                }
                            }
                        }
                    ) {
                        Text("Take a photo")
                    }

                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            showMediaChoice = false

                            try {
                                picker.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts
                                            .PickVisualMedia.ImageOnly
                                    )
                                )
                            } catch (e: Exception) {
                                scope.launch {
                                    snackbar.showSnackbar(
                                        "Could not open the photo picker."
                                    )
                                }
                            }
                        }
                    ) {
                        Text("Choose from gallery")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showMediaChoice = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
