package com.omeronur.gelisio.focus

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings
import java.time.LocalDate
import java.time.ZoneId

/**
 * Ekran süresi (Android kullanım istatistikleri). "Dikkat dağıtan" uygulamalar Android'in kendi
 * kategorisinden (sosyal, video, oyun) ve bilinen paket listesinden belirlenir.
 */
object ScreenTime {
    private val known = setOf(
        "com.instagram.android", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.twitter.android",
        "com.facebook.katana", "com.reddit.frontpage", "com.google.android.youtube", "com.snapchat.android",
        "com.pinterest", "tv.twitch.android.app", "com.netflix.mediaclient", "com.linkedin.android",
        "org.telegram.messenger", "com.discord", "com.tumblr", "com.facebook.lite", "com.kick.mobile",
    )

    fun granted(ctx: Context): Boolean {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION")
        return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName) == AppOpsManager.MODE_ALLOWED
    }

    fun settingsIntent() = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private val cache = mutableMapOf<String, Boolean>()

    fun isDistracting(ctx: Context, pkg: String): Boolean = cache.getOrPut(pkg) {
        if (pkg in known) return@getOrPut true
        val info = runCatching { ctx.packageManager.getApplicationInfo(pkg, 0) }.getOrNull() ?: return@getOrPut false
        info.category == ApplicationInfo.CATEGORY_SOCIAL || info.category == ApplicationInfo.CATEGORY_VIDEO ||
            info.category == ApplicationInfo.CATEGORY_GAME
    }

    fun label(ctx: Context, pkg: String): String = runCatching {
        val pm = ctx.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)

    data class Day(val totalMin: Int, val distractMin: Int, val top: List<Pair<String, Int>>, val pickups: Int)

    /**
     * Bugünün ön plan süreleri, olaylardan hesaplanır (günlük özetler gece yarısını yanlış böler).
     * Kendi uygulaması ve başlatıcı sayılmaz.
     */
    fun today(ctx: Context, date: LocalDate = LocalDate.now()): Day? {
        if (!granted(ctx)) return null
        val usm = ctx.getSystemService(UsageStatsManager::class.java)
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = minOf(System.currentTimeMillis(), date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
        val events = usm.queryEvents(start, end)
        val launcher = launcherPackages(ctx)
        val totals = mutableMapOf<String, Long>()
        var curPkg: String? = null
        var curStart = 0L
        var pickups = 0
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (curPkg != null && curPkg != e.packageName) totals[curPkg!!] = (totals[curPkg!!] ?: 0) + (e.timeStamp - curStart)
                    if (curPkg != e.packageName) { curPkg = e.packageName; curStart = e.timeStamp }
                }
                UsageEvents.Event.ACTIVITY_PAUSED -> if (curPkg == e.packageName) {
                    totals[e.packageName] = (totals[e.packageName] ?: 0) + (e.timeStamp - curStart)
                    curPkg = null
                }
                UsageEvents.Event.KEYGUARD_HIDDEN -> pickups++
            }
        }
        curPkg?.let { totals[it] = (totals[it] ?: 0) + (end - curStart) }
        val apps = totals.filterKeys { it != ctx.packageName && it !in launcher }.mapValues { (it.value / 60_000).toInt() }.filterValues { it > 0 }
        val distract = apps.filterKeys { isDistracting(ctx, it) }
        return Day(
            apps.values.sum(), distract.values.sum(),
            distract.entries.sortedByDescending { it.value }.take(3).map { label(ctx, it.key) to it.value },
            pickups,
        )
    }

    private fun launcherPackages(ctx: Context): Set<String> {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return ctx.packageManager.queryIntentActivities(i, PackageManager.MATCH_DEFAULT_ONLY).map { it.activityInfo.packageName }.toSet()
    }

    /** Son [windowMs] içinde öne gelen dikkat dağıtan uygulama (odak kalkanı için). */
    fun recentDistraction(ctx: Context, windowMs: Long): String? {
        if (!granted(ctx)) return null
        val usm = ctx.getSystemService(UsageStatsManager::class.java)
        val now = System.currentTimeMillis()
        val events = usm.queryEvents(now - windowMs, now)
        val e = UsageEvents.Event()
        var last: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            if (e.eventType == UsageEvents.Event.ACTIVITY_RESUMED) last = e.packageName
        }
        return last?.takeIf { it != ctx.packageName && isDistracting(ctx, it) }
    }
}
