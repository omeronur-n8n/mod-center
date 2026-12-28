package com.omeronur.gelisio.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Screen
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.Tab
import com.omeronur.gelisio.ui.components.Divider
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.NavRow
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G

/** Tüm raporlar tek yerde: ne zaman neye bakılacağına göre gruplu. */
@Composable
fun ReportsScreen() {
    SubPage("Raporlar", subtitle = "Haftada bir ve ayda bir bakılır") {
        SectionTitle("Haftalık · Pazar")
        GlassCard(padding = 10.dp) {
            NavRow(GelisioIcons.scoreboard, "Pano", "CEO görünümü: gelir motoru, darboğaz, erken uyarılar", onClick = { Nav.stack.clear(); Nav.tab.intValue = Tab.PANO })
            Divider()
            NavRow(GelisioIcons.scoreboard, "Grafikler", "30 gün · 13 hafta · 12 ay · Excel'e aktar", onClick = { Nav.push(Screen.Charts) })
            Divider()
            NavRow(GelisioIcons.week, "Haftalık rapor", "Haftanın gidişatı ve bozulan alışkanlıklar", onClick = { Nav.push(Screen.Report()) })
        }
        SectionTitle("Aylık · ay sonu ve ayın 1'i")
        GlassCard(padding = 10.dp) {
            NavRow(GelisioIcons.levelUp, "Aylık karne", "13 alan tablosu ve ölçümler", onClick = { Nav.push(Screen.MonthReport()) })
            Divider()
            NavRow(GelisioIcons.check, "44 KPI detay", "Kategori kategori gerçekleşme", onClick = { Nav.push(Screen.Kpi(1)) })
            Divider()
            NavRow(GelisioIcons.scoreboard, "Yaşam karnesi", "13 alan · günlük ve aylık girişler", onClick = { Nav.push(Screen.LifeHub) })
        }
        SectionTitle("Uzun vade")
        GlassCard(padding = 10.dp) {
            NavRow(GelisioIcons.levelUp, "Geri dönüş", "Son 12 ay: skor, derin saat, dil, kilo", onClick = { Nav.push(Screen.Retro) })
            Divider()
            NavRow(GelisioIcons.week, "12 haftalık sezonlar", "Tema, hayati hedef, 3 odak KPI", onClick = { Nav.push(Screen.Seasons) })
        }
        Text("Raporlara her gün bakma: günlük işin Bugün ekranında. Rapor haftada bir karar vermek içindir.",
            style = MaterialTheme.typography.bodySmall, color = G.textTertiary)
    }
}
