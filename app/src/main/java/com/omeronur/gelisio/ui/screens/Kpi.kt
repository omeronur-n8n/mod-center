package com.omeronur.gelisio.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omeronur.gelisio.data.KPIS
import com.omeronur.gelisio.data.KPI_CATS
import com.omeronur.gelisio.data.KType
import com.omeronur.gelisio.data.Kpi
import com.omeronur.gelisio.data.KpiDef
import com.omeronur.gelisio.data.KpiResult
import com.omeronur.gelisio.data.LifeBackup
import com.omeronur.gelisio.data.LifeInputs
import com.omeronur.gelisio.data.LifeSettings
import com.omeronur.gelisio.data.MONEY_SPLIT
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.kpi
import com.omeronur.gelisio.data.kpiDay
import com.omeronur.gelisio.data.kpiReport
import com.omeronur.gelisio.data.kpiTarget
import com.omeronur.gelisio.data.monthClosing
import com.omeronur.gelisio.data.overall
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Screen
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.components.Chip
import com.omeronur.gelisio.ui.components.Divider
import com.omeronur.gelisio.ui.components.GlassButton
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.IconGlassButton
import com.omeronur.gelisio.ui.components.PrimaryButton
import com.omeronur.gelisio.ui.components.ProgressRing
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.components.Tag
import com.omeronur.gelisio.ui.components.TextAction
import com.omeronur.gelisio.ui.components.trLong
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

private val TABS = listOf("Günlük Hızlı Giriş", "44 KPI Detay Takip", "Ayın 1'i Planlama", "Ayarlar & Yedekleme")
private val TAB_CHIPS = listOf("Giriş", "Detay", "Ayın 1'i", "Ayarlar")

@Composable
fun KpiScreen(startTab: Int) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { LifeAuto.sync(ctx) }
    var tab by rememberSaveable { mutableStateOf(startTab) }
    val inputs = rememberLifeInputs()
    SubPage("44 KPI paneli", subtitle = "10 kategori · ${TABS[tab]}") {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TAB_CHIPS.forEachIndexed { i, t -> Chip(t, tab == i, { tab = i }) }
        }
        when (tab) {
            0 -> QuickEntry(inputs)
            1 -> KpiDetail(inputs)
            2 -> MonthPlanning(inputs)
            else -> BackupTab(inputs)
        }
    }
}

/* ---------------- 1) Günlük hızlı giriş ---------------- */

@Composable
private fun QuickEntry(i: LifeInputs) {
    var date by rememberSaveable { mutableStateOf(LocalDate.now()) }
    val ym = YearMonth.from(date).toString()
    val focus = i.focus[ym].orEmpty()
    val daily = KPIS.filter { it.type == KType.TICK || it.type == KType.SCORE || it.type == KType.WEEK }
    val done = daily.count { k -> (kpiDay(k, date, i) ?: 0.0) > 0 }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (0..6).forEach { back ->
            val d = LocalDate.now().minusDays(back.toLong())
            Chip(if (back == 0) "Bugün" else if (back == 1) "Dün" else "${d.dayOfMonth}.${d.monthValue}", date == d, { date = d })
        }
    }
    GlassCard(strong = true, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(done.toFloat() / daily.size, diameter = 64.dp, strokeWidth = 7.dp) { Text("$done", style = MaterialTheme.typography.titleMedium) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(date.trLong(), style = MaterialTheme.typography.titleMedium)
                Text("$done/${daily.size} günlük KPI işaretli · tikler ve 1–10 puanlar", style = MaterialTheme.typography.bodySmall)
                if (focus.isNotEmpty()) Text("Ayın odağı: " + focus.joinToString(" · ") { kpi(it).label }, style = MaterialTheme.typography.labelSmall, color = G.lavender)
            }
        }
    }
    if (focus.isNotEmpty()) {
        SectionTitle("⭐ Ayın 3 odağı")
        GlassCard(padding = 12.dp) { focus.map { kpi(it) }.filter { it in daily }.forEachIndexed { n, k -> if (n > 0) Divider(); QuickRow(k, date, i) } }
    }
    KPI_CATS.forEach { c ->
        val items = daily.filter { it.cat == c.n && it.id !in focus }
        if (items.isEmpty()) return@forEach
        SectionTitle("${c.emoji} ${c.n}. ${c.title}")
        GlassCard(padding = 12.dp) { items.forEachIndexed { n, k -> if (n > 0) Divider(); QuickRow(k, date, i) } }
    }
    Text("Para, iş-kariyer, varlık, seyahat, değer katma (para/zaman) ve ölçüler aylık KPI'lardır: 2. sekmeden girilir.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
}

