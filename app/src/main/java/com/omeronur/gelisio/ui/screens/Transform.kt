@file:OptIn(ExperimentalLayoutApi::class)

package com.omeronur.gelisio.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omeronur.gelisio.data.Area
import com.omeronur.gelisio.data.Seeds
import com.omeronur.gelisio.data.Standard
import com.omeronur.gelisio.data.StdIndex
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.StyleGuide
import com.omeronur.gelisio.data.TR_DAYS
import com.omeronur.gelisio.data.dayScore
import com.omeronur.gelisio.data.identityScore
import com.omeronur.gelisio.data.isDue
import com.omeronur.gelisio.data.kept
import com.omeronur.gelisio.data.nextDue
import com.omeronur.gelisio.data.overdueDays
import com.omeronur.gelisio.data.phaseOf
import com.omeronur.gelisio.data.seasonOf
import com.omeronur.gelisio.data.strongStreak
import com.omeronur.gelisio.data.suggestOutfit
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Screen
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.TabPage
import com.omeronur.gelisio.ui.components.BigNumber
import com.omeronur.gelisio.ui.components.Chip
import com.omeronur.gelisio.ui.components.ConfirmDialog
import com.omeronur.gelisio.ui.components.DaysPicker
import com.omeronur.gelisio.ui.components.Divider
import com.omeronur.gelisio.ui.components.GIcon
import com.omeronur.gelisio.ui.components.GlassButton
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.GlassField
import com.omeronur.gelisio.ui.components.IconBadge
import com.omeronur.gelisio.ui.components.IconGlassButton
import com.omeronur.gelisio.ui.components.NavRow
import com.omeronur.gelisio.ui.components.PrimaryButton
import com.omeronur.gelisio.ui.components.ProgressRing
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.components.Stepper
import com.omeronur.gelisio.ui.components.Tag
import com.omeronur.gelisio.ui.components.TextAction
import com.omeronur.gelisio.ui.components.TimeField
import com.omeronur.gelisio.ui.components.glass
import com.omeronur.gelisio.ui.components.pressable
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G
import com.omeronur.gelisio.widget.GelisioWidgetReceiver
import java.time.LocalDate
import kotlin.math.roundToInt

fun areaIcon(a: Area): Char = when (a) {
    Area.BODY -> GelisioIcons.physical
    Area.STYLE -> GelisioIcons.shirt
    Area.MIND -> GelisioIcons.mental
    Area.WORK -> GelisioIcons.project
    Area.SOCIAL -> GelisioIcons.social
}

fun areaColor(a: Area): Color = when (a) {
    Area.BODY -> G.mint
    Area.STYLE -> G.lavender
    Area.MIND -> Color(0xFF7CC8F5)
    Area.WORK -> G.warning
    Area.SOCIAL -> Color(0xFFF59AC8)
}

fun levelLabel(k: String) = when (k) {
    "calm" -> "Sakin"
    "push" -> "Israrcı"
    else -> "Acımasız"
}

