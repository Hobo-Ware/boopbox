package dev.hoboware.boopbox

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.hoboware.boopbox.kiosk.AdbReceiver
import dev.hoboware.boopbox.kiosk.Kiosk
import dev.hoboware.boopbox.play.Art
import dev.hoboware.boopbox.play.Buzz
import dev.hoboware.boopbox.play.LocalToys
import dev.hoboware.boopbox.play.PlayLog
import dev.hoboware.boopbox.play.Prefs
import dev.hoboware.boopbox.play.Sounds
import dev.hoboware.boopbox.play.Toys
import dev.hoboware.boopbox.ui.BoopboxApp
import dev.hoboware.boopbox.ui.Grownup
import java.io.File
import java.io.FileDescriptor
import java.io.PrintWriter

class MainActivity : ComponentActivity() {
    private lateinit var toys: Toys
    private val requestedBoard = androidx.compose.runtime.mutableStateOf<String?>(null)
    private val closeParentMenu = androidx.compose.runtime.mutableIntStateOf(0)

    private val blockedKeys = setOf(
        KeyEvent.KEYCODE_VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_VOLUME_MUTE,
        KeyEvent.KEYCODE_CAMERA,
        KeyEvent.KEYCODE_FOCUS,
        KeyEvent.KEYCODE_SEARCH,
        KeyEvent.KEYCODE_ASSIST,
        KeyEvent.KEYCODE_VOICE_ASSIST,
        KeyEvent.KEYCODE_MENU,
        KeyEvent.KEYCODE_CALL,
        KeyEvent.KEYCODE_ENDCALL,
        KeyEvent.KEYCODE_BACK,
        KeyEvent.KEYCODE_APP_SWITCH,
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
        KeyEvent.KEYCODE_HEADSETHOOK,
    )

    private val grownup = object : Grownup {
        override val isOwner get() = Kiosk.isOwner(this@MainActivity)
        override val isLocked get() = Kiosk.isLocked(this@MainActivity)
        override fun openAndroidSettings() {
            toys.hush()
            Kiosk.openAndroidSettings(this@MainActivity)
        }
        override fun giveBack() {
            toys.hush()
            Kiosk.giveBack(this@MainActivity)
            startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finish()
        }
        override fun setNight(dim: Boolean) = applyNight(dim)
        override fun sleepScreen() = Kiosk.lockScreenNow(this@MainActivity)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val prefs = Prefs(this)
        toys = Toys(Sounds(this, prefs), Buzz(this, prefs), prefs, PlayLog(File(filesDir, "plays.csv")))
        Art.load(this)
        Thread { toys.sounds.load() }.start()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })
        setContent {
            CompositionLocalProvider(LocalToys provides toys) { BoopboxApp(grownup, requestedBoard, closeParentMenu) }
        }
        handleAdb(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) closeParentMenu.intValue++
        handleAdb(intent)
    }

    private fun handleAdb(intent: Intent?) {
        intent?.getStringExtra("board")?.let { requestedBoard.value = it }
        when (intent?.action) {
            AdbReceiver.ACTION_PAUSE -> Kiosk.pause(this)
            AdbReceiver.ACTION_GIVE_BACK -> finish()
        }
    }

    override fun onResume() {
        super.onResume()
        Kiosk.enter(this)
        hideBars()
        toys.sounds.applyCeiling(toys.prefs.volume)
    }

    override fun onPause() {
        toys.hush()
        super.onPause()
    }

    override fun onStop() {
        toys.plays.close()
        closeParentMenu.intValue++
        Kiosk.pausedForGrownUp = false
        super.onStop()
    }

    override fun onDestroy() {
        toys.sounds.release()
        super.onDestroy()
    }

    override fun dump(prefix: String, fd: FileDescriptor?, writer: PrintWriter, args: Array<out String>?) {
        if (args?.contains("plays") == true) writer.print(toys.plays.text()) else super.dump(prefix, fd, writer, args)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideBars()
    }

    @android.annotation.SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode in blockedKeys) return true
        return super.dispatchKeyEvent(event)
    }

    private fun hideBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private var night = false

    private fun applyNight(dim: Boolean) {
        if (dim == night) return
        night = dim
        window.attributes = window.attributes.apply {
            screenBrightness = if (dim) 0.02f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        if (dim) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
