package dev.hoboware.boopbox

import android.app.ActivityManager
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExitTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val words = listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine")

    private fun lockState() =
        instrumentation.targetContext.getSystemService(ActivityManager::class.java).lockTaskModeState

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
        val down = SystemClock.uptimeMillis()
        auto.injectInputEvent(touch(MotionEvent.ACTION_DOWN, down, listOf(left)), true)
        auto.injectInputEvent(touch(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), down, listOf(left, right)), true)
        val end = SystemClock.uptimeMillis() + ms
        while (SystemClock.uptimeMillis() < end) {
            SystemClock.sleep(100)
            auto.injectInputEvent(touch(MotionEvent.ACTION_MOVE, down, listOf(left, right)), true)
        }
        auto.injectInputEvent(touch(MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), down, listOf(left, right)), true)
        auto.injectInputEvent(touch(MotionEvent.ACTION_UP, down, listOf(left)), true)
    }

    private fun openParentMenu() {
        device.pressHome()
        device.wait(Until.hasObject(By.pkg("dev.hoboware.boopbox")), 5000)
        SystemClock.sleep(2000)
        holdCorners(3400)
        val prompt = device.wait(Until.findObject(By.textContains(", ")), 4000)
        assertNotNull("gate did not open", prompt)
        val digits = prompt.text.split(", ").map { words.indexOf(it.trim()) }
        android.util.Log.i("ExitTest", "prompt=${prompt.text} digits=$digits")
        SystemClock.sleep(800)
        device.findObject(By.text("Grown-ups")).click()
        SystemClock.sleep(300)
        val shots = instrumentation.targetContext.getExternalFilesDir(null)
        device.takeScreenshot(java.io.File(shots, "gate.png"))
        val below = prompt.visibleBounds.bottom
        digits.forEach { d ->
            val keys = device.findObjects(By.text(d.toString()))
            android.util.Log.i("ExitTest", "matches for $d: ${keys.map { it.visibleBounds }}")
            keys.first { it.visibleBounds.top > below }.click(120)
            SystemClock.sleep(350)
        }
        SystemClock.sleep(500)
        device.takeScreenshot(java.io.File(shots, "after-code.png"))
        assertNotNull("settings did not open", device.wait(Until.findObject(By.text("boopbox for grown-ups")), 4000))
        device.waitForIdle()
    }

    private fun scrollTo(text: String): androidx.test.uiautomator.UiObject2 {
        repeat(8) {
            device.findObject(By.text(text))?.let { found ->
                if (found.visibleBounds.bottom < device.displayHeight * 0.9) return found
            }
            device.swipe(device.displayWidth / 2, (device.displayHeight * 0.75).toInt(), device.displayWidth / 2, (device.displayHeight * 0.35).toInt(), 120)
            SystemClock.sleep(1200)
        }
        return device.findObject(By.text(text)) ?: error("$text not found")
    }

    @Test
    fun shortHoldDoesNotOpen() {
        device.pressHome()
        device.wait(Until.hasObject(By.pkg("dev.hoboware.boopbox")), 5000)
        holdCorners(1500)
        SystemClock.sleep(600)
        assertEquals(false, device.hasObject(By.text("Grown-ups")))
    }

    @Test
    fun openAndroidSettingsExit() {
        openParentMenu()
        scrollTo("Open Android settings").click(120)
        SystemClock.sleep(2500)
        assertEquals(ActivityManager.LOCK_TASK_MODE_NONE, lockState())
        assertEquals(false, device.currentPackageName == "dev.hoboware.boopbox")
    }

    @Test
    fun giveThePhoneBack() {
        openParentMenu()
        val button = scrollTo("Give the phone back")
        val spotBefore = button.visibleCenter
        android.util.Log.i("ExitTest", "give back bounds=${button.visibleBounds}")
        button.click(120)
        SystemClock.sleep(600)
        device.takeScreenshot(java.io.File(instrumentation.targetContext.getExternalFilesDir(null), "giveback.png"))
        val spot = spotBefore
        device.swipe(spot.x, spot.y, spot.x, spot.y, 12)
        SystemClock.sleep(2500)
        assertEquals(ActivityManager.LOCK_TASK_MODE_NONE, lockState())
        val dpm = instrumentation.targetContext.getSystemService(android.app.admin.DevicePolicyManager::class.java)
        assertEquals(false, dpm.isDeviceOwnerApp("dev.hoboware.boopbox"))
    }
}