@Composable
fun TransformTab() {
    val today = LocalDate.now()
    val profile by Store.profile.collectAsState()
    val habits by Store.habits.collectAsState()
    val logs by Store.logIndex.collectAsState()
    val stds by Store.standards.collectAsState()
    val sidx by Store.stdIndex.collectAsState()
    val weights by Store.weights.collectAsState()
    val outfits by Store.outfits.collectAsState()
    var area by rememberSaveable { mutableStateOf<String?>(null) }
    var editFuture by remember { mutableStateOf(false) }

    val score = dayScore(today, habits, logs, stds, sidx)
    val id30 = remember(habits, logs, stds, sidx) { identityScore(today, habits, logs, stds, sidx) }
    val streak = remember(habits, logs, stds, sidx) { strongStreak(today, habits, logs, stds, sidx) }
    val active = stds.filter { !it.archived }

    TabPage("Dönüşüm", subtitle = "Olmak istediğin kişi", actions = {
        IconGlassButton(GelisioIcons.add, { Nav.push(Screen.StandardEditor(area = area)) })
    }) {
        GlassCard(strong = true, onClick = { editFuture = true }) {
            Text("OLMAK İSTEDİĞİM KİŞİ", style = MaterialTheme.typography.labelSmall, color = G.lavender)
            Spacer(Modifier.height(6.dp))
            Text(
                profile.futureSelf.ifBlank { "Kim olmak istiyorsun? Dokun ve tek cümleyle yaz." },
                style = MaterialTheme.typography.headlineMedium,
                color = if (profile.futureSelf.isBlank()) G.textTertiary else G.text,
            )
            if (profile.futureWhy.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(profile.futureWhy, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(score.pct ?: 0f, diameter = 96.dp, strokeWidth = 10.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${((score.pct ?: 0f) * 100).roundToInt()}%", style = MaterialTheme.typography.titleLarge)
                        Text("bugün", style = MaterialTheme.typography.labelSmall, color = G.textSecondary)
                    }
                }
                Spacer(Modifier.width(18.dp))
                BigNumber(id30?.let { "${(it * 100).roundToInt()}%" } ?: "—", "30 günlük\nortalama", Modifier.weight(1f))
                BigNumber("$streak", "%80+ gün\nserisi", Modifier.weight(1f), color = if (streak > 0) G.mint else G.text)
            }
            Spacer(Modifier.height(8.dp))
            Text("${score.done}/${score.due} iş bugün · alışkanlıklar + standartlar", style = MaterialTheme.typography.bodySmall, color = G.textTertiary)
        }

        SectionTitle("Bölümler")
        val last = weights.lastOrNull()
        val season = seasonOf(today)
        val list = StyleGuide.list(season)
        val idx = outfits[today]?.idx ?: suggestOutfit(season, list.size, outfits, today)
        val bodyDays by Store.bodyDays.collectAsState()
        val bdT = bodyDays[today]
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTile(GelisioIcons.scale, "Beden", (if (last != null) "%.1f kg".format(last.kg).replace('.', ',') else "Tartı yok") + " · " + phaseOf(profile.bodyStart, today).label.substringAfter("· "), Modifier.weight(1f)) { Nav.push(Screen.Body) }
            SectionTile(GelisioIcons.utensils, "Beslenme", "${bdT?.eaten?.size ?: 0}/4 öğün yendi", Modifier.weight(1f)) { Nav.push(Screen.Nutrition) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val stepsNow by com.omeronur.gelisio.steps.Steps.today.collectAsState()
            SectionTile(GelisioIcons.walk, "Hareket", (if (stepsNow > 0) "${"%,d".format(stepsNow).replace(',', '.')} adım · " else "") + if ((bdT?.moves?.size ?: 0) > 0) "rutin ✓" else "10 dk rutin", Modifier.weight(1f)) { Nav.push(Screen.Moves) }
            SectionTile(GelisioIcons.shirt, "Stil", "Kombin #${idx + 1}" + if (outfits[today] != null) " ✓" else "", Modifier.weight(1f)) { Nav.push(Screen.Style) }
        }
        GlassCard(padding = 10.dp) {
            NavRow(GelisioIcons.bellRing, "Bildirim yoğunluğu", levelLabel(profile.nagLevel) + if (profile.sticky) " · sabit bildirim açık" else "", onClick = { Nav.push(Screen.Notifications) })
        }
        WidgetCard()

        SectionTitle("O ne yapar, ne yapmaz", action = "Ekle", onAction = { Nav.push(Screen.StandardEditor(area = area)) })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Tümü · ${active.size}", area == null, { area = null })
            Area.entries.forEach { a ->
                val n = active.count { it.area == a }
                if (n > 0 || a == Area.MIND) Chip("${a.label} · $n", area == a.key, { area = if (area == a.key) null else a.key }, icon = areaIcon(a))
            }
        }
        val shown = active.filter { area == null || it.area.key == area }
        if (shown.isEmpty()) {
            GlassCard {
                Text("Bu alanda standart yok.", style = MaterialTheme.typography.bodyLarge)
                Text("Standart, olmak istediğin kişinin her gün yaptığı ya da asla yapmadığı şeydir.", style = MaterialTheme.typography.bodySmall)
            }
        }
        shown.forEach { s -> StandardRow(s, sidx, today, showChain = true, dueToday = isDue(s, sidx, today)) }

        SectionTitle("Hızlı ekle")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Seeds.suggestions.filter { sug -> stds.none { it.title == sug.first } }.forEach { (title, a, kind) ->
                Chip(title, false, {
                    Store.saveStandard(Standard(title = title, area = a, kind = kind, time = if (kind == "dont") "21:30" else ""))
                    Nav.toast("Eklendi: $title")
                }, icon = GelisioIcons.add)
            }
        }
    }
    if (editFuture) FutureSelfDialog(profile.futureSelf, profile.futureWhy, onDismiss = { editFuture = false })
}

