package dev.hoboware.boopbox.kiosk

import android.app.admin.DeviceAdminReceiver
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.hoboware.boopbox.MainActivity

class AdminReceiver : DeviceAdminReceiver()

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Kiosk.applyPolicies(context)
    }
}

class AdbReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_PAUSE -> context.startActivity(
                Intent(context, MainActivity::class.java)
                    .setAction(ACTION_PAUSE)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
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
