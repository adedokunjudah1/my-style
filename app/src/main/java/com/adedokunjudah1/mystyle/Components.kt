package com.adedokunjudah1.mystyle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File

/** Dark gallery palette with a gold accent. */
object Palette {
    val Bg = Color(0xFF0B0B0D)
    val Surface = Color(0xFF16161A)
    val Card = Color(0xFF1E1E24)
    val CardHigh = Color(0xFF2C2C35)
    val Gold = Color(0xFFD4AF37)
    val GoldLight = Color(0xFFF1D57C)
    val Text = Color(0xFFF5F1E8)
    val Muted = Color(0xFFA9A397)
    val Green = Color(0xFF6FCF97)
    val Red = Color(0xFFEB6B6B)
    val Amber = Color(0xFFF2C94C)
}

@Composable
fun MyStyleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Gold,
            onPrimary = Color.Black,
            secondary = Palette.GoldLight,
            onSecondary = Color.Black,
            background = Palette.Bg,
            onBackground = Palette.Text,
            surface = Palette.Surface,
            onSurface = Palette.Text,
            surfaceVariant = Palette.Card,
            onSurfaceVariant = Palette.Muted,
            outline = Palette.CardHigh,
            error = Palette.Red
        ),
        content = content
    )
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = Palette.Gold,
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp)
    )
}

@Composable
fun SubHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = Palette.Text,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)
    )
}

fun styleStart(colors: List<Long>): Color = if (colors.isNotEmpty()) Color(colors[0]) else Palette.Card
fun styleEnd(colors: List<Long>): Color = if (colors.size > 1) Color(colors[1]) else Palette.Bg

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StyleCard(
    style: ArtStyle,
    selected: Boolean,
    favorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(116.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(styleStart(style.colors), styleEnd(style.colors))))
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Palette.Gold else Color.White.copy(alpha = 0.07f),
                shape = shape
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = style.emoji, fontSize = 27.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = style.name,
                color = Palette.Text,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (favorite) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = "Favorite style",
                tint = Palette.Gold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .size(16.dp)
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(7.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Palette.Gold)
            )
        }
    }
}

@Composable
fun StyleRow(
    row: List<ArtStyle>,
    selectedId: String?,
    favorites: Set<String>,
    onSelect: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        row.forEach { style ->
            StyleCard(
                style = style,
                selected = selectedId == style.id,
                favorite = favorites.contains(style.id),
                onClick = { onSelect(style.id) },
                onLongClick = { onToggleFavorite(style.id) },
                modifier = Modifier.weight(1f)
            )
        }
        repeat(3 - row.size) {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
fun GoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Int = 58
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(height.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Palette.Gold,
            contentColor = Color.Black,
            disabledContainerColor = Palette.Card,
            disabledContentColor = Palette.Muted
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(text = text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun GoldOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fontSize: Int = 14
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Palette.Gold.copy(alpha = if (enabled) 0.7f else 0.25f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Palette.Gold),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(text = text, fontSize = fontSize.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun ChipButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick),
        color = if (selected) Palette.Gold else Palette.Card,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (selected) Palette.Gold else Palette.CardHigh)
    ) {
        Text(
            text = text,
            color = if (selected) Color.Black else Palette.Text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
        )
    }
}

@Composable
fun Thumb(
    path: String?,
    modifier: Modifier = Modifier,
    emoji: String = "\uD83C\uDFA8",
    colors: List<Long> = emptyList()
) {
    val shape = RoundedCornerShape(12.dp)
    val file = path?.let { File(it) }
    if (file != null && file.exists()) {
        AsyncImage(
            model = file,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(shape)
                .background(Palette.Card)
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(Brush.linearGradient(listOf(styleStart(colors), styleEnd(colors)))),
            contentAlignment = Alignment.Center
        ) {
            Text(text = emoji, fontSize = 22.sp)
        }
    }
}

@Composable
fun EmptyState(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "\uD83C\uDFA8", fontSize = 44.sp)
        Spacer(Modifier.height(12.dp))
        Text(text = title, color = Palette.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(text = subtitle, color = Palette.Muted, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun ScreenTitle(text: String) {
    Text(
        text = text,
        color = Palette.Gold,
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp)
    )
}

@Suppress("unused")
@Composable
private fun DividerLine(color: Color = Palette.CardHigh) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color)
    )
}

@Suppress("unused")
@Composable
private fun IconDot(color: Color) {
    Box(
        Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(color)
    )
}
