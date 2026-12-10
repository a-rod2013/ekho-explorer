package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.CardPhoto
import com.comp350sec001group2.ekhoexplorer.ui.components.PageDots
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import java.nio.ByteBuffer

@Composable
fun CardPhotoPager(
    photos: List<CardPhoto>,
    cacheKeyPrefix: String,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { photos.size })
    val context = LocalContext.current
    Box(modifier = modifier.fillMaxWidth().aspectRatio(4f / 3f).background(AppStyle.colors.surface)) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val photo = photos[page]
            val request = remember(photo.index, photo.addedAtMillis, photo.bytes) {
                ImageRequest.Builder(context)
                    .data(ByteBuffer.wrap(photo.bytes))
                    .memoryCacheKey("$cacheKeyPrefix:${photo.index}:${photo.addedAtMillis}")
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().testTag("card-photo-$page"),
            )
        }
        if (photos.size > 1) {
            PageDots(
                count = photos.size,
                current = pagerState.currentPage,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = AppStyle.dimens.sm),
            )
        }
    }
}
