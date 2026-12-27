package com.zihadrizkyef.cucibaju

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.zihadrizkyef.cucibaju.Store.endAt
import com.zihadrizkyef.cucibaju.Store.index
import com.zihadrizkyef.cucibaju.Store.ringing
import com.zihadrizkyef.cucibaju.Store.runPlan
import com.zihadrizkyef.cucibaju.Store.silenced
import com.zihadrizkyef.cucibaju.Store.sound

/**
 * Mesin proses cuci. Semua alarm memakai setAlarmClock: tetap bunyi tepat waktu
 * walau app di-minimize, layar mati, atau HP dalam Doze.
 */
object Engine {
    const val ACTION_FIRE = "com.zihadrizkyef.cucibaju.FIRE"
    const val ACTION_NEXT = "com.zihadrizkyef.cucibaju.NEXT"
    const val ACTION_STOP = "com.zihadrizkyef.cucibaju.STOP"

    const val ACTION_SILENCE = "com.zihadrizkyef.cucibaju.SILENCE"

    private const val CH_ALARM = "alarm"
    private const val CH_RUN = "run"
    private const val NOTIF_ID = 1
    private const val NAG_MS = 60_000L

    fun start(c: Context, from: Int = 0) {
        c.runPlan = Store.plan(c)
        startStep(c, from)
    }

    private fun startStep(c: Context, i: Int) {
        val plan = c.runPlan
        if (i >= plan.size) return finish(c)
        c.index = i
        c.ringing = false
        c.silenced = false
        c.endAt = System.currentTimeMillis() + plan[i].minutes * 60_000L
        schedule(c, c.endAt)
        showRunning(c)
    }

    /** Timer habis, atau pengingat ulang selagi belum dikonfirmasi. */
    fun onFire(c: Context) {
        val i = c.index
        if (i < 0 || c.silenced) return
        if (!c.ringing && System.currentTimeMillis() < c.endAt - 1000) return // alarm basi
        c.ringing = true
        schedule(c, System.currentTimeMillis() + NAG_MS)
        showRinging(c)
    }

    /** Matikan bunyi tanpa pindah langkah; tombol Lanjut tetap ada di notifikasi senyap. */
    fun silence(c: Context) {
        if (c.index < 0 || !c.ringing) return
        c.silenced = true
        cancelAlarm(c)
        showWaiting(c)
    }

    fun next(c: Context) {
        val i = c.index
        if (i < 0) return
        startStep(c, i + 1)
    }

    /** Kalibrasi cepat: ±1 menit untuk timer yang sedang jalan; rencana tersimpan tidak berubah. */
    fun adjust(c: Context, delta: Int) {
        val i = c.index
        if (i < 0 || (c.ringing && delta < 0)) return
        val plan = c.runPlan.toMutableList()
        val step = plan.getOrNull(i) ?: return
        plan[i] = step.copy(minutes = (step.minutes + delta).coerceAtLeast(1))
        c.runPlan = plan
        val now = System.currentTimeMillis()
        // Saat alarm sudah bunyi, +1 berarti hitung mundur lagi 1 menit dari sekarang.
        c.endAt = if (c.ringing) now + 60_000L else (c.endAt + delta * 60_000L).coerceAtLeast(now)
        c.ringing = false
        c.silenced = false
        notifier(c).cancel(NOTIF_ID) // hentikan bunyi kalau sedang alarm
        if (c.endAt <= now) onFire(c)
        else {
            schedule(c, c.endAt)
            showRunning(c)
        }
    }

    fun stop(c: Context) {
        c.index = -1
        c.ringing = false
        cancelAlarm(c)
        notifier(c).cancel(NOTIF_ID)
    }

    /** Dipanggil setelah reboot: alarm hilang, jadi jadwalkan ulang dari status tersimpan. */
    fun restore(c: Context) {
        if (c.index < 0) return
        if (c.ringing && c.silenced) showWaiting(c)
        else if (c.ringing || c.endAt <= System.currentTimeMillis()) onFire(c)
        else {
            schedule(c, c.endAt)
            showRunning(c)
        }
    }

