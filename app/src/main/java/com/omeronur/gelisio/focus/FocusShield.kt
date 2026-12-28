package com.omeronur.gelisio.focus

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.omeronur.gelisio.MainActivity
import com.omeronur.gelisio.R

/**
 * Odak kalkanı: derin seans boyunca
 *  - telefonu Rahatsız Etmeyin (öncelikli) moduna alır, seans bitince eski hâline döndürür,
 *  - dikkat dağıtan bir uygulama açılırsa hemen uyarır ("Odaktasın, kalan 34 dk").
 * Kalan süre sabit bildirimde görünür.
 */
class FocusShield : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var end = 0L
    private var title = ""
    private var lastWarnAt = 0L
    private var lastWarnPkg: String? = null

    private val tick = object : Runnable {
        override fun run() = try { runTick() } catch (e: Throwable) { com.omeronur.gelisio.CrashLog.note(this@FocusShield, "odak kalkanı tik", e); handler.postDelayed(this, 4_000); Unit }

        private fun runTick() {
            val now = System.currentTimeMillis()
            if (now >= end) { stopSelf(); return }
            ScreenTime.recentDistraction(this@FocusShield, 6_000)?.let { pkg ->
                if (pkg != lastWarnPkg || now - lastWarnAt > 60_000) {
                    warn(pkg, ((end - now) / 60_000).toInt() + 1)
                    lastWarnPkg = pkg; lastWarnAt = now
                }
            }
            if ((now / 1000) % 60 < 4) updateOngoing()
            handler.postDelayed(this, 4_000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        end = intent?.getLongExtra("end", 0L) ?: 0L
        title = intent?.getStringExtra("title").orEmpty().ifBlank { "Derin seans" }
        if (end <= System.currentTimeMillis()) { stopSelf(); return START_NOT_STICKY }
        try {
            channels(this)
            val n = ongoing()
            if (Build.VERSION.SDK_INT >= 34) startForeground(ONGOING_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else startForeground(ONGOING_ID, n)
        } catch (e: Throwable) {
            // Sistem arka planda yeniden başlatırsa ön plan izni verilmeyebilir: çökmek yerine dur.
            com.omeronur.gelisio.CrashLog.note(this, "odak kalkanı", e)
            stopSelf(); return START_NOT_STICKY
        }
        dnd(this, true)
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_REDELIVER_INTENT
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        dnd(this, false)
        super.onDestroy()
    }

    private fun ongoing() = NotificationCompat.Builder(this, CH_SHIELD)
        .setSmallIcon(R.drawable.ic_stat_gelisio)
        .setContentTitle("Odak kalkanı · $title")
        .setContentText("Kalan ${((end - System.currentTimeMillis()) / 60_000) + 1} dk · bildirimler sessiz")
        .setOngoing(true)
        .setSilent(true)
        .setContentIntent(open(this))
        .build()

    private fun updateOngoing() =
        getSystemService(NotificationManager::class.java).notify(ONGOING_ID, ongoing())

    private fun warn(pkg: String, left: Int) {
        val n = NotificationCompat.Builder(this, CH_WARN)
            .setSmallIcon(R.drawable.ic_stat_gelisio)
            .setContentTitle("Odaktasın · kalan $left dk")
            .setContentText("${ScreenTime.label(this, pkg)} bekleyebilir. Seansa dön.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(open(this))
            .setAutoCancel(true)
            .setTimeoutAfter(15_000)
            .build()
        getSystemService(NotificationManager::class.java).notify(WARN_ID, n)
    }

    companion object {
        private const val CH_SHIELD = "focus_shield"
        private const val CH_WARN = "focus_warn"
        private const val ONGOING_ID = 7301
        private const val WARN_ID = 7302
        private const val PREFS = "gelisio_focus"

        fun start(ctx: Context, end: Long, title: String) {
            val i = Intent(ctx, FocusShield::class.java).putExtra("end", end).putExtra("title", title)
            runCatching {
                if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i)
            }
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, FocusShield::class.java))
            dnd(ctx, false)
        }

        fun dndGranted(ctx: Context) = ctx.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted

        fun dndSettingsIntent() = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        /** Seans başında eski filtreyi saklar ve öncelikli moda geçer; sonunda geri yükler. */
        private fun dnd(ctx: Context, on: Boolean) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            if (!nm.isNotificationPolicyAccessGranted) return
            val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            runCatching {
                if (on) {
                    if (!sp.contains("prev")) sp.edit().putInt("prev", nm.currentInterruptionFilter).apply()
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                } else if (sp.contains("prev")) {
                    nm.setInterruptionFilter(sp.getInt("prev", NotificationManager.INTERRUPTION_FILTER_ALL))
                    sp.edit().remove("prev").apply()
                }
            }
        }

        private fun channels(ctx: Context) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CH_SHIELD) == null)
                nm.createNotificationChannel(NotificationChannel(CH_SHIELD, "Odak kalkanı", NotificationManager.IMPORTANCE_LOW))
            if (nm.getNotificationChannel(CH_WARN) == null)
                nm.createNotificationChannel(NotificationChannel(CH_WARN, "Odak uyarısı", NotificationManager.IMPORTANCE_HIGH).apply {
                    // Rahatsız Etmeyin açıkken de görünsün
                    setBypassDnd(true)
                })
        }

        private fun open(ctx: Context) = PendingIntent.getActivity(
            ctx, 7300, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
