package com.omeronur.gelisio

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.omeronur.gelisio.notify.Notifier
import com.omeronur.gelisio.ui.GelisioApp
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Screen
import com.omeronur.gelisio.ui.Tab

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        runCatching { Notifier.ensureChannels(this) }.onFailure { CrashLog.note(this, "kanallar", it) }
        runCatching { com.omeronur.gelisio.data.Catalog.load(applicationContext) }.onFailure { CrashLog.note(this, "katalog", it) }
        runCatching { Notifier.reschedule(applicationContext) }.onFailure { CrashLog.note(this, "alarmlar", it) }
        route(intent)
        setContent { GelisioApp() }
    }

    override fun onResume() {
        super.onResume()
        runCatching { com.omeronur.gelisio.steps.Steps.read(applicationContext) { runCatching { Notifier.refreshSurfaces(applicationContext) } } }
            .onFailure { CrashLog.note(this, "adım", it) }
    }

    override fun onStop() {
        super.onStop()
        runCatching { com.omeronur.gelisio.ui.theme.Hue.save(this) }
        runCatching { com.omeronur.gelisio.ui.theme.IconSwitcher.follow(this, com.omeronur.gelisio.ui.theme.Hue.h.floatValue) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        route(intent)
    }

    /** Bildirime dokununca ilgili ekran açılır. */
    private fun route(intent: Intent?) {
        when (intent?.getStringExtra("open")) {
            "plan" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.WORK; Nav.workSeg.intValue = 0; Nav.push(Screen.PlanWizard) }
            "deep" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.WORK; Nav.workSeg.intValue = 1; Nav.push(Screen.DeepSession(intent.getStringExtra("extra")?.ifBlank { null })) }
            "week" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.WORK; Nav.workSeg.intValue = 0 }
            "report" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.ME; Nav.push(Screen.Report()) }
            "kpiplan" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.PANO; Nav.push(Screen.Kpi(2)) }
            "monthly" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.PANO; Nav.push(Screen.LifeMonthly()) }
            "month" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.PANO; Nav.push(Screen.MonthReport()) }
            "langs" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.ME; Nav.push(Screen.Languages) }
            "today" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.TODAY }
            "idle" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.BODY; Nav.push(Screen.Idle) }
            "transform" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.ME }
            "meals" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.BODY; Nav.push(Screen.Nutrition) }
            "moves" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.BODY; Nav.push(Screen.Moves) }
            "style" -> { Nav.stack.clear(); Nav.tab.intValue = Tab.BODY; Nav.push(Screen.Style) }
        }
        intent?.removeExtra("open")
    }
}