@Composable
private fun QuickRow(k: KpiDef, date: LocalDate, i: LifeInputs) {
    val manual = i.life[date]?.get(Kpi.key(k.id))
    val auto = if (manual == null) kpiDay(k, date, i) else null
    Column(Modifier.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(k.label, style = MaterialTheme.typography.bodyLarge)
                Text(k.hint + (if (k.id == "d_alan") (i.valueAdd["area"] as? String)?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: " (alanı 3. sekmede belirle)" else "") + (auto?.let { " · otomatik: " + if (k.type == KType.SCORE) "${fmtNum(it)}/10" else if (it > 0) "✓" else "✗" } ?: ""),
                    style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (k.type != KType.SCORE) {
                val on = (manual ?: auto ?: 0.0) > 0
                Chip(if (on) "✓ Yaptım" else "Yapmadım", on, {
                    Store.setLife(date, Kpi.key(k.id), if (on) 0.0 else 1.0)
                })
            } else if (manual != null) TextAction("Temizle", { Store.setLife(date, Kpi.key(k.id), null) }, color = G.textSecondary)
        }
        if (k.type == KType.SCORE) {
            Spacer(Modifier.height(4.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..10).forEach { v -> Chip("$v", manual == v.toDouble(), { Store.setLife(date, Kpi.key(k.id), v.toDouble()) }) }
            }
        }
    }
}

/* ---------------- 2) 44 KPI detay ---------------- */

@Composable
private fun KpiDetail(i: LifeInputs) {
    val today = LocalDate.now()
    var ym by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val y = YearMonth.parse(ym)
    val r = remember(i, ym) { kpiReport(y, today, i) }
    var open by rememberSaveable { mutableStateOf(setOf<Int>()) }
    var edit by remember { mutableStateOf<KpiDef?>(null) }
    val focus = i.focus[ym].orEmpty()
    MonthBar(y, today) { ym = it.toString() }
    GlassCard(strong = true, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing((r.overall() ?: 0) / 100f, diameter = 72.dp, strokeWidth = 7.dp) { Text("%${r.overall() ?: "—"}", style = MaterialTheme.typography.titleSmall) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Gerçekleşen / hedef", style = MaterialTheme.typography.titleMedium)
                Text("${r.sumOf { c -> c.items.count { it.pct != null } }}/44 KPI'da veri var", style = MaterialTheme.typography.bodySmall)
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextAction("Tümünü aç", { open = KPI_CATS.map { it.n }.toSet() })
                    TextAction("Kapat", { open = emptySet() }, color = G.textSecondary)
                }
            }
        }
    }
    r.forEach { c ->
        val isOpen = c.cat.n in open
        GlassCard(padding = 14.dp, onClick = { open = if (isOpen) open - c.cat.n else open + c.cat.n }, modifier = Modifier.animateContentSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.cat.emoji, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("${c.cat.n}. ${c.cat.title}", style = MaterialTheme.typography.titleMedium)
                    Text("${c.items.size} KPI", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
                }
                Text(c.pct?.let { "%$it" } ?: "—", style = MaterialTheme.typography.titleLarge, color = scoreColor(c.pct))
                Text(if (isOpen) "  ▴" else "  ▾", color = G.textSecondary)
            }
            if (isOpen) c.items.forEach { k ->
                Spacer(Modifier.height(8.dp)); Divider(); Spacer(Modifier.height(8.dp))
                KpiRow(k, k.def.id in focus) { edit = k.def }
            }
        }
    }
    Text("Günlük KPI'larda oran ayın geçen günlerine göre hesaplanır; işaretlenmeyen gün yapılmadı sayılır. Para KPI'larında harcama tavanları (yaşam tarzı, hayati) aşılmadıkça %100'dür.",
        style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
    edit?.let { k -> KpiEditDialog(k, ym, i) { edit = null } }
}