    private fun finish(c: Context) {
        c.index = -1
        c.ringing = false
        cancelAlarm(c)
        ensureChannels(c)
        val n = NotificationCompat.Builder(c, alarmChannel(c))
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Selesai 🎉")
            .setContentText("Waktunya jemur")
            .setContentIntent(openApp(c))
            .setAutoCancel(true)
            .build()
        notifier(c).notify(NOTIF_ID, n)
    }

    private fun showRunning(c: Context) {
        ensureChannels(c)
        val plan = c.runPlan
        val i = c.index
        val n = NotificationCompat.Builder(c, CH_RUN)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("${i + 1}/${plan.size}  ${plan[i].title}")
            .setWhen(c.endAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openApp(c))
            .addAction(0, "Berhenti", broadcast(c, ACTION_STOP, 2))
            .build()
        notifier(c).notify(NOTIF_ID, n)
    }

    private fun showRinging(c: Context) {
        ensureChannels(c)
        val plan = c.runPlan
        val i = c.index
        val nextStep = plan.getOrNull(i + 1)
        val text = if (nextStep != null) "Lanjut: ${nextStep.title}"
        else "Langkah terakhir"
        val open = openApp(c)
        val n = NotificationCompat.Builder(c, alarmChannel(c))
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Selesai: ${plan[i].title}")
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setContentIntent(open)
            .setFullScreenIntent(open, true)
            .addAction(0, "Matikan", broadcast(c, ACTION_SILENCE, 3))
            .addAction(0, if (nextStep != null) "Lanjut" else "Selesai", broadcast(c, ACTION_NEXT, 1))
            .build()
        n.flags = n.flags or Notification.FLAG_INSISTENT // suara berulang sampai dikonfirmasi
        notifier(c).notify(NOTIF_ID, n)
    }

    private fun showWaiting(c: Context) {
        ensureChannels(c)
        val plan = c.runPlan
        val i = c.index
        val nextStep = plan.getOrNull(i + 1)
        val n = NotificationCompat.Builder(c, CH_RUN)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Selesai: ${plan[i].title}")
            .setContentText(if (nextStep != null) "Lanjut: ${nextStep.title}" else "Langkah terakhir")
            .setOngoing(true)
            .setContentIntent(openApp(c))
            .addAction(0, if (nextStep != null) "Lanjut" else "Selesai", broadcast(c, ACTION_NEXT, 1))
            .build()
        notifier(c).cancel(NOTIF_ID) // hentikan dulu bunyi notifikasi alarm
        notifier(c).notify(NOTIF_ID, n)
    }

    /** Suara channel tidak bisa diubah setelah dibuat, jadi tiap nada punya channel sendiri. */
    private fun alarmChannel(c: Context) = c.sound?.let { "$CH_ALARM:$it" } ?: CH_ALARM

    fun soundUri(c: Context): Uri = c.sound?.let(Uri::parse) ?: Settings.System.DEFAULT_ALARM_ALERT_URI

    private fun ensureChannels(c: Context) {
        val nm = notifier(c)
        val id = alarmChannel(c)
        // Buang channel nada lama supaya tidak menumpuk di pengaturan HP.
        nm.notificationChannels
            .filter { it.id != id && (it.id == CH_ALARM || it.id.startsWith("$CH_ALARM:")) }
            .forEach { nm.deleteNotificationChannel(it.id) }
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        nm.createNotificationChannel(
            NotificationChannel(id, "Alarm langkah cuci", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(soundUri(c), attrs)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 400, 600)
                setBypassDnd(true)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_RUN, "Timer berjalan", NotificationManager.IMPORTANCE_LOW)
        )
    }

    private fun schedule(c: Context, at: Long) {
        val am = c.getSystemService(AlarmManager::class.java)
        am.setAlarmClock(AlarmManager.AlarmClockInfo(at, openApp(c)), broadcast(c, ACTION_FIRE, 0))
    }

    private fun cancelAlarm(c: Context) {
        c.getSystemService(AlarmManager::class.java).cancel(broadcast(c, ACTION_FIRE, 0))
    }

    private fun notifier(c: Context) = c.getSystemService(NotificationManager::class.java)

    private fun openApp(c: Context): PendingIntent = PendingIntent.getActivity(
        c, 10, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun broadcast(c: Context, action: String, code: Int): PendingIntent = PendingIntent.getBroadcast(
        c, code, Intent(c, CuciReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
