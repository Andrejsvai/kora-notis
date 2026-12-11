package lv.koranotis.app.ui.scan

import android.graphics.Bitmap
import android.graphics.PointF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import lv.koranotis.app.R
import lv.koranotis.app.util.DocumentQuad
import lv.koranotis.app.util.OpenCvDocumentPipeline
import lv.koranotis.app.util.ScanSession
import kotlin.math.hypot

/**
 * Manual corner drag for perspective correction after CameraX capture.
 * Applies OpenCV warp + adaptive document B&W on confirm.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CornerEditScreen(
    viewModel: ScanViewModel = viewModel(),
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
) {
    val source = ScanSession.capture
    if (source == null) {
        LaunchedMissing(onBack)
        return
    }

    var corners by remember {
        mutableStateOf(
            (ScanSession.detectedQuad ?: DocumentQuad.fullFrame(source.width, source.height))
                .asList()
                .map { PointF(it.x, it.y) }
                .toMutableList(),
        )
    }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var documentBw by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    val scope = rememberCoroutineScope()

    fun imageToView(p: PointF): Offset {
        if (canvasSize.width == 0 || canvasSize.height == 0) return Offset.Zero
        val scale = minOf(
            canvasSize.width.toFloat() / source.width,
            canvasSize.height.toFloat() / source.height,
        )
        val dx = (canvasSize.width - source.width * scale) / 2f
        val dy = (canvasSize.height - source.height * scale) / 2f
        return Offset(dx + p.x * scale, dy + p.y * scale)
    }

    fun viewToImage(o: Offset): PointF {
        val scale = minOf(
            canvasSize.width.toFloat() / source.width,
            canvasSize.height.toFloat() / source.height,
        ).coerceAtLeast(0.001f)
        val dx = (canvasSize.width - source.width * scale) / 2f
        val dy = (canvasSize.height - source.height * scale) / 2f
        return PointF(
            ((o.x - dx) / scale).coerceIn(0f, source.width.toFloat()),
            ((o.y - dy) / scale).coerceIn(0f, source.height.toFloat()),
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.scan_corners)) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            ScanSession.clear()
                            onBack()
                        },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            scope.launch {
                                val result = withContext(Dispatchers.Default) {
                                    val quad = DocumentQuad(
                                        corners[0], corners[1], corners[2], corners[3],
                                    )
                                    OpenCvDocumentPipeline.enhanceScan(source, quad, documentBw)
                                }
                                preview = result
                                viewModel.importProcessedBitmap(result, "Skenējums") { id ->
                                    ScanSession.clear()
                                    busy = false
                                    onSaved(id)
                                }
                            }
                        },
                    ) {
                        Text(stringResource(R.string.save))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.scan_corners_hint))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = documentBw,
                    onClick = { documentBw = !documentBw },
                    label = { Text(stringResource(R.string.document_bw)) },
                )
                Button(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            preview = withContext(Dispatchers.Default) {
                                val quad = DocumentQuad(
                                    corners[0], corners[1], corners[2], corners[3],
                                )
                                OpenCvDocumentPipeline.enhanceScan(source, quad, documentBw)
                            }
                            busy = false
                        }
                    },
                ) {
                    Text(stringResource(R.string.scan_preview_warp))
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { canvasSize = it },
            ) {
                val shown = preview ?: source
                Image(
                    bitmap = shown.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                if (preview == null) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(corners, canvasSize) {
                                var active = -1
                                detectDragGestures(
                                    onDragStart = { start ->
                                        active = corners.indices.minByOrNull { i ->
                                            val v = imageToView(corners[i])
                                            hypot(v.x - start.x, v.y - start.y)
                                        }?.takeIf { i ->
                                            val v = imageToView(corners[i])
                                            hypot(v.x - start.x, v.y - start.y) < 80f
                                        } ?: -1
                                    },
                                    onDragEnd = { active = -1 },
                                    onDragCancel = { active = -1 },
                                    onDrag = { change, _ ->
                                        if (active in corners.indices) {
                                            change.consume()
                                            corners = corners.toMutableList().also {
                                                it[active] = viewToImage(change.position)
                                            }
                                        }
                                    },
                                )
                            },
                    ) {
                        val pts = corners.map { imageToView(it) }
                        if (pts.size == 4) {
                            val path = Path().apply {
                                moveTo(pts[0].x, pts[0].y)
                                lineTo(pts[1].x, pts[1].y)
                                lineTo(pts[2].x, pts[2].y)
                                lineTo(pts[3].x, pts[3].y)
                                close()
                            }
                            drawPath(path, Color(0x55C45C26))
                            drawPath(path, Color(0xFFC45C26), style = Stroke(width = 4f))
                            pts.forEach { p ->
                                drawCircle(Color.White, radius = 18f, center = p)
                                drawCircle(Color(0xFF1B3A4B), radius = 12f, center = p)
                            }
                        }
                    }
                }
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    }
}

@Composable
private fun LaunchedMissing(onBack: () -> Unit) {
    androidx.compose.runtime.LaunchedEffect(Unit) { onBack() }
}
