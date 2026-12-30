package app.slotku

import android.app.*
import android.content.Intent

class KeepService : Service() {
    override fun onBind(i: Intent?) = null
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("keep", "SlotKu", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, "keep")
            .setSmallIcon(android.R.drawable.ic_popup_sync).setContentTitle("SlotKu aktif").build())
        return START_NOT_STICKY
    }
}
