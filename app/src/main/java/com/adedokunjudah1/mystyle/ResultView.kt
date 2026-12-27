package com.adedokunjudah1.mystyle

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import java.io.File

@Composable
fun ResultView(vm: MainViewModel, job: StyleJob) {
    val ctx = LocalContext.current
    val jobs by vm.jobs.collectAsState()
    val current = jobs.firstOrNull { it.id == job.id } ?: job
    val resultFile = current.resultPath?.let { File(it) }
    val originalFile = File(current.sourcePath)
    val hasResult = resultFile != null && resultFile.exists()

    var compare by rememberSaveable { mutableStateOf(false) }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.saveResultToGallery(current.id) else vm.message = "Storage permission is needed to save"
    }

    BackHandler { vm.closeResult() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Bg)
            .systemBarsPadding()
    ) {
        // Top bar: back, title, favorite, delete.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { vm.closeResult() }) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Palette.Text)
            }
            Text(
                text = "Result",
                color = Palette.Text,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { vm.toggleFavoriteJob(current.id) }) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = if (current.favorite) "Remove favorite" else "Favorite result",
                    tint = if (current.favorite) Palette.Gold else Palette.Muted
                )
            }
            IconButton(onClick = { vm.deleteJob(current.id) }) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Palette.Muted)
            }
        }

        // Large image (or compare slider with the original).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black)
        ) {
            if (hasResult && resultFile != null) {
                if (compare && originalFile.exists()) {
                    CompareImages(originalFile, resultFile, Modifier.fillMaxSize())
                } else {
                    AsyncImage(
                        model = resultFile,
                        contentDescription = "Result image",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "\uD83C\uDFA8", fontSize = 38.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when (current.status) {
                            JobStatus.WAITING -> "Waiting in the queue"
                            JobStatus.PAINTING -> "Painting..."
                            JobStatus.FAILED -> current.errorMessage.ifBlank { "Generation failed" }
                            JobStatus.CANCELLED -> "This job was cancelled"
                            JobStatus.DONE -> "No result image"
                        },
                        color = Palette.Muted,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
        }

        // Actions.
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = current.displayName,
                color = Palette.Gold,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${if (current.model == "4b") "Klein 4B Fast" else "Klein 9B Best"} \u00B7 ${current.strength.label} strength",
                color = Palette.Muted,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GoldButton(
                    text = "Regenerate",
                    onClick = { vm.regenerate(current.id) },
                    modifier = Modifier.weight(1f),
                    height = 48,
                    enabled = current.status != JobStatus.WAITING && current.status != JobStatus.PAINTING
                )
                GoldOutlinedButton(
                    text = "Try Another Style",
                    onClick = { vm.tryAnotherStyle(current.id) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    fontSize = 14
                )
            }
            Spacer(Modifier.height(8.dp))
            GoldOutlinedButton(
                text = if (compare) "Hide Compare" else "Compare with Original",
                onClick = { compare = !compare },
                enabled = originalFile.exists() && hasResult,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                fontSize = 14
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                GoldOutlinedButton(
                    text = "Save to Gallery",
                    onClick = {
                        val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                            ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
                        if (needsPermission) {
                            saveLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        } else {
                            vm.saveResultToGallery(current.id)
                        }
                    },
                    enabled = hasResult,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    fontSize = 14
                )
                GoldOutlinedButton(
                    text = "Share",
                    onClick = { vm.shareResult(current.id) },
                    enabled = hasResult,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    fontSize = 14
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Split slider: left side shows the original source image, right side shows the result. */
@Composable
fun CompareImages(original: File, result: File, modifier: Modifier = Modifier) {
    var fraction by remember { mutableFloatStateOf(0.5f) }
    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    }
                }
            }
    ) {
        val w = maxWidth
        val h = maxHeight

        AsyncImage(
            model = result,
            contentDescription = "Result",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .width(w * fraction)
                .fillMaxHeight()
                .clipToBounds()
        ) {
            AsyncImage(
                model = original,
                contentDescription = "Original",
                contentScale = ContentScale.Fit,
                modifier = Modifier.requiredSize(w, h)
            )
        }

        // Divider + handle.
        Box(
            modifier = Modifier
                .offset(x = w * fraction - 1.5.dp)
                .width(3.dp)
                .fillMaxHeight()
                .background(Palette.Gold)
        )
        Box(
            modifier = Modifier
                .offset(x = w * fraction - 16.dp, y = h / 2 - 16.dp)
                .width(32.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(50))
                .background(Palette.Gold)
        )

        // Labels.
        Text(
            text = "Original",
            color = Palette.Text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
        Text(
            text = "Result",
            color = Palette.Gold,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
