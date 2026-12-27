package com.adedokunjudah1.mystyle

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) routeIntent(intent)
        setContent { MyStyleRoot(vm) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        routeIntent(intent)
    }

    private fun routeIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND) {
            vm.handleShareIntent(intent)
            return
        }
        when (intent.getStringExtra(Notifications.EXTRA_OPEN)) {
            Notifications.OPEN_RESULT -> vm.openResultFromNotification(intent.getStringExtra(Notifications.EXTRA_JOB_ID))
            Notifications.OPEN_QUEUE -> vm.openQueueFromNotification()
        }
        intent.removeExtra(Notifications.EXTRA_OPEN)
    }
}

@Composable
fun MyStyleRoot(vm: MainViewModel) {
    var showBrand by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1100)
        showBrand = false
    }
    MyStyleTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Palette.Bg) {
            if (showBrand) BrandSplash() else AppContent(vm)
        }
    }
}

@Composable
private fun BrandSplash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.ic_brand),
                contentDescription = "My Style",
                modifier = Modifier
                    .size(180.dp)
                    .clip(RoundedCornerShape(38.dp))
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = "MY STYLE",
                color = Palette.Gold,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 7.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Turn any image into art",
                color = Palette.Muted,
                fontSize = 14.sp,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun AppContent(vm: MainViewModel) {
    val snackbarHostState = remember { SnackbarHostState() }
    val jobs by vm.jobs.collectAsState()
    val resultJob = jobs.firstOrNull { it.id == vm.resultJobId }

    LaunchedEffect(vm.resultJobId, jobs) {
        if (vm.resultJobId != null && resultJob == null) vm.closeResult()
    }
    LaunchedEffect(vm.message) {
        val msg = vm.message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.message = null
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Palette.Bg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = { BottomBar(vm = vm, jobs = jobs) }
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (vm.screen) {
                    Screen.HOME -> HomeScreen(vm)
                    Screen.QUEUE -> QueueScreen(vm, jobs)
                    Screen.HISTORY -> HistoryScreen(vm, jobs)
                    Screen.SETTINGS -> SettingsScreen(vm)
                }
            }
        }
        if (resultJob != null) {
            ResultView(vm, resultJob)
        }
    }
}

@Composable
private fun BottomBar(vm: MainViewModel, jobs: List<StyleJob>) {
    val active = jobs.count { it.status == JobStatus.WAITING || it.status == JobStatus.PAINTING }
    NavigationBar(containerColor = Palette.Surface, tonalElevation = 0.dp) {
        BottomItem("Create", Icons.Filled.Create, vm.screen == Screen.HOME) { vm.screen = Screen.HOME }
        BottomItem("Queue", Icons.Filled.List, vm.screen == Screen.QUEUE, badge = active) { vm.screen = Screen.QUEUE }
        BottomItem("History", Icons.Filled.DateRange, vm.screen == Screen.HISTORY) { vm.screen = Screen.HISTORY }
        BottomItem("Settings", Icons.Filled.Settings, vm.screen == Screen.SETTINGS) { vm.screen = Screen.SETTINGS }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BottomItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badge: Int = 0,
    onClick: () -> Unit
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = {
            if (badge > 0) {
                BadgedBox(badge = { Badge(containerColor = Palette.Gold, contentColor = Color.Black) { Text("$badge") } }) {
                    Icon(icon, contentDescription = label)
                }
            } else {
                Icon(icon, contentDescription = label)
            }
        },
        label = { Text(label, fontSize = 12.sp, maxLines = 1) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Palette.Gold,
            selectedTextColor = Palette.Gold,
            unselectedIconColor = Palette.Muted,
            unselectedTextColor = Palette.Muted,
            indicatorColor = Palette.Gold.copy(alpha = 0.14f)
        )
    )
}

@Suppress("unused")
@Composable
private fun TopInsetSpacer() {
    Spacer(
        Modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(0.dp)
    )
}

@Suppress("unused")
private val unusedArrangement = Arrangement.Start
