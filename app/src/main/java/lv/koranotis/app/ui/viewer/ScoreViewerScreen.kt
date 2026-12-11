package lv.koranotis.app.ui.viewer

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lv.koranotis.app.R
import lv.koranotis.app.data.local.ScorePageEntity
import lv.koranotis.app.util.TiledBitmapLoader
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoreViewerScreen(
    viewModel: ViewerViewModel,
    onBack: () -> Unit,
    onEditPage: (songId: Long, pageId: Long) -> Unit,
) {
    val pages by viewModel.pages.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(
        initialPage = viewModel.startPage.coerceAtLeast(0),
        pageCount = { pages.size },
    )
    val loader = remember { TiledBitmapLoader() }

    DisposableEffect(Unit) {
        onDispose { loader.clear() }
    }

    // Prefetch current ±1 pages for jank-free horizontal swipes.
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val targetW = with(density) { config.screenWidthDp.dp.toPx().roundToInt() }
    val targetH = with(density) { config.screenHeightDp.dp.toPx().roundToInt() }

    LaunchedEffect(pages, pagerState.currentPage, targetW, targetH) {
        if (pages.isEmpty()) return@LaunchedEffect
        val indices = listOf(
            pagerState.currentPage - 1,
            pagerState.currentPage,
            pagerState.currentPage + 1,
        ).filter { it in pages.indices }
        loader.prefetch(indices.map { pages[it].uri }, targetW, targetH)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (pages.isEmpty()) {
                            "…"
                        } else {
                            stringResource(
                                R.string.page_indicator,
                                pagerState.currentPage + 1,
                                pages.size,
                            )
                        },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    val current = pages.getOrNull(pagerState.currentPage)
                    if (current != null) {
                        IconButton(onClick = { onEditPage(viewModel.songId, current.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit_photo))
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (pages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background),
                beyondViewportPageCount = 1,
                key = { pages[it].id },
            ) { pageIndex ->
                ScorePage(
                    page = pages[pageIndex],
                    loader = loader,
                    targetWidth = targetW,
                    targetHeight = targetH,
                )
            }
        }
    }
}

@Composable
private fun ScorePage(
    page: ScorePageEntity,
    loader: TiledBitmapLoader,
    targetWidth: Int,
    targetHeight: Int,
) {
    var bitmap by remember(page.id) { mutableStateOf<Bitmap?>(null) }
    var scale by remember(page.id) { mutableFloatStateOf(1f) }
    var offset by remember(page.id) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(page.uri, targetWidth, targetHeight) {
        bitmap = runCatching {
            loader.loadPage(page.uri, targetWidth, targetHeight)
        }.getOrNull()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp == null) {
            CircularProgressIndicator()
        } else {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
                    .pointerInput(page.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 4f)
                            if (scale > 1f) {
                                offset += pan
                            } else {
                                offset = Offset.Zero
                            }
                        }
                    },
            )
        }
    }
}
