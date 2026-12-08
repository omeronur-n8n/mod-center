package com.omeronur.gelisio.steps

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

/**
 * Adım sayar: telefonun donanım adım sensörü (TYPE_STEP_COUNTER).
 * Sensör açılıştan beri toplam adım verir; günlük adım = gün içindeki okumaların farklarının toplamı.
 * Okuma: uygulama açılınca, her bildirim alarmında, gece 00:02'de ve widget'taki Yenile ile.
 * Günlük sonuç bodyDays/{tarih}.steps alanına yazılır; hedefe ulaşınca adım standardı işaretlenir.
 */
object Steps {
    private const val PREFS = "gelisio_steps"
    val today = MutableStateFlow(0)

    fun available(ctx: Context): Boolean =
        ctx.getSystemService(SensorManager::class.java)?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null

    fun permitted(ctx: Context): Boolean = Build.VERSION.SDK_INT < 29 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

    fun cached(ctx: Context): Int {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return if (sp.getString("date", "") == LocalDate.now().toString()) sp.getInt("steps", 0) else 0
    }

    fun goal(ctx: Context): Int = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("goal", 6000)

    fun setGoal(ctx: Context, g: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("goal", g).apply()
    }

    /** Sensörden tek okuma yapar; 4 sn içinde değer gelmezse önbellekteki değerle döner. */
    fun read(ctx: Context, cb: (Int) -> Unit = {}) {
        val sm = ctx.getSystemService(SensorManager::class.java)
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (sensor == null || !permitted(ctx)) {
            today.value = cached(ctx)
            return cb(today.value)
        }
        val main = Handler(Looper.getMainLooper())
        var done = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                if (done) return
                done = true
                sm.unregisterListener(this)
                cb(apply(ctx, e.values[0].toLong()))
            }

            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL, main)
        main.postDelayed({
            if (!done) {
                done = true
                sm.unregisterListener(listener)
                today.value = cached(ctx)
                cb(today.value)
            }
        }, 4000)
    }

    private fun apply(ctx: Context, raw: Long): Int {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val d = LocalDate.now().toString()
        val last = sp.getLong("lastRaw", -1L)
        val sameDay = sp.getString("date", "") == d
        var steps = if (sameDay) sp.getInt("steps", 0) else 0
        if (last >= 0) {
            val delta = if (raw >= last) raw - last else raw // yeniden başlatmada sayaç sıfırlanır
            // Gün değiştiyse aradaki fark gece yarısına yayılır; büyük farkı yeni güne yazma.
            if (sameDay || delta < 1500) steps += delta.toInt()
        }
        sp.edit().putString("date", d).putLong("lastRaw", raw).putInt("steps", steps).apply()
        today.value = steps
        sync(ctx, d, steps)
        return steps
    }

    private fun sync(ctx: Context, date: String, steps: Int) {
        val uid = if (FirebaseApp.getApps(ctx).isNotEmpty()) runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() else null
        uid ?: return
        val user = FirebaseFirestore.getInstance().collection("users").document(uid)
        user.collection("bodyDays").document(date).set(mapOf("steps" to steps), SetOptions.merge())
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (steps >= goal(ctx) && sp.getString("goalMarked", "") != date) {
            sp.edit().putString("goalMarked", date).apply()
            user.collection("standardLogs").document("seed_b_steps_$date")
                .set(mapOf("standardId" to "seed_b_steps", "date" to date, "kept" to true, "at" to FieldValue.serverTimestamp()))
        }
    }
}
