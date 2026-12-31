package com.bilal.launcher

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Ink = Color(0xFF08090B)
private val Panel = Color(0xFF14151A)
private val Muted = Color(0xFF92939C)
private val Accent = Color(0xFFB8A2FF)

data class LauncherApp(
    val title: String,
    val packageName: String,
    val icon: ImageBitmap
)

class MainActivity : ComponentActivity() {
    private val apps = mutableStateListOf<LauncherApp>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadApps()
        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.statusBarColor = android.graphics.Color.rgb(8, 9, 11)
        window.navigationBarColor = android.graphics.Color.rgb(8, 9, 11)
        setContent {
            MaterialTheme(
                colorScheme = androidx.compose.material3.darkColorScheme(
                    background = Ink,
                    surface = Panel,
                    primary = Accent,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                LauncherAppUi(
                    apps = apps,
                    onLaunch = ::launchApp,
                    onReloadApps = ::loadApps
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (apps.isNotEmpty()) loadApps()
    }

    private fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(intent, 0)
            }
        val loaded = resolved.mapNotNull { item ->
            val activityInfo = item.activityInfo ?: return@mapNotNull null
            val bitmap = item.loadIcon(packageManager).toBitmap(144, 144).asImageBitmap()
            LauncherApp(
                title = item.loadLabel(packageManager).toString(),
                packageName = activityInfo.packageName,
                icon = bitmap
            )
        }.distinctBy { it.packageName }
            .sortedBy { it.title.lowercase(Locale.getDefault()) }
        apps.clear()
        apps.addAll(loaded)
    }

    private fun launchApp(packageName: String) {
        packageManager.getLaunchIntentForPackage(packageName)?.let(::startActivity)
    }
}

@Composable
private fun LauncherAppUi(
    apps: List<LauncherApp>,
    onLaunch: (String) -> Unit,
    onReloadApps: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("launcher", 0) }
    var columns by remember { mutableIntStateOf(preferences.getInt("columns", 4).coerceIn(3, 6)) }
    var showLabels by remember { mutableStateOf(preferences.getBoolean("labels", true)) }
    var showDock by remember { mutableStateOf(preferences.getBoolean("dock", false)) }
    var drawerOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var clock by remember { mutableStateOf(currentTime(context)) }

