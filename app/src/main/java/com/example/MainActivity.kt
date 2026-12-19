package com.example

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Launch
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.AppCatalogRepository
import com.example.data.CompatibleLauncher
import com.example.data.SimpleAppInfo
import com.example.data.TranslucentIconEngine
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassFillSubtle
import com.example.ui.theme.GlyphGlassTheme
import com.example.ui.theme.LimeAccent
import com.example.ui.theme.NothingRed
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SilverMuted
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            GlyphGlassTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    NothingStyleIconPackScreen()
                }
            }
        }
    }
}

/**
 * Mirrors the calm, zero-configuration design of the official Nothing Icon Pack (com.nothing.icon):
 * No sliders, no studios, no manual icon editing — just install, preview pure translucent icons
 * preserving every app's exact original shape and logo, and apply in the launcher.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NothingStyleIconPackScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val catalog = remember { AppCatalogRepository(context) }
    val engine = remember { TranslucentIconEngine(context) }

    var apps by remember { mutableStateOf<List<SimpleAppInfo>>(emptyList()) }
    var launchers by remember { mutableStateOf<List<CompatibleLauncher>>(emptyList()) }
    var showAllAppsSheet by remember { mutableStateOf(false) }
    var isDefaultHome by remember { mutableStateOf(catalog.isDefaultHome()) }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val nowHome = catalog.isDefaultHome()
        isDefaultHome = nowHome
        if (nowHome) {
            context.startActivity(
                Intent(context, HomeLauncherActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("برای فعال‌سازی خودکار، گزینه Glyph Glass را به‌عنوان برنامهٔ صفحه اصلی انتخاب کنید")
            }
        }
    }

    LaunchedEffect(Unit) {
        apps = catalog.loadInstalledApps()
        launchers = catalog.detectLaunchers()
        isDefaultHome = catalog.isDefaultHome()
    }

    val installedLaunchers = remember(launchers) { launchers.filter { it.isInstalled } }
    val previewApps = remember(apps) { apps.take(8) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle obsidian dot-matrix canvas matching Nothing OS aesthetic
        Canvas(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
            val step = 28.dp.toPx()
            val dotR = 1.dp.toPx()
            var y = step / 2f
            while (y < size.height) {
                var x = step / 2f
                while (x < size.width) {
                    drawCircle(color = Color(0x14FFFFFF), radius = dotR, center = Offset(x, y))
                    x += step
                }
                y += step
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x1AD71921), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.06f),
                    radius = size.width * 0.7f
                ),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.5f, size.height * 0.06f)
            )
        }

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ObsidianSurface,
                        contentColor = FrostWhite,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Minimal Nothing OS Header
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(NothingRed)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.brand_wordmark),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = FrostWhite
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "TRANSLUCENT ICON PACK  ·  100% ORIGINAL SHAPES",
                                style = MaterialTheme.typography.labelSmall,
                                color = SilverMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Live serene preview showing original icons with pure translucent effect ONLY
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(30.dp))
                            .border(1.dp, GlassBorderBright, RoundedCornerShape(30.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_wallpaper_circuit_1797685022602),
                            contentDescription = stringResource(R.string.cd_wallpaper_preview),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x2A000000), Color(0x45000000))
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            if (previewApps.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(132.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "آماده اعمال روی تمام برنامه‌های گوشی",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FrostWhite.copy(alpha = 0.85f)
                                    )
                                }
                            } else {
                                previewApps.chunked(4).forEach { rowApps ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        rowApps.forEach { app ->
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                PureTranslucentIcon(
                                                    app = app,
                                                    engine = engine,
                                                    size = 56.dp
                                                )
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    text = app.label,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = FrostWhite,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                        repeat((4 - rowApps.size).coerceAtLeast(0)) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Official Nothing Icon Pack style concise apply instructions card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color(0x16FFFFFF))
                            .border(1.dp, GlassBorder, RoundedCornerShape(26.dp))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = if (isDefaultHome) "صفحه اصلی شفاف فعال است" else "تبدیل خودکار همه آیکون‌ها به شیشه‌ای شفاف",
                            style = MaterialTheme.typography.titleMedium,
                            color = FrostWhite
                        )
                        ApplyStepRow("۱", "دکمهٔ پایین را بزنید و Glyph Glass را به‌عنوان برنامهٔ صفحه اصلی (Home app) انتخاب کنید.")
                        ApplyStepRow("۲", "تمام آیکون‌های صفحه اصلی و برنامه‌های جدید، خودکار و بدون تغییر شکل روی تصویر زمینهٔ واقعی گوشی شفاف می‌شوند.")
                        ApplyStepRow("۳", "اگر ترجیح می‌دهید از Nova، Lawnchair، Smart یا Niagara استفاده کنید، پک Glyph Glass در آنها هم فعال است.")

                        Text(
                            text = "به دلیل محدودیت امنیتی اندروید، هیچ اپی نمی‌تواند آیکون‌های داخل لانچر دیگری (مثل Nothing Launcher) را مستقیم دستکاری کند؛ فعال‌سازی صفحه اصلی Glyph Glass این کار را خودکار انجام می‌دهد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverMuted
                        )
                    }

                    // Primary Action: Activate or open the Automatic Translucent Home Screen
                    Button(
                        onClick = {
                            if (isDefaultHome) {
                                context.startActivity(
                                    Intent(context, HomeLauncherActivity::class.java)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                )
                            } else {
                                val launched = runCatching {
                                    roleLauncher.launch(catalog.createDefaultHomeIntent())
                                    true
                                }.getOrDefault(false)
                                if (!launched && !catalog.openHomeSettings()) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("از تنظیمات گوشی → Default apps → Home app، گزینه Glyph Glass را انتخاب کنید")
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FrostWhite,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("apply_pack_button")
                    ) {
                        Icon(
                            imageVector = if (isDefaultHome) Icons.Outlined.Home else Icons.Outlined.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isDefaultHome) {
                                "ورود به صفحه اصلی شفاف"
                            } else {
                                "فعال‌سازی خودکار صفحه اصلی شفاف"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    // Secondary compact button to preview all installed apps (read-only + tap to pin)
                    OutlinedButton(
                        onClick = { showAllAppsSheet = true },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("preview_all_apps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Apps,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = FrostWhite
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "مشاهده پیش‌نمایش همه برنامه‌ها (${apps.size})",
                            color = FrostWhite,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    // Compatible launchers status (only shown cleanly if detected)
                    if (installedLaunchers.size > 1) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(GlassFillSubtle)
                                .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "لانچرهای سازگار نصب‌شده",
                                style = MaterialTheme.typography.titleSmall,
                                color = FrostWhite
                            )
                            installedLaunchers.forEach { launcher ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { catalog.applyToLauncher(launcher) }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Outlined.Home,
                                            contentDescription = null,
                                            tint = LimeAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(launcher.name, style = MaterialTheme.typography.bodyMedium, color = FrostWhite)
                                        }
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Outlined.Launch,
                                        contentDescription = "باز کردن ${launcher.name}",
                                        tint = SilverMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp).windowInsetsPadding(WindowInsets(0.dp)))
                }
            }
        }
    }

    if (showAllAppsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAllAppsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ObsidianSurface,
            contentColor = FrostWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "همه برنامه‌ها (${apps.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = FrostWhite
                        )
                        Text(
                            text = "برای افزودن مستقیم آیکون شفاف روی صفحه اصلی، روی برنامه بزنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverMuted
                        )
                    }
                    IconButton(onClick = { showAllAppsSheet = false }) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = SilverMuted
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 84.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    scope.launch {
                                        val bmp = engine.getTranslucentIcon(app.packageName, 256)
                                        val ok = catalog.pinTranslucentShortcut(app, bmp)
                                        snackbarHostState.showSnackbar(
                                            if (ok) "شورتکات شفاف «${app.label}» ارسال شد"
                                            else "از منوی لانچر آیکون پک Glyph Glass را فعال کنید"
                                        )
                                    }
                                }
                                .padding(vertical = 6.dp)
                        ) {
                            PureTranslucentIcon(app = app, engine = engine, size = 54.dp)
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = FrostWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplyStepRow(number: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Color(0x28D71921))
                .border(1.dp, NothingRed.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = number, style = MaterialTheme.typography.labelLarge, color = FrostWhite)
        }
        Spacer(Modifier.width(12.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = FrostWhite)
    }
}

@Composable
private fun PureTranslucentIcon(
    app: SimpleAppInfo,
    engine: TranslucentIconEngine,
    size: Dp
) {
    val bmp by produceState<Bitmap?>(initialValue = null, key1 = app.packageName) {
        value = engine.getTranslucentIcon(app.packageName, 192)
    }
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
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
}