@Composable
private fun KpiRow(k: KpiResult, focus: Boolean, onEdit: () -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text((if (focus) "⭐ " else "") + k.def.label, style = MaterialTheme.typography.bodyLarge)
                Text("Gerçekleşen: ${k.realized}", style = MaterialTheme.typography.bodySmall)
                Text("Hedef: ${k.target}", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
            }
            Text(k.pct?.let { "%$it" } ?: "—", style = MaterialTheme.typography.titleMedium, color = scoreColor(k.pct))
            IconGlassButton(GelisioIcons.edit, onEdit, size = 34.dp, color = G.textSecondary)
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(androidx.compose.ui.graphics.Color(0x18FFFFFF))) {
            Box(Modifier.fillMaxWidth(((k.pct ?: 0) / 100f).coerceIn(0f, 1f)).fillMaxHeight().background(scoreColor(k.pct)))
        }
    }
}

@Composable
private fun KpiEditDialog(k: KpiDef, ym: String, i: LifeInputs, onDismiss: () -> Unit) {
    val mm = i.months[ym].orEmpty()
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = com.omeronur.gelisio.ui.theme.Hue.surfaceHigh(),
        title = { Text(k.label, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                if (k.hint.isNotBlank()) Text(k.hint, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                when (k.type) {
                    KType.MONEY -> {
                        Text("Bu ay gerçekleşen tutar (₺)", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                        NumField(mm[k.source], "₺") { Store.setLifeMonth(ym, k.source, it) }
                        Spacer(Modifier.height(6.dp))
                        Text("Aylık gelir (₺)", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                        NumField(mm["income"], "₺") { Store.setLifeMonth(ym, "income", it) }
                    }
                    KType.MONTHAMT -> {
                        Text("Bu ay gerçekleşen tutar (₺)", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                        NumField(mm[k.source], "₺") { Store.setLifeMonth(ym, k.source, it) }
                        Text("Para Yönetimi'ndeki Değer Katma kalemiyle aynı tutardır.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
                    }
                    KType.COUNT -> {
                        Text("Bu ay gerçekleşen (${k.unit})", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                        NumField(mm[Kpi.key(k.id)], k.unit) { Store.setLifeMonth(ym, Kpi.key(k.id), it) }
                    }
                    KType.GOALS -> GlassButton("Hedefleri ve aylık ilerlemeyi gir", { onDismiss(); Nav.push(Screen.LifeMonthly(ym)) }, Modifier.fillMaxWidth())
                    KType.WEIGHT -> GlassButton("Tartı kaydı ve kilo planı", { onDismiss(); Nav.push(Screen.Body) }, Modifier.fillMaxWidth())
                    else -> Text("Günlük giriş 1. sekmede.", style = MaterialTheme.typography.bodySmall)
                }
                if (k.type != KType.WEIGHT) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        when (k.type) {
                            KType.TICK -> "Hedef: ayın yüzde kaç günü"
                            KType.WEEK -> "Hedef: haftaların yüzde kaçı"
                            KType.SCORE -> "Hedef: ortalama puan (1–10)"
                            KType.MONEY -> "Hedef: gelirin yüzdesi" + if (k.ceiling) " (tavan)" else ""
                            KType.COUNT -> "Hedef: aylık ${k.unit}"
                            KType.MONTHAMT -> "Hedef: aylık tutar (₺)"
                            else -> "Hedef: ilerleme yüzdesi"
                        }, style = MaterialTheme.typography.labelMedium, color = G.textSecondary,
                    )
                    NumField(kpiTarget(k, i), "") { v ->
                        when {
                            k.type == KType.MONEY -> Kpi.setSplit(i.split + (k.id.removePrefix("m_") to (v ?: k.target)))
                            k.id == "d_para" -> com.omeronur.gelisio.data.ValueAdd.set(i.valueAdd + ("amount" to v))
                            k.id == "d_zaman" -> com.omeronur.gelisio.data.ValueAdd.set(i.valueAdd + ("hours" to v))
                            else -> Kpi.setTarget(k.id, v)
                        }
                    }
                }
            }
        },
        confirmButton = { TextAction("Tamam", onDismiss) },
    )
}

@Composable
private fun MonthBar(y: YearMonth, today: LocalDate, onChange: (YearMonth) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconGlassButton(GelisioIcons.back, { onChange(y.minusMonths(1)) }, size = 38.dp)
        Text(y.trName(), Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.titleMedium)
        IconGlassButton(GelisioIcons.forward, { if (y.isBefore(YearMonth.from(today))) onChange(y.plusMonths(1)) }, size = 38.dp)
    }
}

/* ---------------- 3) Ayın 1'i planlama ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthPlanning(i: LifeInputs) {
    val today = LocalDate.now()
    val ym = YearMonth.from(today)
    val prev = ym.minusMonths(1)
    val closing = remember(i) { monthClosing(prev, today, i) }
    val prevFocus = i.focus[prev.toString()].orEmpty()

    SectionTitle("Geçen ay kapanış · ${prev.trName()}")
    GlassCard(strong = true, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing((closing.overall ?: 0) / 100f, diameter = 70.dp, strokeWidth = 7.dp) { Text("%${closing.overall ?: "—"}", style = MaterialTheme.typography.titleSmall) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("44 KPI genel gerçekleşme", style = MaterialTheme.typography.titleMedium)
                val c = closing.cats.filter { it.pct != null }
                c.maxByOrNull { it.pct!! }?.let { Text("En güçlü: ${it.cat.emoji} ${it.cat.title} %${it.pct}", style = MaterialTheme.typography.bodySmall, color = G.lavender) }
                c.minByOrNull { it.pct!! }?.let { Text("En zayıf: ${it.cat.emoji} ${it.cat.title} %${it.pct}", style = MaterialTheme.typography.bodySmall, color = G.warning) }
            }
        }
        Spacer(Modifier.height(10.dp))
        closing.cats.forEach { c ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text("${c.cat.emoji} ${c.cat.n}. ${c.cat.title}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text(c.pct?.let { "%$it" } ?: "—", color = scoreColor(c.pct), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (closing.focus.isNotEmpty()) {
            Spacer(Modifier.height(8.dp)); Divider(); Spacer(Modifier.height(8.dp))
            Text("Geçen ayın odak KPI'ları", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
            closing.focus.forEach { Text("⭐ ${it.def.label}: ${it.realized} · %${it.pct ?: "—"}", style = MaterialTheme.typography.bodySmall) }
        } else if (prevFocus.isEmpty()) Text("Geçen ay odak KPI seçilmemişti.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
        if (closing.best.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Güçlü 3: " + closing.best.joinToString(" · ") { "${it.def.label} %${it.pct}" }, style = MaterialTheme.typography.bodySmall, color = G.lavender)
            Text("Zayıf 3: " + closing.worst.joinToString(" · ") { "${it.def.label} %${it.pct}" }, style = MaterialTheme.typography.bodySmall, color = G.warning)
        }
        Spacer(Modifier.height(8.dp))
        GlassButton("Geçen ayın karnesini aç", { Nav.push(Screen.MonthReport(prev.toString())) }, Modifier.fillMaxWidth())
    }

    SectionTitle("Aylık gelir dağılımı · ${ym.trName()}")
    GlassCard(padding = 14.dp) {
        val mm = i.months[ym.toString()].orEmpty()
        val income = mm["income"]
        Text("Aylık gelir (₺)", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
        NumField(income, "₺") { Store.setLifeMonth(ym.toString(), "income", it) }
        Spacer(Modifier.height(10.dp))
        val split = i.split
        val total = split.values.sum()
        MONEY_SPLIT.forEach { (key, label, _) ->
            val p = split[key] ?: 0.0
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                    Text(income?.let { "${fmtNum(Math.round(it * p / 100).toDouble())} ₺" } ?: "gelir gir", style = MaterialTheme.typography.labelSmall, color = G.textSecondary)
                }
                TextAction("−", { Kpi.setSplit(split + (key to (p - 1).coerceAtLeast(0.0))) }, color = G.textSecondary)
                Text("%${fmtNum(p)}", Modifier.width(48.dp), style = MaterialTheme.typography.titleMedium)
                TextAction("+", { Kpi.setSplit(split + (key to (p + 1).coerceAtMost(100.0))) })
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Toplam %${fmtNum(total)}" + if (total != 100.0) " · %100 olmalı (${if (total > 100) "fazla" else "eksik"} %${fmtNum(kotlin.math.abs(100 - total))})" else " ✓",
            style = MaterialTheme.typography.titleSmall, color = if (total == 100.0) G.lavender else G.warning)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Varsayılan", { Kpi.setSplit(MONEY_SPLIT.associate { it.first to it.third }) }, Modifier.weight(1f))
            PrimaryButton("Bütçe yap", {
                val inc = income ?: return@PrimaryButton
                val amt = { k: String -> Math.round(inc * (split[k] ?: 0.0) / 100).toDouble() }
                LifeSettings.setTarget("essential", amt("essential"))
                LifeSettings.setTarget("lifestyle", amt("lifestyle"))
                LifeSettings.setTarget("growth_spend", amt("learning"))
                LifeSettings.setTarget("save_rate", (split["saving"] ?: 0.0) + (split["growth"] ?: 0.0))
                Store.putLifeMonth(ym.toString(), MONEY_SPLIT.associate { "budget_${it.first}" to amt(it.first) })
                Nav.toast("${ym.trName()} bütçesi kaydedildi")
            }, Modifier.weight(1f), enabled = income != null && income > 0 && total == 100.0)
        }
        Text("Bütçe yap: hayati gider ve yaşam tarzı tavanları, öğrenme bütçesi ve birikim oranı hedefi Yaşam karnesine de yazılır.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
    }

    SectionTitle("Değer katma · belirle")
    GlassCard(padding = 14.dp) {
        val va = i.valueAdd
        var area by remember(va["area"]) { mutableStateOf(va["area"] as? String ?: "") }
        Text("Alan: değer katacağın konu ya da topluluk", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
        com.omeronur.gelisio.ui.components.GlassField(area, { area = it; com.omeronur.gelisio.data.ValueAdd.set(va + ("area" to it)) },
            placeholder = "Örn. genç girişimcilere pazarlama mentorluğu", maxLength = 120)
        Spacer(Modifier.height(8.dp))
        Text("Para: her ay ayıracağın tutar (₺)", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
        NumField((va["amount"] as? Number)?.toDouble(), "₺") { com.omeronur.gelisio.data.ValueAdd.set(va + ("amount" to it)) }
        val inc = i.months[ym.toString()]?.get("income")
        if (inc != null && inc > 0) Text("Gelir dağılımındaki %${fmtNum(i.split["give"] ?: 5.0)} = ${fmtNum(Math.round(inc * (i.split["give"] ?: 5.0) / 100).toDouble())} ₺",
            style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
        Spacer(Modifier.height(8.dp))
        Text("Zaman: her ay ayıracağın saat", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
        NumField((va["hours"] as? Number)?.toDouble(), "saat") { com.omeronur.gelisio.data.ValueAdd.set(va + ("hours" to it)) }
    }

    SectionTitle("Ayın 3 odak KPI'ı")
    val focus = i.focus[ym.toString()].orEmpty()
    GlassCard(padding = 14.dp) {
        Text(if (focus.isEmpty()) "Bu ay en çok kıpırdatmak istediğin 3 KPI'ı seç. Geçen ayın zayıfları önerildi." else "Seçili: " + focus.joinToString(" · ") { kpi(it).label },
            style = MaterialTheme.typography.bodySmall)
        if (focus.isEmpty() && closing.worst.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            GlassButton("Zayıf 3'ü odak yap", { Kpi.setFocus(ym.toString(), closing.worst.map { it.def.id }) }, Modifier.fillMaxWidth(), color = G.lavender)
        }
        KPI_CATS.forEach { c ->
            Spacer(Modifier.height(8.dp))
            Text("${c.emoji} ${c.title}", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KPIS.filter { it.cat == c.n }.forEach { k ->
                    val on = k.id in focus
                    Chip(if (on) "⭐ ${k.label}" else k.label, on, {
                        if (on) Kpi.setFocus(ym.toString(), focus - k.id)
                        else if (focus.size < 3) Kpi.setFocus(ym.toString(), focus + k.id)
                        else Nav.toast("En fazla 3 odak; önce birini çıkar")
                    })
                }
            }
        }
    }
}

/* ---------------- 4) Ayarlar ve yedekleme ---------------- */

@Composable
private fun BackupTab(i: LifeInputs) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf<String?>(null) }
    val stamp = LocalDate.now().toString()
    val saveJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            msg = runCatching { withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(uri)!!.use { it.write(LifeBackup.export().toByteArray()) } }; "JSON yedeği kaydedildi" }
                .getOrElse { "Kaydedilemedi: ${it.message}" }
        }
    }
    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            msg = runCatching { withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(uri)!!.use { it.write(LifeBackup.csv(i, LocalDate.now()).toByteArray()) } }; "CSV indirildi" }
                .getOrElse { "Kaydedilemedi: ${it.message}" }
        }
    }
    val openJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            msg = runCatching {
                val text = withContext(Dispatchers.IO) { ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() } }
                val (d, m, g) = LifeBackup.import(text)
                "İçe aktarıldı: $d gün, $m ay, $g hedef (mevcut veriyle birleştirildi)"
            }.getOrElse { "İçe aktarılamadı: ${it.message}" }
        }
    }
    SectionTitle("Veri nerede tutuluyor")
    GlassCard(padding = 14.dp) {
        Text("Tüm girişler hesabındaki bulut veritabanına (Firestore) yazılır ve telefonda çevrimdışı önbellekte tutulur; internet yokken de girersin, bağlanınca eşitlenir. Uygulamayı silsen de veriler kaybolmaz.",
            style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(6.dp))
        Text("${Store.life.collectAsState().value.size} gün · ${Store.lifeMonths.collectAsState().value.size} ay · ${Store.lifeGoals.collectAsState().value.size} hedef kayıtlı",
            style = MaterialTheme.typography.labelMedium, color = G.lavender)
    }
    SectionTitle("Yedekleme")
    GlassCard(padding = 14.dp) {
        PrimaryButton("JSON olarak dışa aktar", { saveJson.launch("gelisio-yedek-$stamp.json") }, Modifier.fillMaxWidth(), icon = GelisioIcons.down)
        Spacer(Modifier.height(8.dp))
        GlassButton("JSON içe aktar", { openJson.launch(arrayOf("application/json", "text/plain", "*/*")) }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        GlassButton("Excel'e aktar (.xlsx, grafikli)", { Nav.push(Screen.Charts) }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        GlassButton("CSV olarak indir (ham veri)", { saveCsv.launch("gelisio-kpi-$stamp.csv") }, Modifier.fillMaxWidth())
        msg?.let { Spacer(Modifier.height(8.dp)); Text(it, style = MaterialTheme.typography.bodySmall, color = G.lavender) }
        Spacer(Modifier.height(6.dp))
        Text("JSON: günlük ölçümler, aylık girişler, hedefler, KPI hedefleri, gelir dağılımı, odak KPI'lar ve dil planları. İçe aktarma silmez, birleştirir.",
            style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
    }
    SectionTitle("KPI ayarları")
    GlassCard(padding = 10.dp) {
        TextAction("Tüm KPI hedeflerini varsayılana döndür", { Store.setSetting("kpiTargets", emptyMap<String, Double>()); msg = "KPI hedefleri sıfırlandı" })
        Spacer(Modifier.height(4.dp))
        TextAction("Gelir dağılımını varsayılana döndür (15/10/15/45/5/10)", { Kpi.setSplit(MONEY_SPLIT.associate { it.first to it.third }); msg = "Dağılım sıfırlandı" })
        Spacer(Modifier.height(4.dp))
        TextAction("Yaşam karnesi hedefleri ve alanlar", { Nav.push(Screen.LifeTargets) })
    }
    Tag("Ayın 1'inde planlama hatırlatması gelir · ayın son günü karne", G.lavender)
}
