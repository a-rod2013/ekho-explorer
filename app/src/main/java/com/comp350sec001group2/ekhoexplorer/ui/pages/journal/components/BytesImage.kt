package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.nio.ByteBuffer

@Composable
internal fun BytesImage(bytes: ByteArray, cacheKey: String, modifier: Modifier = Modifier, contentDescription: String? = null) {
    val context = LocalContext.current
    val request = remember(bytes, cacheKey) {
        ImageRequest.Builder(context).data(ByteBuffer.wrap(bytes)).memoryCacheKey(cacheKey).build()
    }
    AsyncImage(model = request, contentDescription = contentDescription, contentScale = ContentScale.Crop, modifier = modifier)
}
