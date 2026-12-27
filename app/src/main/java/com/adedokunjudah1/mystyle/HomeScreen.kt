package com.adedokunjudah1.mystyle

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import java.io.File

private fun createCameraFile(ctx: Context): File {
    val dir = File(ctx.filesDir, "camera").apply { mkdirs() }
    return File(dir, "cam_${System.currentTimeMillis()}.jpg")
}

@Composable
fun HomeScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    val imagePath = vm.currentImagePath
    val selected = StyleCatalog.find(vm.selectedStyleId)

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.setImageFromUri(uri)
    }
    var cameraPath by rememberSaveable { mutableStateOf<String?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val p = cameraPath
        if (ok && p != null) {
            vm.setImageFromFile(p)
        } else if (p != null) {
            File(p).delete()
        }
        cameraPath = null
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun askNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !vm.settings.notificationsAsked
        ) {
            vm.markNotificationsAsked()
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun launchCamera() {
        val file = createCameraFile(ctx)
        cameraPath = file.absolutePath
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
        cameraLauncher.launch(uri)
    }

    val favoriteStyles = remember(vm.favoriteStyleIds) {
        vm.favoriteStyleIds.mapNotNull { StyleCatalog.find(it) }.sortedBy { it.name }
    }
    val recentStyles = remember(vm.recentStyleIds) {
        vm.recentStyleIds.mapNotNull { StyleCatalog.find(it) }
    }
    val bestRows = remember { StyleCatalog.best.chunked(3) }
    val expRows = remember { StyleCatalog.experimental.chunked(3) }
    val favRows = remember(favoriteStyles) { favoriteStyles.chunked(3) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Bg),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // App header (no service details are shown anywhere).
        item {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 4.dp)) {
                Text(
                    text = "My Style",
                    color = Palette.Gold,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Pick an image, choose a style, create art.",
                    color = Palette.Muted,
                    fontSize = 13.sp
                )
            }
        }

        // 1. Uploaded image preview + Change Image.
        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                if (imagePath != null && File(imagePath).exists()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Palette.Card)
                            .border(1.5.dp, Palette.Gold.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    ) {
                        AsyncImage(
                            model = File(imagePath),
                            contentDescription = "Selected image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Palette.Gold.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Palette.Gold),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.Create, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Change Image", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { launchCamera() },
                            modifier = Modifier.weight(0.7f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Palette.Gold.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Palette.Gold),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Text("Camera", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Palette.Surface)
                            .border(1.dp, Palette.Gold.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Add an image to restyle",
                            color = Palette.Text,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Person, animal, landscape, building, object or drawing",
                            color = Palette.Muted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GoldButton(
                                text = "Gallery",
                                onClick = { galleryLauncher.launch("image/*") },
                                modifier = Modifier.weight(1f),
                                height = 48
                            )
                            GoldOutlinedButton(
                                text = "Camera",
                                onClick = { launchCamera() },
                                modifier = Modifier.weight(1f).height(48.dp),
                                fontSize = 15
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "JPG, PNG or WebP. You can also share an image to My Style from any app.",
                            color = Palette.Muted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // 2. Recent Styles row (hidden when empty).
        if (recentStyles.isNotEmpty()) {
            item {
                SubHeader("Recent Styles")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(recentStyles, key = { it.id }) { style ->
                        SurfaceChip(
                            style = style,
                            selected = vm.selectedStyleId == style.id,
                            onClick = { vm.selectStyle(style.id) }
                        )
                    }
                }
            }
        }

        // 3. Favorite Styles (shown at top, hidden when empty).
        if (favRows.isNotEmpty()) {
            item { SectionHeader("Favorites") }
            items(favRows) { row ->
                StyleRow(
                    row = row,
                    selectedId = vm.selectedStyleId,
                    favorites = vm.favoriteStyleIds,
                    onSelect = { vm.selectStyle(it) },
                    onToggleFavorite = { vm.toggleFavoriteStyle(it) },
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
        }

        // 4. Style grid: Tier 1 then Tier 2 on the same scroll page.
        item { SectionHeader(Tier.BEST.label) }
        items(bestRows) { row ->
            StyleRow(
                row = row,
                selectedId = vm.selectedStyleId,
                favorites = vm.favoriteStyleIds,
                onSelect = { vm.selectStyle(it) },
                onToggleFavorite = { vm.toggleFavoriteStyle(it) },
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
        item { SectionHeader(Tier.EXPERIMENTAL.label) }
        items(expRows) { row ->
            StyleRow(
                row = row,
                selectedId = vm.selectedStyleId,
                favorites = vm.favoriteStyleIds,
                onSelect = { vm.selectStyle(it) },
                onToggleFavorite = { vm.toggleFavoriteStyle(it) },
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        // 5. Strength selector.
        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text("Strength", color = Palette.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Strength.values().forEach { s ->
                        ChipButton(
                            text = s.label,
                            selected = vm.strength == s,
                            onClick = { vm.strength = s },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 6. Big Generate button.
        item {
            val canGenerate = imagePath != null && (selected != null || vm.customPrompt.isNotBlank())
            Column(Modifier.padding(horizontal = 16.dp)) {
                GoldButton(
                    text = "Generate",
                    onClick = {
                        if (vm.generate()) askNotificationsIfNeeded()
                    },
                    enabled = canGenerate,
                    modifier = Modifier.fillMaxWidth(),
                    height = 62
                )
                Spacer(Modifier.height(8.dp))
                val caption = when {
                    imagePath == null -> "Add an image first"
                    vm.customPrompt.isNotBlank() -> "Custom prompt will be used"
                    selected != null -> "Style: ${selected.name} \u00B7 ${vm.strength.label}"
                    else -> "Tap a style card to select it"
                }
                Text(
                    text = caption,
                    color = Palette.Muted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Tap Generate again with another style to add more jobs to the queue.",
                    color = Palette.Muted.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 8. Custom Prompt box, collapsed.
        item { CustomPromptSection(vm) }

        // 11. Advanced section, collapsed.
        item { AdvancedSection(vm) }
    }
}

@Composable
private fun SurfaceChip(style: ArtStyle, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Palette.Gold else Palette.Card)
            .border(1.dp, if (selected) Palette.Gold else Palette.CardHigh, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = style.emoji, fontSize = 15.sp)
        Spacer(Modifier.width(6.dp))
        Text(
            text = style.name,
            color = if (selected) Color.Black else Palette.Text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun CustomPromptSection(vm: MainViewModel) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Palette.Surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Custom Prompt (optional)", color = Palette.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (vm.customPrompt.isBlank()) "Overrides the selected style if filled" else "Active: ${vm.customPrompt.take(48)}${if (vm.customPrompt.length > 48) "..." else ""}",
                    color = Palette.Muted,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (open) "Collapse" else "Expand",
                tint = Palette.Muted
            )
        }
        if (open) {
            OutlinedTextField(
                value = vm.customPrompt,
                onValueChange = { vm.customPrompt = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                placeholder = { Text("Describe your own art style...", color = Palette.Muted, fontSize = 14.sp) },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Palette.Gold,
                    unfocusedBorderColor = Palette.CardHigh,
                    focusedTextColor = Palette.Text,
                    unfocusedTextColor = Palette.Text,
                    cursorColor = Palette.Gold,
                    focusedContainerColor = Palette.Card,
                    unfocusedContainerColor = Palette.Card
                )
            )
        }
    }
}

@Composable
private fun AdvancedSection(vm: MainViewModel) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Palette.Surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Advanced", color = Palette.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Subject: ${vm.subjectType.label}", color = Palette.Muted, fontSize = 12.sp)
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (open) "Collapse" else "Expand",
                tint = Palette.Muted
            )
        }
        if (open) {
            Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                Text("Subject Type", color = Palette.Muted, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                val all = SubjectType.values().toList()
                all.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { type ->
                            ChipButton(
                                text = type.label,
                                selected = vm.subjectType == type,
                                onClick = { vm.subjectType = type },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
