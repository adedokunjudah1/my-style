package com.adedokunjudah1.mystyle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(vm: MainViewModel, jobs: List<StyleJob>) {
    val history = remember(jobs) {
        jobs.filter { it.status == JobStatus.DONE && it.resultPath != null && File(it.resultPath).exists() }
            .sortedByDescending { it.createdAt }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Bg)
    ) {
        ScreenTitle("History")
        if (history.isEmpty()) {
            EmptyState(
                title = "No history yet.",
                subtitle = "Your finished paintings are saved here with their original image. It works offline."
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
            ) {
                items(history, key = { it.id }) { job ->
                    HistoryCard(job) { vm.openResult(job.id) }
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(job: StyleJob, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Palette.Surface)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(Palette.Card)
        ) {
            AsyncImage(
                model = File(job.resultPath.orEmpty()),
                contentDescription = "${job.displayName} result",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Small original image in the corner (original + result saved together).
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .size(46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.5.dp, Palette.Gold, RoundedCornerShape(8.dp))
                    .background(Palette.Card)
            ) {
                AsyncImage(
                    model = File(job.sourcePath),
                    contentDescription = "Original image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (job.favorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Favorite",
                        tint = Palette.Gold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = job.emoji,
                    fontSize = 14.sp
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = job.displayName,
                    color = Palette.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = formatDate(job.createdAt),
                color = Palette.Muted,
                fontSize = 11.sp
            )
        }
    }
}

private fun formatDate(time: Long): String {
    return try {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(time))
    } catch (_: Exception) {
        ""
    }
}

@Suppress("unused")
private val unusedBrush = Brush
