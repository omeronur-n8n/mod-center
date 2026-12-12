package com.omeronur.gelisio.integr

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.omeronur.gelisio.MainActivity
import com.omeronur.gelisio.R
import org.json.JSONArray
import org.json.JSONObject

/**
 * Konuma göre hatırlatıcılar: "Eve gelince" / "Evden çıkınca" (200 m çit).
 * Konum yalnızca telefonda kalır; ev konumu "Şu an evdeyim" ile bir kez kaydedilir.
 */
object Places {
    data class Reminder(val id: String, val text: String, val onEnter: Boolean)

    private fun sp(ctx: Context) = ctx.getSharedPreferences("gelisio_places", Context.MODE_PRIVATE)

    fun home(ctx: Context): Pair<Double, Double>? {
        val s = sp(ctx)
        if (!s.contains("lat")) return null
        return s.getFloat("lat", 0f).toDouble() to s.getFloat("lon", 0f).toDouble()
    }

    fun reminders(ctx: Context): List<Reminder> = runCatching {
        val a = JSONArray(sp(ctx).getString("list", "[]"))
        (0 until a.length()).map { a.getJSONObject(it).let { o -> Reminder(o.getString("id"), o.getString("text"), o.getBoolean("enter")) } }
    }.getOrDefault(emptyList())

    fun saveReminders(ctx: Context, list: List<Reminder>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("id", it.id).put("text", it.text).put("enter", it.onEnter)) }
        sp(ctx).edit().putString("list", a.toString()).apply()
        register(ctx)
    }

    fun fineGranted(ctx: Context) = ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    fun backgroundGranted(ctx: Context) = Build.VERSION.SDK_INT < 29 ||
        ctx.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun setHereAsHome(ctx: Context, done: (Boolean) -> Unit) {
        if (!fineGranted(ctx)) return done(false)
        LocationServices.getFusedLocationProviderClient(ctx).getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc == null) return@addOnSuccessListener done(false)
                sp(ctx).edit().putFloat("lat", loc.latitude.toFloat()).putFloat("lon", loc.longitude.toFloat()).apply()
                register(ctx); done(true)
            }
            .addOnFailureListener { done(false) }
    }

    private fun pending(ctx: Context) = PendingIntent.getBroadcast(
        ctx, 9100, Intent(ctx, PlaceReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
    )

    /** Ev çitini (yeniden) kurar; hatırlatıcı yoksa kaldırır. */
    @SuppressLint("MissingPermission")
    fun register(ctx: Context) {
        val client = LocationServices.getGeofencingClient(ctx)
        client.removeGeofences(pending(ctx))
        val h = home(ctx) ?: return
        if (reminders(ctx).isEmpty() || !fineGranted(ctx) || !backgroundGranted(ctx)) return
        val fence = Geofence.Builder()
            .setRequestId("home")
            .setCircularRegion(h.first, h.second, 200f)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
            .setLoiteringDelay(60_000)
            .build()
        val req = GeofencingRequest.Builder().setInitialTrigger(0).addGeofence(fence).build()
        runCatching { client.addGeofences(req, pending(ctx)) }
    }

    fun notify(ctx: Context, enter: Boolean) {
        val list = reminders(ctx).filter { it.onEnter == enter }
        if (list.isEmpty()) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel("places") == null)
            nm.createNotificationChannel(NotificationChannel("places", "Konum hatırlatıcıları", NotificationManager.IMPORTANCE_HIGH))
        val n = NotificationCompat.Builder(ctx, "places")
            .setSmallIcon(R.drawable.ic_stat_gelisio)
            .setContentTitle(if (enter) "Eve geldin" else "Evden çıktın")
            .setContentText(list.joinToString(" · ") { it.text })
            .setStyle(NotificationCompat.BigTextStyle().bigText(list.joinToString("\n") { "• ${it.text}" }))
            .setContentIntent(PendingIntent.getActivity(ctx, 9101, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(if (enter) 9102 else 9103, n) }
    }
}

class PlaceReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            Places.register(ctx); return
        }
        val ev = GeofencingEvent.fromIntent(intent) ?: return
        if (ev.hasError()) return
        when (ev.geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> Places.notify(ctx, true)
            Geofence.GEOFENCE_TRANSITION_EXIT -> Places.notify(ctx, false)
        }
    }
}