    LaunchedEffect(Unit) {
        onReloadApps()
        while (true) {
            clock = currentTime(context)
            delay(15_000)
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
        AnimatedContent(
            targetState = when {
                settingsOpen -> "settings"
                drawerOpen -> "drawer"
                else -> "home"
            },
            transitionSpec = { androidx.compose.animation.fadeIn(tween(160)) togetherWith androidx.compose.animation.fadeOut(tween(120)) },
            label = "launcher-navigation"
        ) { screen ->
            when (screen) {
                "settings" -> SettingsScreen(
                    columns = columns,
                    showLabels = showLabels,
                    showDock = showDock,
                    onColumnsChange = {
                        columns = it.coerceIn(3, 6)
                        preferences.edit().putInt("columns", columns).apply()
                    },
                    onLabelsChange = {
                        showLabels = it
                        preferences.edit().putBoolean("labels", it).apply()
                    },
                    onDockChange = {
                        showDock = it
                        preferences.edit().putBoolean("dock", it).apply()
                    },
                    onBack = { settingsOpen = false }
                )
                "drawer" -> DrawerScreen(
                    apps = apps,
                    columns = columns,
                    showLabels = showLabels,
                    query = search,
                    onQueryChange = { search = it },
                    onLaunch = onLaunch,
                    onBack = { drawerOpen = false; search = "" }
                )
                else -> HomeScreen(
                    apps = apps,
                    columns = columns,
                    showLabels = showLabels,
                    showDock = showDock,
                    clock = clock,
                    onOpenDrawer = { drawerOpen = true },
                    onOpenSettings = { settingsOpen = true },
                    onLaunch = onLaunch
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    apps: List<LauncherApp>,
    columns: Int,
    showLabels: Boolean,
    showDock: Boolean,
    clock: String,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunch: (String) -> Unit
) {
    var dragAmount by remember { mutableStateOf(0f) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .padding(horizontal = 24.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, amount -> dragAmount += amount },
                    onDragEnd = {
                        if (dragAmount < -42f) onOpenDrawer()
                        dragAmount = 0f
                    }
                )
            }
            .padding(top = 34.dp, bottom = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("BILAL", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Text("LAUNCHER 15.1", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
            }
            RoundAction(Icons.Default.Settings, "Settings", onOpenSettings)
        }
        Spacer(Modifier.weight(1f))
        Text(clock, color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Light, letterSpacing = (-3).sp)
        Text(currentDate(), color = Muted, fontSize = 14.sp, letterSpacing = 0.7.sp)
        Spacer(Modifier.height(22.dp))
        Text("A little space to breathe.", color = Color(0xFFD8D5E2), fontSize = 15.sp)
        Spacer(Modifier.weight(1f))

        val favorites = apps.take(columns.coerceAtMost(5))
        if (favorites.isNotEmpty()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns.coerceAtMost(5)),
                modifier = Modifier.fillMaxWidth().height(if (showDock) 118.dp else 190.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                userScrollEnabled = false
            ) {
                items(favorites, key = { it.packageName }) { app ->
                    AppTile(app, showLabels, onClick = { onLaunch(app.packageName) })
                }
            }
        }

        if (showDock) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Panel).padding(10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                favorites.take(4).forEach { app ->
                    AppTile(app, false, onClick = { onLaunch(app.packageName) })
                }
                RoundAction(Icons.Default.Apps, "All apps", onOpenDrawer)
            }
        } else {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Panel)
                    .clickable(onClick = onOpenDrawer)
                    .padding(horizontal = 18.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = Accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Swipe up or tap to search", color = Muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("MALIK BILAL AHMED  ·  15.1", color = Color(0xFF55565E), fontSize = 9.sp, letterSpacing = 1.2.sp)
    }
}

@Composable
private fun DrawerScreen(
    apps: List<LauncherApp>,
    columns: Int,
    showLabels: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onLaunch: (String) -> Unit,
    onBack: () -> Unit
) {
    val filtered = remember(apps, query) {
        apps.filter { it.title.contains(query.trim(), ignoreCase = true) }
    }
    Column(
        modifier = Modifier.fillMaxSize().background(Ink).padding(horizontal = 20.dp).padding(top = 26.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundAction(Icons.Default.ArrowBack, "Back", onBack)
            Spacer(Modifier.width(14.dp))
            Text("Applications", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("${filtered.size}", color = Muted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = Accent, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                decorationBox = { inner ->
                    if (query.isEmpty()) Text("Search apps", color = Muted, fontSize = 15.sp)
                    inner()
                }
            )
        }
        Spacer(Modifier.height(14.dp))
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No matching apps", color = Muted)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 26.dp, top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    AppTile(app, showLabels, onClick = { onLaunch(app.packageName) })
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    columns: Int,
    showLabels: Boolean,
    showDock: Boolean,
    onColumnsChange: (Int) -> Unit,
    onLabelsChange: (Boolean) -> Unit,
    onDockChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().background(Ink).padding(horizontal = 22.dp).padding(top = 26.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundAction(Icons.Default.ArrowBack, "Back", onBack)
            Spacer(Modifier.width(14.dp))
            Text("Settings", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(26.dp))
        Text("HOME SCREEN", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(8.dp))
        PreferenceRow("App grid columns", "$columns", {
            onColumnsChange(if (columns >= 6) 3 else columns + 1)
        })
        PreferenceRow("Show app labels", if (showLabels) "On" else "Off", { onLabelsChange(!showLabels) })
        PreferenceRow("Show dock", if (showDock) "On" else "Off", { onDockChange(!showDock) })
        Spacer(Modifier.height(26.dp))
        Text("ABOUT", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(14.dp))
        Text("Bilal Launcher 15.1", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        Text("Created by Malik Bilal Ahmed", color = Muted, fontSize = 14.sp)
        Text("Development assistance by Claude AI.", color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))
        Text("Tap the grid value to cycle from 3 to 6 columns.", color = Color(0xFF696A73), fontSize = 12.sp)
    }
}

@Composable
private fun PreferenceRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 16.dp, horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color.White, fontSize = 15.sp)
        Text(value, color = Accent, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AppTile(app: LauncherApp, showLabel: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 7.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        androidx.compose.foundation.Image(
            bitmap = app.icon,
            contentDescription = app.title,
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
        )
        if (showLabel) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = app.title,
                color = Color(0xFFE7E6EB),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RoundAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(42.dp).clip(CircleShape).background(Panel).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

private fun currentTime(context: android.content.Context): String =
    android.text.format.DateFormat.getTimeFormat(context).format(Date())

private fun currentDate(): String =
    SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