@Composable
fun SectionTile(icon: Char, title: String, sub: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    GlassCard(modifier, onClick = onClick, padding = 14.dp) {
        IconBadge(icon, G.mint, size = 36.dp)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(sub, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun FutureSelfDialog(initial: String, initialWhy: String, onDismiss: () -> Unit) {
    var v by remember { mutableStateOf(initial) }
    var why by remember { mutableStateOf(initialWhy) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = Color(0xFF1E0A11),
        title = { Text("Olmak istediğim kişi", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassField(v, { v = it }, label = "Tek cümle", placeholder = "68 kiloda, stilini bilen, sözünü tutan biri", singleLine = false, maxLength = 160)
                GlassField(why, { why = it }, label = "Neden (bildirimlerde değil, sende kalır)", placeholder = "Çünkü…", singleLine = false, maxLength = 300)
                Text("Israrcı bildirimler bu cümleyi kullanır: \"<cümle> bunu atlamaz.\"", style = MaterialTheme.typography.bodySmall, color = G.textTertiary)
            }
        },
        confirmButton = {
            TextAction("Kaydet", {
                Store.saveProfile(Store.profile.value.copy(futureSelf = v.trim(), futureWhy = why.trim()))
                onDismiss()
            })
        },
        dismissButton = { TextAction("Vazgeç", onDismiss, color = G.textSecondary) },
    )
}

@Composable
private fun WidgetCard() {
    val ctx = LocalContext.current
    val mgr = remember { runCatching { AppWidgetManager.getInstance(ctx) }.getOrNull() }
    val has = remember { runCatching { mgr?.getAppWidgetIds(ComponentName(ctx, GelisioWidgetReceiver::class.java))?.isNotEmpty() == true }.getOrDefault(true) }
    if (has || mgr == null) return
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(GelisioIcons.widget, G.lavender)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Ana ekrana koy", style = MaterialTheme.typography.titleSmall)
                Text("4 widget var: Bugün, Beslenme, Adım ve Kombin. Her biri kendi bölümünü gösterir, tek dokunuşla işaretlersin.", style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(10.dp))
        GlassButton("Widget ekle", {
            val ok = Build.VERSION.SDK_INT >= 26 && mgr.isRequestPinAppWidgetSupported &&
                mgr.requestPinAppWidget(ComponentName(ctx, GelisioWidgetReceiver::class.java), null, null)
            if (!ok) Nav.toast("Ana ekrana uzun bas → Widget'lar → Gelisio")
        }, Modifier.fillMaxWidth(), icon = GelisioIcons.add, color = G.mint)
    }
}

fun scheduleText(s: Standard): String {
    val days = if (s.days.size == 7) "" else s.days.sorted().joinToString(" ") { TR_DAYS[it - 1] }
    val freq = if (s.periodic) "Her ${s.everyDays} günde bir" else if (days.isEmpty()) "Her gün" else days
    return listOf(freq, if (s.periodic && days.isNotEmpty()) days else "", s.time).filter { it.isNotBlank() }.joinToString(" · ")
}

/** Dokun: yaptım/tuttum · uzun bas: yapamadım/bozdum · aynı işarete tekrar basmak geri alır. */
fun markStd(s: Standard, date: LocalDate, current: Boolean?, next: Boolean) {
    val target = if (current == next) null else next
    Store.setStd(s.id, date, target)
    val future = Store.profile.value.futureSelf
    when (target) {
        true -> Nav.toast(if (future.isNotBlank()) "+1 oy: $future" else if (s.isDont) "Tuttun" else "Yapıldı")
        false -> Nav.toast("Dürüst kayıt. Yarın yeniden.")
        null -> Nav.toast("Geri alındı")
    }
}

@Composable
fun StandardRow(s: Standard, sidx: StdIndex, date: LocalDate, showChain: Boolean = false, dueToday: Boolean = true) {
    val k = sidx.kept(s.id, date)
    val late = overdueDays(s, sidx, date)
    val shape = RoundedCornerShape(G.cardRadius)
    Row(
        Modifier.fillMaxWidth()
            .pressable(
                onClick = { if (dueToday || k != null) markStd(s, date, k, true) else Nav.push(Screen.StandardEditor(s.id)) },
                onLongClick = { if (dueToday || k != null) markStd(s, date, k, false) else Nav.push(Screen.StandardEditor(s.id)) },
            )
            .glass(shape, strong = k == true)
            .padding(start = 14.dp, end = 10.dp, top = 13.dp, bottom = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val m = Modifier.size(30.dp).clip(CircleShape)
        when {
            k == true -> Box(m.background(G.accent), contentAlignment = Alignment.Center) { GIcon(GelisioIcons.check, size = 13.sp, color = G.onAccent) }
            k == false -> Box(m.background(G.critical.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) { GIcon(GelisioIcons.close, size = 13.sp, color = G.critical) }
            !dueToday -> Box(m.background(Color(0x08FFFFFF)), contentAlignment = Alignment.Center) { GIcon(GelisioIcons.clock, size = 12.sp, color = G.textTertiary) }
            s.isDont -> Box(m.background(Color(0x14FFFFFF)), contentAlignment = Alignment.Center) { GIcon(GelisioIcons.ban, size = 13.sp, color = G.textSecondary) }
            else -> Box(m.background(Color(0x14FFFFFF)))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(s.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                color = if (!dueToday && k == null) G.textSecondary else G.text)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (s.isDont) {
                    Text("YAPMAZ", style = MaterialTheme.typography.labelSmall, color = G.critical.copy(alpha = 0.85f))
                    Spacer(Modifier.width(6.dp))
                }
                val sub = when {
                    !dueToday && k == null && s.periodic -> nextDue(s, sidx, date)?.let { "Sıradaki: ${TR_DAYS[it.dayOfWeek.value - 1]} ${it.dayOfMonth}" } ?: scheduleText(s)
                    late > 0 -> "$late gün gecikti · ${scheduleText(s)}"
                    else -> scheduleText(s)
                }
                Text(sub, style = MaterialTheme.typography.bodySmall, color = if (late > 0 && k == null) G.warning else G.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (showChain) {
                Spacer(Modifier.height(7.dp))
                StdChain(s, sidx, date)
            }
        }
        Spacer(Modifier.width(6.dp))
        IconGlassButton(GelisioIcons.forward, { Nav.push(Screen.StandardEditor(s.id)) }, size = 34.dp, color = G.textSecondary)
    }
}

@Composable
fun StdChain(s: Standard, sidx: StdIndex, today: LocalDate, days: Int = 14) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in days - 1 downTo 0) {
            val d = today.minusDays(i.toLong())
            val k = sidx.kept(s.id, d)
            val c = when {
                d.isBefore(s.createdAt) -> Color(0x08FFFFFF)
                k == true -> G.mint
                k == false -> G.critical
                !isDue(s, sidx, d) -> Color(0x0DFFFFFF)
                d == today -> Color(0x33FFFFFF)
                else -> G.warning
            }
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(c))
        }
    }
}

@Composable
fun StandardEditorScreen(standardId: String?, areaKey: String?) {
    val stds by Store.standards.collectAsState()
    val sidx by Store.stdIndex.collectAsState()
    val existing = stds.firstOrNull { it.id == standardId }
    val base = existing ?: Standard(area = Area.of(areaKey))
    var title by rememberSaveable { mutableStateOf(base.title) }
    var why by rememberSaveable { mutableStateOf(base.why) }
    var area by rememberSaveable { mutableStateOf(base.area.key) }
    var kind by rememberSaveable { mutableStateOf(base.kind) }
    var mode by rememberSaveable { mutableStateOf(if (base.periodic) "every" else if (base.days.size == 7) "daily" else "days") }
    var days by remember { mutableStateOf(base.days) }
    var every by rememberSaveable { mutableIntStateOf(base.everyDays.coerceAtLeast(2)) }
    var time by rememberSaveable { mutableStateOf(base.time) }
    var confirmDel by remember { mutableStateOf(false) }
    val today = LocalDate.now()

    SubPage(if (existing == null) "Yeni standart" else "Standart", subtitle = "Olmak istediğin kişi bunu…", bottom = {
        PrimaryButton("Kaydet", {
            if (title.isBlank()) {
                Nav.toast("Önce cümleyi yaz")
                return@PrimaryButton
            }
            Store.saveStandard(
                base.copy(
                    title = title.trim(), why = why.trim(), area = Area.of(area), kind = kind,
                    days = if (mode == "daily") (1..7).toList() else days.ifEmpty { (1..7).toList() },
                    everyDays = if (mode == "every") every else 0, time = time,
                ),
            )
            Nav.pop()
        }, Modifier.fillMaxWidth(), icon = GelisioIcons.check)
    }) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Yapar", kind == "do", { kind = "do" }, icon = GelisioIcons.check)
            Chip("Yapmaz", kind == "dont", { kind = "dont" }, icon = GelisioIcons.ban)
        }
        GlassField(title, { title = it }, label = if (kind == "dont") "O kişi asla…" else "O kişi…", placeholder = if (kind == "dont") "Paketten doğrudan yemez" else "Her sabah 20 sayfa okur", singleLine = false, maxLength = 160)
        GlassField(why, { why = it }, label = "Neden / nasıl (bildirimde görünür)", placeholder = "Kısa not", singleLine = false, maxLength = 300)

        SectionTitle("Alan")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Area.entries.forEach { a -> Chip(a.label, area == a.key, { area = a.key }, icon = areaIcon(a)) }
        }

        SectionTitle("Sıklık")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Her gün", mode == "daily", { mode = "daily" })
            Chip("Belirli günler", mode == "days", { mode = "days" })
            Chip("Her N günde bir", mode == "every", { mode = "every" })
        }
        if (mode != "daily") {
            Text(if (mode == "every") "İzinli günler (ör. seans olmayan günler)" else "Günler", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
            DaysPicker(days) { days = it }
        }
        if (mode == "every") {
            GlassCard {
                Text("Kaç günde bir?", style = MaterialTheme.typography.titleSmall)
                Text("Son yaptığın günden bu kadar gün geçince listeye düşer; gecikirse sarı görünür.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                Stepper("$every gün", { every = (every - 1).coerceAtLeast(2) }, { every = (every + 1).coerceAtMost(60) })
            }
        }
        SectionTitle("Saat")
        Row(verticalAlignment = Alignment.CenterVertically) {
            TimeField("Hatırlatma (boşsa sadece taramalarda)", time, { time = it }, Modifier.weight(1f))
            if (time.isNotBlank()) {
                Spacer(Modifier.width(10.dp))
                Column {
                    Spacer(Modifier.height(20.dp))
                    IconGlassButton(GelisioIcons.close, { time = "" }, size = 44.dp, color = G.textSecondary)
                }
            }
        }

        if (existing != null) {
            SectionTitle("Son 30 gün")
            GlassCard {
                val window = (0 until 30).map { today.minusDays(it.toLong()) }
                val due = window.count { isDue(existing, sidx, it) && it.isBefore(today) }
                val kept = window.count { sidx.kept(existing.id, it) == true && it.isBefore(today) }
                Row {
                    BigNumber(if (due == 0) "—" else "${kept * 100 / due}%", "tutma oranı", Modifier.weight(1f), color = G.mint)
                    BigNumber("$kept/$due", "gün", Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                StdChain(existing, sidx, today, days = 28)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(if (existing.archived) "Arşivden çıkar" else "Arşivle", {
                    Store.saveStandard(existing.copy(archived = !existing.archived))
                    Nav.pop()
                }, Modifier.weight(1f))
                GlassButton("Sil", { confirmDel = true }, Modifier.weight(1f), icon = GelisioIcons.delete, color = G.critical)
            }
            if (existing.source.isNotBlank()) {
                Tag(if (existing.source == "kilo") "Kaynak: Kilo planı" else "Kaynak: Kombin ve bakım rehberi", G.lavender)
            }
        }
    }
    if (confirmDel && existing != null) {
        ConfirmDialog("Standardı sil", "Geçmiş kayıtları da silinir.", onConfirm = {
            Store.deleteStandard(existing.id)
            Nav.pop()
        }, onDismiss = { confirmDel = false })
    }
}
