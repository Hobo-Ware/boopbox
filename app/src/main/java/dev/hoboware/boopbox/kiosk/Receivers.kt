package dev.hoboware.boopbox.kiosk

import android.app.admin.DeviceAdminReceiver
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.hoboware.boopbox.MainActivity

class AdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        Kiosk.applyPolicies(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    private val actions = setOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_LOCKED_BOOT_COMPLETED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
    )

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in actions) Kiosk.applyPolicies(context)
    }
}

class AdbReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_PAUSE -> Kiosk.pause(context)
            ACTION_GIVE_BACK -> {
                Kiosk.giveBack(context)
                context.startActivity(
                    Intent(context, MainActivity::class.java)
                        .setAction(ACTION_GIVE_BACK)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    companion object {
        const val ACTION_PAUSE = "dev.hoboware.boopbox.PAUSE"
        const val ACTION_GIVE_BACK = "dev.hoboware.boopbox.GIVE_BACK"
    }
}
