package dev.hoboware.boopbox

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith


private const val APP = "dev.hoboware.boopbox"

@RunWith(AndroidJUnit4::class)
class ExitTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val words = listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine")

    private fun touch(action: Int, downTime: Long, points: List<Pair<Float, Float>>): MotionEvent {
        val props = points.indices.map { i -> MotionEvent.PointerProperties().apply { id = i; toolType = MotionEvent.TOOL_TYPE_FINGER } }
        val coords = points.map { (x, y) -> MotionEvent.PointerCoords().apply { this.x = x; this.y = y; pressure = 1f; size = 0.1f } }
        return MotionEvent.obtain(
            downTime, SystemClock.uptimeMillis(), action, points.size,
            props.toTypedArray(), coords.toTypedArray(), 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0,
        )
    }

    private fun holdCorners(ms: Long) {
        val w = device.displayWidth.toFloat()
        val left = 30f to 30f
        val right = (w - 30f) to 30f
        val auto = instrumentation.uiAutomation
        val second = 1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT
        val down = SystemClock.uptimeMillis()
        auto.injectInputEvent(touch(MotionEvent.ACTION_DOWN, down, listOf(left)), true)
        auto.injectInputEvent(touch(MotionEvent.ACTION_POINTER_DOWN or second, down, listOf(left, right)), true)
        val end = SystemClock.uptimeMillis() + ms
        while (SystemClock.uptimeMillis() < end) {
            SystemClock.sleep(100)
            auto.injectInputEvent(touch(MotionEvent.ACTION_MOVE, down, listOf(left, right)), true)
        }
        auto.injectInputEvent(touch(MotionEvent.ACTION_POINTER_UP or second, down, listOf(left, right)), true)
        auto.injectInputEvent(touch(MotionEvent.ACTION_UP, down, listOf(left)), true)
    }

    private fun showBoard() {
        device.pressHome()
        device.wait(Until.hasObject(By.pkg(APP)), 8000)
        SystemClock.sleep(2000)
    }

    @Test
    fun shortHoldDoesNotOpen() {
        showBoard()
        holdCorners(1500)
        SystemClock.sleep(800)
        assertEquals(false, device.hasObject(By.text("Grown-ups")))
    }

    @Test
    fun openGateWithCode() {
        showBoard()
        unlockGate()
    }

    @Test
    fun playTimeMoonStillLetsGrownUpsChangeSettings() {
        val prefs = instrumentation.targetContext.getSharedPreferences("boopbox", android.content.Context.MODE_PRIVATE)
        val before = prefs.getInt("session_minutes", 0)
        prefs.edit().putInt("session_minutes", 1).commit()
        try {
            device.wakeUp()
            device.executeShellCommand("wm dismiss-keyguard")
            showBoard()
            device.executeShellCommand("am start -n $APP/.MainActivity")
            device.wait(Until.hasObject(By.pkg(APP)), 8000)
            val end = SystemClock.uptimeMillis() + 64_000
            while (SystemClock.uptimeMillis() < end) {
                device.wakeUp()
                SystemClock.sleep(5000)
            }
            device.wakeUp()
            SystemClock.sleep(1500)
            device.takeScreenshot(java.io.File(instrumentation.targetContext.getExternalFilesDir(null), "timer-moon.png"))
            unlockGate()
            device.waitForIdle()
            device.takeScreenshot(java.io.File(instrumentation.targetContext.getExternalFilesDir(null), "timer-gate.png"))
            assertNotNull("settings did not open", device.wait(Until.findObject(By.textContains("for grown-ups")), 12_000))
            device.takeScreenshot(java.io.File(instrumentation.targetContext.getExternalFilesDir(null), "timer-menu.png"))
            device.findObject(By.res("part_look")).click()
            device.wait(Until.findObject(By.res("look_clay")), 3000).click()
            SystemClock.sleep(600)
            val themeAfterTap = prefs.getString("look", "")
            device.findObject(By.res("look_felt")).click()
            SystemClock.sleep(400)
            assertEquals("clay", themeAfterTap)
            device.findObject(By.scrollable(true))?.scrollUntil(Direction.DOWN, Until.findObject(By.res("part_time")))
            SystemClock.sleep(600)
            device.findObject(By.res("part_time")).click()
            SystemClock.sleep(400)
            device.findObject(By.scrollable(true))?.scrollUntil(Direction.DOWN, Until.findObject(By.text("10 min")))
            SystemClock.sleep(600)
            device.takeScreenshot(java.io.File(instrumentation.targetContext.getExternalFilesDir(null), "timer-scrolled.png"))
            val timerRow = device.findObject(By.text("10 min"))
            assertNotNull("timer row missing", timerRow)
            device.findObjects(By.text("Off")).first { kotlin.math.abs(it.visibleCenter.y - timerRow.visibleCenter.y) < 40 }.click()
            SystemClock.sleep(800)
            device.takeScreenshot(java.io.File(instrumentation.targetContext.getExternalFilesDir(null), "timer-off.png"))
            val saved = prefs.getInt("session_minutes", -1)
            assertEquals(0, saved)
        } finally {
            prefs.edit().putInt("session_minutes", before).commit()
        }
    }

    private fun unlockGate() {
        holdCorners(3400)
        val prompt = device.wait(Until.findObject(By.textContains(", ")), 5000)
        assertNotNull("gate did not open", prompt)
        SystemClock.sleep(800)
        val below = prompt.visibleBounds.bottom
        prompt.text.split(", ").map { words.indexOf(it.trim()) }.forEach { d ->
            device.findObjects(By.text(d.toString())).first { it.visibleBounds.top > below }.click(120)
            SystemClock.sleep(400)
        }
        SystemClock.sleep(1000)
    }
}
