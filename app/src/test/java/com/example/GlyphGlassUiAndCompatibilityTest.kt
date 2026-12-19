package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.TranslucentIconEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlyphGlassUiAndCompatibilityTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `manifest and PNG translucent masks comply with Android 17 and launcher standards`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val pkgInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val permissions = pkgInfo.requestedPermissions?.toSet() ?: emptySet()

        assertFalse("Must not request QUERY_ALL_PACKAGES", permissions.contains("android.permission.QUERY_ALL_PACKAGES"))
        assertFalse("Must not request READ_MEDIA_IMAGES", permissions.contains("android.permission.READ_MEDIA_IMAGES"))
        assertFalse("Must not request READ_EXTERNAL_STORAGE", permissions.contains("android.permission.READ_EXTERNAL_STORAGE"))

        assertNotEquals(0, context.resources.getIdentifier("ic_launcher_monochrome", "drawable", context.packageName))
        assertNotEquals(0, context.resources.getIdentifier("appfilter", "xml", context.packageName))
        assertNotEquals(0, context.resources.getIdentifier("drawable", "xml", context.packageName))
        assertNotEquals(0, context.resources.getIdentifier("theme_resources", "xml", context.packageName))
        val assetAppFilter = context.assets.open("appfilter.xml").bufferedReader().use { it.readText() }
        assertTrue("assets/appfilter.xml must define iconmask", assetAppFilter.contains("mask_translucent_alpha"))

        val nothingThemeIntent = Intent("com.nothing.launcher.THEME").setPackage(context.packageName)
        assertTrue(pm.queryIntentActivities(nothingThemeIntent, 0).isNotEmpty())

        // Verify real PNG masks decode cleanly:
        // Standard ADW/Nova/Lawnchair launchers composite <iconmask> with PorterDuff.Mode.DST_OUT,
        // so alpha=92 (~36% erased) leaves ~163/255 (~64% translucent opacity).
        val alphaMaskId = context.resources.getIdentifier("mask_translucent_alpha", "drawable", context.packageName)
        val uponMaskId = context.resources.getIdentifier("mask_translucent_upon", "drawable", context.packageName)
        assertNotEquals(0, alphaMaskId)
        assertNotEquals(0, uponMaskId)

        val alphaBmp = BitmapFactory.decodeResource(context.resources, alphaMaskId)
        val uponBmp = BitmapFactory.decodeResource(context.resources, uponMaskId)
        assertNotNull("mask_translucent_alpha must be a valid PNG", alphaBmp)
        assertNotNull("mask_translucent_upon must be a valid PNG", uponBmp)
        val maskAlpha = Color.alpha(alphaBmp.getPixel(128, 128))
        assertTrue("DST_OUT mask alpha should erase ~36% leaving ~64% visible (got $maskAlpha)", maskAlpha in 80..105)
        // Corner of radial upon sheen must be completely transparent so it never draws a square box
        assertTrue("Upon sheen corner must be transparent", Color.alpha(uponBmp.getPixel(2, 2)) == 0)
    }

    @Test
    fun `translucent engine applies colorless glass effect while preserving exact shape`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = TranslucentIconEngine(context)

        // Draw a vibrant circular emerald icon on transparent background
        val src = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(src)
        c.drawCircle(64f, 64f, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 195, 110) })
        val drawable = BitmapDrawable(context.resources, src)

        val out = engine.applyPureTranslucentEffect(drawable, 160)
        assertEquals(160, out.width)
        assertEquals(160, out.height)

        // 1. Exact original shape preserved: outer transparent corner must remain completely transparent
        assertEquals("Corner must stay transparent (no added box)", 0, Color.alpha(out.getPixel(4, 4)))

        // 2. Center MUST be colorless (R ≈ G ≈ B) AND genuinely translucent (~0.64 * 255 ≈ 163)
        val center = out.getPixel(80, 80)
        val a = Color.alpha(center)
        val r = Color.red(center)
        val g = Color.green(center)
        val b = Color.blue(center)
        assertTrue("Center alpha should be glassy translucent (got $a)", a in 145..185)
        assertTrue("Output must be colorless/achromatic (r=$r, g=$g, b=$b)", kotlin.math.abs(r - g) <= 2 && kotlin.math.abs(g - b) <= 2)

        // 3. Edge/invalid inputs never crash
        val safeNull = engine.applyPureTranslucentEffect(null, -10)
        assertEquals(24, safeNull.width)

        out.recycle()
        safeNull.recycle()
        src.recycle()
    }

    @Test
    fun `pure Nothing-style single screen renders and opens all apps sheet cleanly`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("apply_pack_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_all_apps_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `HomeLauncherActivity resolves CATEGORY_HOME and launches safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val homeIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addCategory(Intent.CATEGORY_DEFAULT)
            .setPackage(context.packageName)
        val matches = context.packageManager.queryIntentActivities(homeIntent, 0)
        assertTrue("HomeLauncherActivity must handle CATEGORY_HOME", matches.isNotEmpty())
        assertEquals(HomeLauncherActivity::class.java.name, matches.first().activityInfo.name)

        val scenario = androidx.test.core.app.ActivityScenario.launch(HomeLauncherActivity::class.java)
        scenario.use { s ->
            s.onActivity { activity ->
                assertNotNull(activity)
            }
        }
    }
}
