package com.adedokunjudah1.mystyle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun QueueScreen(vm: MainViewModel, jobs: List<StyleJob>) {
    // Active jobs first (in order), then finished jobs (newest first).
    val ordered = remember(jobs) {
        jobs.sortedWith(
            compareBy<StyleJob> {
                if (it.status == JobStatus.WAITING || it.status == JobStatus.PAINTING) 0 else 1
            }.thenByDescending { it.createdAt }
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Bg)
    ) {
        ScreenTitle("Queue")
        if (ordered.isEmpty()) {
            EmptyState(
                title = "Nothing in the queue yet.",
                subtitle = "On the Create tab, pick an image and a style, then tap Generate."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(ordered, key = { it.id }) { job ->
                    QueueCard(vm, job)
                }
            }
        }
    }
}

@Composable
private fun QueueCard(vm: MainViewModel, job: StyleJob) {
    val showResultThumb = job.status == JobStatus.DONE && job.resultPath != null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Palette.Surface)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Thumb(
                path = if (showResultThumb) job.resultPath else job.sourcePath,
                emoji = job.emoji,
                colors = job.colors,
                modifier = Modifier.size(64.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = job.displayName,
                    color = Palette.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(statusColor(job.status))
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = job.status.label,
                        color = statusColor(job.status),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "  \u00B7  ${if (job.model == "4b") "Klein 4B Fast" else "Klein 9B Best"}",
                        color = Palette.Muted,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
                if (job.status == JobStatus.FAILED && job.errorMessage.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = job.errorMessage,
                        color = Palette.Red,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Actions.
        val isActive = job.status == JobStatus.WAITING || job.status == JobStatus.PAINTING
        if (isActive || job.status == JobStatus.FAILED || job.status == JobStatus.DONE) {
            Spacer(Modifier.height(10.dp))
            when {
                isActive -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GoldOutlinedButton(
                            text = "Cancel",
                            onClick = { vm.cancelJob(job.id) },
                            fontSize = 13
                        )
                        if (job.status == JobStatus.PAINTING) {
                            Text(
                                text = "My Style is painting...",
                                color = Palette.Muted,
                                fontSize = 12.sp,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }
                }
                job.status == JobStatus.FAILED -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoldButton(
                                text = "Retry",
                                onClick = { vm.retryJob(job.id, false) },
                                height = 40
                            )
                            if (job.model != "4b") {
                                GoldOutlinedButton(
                                    text = "Retry with Klein 4B Fast",
                                    onClick = { vm.retryJob(job.id, true) },
                                    fontSize = 13,
                                    modifier = Modifier.height(40.dp)
                                )
                            }
                        }
                    }
                }
                job.status == JobStatus.DONE -> {
                    GoldOutlinedButton(
                        text = "Open Result",
                        onClick = { vm.openResult(job.id) },
                        fontSize = 13
                    )
                }
            }
        }
        if (job.status == JobStatus.CANCELLED) {
            Spacer(Modifier.height(8.dp))
            GoldOutlinedButton(
                text = "Retry",
                onClick = { vm.retryJob(job.id, false) },
                fontSize = 13
            )
        }
    }
}

private fun statusColor(status: JobStatus): Color = when (status) {
    JobStatus.WAITING -> Palette.Muted
    JobStatus.PAINTING -> Palette.Gold
    JobStatus.DONE -> Palette.Green
    JobStatus.FAILED -> Palette.Red
    JobStatus.CANCELLED -> Palette.Muted
}
