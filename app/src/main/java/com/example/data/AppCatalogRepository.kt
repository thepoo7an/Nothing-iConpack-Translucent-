package com.example.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.provider.Settings
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SimpleAppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isSystemApp: Boolean
)

data class CompatibleLauncher(
    val id: String,
    val name: String,
    val packageName: String,
    val isInstalled: Boolean
)

class AppCatalogRepository(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    suspend fun loadInstalledApps(): List<SimpleAppInfo> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val seen = mutableSetOf<String>()
        resolveInfos.mapNotNull { info ->
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName || !seen.add(pkg)) return@mapNotNull null
            val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
            val appInfo = info.activityInfo.applicationInfo
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

            SimpleAppInfo(
                packageName = pkg,
                activityName = info.activityInfo.name,
                label = label,
                isSystemApp = isSystem
            )
        }.sortedWith(compareBy<SimpleAppInfo> { it.isSystemApp }.thenBy { it.label.lowercase() })
    }

    suspend fun detectLaunchers(): List<CompatibleLauncher> = withContext(Dispatchers.IO) {
        val known = listOf(
            Triple("nothing", "Nothing Launcher", "com.nothing.launcher"),
            Triple("nova", "Nova Launcher", "com.teslacoilsw.launcher"),
            Triple("lawnchair", "Lawnchair", "app.lawnchair"),
            Triple("niagara", "Niagara Launcher", "bitpit.launcher"),
            Triple("smart", "Smart Launcher", "ginlemon.flowerfree"),
            Triple("action", "Action Launcher", "com.actionlauncher.playstore"),
            Triple("hyperion", "Hyperion Launcher", "projekt.launcher")
        )
        known.map { (id, name, pkg) ->
            CompatibleLauncher(
                id = id,
                name = name,
                packageName = pkg,
                isInstalled = isPackageInstalled(pkg)
            )
        }.sortedByDescending { it.isInstalled }
    }

    private fun isPackageInstalled(pkg: String): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkg, 0)
        }
        true
    }.getOrDefault(false)

    fun applyToLauncher(launcher: CompatibleLauncher): Boolean = runCatching {
        if (launcher.id == "nova") {
            val intent = Intent("com.teslacoilsw.launcher.APPLY_ICON_THEME").apply {
                setPackage("com.teslacoilsw.launcher")
                putExtra("com.teslacoilsw.launcher.extra.ICON_THEME_TYPE", "GO")
                putExtra("com.teslacoilsw.launcher.extra.ICON_THEME_PACKAGE", context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } else {
            val launch = pm.getLaunchIntentForPackage(launcher.packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                true
            } else false
        }
    }.getOrDefault(false)

    fun openHomeSettings(): Boolean = runCatching {
        context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        true
    }.getOrDefault(false)

    fun pinTranslucentShortcut(app: SimpleAppInfo, iconBitmap: Bitmap): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        val shortcut = ShortcutInfoCompat.Builder(context, "translucent_${app.packageName}")
            .setShortLabel(app.label.take(14))
            .setLongLabel(app.label)
            .setIcon(IconCompat.createWithBitmap(iconBitmap))
            .setIntent(intent)
            .build()
        return runCatching {
            ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        }.getOrDefault(false)
    }

    fun isDefaultHome(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(android.app.role.RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)
            }
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(homeIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun createDefaultHomeIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(android.app.role.RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun launchApp(app: SimpleAppInfo): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        context.startActivity(intent)
        true
    }.getOrElse {
        runCatching {
            val fallback = pm.getLaunchIntentForPackage(app.packageName) ?: return false
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(fallback)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String): Boolean = runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun openClockApp(): Boolean = runCatching {
        val intent = Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun pickDockApps(apps: List<SimpleAppInfo>): List<SimpleAppInfo> {
        if (apps.isEmpty()) return emptyList()
        val keywords = listOf(
            listOf("dialer", "phone", "telecom"),
            listOf("messaging", "mms", "sms", "message"),
            listOf("camera"),
            listOf("chrome", "browser", "firefox", "edge")
        )
        val picked = mutableListOf<SimpleAppInfo>()
        for (group in keywords) {
            val match = apps.firstOrNull { app ->
                app !in picked && group.any { kw ->
                    app.packageName.lowercase().contains(kw) || app.label.lowercase().contains(kw)
                }
            }
            if (match != null) picked.add(match)
        }
        if (picked.size < 4) {
            for (app in apps) {
                if (app !in picked) {
                    picked.add(app)
                    if (picked.size == 4) break
                }
            }
        }
        return picked
    }
}
