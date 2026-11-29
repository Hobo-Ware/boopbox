package dev.hoboware.boopbox.kiosk

import android.app.Activity
import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.UserManager
import android.provider.Settings
import android.util.Log

object Kiosk {
    private const val TAG = "boopbox"

    val restrictions = listOf(
        UserManager.DISALLOW_OUTGOING_CALLS,
        UserManager.DISALLOW_SMS,
        UserManager.DISALLOW_ADD_USER,
        UserManager.DISALLOW_SAFE_BOOT,
        UserManager.DISALLOW_CREATE_WINDOWS,
        UserManager.DISALLOW_SYSTEM_ERROR_DIALOGS,
        UserManager.DISALLOW_MOUNT_PHYSICAL_MEDIA,
    )

    @Volatile
    var pausedForGrownUp = false

    fun admin(context: Context) = ComponentName(context, AdminReceiver::class.java)

    private fun dpm(context: Context) = context.getSystemService(DevicePolicyManager::class.java)

    fun isOwner(context: Context) = dpm(context).isDeviceOwnerApp(context.packageName)

    fun isLocked(context: Context) =
        context.getSystemService(ActivityManager::class.java).lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE

    fun applyPolicies(context: Context) {
        if (!isOwner(context)) return
        val dpm = dpm(context)
        val admin = admin(context)
        context.packageManager.setComponentEnabledSetting(
            ComponentName(context, "${context.packageName}.Home"),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        dpm.setLockTaskPackages(admin, arrayOf(context.packageName))
        dpm.setLockTaskFeatures(admin, DevicePolicyManager.LOCK_TASK_FEATURE_NONE)
        val home = IntentFilter(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addCategory(Intent.CATEGORY_DEFAULT)
        }
        dpm.addPersistentPreferredActivity(admin, home, ComponentName(context, "${context.packageName}.Home"))
        if (!dpm.setKeyguardDisabled(admin, true)) Log.w(TAG, "keyguard could not be disabled")
        dpm.setStatusBarDisabled(admin, true)
        restrictions.forEach { dpm.addUserRestriction(admin, it) }
    }

    fun enter(activity: Activity) {
        if (pausedForGrownUp) return
        applyPolicies(activity)
        if (dpm(activity).isLockTaskPermitted(activity.packageName) && !isLocked(activity)) {
            runCatching { activity.startLockTask() }.onFailure { Log.w(TAG, "startLockTask failed", it) }
        }
    }

    fun pause(context: Context) {
        pausedForGrownUp = true
        if (context is Activity && isLocked(context)) runCatching { context.stopLockTask() }
        if (isOwner(context)) {
            dpm(context).setLockTaskPackages(admin(context), emptyArray())
            dpm(context).setStatusBarDisabled(admin(context), false)
        }
    }

    fun openAndroidSettings(activity: Activity) {
        pause(activity)
        activity.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun giveBack(context: Context) {
        val dpm = dpm(context)
        val admin = admin(context)
        if (context is Activity && isLocked(context)) runCatching { context.stopLockTask() }
        if (isOwner(context)) {
            restrictions.forEach { dpm.clearUserRestriction(admin, it) }
            dpm.clearPackagePersistentPreferredActivities(admin, context.packageName)
            dpm.setStatusBarDisabled(admin, false)
            dpm.setKeyguardDisabled(admin, false)
            dpm.setLockTaskPackages(admin, emptyArray())
            dpm.clearDeviceOwnerApp(context.packageName)
        }
        context.packageManager.setComponentEnabledSetting(
            ComponentName(context, "${context.packageName}.Home"),
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
        pausedForGrownUp = true
    }

    fun lockScreenNow(context: Context) {
        if (isOwner(context)) runCatching { dpm(context).lockNow() }
    }
}
