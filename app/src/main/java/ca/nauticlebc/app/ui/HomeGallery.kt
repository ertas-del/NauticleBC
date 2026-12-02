package ca.nauticlebc.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.gallery.GalleryPhoto
import ca.nauticlebc.app.gallery.GalleryRepository
import coil.compose.AsyncImage
import coil.request.ImageRequest

/**
 * The header of the home screen: John Brillon's painting with the welcome first, then up to 100 workboat photos
 * to swipe through. The photos come from Firebase Storage, so adding one needs no app update. Without a network,
 * Firebase settings or any uploaded photos, it is just the painting.
 */
@Composable
fun HomeGallery(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val photos by produceState(emptyList<GalleryPhoto>(), context) {
        value = GalleryRepository.list(context)
    }
    val pageCount = 1 + photos.size
    val pager = rememberPagerState { pageCount }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(16.dp)),
    ) {
        HorizontalPager(
            state = pager,
            // Warm up the next slide only, so a hundred photos never all load at once.
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            if (page == 0) PaintingSlide() else PhotoSlide(photos[page - 1], page, pageCount)
        }
        if (pageCount > 1) {
            Text(
                stringResource(R.string.home_gallery_counter, pager.currentPage + 1, pageCount),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xE6FFFFFF),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .background(Color(0x66000000), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    // Each slide already says "photo N of M".
                    .clearAndSetSemantics { },
            )
        }
    }
}

/** One workboat photo. The web address is fetched only when the slide is composed, then the picture is sized to fit. */
@Composable
private fun PhotoSlide(photo: GalleryPhoto, number: Int, total: Int) {
    val context = LocalContext.current
    val url by produceState<String?>(null, photo) { value = GalleryRepository.url(photo) }
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0B3550))) {
        url?.let {
            AsyncImage(
                model = ImageRequest.Builder(context).data(it).crossfade(true).build(),
                contentDescription = stringResource(R.string.home_gallery_photo_desc, number, total),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
