package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.AppCatalogRepository
import com.example.data.SimpleAppInfo
import com.example.data.TranslucentIconEngine
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlyphGlassTheme
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SilverMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Automatic Translucent Glass Home Screen:
 * Sits directly over the user's real phone wallpaper and automatically renders EVERY installed app
 * (Home grid, Dock, and App Drawer — including newly installed apps) in pure colorless translucent
 * glass while preserving 100% of every icon's original shape and logo.
 */
class HomeLauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            GlyphGlassTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TranslucentHomeScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun TranslucentHomeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val catalog = remember { AppCatalogRepository(context) }
    val engine = remember { TranslucentIconEngine(context) }

    var allApps by remember { mutableStateOf<List<SimpleAppInfo>>(emptyList()) }
    var drawerOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<SimpleAppInfo?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    fun reloadApps() {
        scope.launch {
            allApps = catalog.loadInstalledApps()
        }
    }

    LaunchedEffect(Unit) {
        allApps = catalog.loadInstalledApps()
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    // Automatically refresh & apply translucent glass whenever apps are installed or removed
    DisposableEffect(context) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val pkg = intent?.data?.schemeSpecificPart
                if (pkg != null) engine.clearCache()
                reloadApps()
            }
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    BackHandler(enabled = drawerOpen) {
        drawerOpen = false
        searchQuery = ""
    }

    val dockApps = remember(allApps) { catalog.pickDockApps(allApps) }
    val homeGridApps = remember(allApps, dockApps) {
        val dockPkgs = dockApps.mapTo(HashSet()) { it.packageName }
        allApps.filterNot { it.packageName in dockPkgs }.take(16)
    }
    val filteredApps by remember(allApps, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) allApps
            else allApps.filter {
                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }
    }

    val timeText = remember(nowMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(nowMillis)).uppercase(Locale.getDefault())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(drawerOpen) {
                if (!drawerOpen) {
                    var dragTotal = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dragTotal = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            dragTotal += dragAmount
                            if (dragTotal < -90f) {
                                drawerOpen = true
                                dragTotal = 0f
                            }
                        }
                    )
                }
            }
    ) {
        // Ultra-light vignette only at top/bottom for crisp white label readability over any wallpaper
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x45000000),
                            0.25f to Color(0x10000000),
                            0.72f to Color(0x10000000),
                            1.0f to Color(0x55000000)
                        )
                    )
                )
        )

        // Home Canvas (real wallpaper shows right behind every translucent icon)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal Nothing OS Clock header
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { catalog.openClockApp() }
                        .padding(top = 18.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 54.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = 2.sp,
                            shadow = Shadow(color = Color(0x88000000), offset = Offset(0f, 2f), blurRadius = 12f)
                        ),
                        color = FrostWhite
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 2.sp,
                            shadow = Shadow(color = Color(0x88000000), offset = Offset(0f, 1f), blurRadius = 8f)
                        ),
                        color = FrostWhite.copy(alpha = 0.82f)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Automatically populated Home Screen grid (pure colorless translucent glass)
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("home_apps_grid"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(homeGridApps, key = { it.packageName }) { app ->
                    HomeTranslucentIconTile(
                        app = app,
                        engine = engine,
                        showLabel = true,
                        iconSize = 58.dp,
                        onClick = { catalog.launchApp(app) },
                        onLongClick = { selectedApp = app }
                    )
                }
            }

            // Minimal frosted glass pill to open all installed apps drawer (48dp touch target)
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .clickable { drawerOpen = true }
                    .padding(horizontal = 8.dp)
                    .testTag("all_apps_drawer_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x38FFFFFF))
                        .border(0.8.dp, GlassBorderBright, CircleShape)
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = "همه برنامه‌ها",
                        tint = FrostWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "همه برنامه‌ها (${allApps.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostWhite
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Translucent Frosted Bottom Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0x30141418))
                    .border(1.dp, GlassBorder, RoundedCornerShape(30.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dockApps.forEach { app ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        HomeTranslucentIconTile(
                            app = app,
                            engine = engine,
                            showLabel = false,
                            iconSize = 54.dp,
                            onClick = { catalog.launchApp(app) },
                            onLongClick = { selectedApp = app }
                        )
                    }
                }
                if (dockApps.isEmpty()) {
                    IconButton(onClick = { drawerOpen = true }) {
                        Icon(Icons.Outlined.Apps, contentDescription = "همه برنامه‌ها", tint = FrostWhite)
                    }
                }
            }
        }

        // Full Automatic Translucent App Drawer Overlay
        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD80A0A0D))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "همه برنامه‌ها (${allApps.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = FrostWhite
                        )
                        Row {
                            IconButton(onClick = {
                                context.startActivity(
                                    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }) {
                                Icon(
                                    Icons.Outlined.Settings,
                                    contentDescription = "تنظیمات Glyph Glass",
                                    tint = SilverMuted
                                )
                            }
                            IconButton(onClick = {
                                drawerOpen = false
                                searchQuery = ""
                            }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.cd_close),
                                    tint = FrostWhite
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = { Text("جستجو در برنامه‌ها...", color = SilverMuted) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = SilverMuted) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "پاک کردن", tint = SilverMuted)
                                }
                            }
                        } else null,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GlassBorderBright,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = FrostWhite,
                            unfocusedTextColor = FrostWhite,
                            focusedContainerColor = Color(0x1EFFFFFF),
                            unfocusedContainerColor = Color(0x14FFFFFF)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drawer_search_input")
                    )

                    Spacer(Modifier.height(16.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            HomeTranslucentIconTile(
                                app = app,
                                engine = engine,
                                showLabel = true,
                                iconSize = 56.dp,
                                onClick = {
                                    drawerOpen = false
                                    searchQuery = ""
                                    catalog.launchApp(app)
                                },
                                onLongClick = { selectedApp = app }
                            )
                        }
                    }
                }
            }
        }
    }

    // Minimal Long-Press Action Sheet
    val active = selectedApp
    if (active != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedApp = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ObsidianSurface,
            contentColor = FrostWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(active.label, style = MaterialTheme.typography.titleMedium, color = FrostWhite)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            selectedApp = null
                            catalog.launchApp(active)
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, tint = FrostWhite)
                    Spacer(Modifier.width(12.dp))
                    Text("اجرای برنامه", style = MaterialTheme.typography.bodyLarge, color = FrostWhite)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            selectedApp = null
                            catalog.openAppInfo(active.packageName)
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = SilverMuted)
                    Spacer(Modifier.width(12.dp))
                    Text("اطلاعات برنامه", style = MaterialTheme.typography.bodyLarge, color = FrostWhite)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeTranslucentIconTile(
    app: SimpleAppInfo,
    engine: TranslucentIconEngine,
    showLabel: Boolean,
    iconSize: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val bmp by produceState<Bitmap?>(initialValue = null, key1 = app.packageName) {
        value = engine.getTranslucentIcon(app.packageName, 192)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Box(modifier = Modifier.size(iconSize), contentAlignment = Alignment.Center) {
            val current = bmp
            if (current != null && !current.isRecycled) {
                Image(
                    bitmap = current.asImageBitmap(),
                    contentDescription = "${stringResource(R.string.cd_generated_icon)} ${app.label}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodySmall.copy(
                    shadow = Shadow(color = Color(0xCC000000), offset = Offset(0f, 1f), blurRadius = 6f)
                ),
                color = FrostWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
