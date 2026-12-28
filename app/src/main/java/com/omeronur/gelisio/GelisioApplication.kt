package com.omeronur.gelisio

import android.app.Application
import android.content.Context
import com.omeronur.gelisio.ui.theme.Hue

class GelisioApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        runCatching { Hue.load(this) }
    }
}

/** Yakalanmamış hataları dosyaya yazar; bir sonraki açılışta kullanıcıya gösterilir. */
object CrashLog {
    private fun file(ctx: Context) = java.io.File(ctx.filesDir, "crash.txt")

    fun install(ctx: Context) {
        val app = ctx.applicationContext
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching { write(app, "Thread: ${t.name}", e) }
            prev?.uncaughtException(t, e)
        }
    }

    /** Uygulamayı kapatmayan ama kaydedilmesi gereken hatalar için. */
    fun note(ctx: Context, where: String, e: Throwable) = runCatching { write(ctx.applicationContext, "Yakalandı: $where", e) }

    private fun write(ctx: Context, head: String, e: Throwable) {
        val sw = java.io.StringWriter(); e.printStackTrace(java.io.PrintWriter(sw))
        val f = file(ctx)
        val old = if (f.exists() && f.length() < 40_000) f.readText() + "\n\n----\n\n" else ""
        f.writeText(old + "Gelisio ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · Android ${android.os.Build.VERSION.RELEASE} · ${android.os.Build.MODEL}\n" +
            "${java.time.LocalDateTime.now().withNano(0)} · $head\n\n$sw")
    }

    fun take(ctx: Context): String? = file(ctx).takeIf { it.exists() }?.let { f -> f.readText().also { f.delete() } }
}
