package com.adedokunjudah1.mystyle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val s = vm.settings
    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Bg)
            .verticalScroll(rememberScrollState())
    ) {
        ScreenTitle("Settings")

        SettingsLabel("Model")
        RadioRow(
            title = "Klein 9B Best",
            subtitle = "Best quality (default)",
            selected = s.model == "9b",
            onClick = { vm.updateSettings(s.copy(model = "9b")) }
        )
        Spacer(Modifier.height(8.dp))
        RadioRow(
            title = "Klein 4B Fast",
            subtitle = "Faster generation",
            selected = s.model == "4b",
            onClick = { vm.updateSettings(s.copy(model = "4b")) }
        )

        SettingsLabel("Output")
        RadioRow(
            title = "Keep Aspect Ratio",
            subtitle = "Result keeps the shape of your image",
            selected = s.outputMode == "keep",
            onClick = { vm.updateSettings(s.copy(outputMode = "keep")) }
        )
        Spacer(Modifier.height(8.dp))
        RadioRow(
            title = "Square",
            subtitle = "Result is 1024 x 1024",
            selected = s.outputMode == "square",
            onClick = { vm.updateSettings(s.copy(outputMode = "square")) }
        )

        SettingsLabel("Notifications")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Palette.Card)
                .clickable { vm.updateSettings(s.copy(notifications = !s.notifications)) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Notifications", color = Palette.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text(
                    text = if (s.notifications) "On: painting progress and results" else "Off: no notifications",
                    color = Palette.Muted,
                    fontSize = 12.sp
                )
            }
            Switch(
                checked = s.notifications,
                onCheckedChange = { vm.updateSettings(s.copy(notifications = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = Palette.Gold,
                    uncheckedThumbColor = Palette.Muted,
                    uncheckedTrackColor = Palette.CardHigh
                )
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsLabel(text: String) {
    Text(
        text = text,
        color = Palette.Gold,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 18.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
    )
}

@Composable
private fun RadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Palette.Card)
            .clickable(onClick = onClick)
            .padding(end = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = Palette.Gold,
                unselectedColor = Palette.Muted
            )
        )
        Column(Modifier.padding(vertical = 10.dp)) {
            Text(title, color = Palette.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Palette.Muted, fontSize = 12.sp)
        }
    }
}
