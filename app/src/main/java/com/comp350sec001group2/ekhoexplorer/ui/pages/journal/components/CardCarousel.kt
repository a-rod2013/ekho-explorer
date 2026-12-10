package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Help
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.CardPhoto
import com.comp350sec001group2.ekhoexplorer.Business.Database.Models.JournalObservation
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Cards.JournalPhotoLoader
import com.comp350sec001group2.ekhoexplorer.ui.components.PageDots
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import kotlinx.coroutines.CancellationException

sealed interface CarouselPage {
    data class Species(val url: String) : CarouselPage

    data class Stored(val photo: CardPhoto) : CarouselPage

    data class Mine(val observationId: String, val index: Int) : CarouselPage
}

fun visitorPages(referenceUrl: String?, stored: List<CardPhoto>): List<CarouselPage> =
    listOfNotNull(referenceUrl?.let { CarouselPage.Species(it) }) + stored.map { CarouselPage.Stored(it) }

private const val MAX_OWNER_PAGES = 30

fun ownerPages(referenceUrl: String?, observations: List<JournalObservation>): List<CarouselPage> {
    val mine = observations.sortedByDescending { it.observedAt }
        .flatMap { o -> (0 until o.photoCount).map { CarouselPage.Mine(o.id, it) } }
        .take(MAX_OWNER_PAGES)
    return listOfNotNull(referenceUrl?.let { CarouselPage.Species(it) }) + mine
}

@Composable
fun CardCarousel(
    pages: List<CarouselPage>,
    cacheKeyPrefix: String,
    loader: JournalPhotoLoader,
    isUnknown: Boolean,
    modifier: Modifier = Modifier,
    photoLabel: String = "Your picture",
) {
    val c = AppStyle.colors
    val d = AppStyle.dimens
    if (pages.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth().aspectRatio(4f / 3f).background(c.background).testTag("card-carousel-empty"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isUnknown) Icons.Filled.Help else Icons.Filled.Eco,
                contentDescription = null,
                tint = c.textSecondary,
                modifier = Modifier.size(48.dp),
            )
        }
        return
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    Box(modifier = modifier.fillMaxWidth().aspectRatio(4f / 3f).background(c.surface).testTag("card-carousel")) {
        HorizontalPager(state = pagerState, beyondViewportPageCount = 0, modifier = Modifier.fillMaxSize()) { index ->
            val page = pages[index]
            Box(modifier = Modifier.fillMaxSize().testTag("carousel-page-$index")) {
                when (page) {
                    is CarouselPage.Species -> AsyncImage(
                        model = page.url,
                        contentDescription = "Species picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    is CarouselPage.Stored -> BytesImage(
                        bytes = page.photo.bytes,
                        cacheKey = "$cacheKeyPrefix:${page.photo.index}:${page.photo.addedAtMillis}",
                        modifier = Modifier.fillMaxSize(),
                        contentDescription = "Picture",
                    )
                    is CarouselPage.Mine -> {
                        val bytes by produceState<ByteArray?>(null, loader, page.observationId, page.index) {
                            value = try {
                                loader.observationPhoto(page.observationId, page.index)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                null
                            }
                        }
                        val data = bytes
                        if (data == null) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            }
                        } else {
                            BytesImage(data, "obs:${page.observationId}:${page.index}", Modifier.fillMaxSize(), contentDescription = "Picture")
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(d.sm),
                    color = c.surface.copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.BottomStart).padding(d.sm),
                ) {
                    Text(
                        text = if (page is CarouselPage.Species) "Species picture" else photoLabel,
                        style = AppStyle.type.count,
                        color = c.textPrimary,
                        modifier = Modifier.padding(horizontal = d.sm, vertical = d.xs),
                    )
                }
            }
        }
        if (pages.size > 1) {
            PageDots(
                count = pages.size,
                current = pagerState.currentPage,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = d.sm),
            )
        }
    }
}
