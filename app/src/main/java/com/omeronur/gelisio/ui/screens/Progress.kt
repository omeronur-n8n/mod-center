@file:OptIn(ExperimentalLayoutApi::class)

package com.omeronur.gelisio.ui.screens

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omeronur.gelisio.data.AvatarCfg
import com.omeronur.gelisio.data.LANG_SUGGESTIONS
import com.omeronur.gelisio.data.allLangs
import com.omeronur.gelisio.data.flagFor
import com.omeronur.gelisio.data.LangLog
import com.omeronur.gelisio.data.SPEAKING_PREP
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.StyleGuide
import com.omeronur.gelisio.data.TR_DAYS
import com.omeronur.gelisio.data.applySuggestion
import com.omeronur.gelisio.data.badges
import com.omeronur.gelisio.data.langCfg
import com.omeronur.gelisio.data.langMinutes
import com.omeronur.gelisio.data.langStreak
import com.omeronur.gelisio.data.seasonOf
import com.omeronur.gelisio.data.suggestOutfit
import com.omeronur.gelisio.data.weekReport
import com.omeronur.gelisio.data.weekStart
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Screen
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.components.Avatar
import com.omeronur.gelisio.ui.components.BigNumber
import com.omeronur.gelisio.ui.components.Chip
import com.omeronur.gelisio.ui.components.DaysPicker
import com.omeronur.gelisio.ui.components.Divider
import com.omeronur.gelisio.ui.components.GlassButton
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.GlassField
import com.omeronur.gelisio.ui.components.IconBadge
import com.omeronur.gelisio.ui.components.IconGlassButton
import com.omeronur.gelisio.ui.components.PrimaryButton
import com.omeronur.gelisio.ui.components.ProgressRing
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.components.Stepper
import com.omeronur.gelisio.ui.components.Tag
import com.omeronur.gelisio.ui.components.TimeField
import com.omeronur.gelisio.ui.components.ToggleRow
import com.omeronur.gelisio.ui.components.pressable
import com.omeronur.gelisio.ui.components.trShort
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G
import java.time.LocalDate
import kotlin.math.roundToInt

/* ---------------- Avatar kartı ---------------- */

/** Kilo: 0 = hedef, 1 = başlangıç. */
fun heaviness(kg: Double, start: Double, target: Double): Float =
    if (start <= target) 0f else ((kg - target) / (start - target)).toFloat().coerceIn(0f, 1.2f)

@Composable
fun AvatarCard(compareTarget: Boolean = true) {
    val today = LocalDate.now()
    val profile by Store.profile.collectAsState()
    val weights by Store.weights.collectAsState()
    val outfits by Store.outfits.collectAsState()
    val season = seasonOf(today)
    val list = StyleGuide.list(season)
    val idx = outfits[today]?.idx ?: suggestOutfit(season, list.size, outfits, today)
    val o = list[idx]
    val kg = weights.lastOrNull()?.kg ?: profile.startKg
    GlassCard(strong = true, onClick = { Nav.push(Screen.AvatarEdit) }) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(profile.avatar, heaviness(kg, profile.startKg, profile.targetKg), o.top, o.bottom, o.shoes, size = if (compareTarget) 120.dp else 150.dp)
                Text("Şimdi · ${"%.1f".format(kg).replace('.', ',')} kg", style = MaterialTheme.typography.labelMedium)
                Text("#${idx + 1} ${if (outfits[today] != null) "giydin" else "bugünün kombini"}", style = MaterialTheme.typography.labelSmall, color = G.textSecondary)
            }
            if (compareTarget) {
                Column(Modifier.weight(1f).alpha(0.9f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Avatar(profile.avatar, 0f, list[0].top, list[0].bottom, list[0].shoes, size = 120.dp)
                    Text("Hedef · ${"%.0f".format(profile.targetKg)} kg", style = MaterialTheme.typography.labelMedium, color = G.mint)
                    Text("#1 hedef görünüm", style = MaterialTheme.typography.labelSmall, color = G.textSecondary)
                }
            }
        }
    }
}

@Composable
fun AvatarEditScreen() {
    val profile by Store.profile.collectAsState()
    val a = profile.avatar
    val save = { x: AvatarCfg -> Store.saveProfile(Store.profile.value.copy(avatar = x)) }
    SubPage("Avatar", subtitle = "Fotoğraf saklanmaz; bu ayarlardan çizilir") {
        AvatarCard(compareTarget = true)
        SectionTitle("Ten")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("#F2D0B8", "#E6BC9E", "#D9A889", "#C08A6A", "#9C6A4E").forEach { c -> Swatch(c, a.skin == c) { save(a.copy(skin = c)) } }
        }
        SectionTitle("Saç ve sakal")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("#241A16", "#3B2A22", "#5A4030", "#7A5A40", "#8F8A85").forEach { c -> Swatch(c, a.hair == c) { save(a.copy(hair = c)) } }
        }
        GlassCard {
            ToggleRow("Gözlük", a.glasses, { save(a.copy(glasses = it)) }, "İnce yuvarlak metal çerçeve")
            Divider()
            ToggleRow("Sakal ve bıyık", a.beard, { save(a.copy(beard = it)) })
        }
        Text("Gövde genişliği son tartına, kıyafet renkleri günün kombinine göre değişir. Kilo verdikçe avatar da incelir.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Swatch(hex: String, selected: Boolean, onClick: () -> Unit) {
    val c = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color.Gray)
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(if (selected) G.mint else Color(0x22FFFFFF)).pressable(onClick).padding(if (selected) 3.dp else 2.dp),
        contentAlignment = Alignment.Center,
    ) { Box(Modifier.size(34.dp).clip(CircleShape).background(c)) }
}

/* ---------------- Diller ---------------- */

@Composable
fun LanguagesScreen() {
    val today = LocalDate.now()
    val profile by Store.profile.collectAsState()
    val logs by Store.langLogs.collectAsState()
    val sessionDay = today.dayOfWeek.value in profile.dialysisDays
    val enCourseToday = today.dayOfWeek.value in langCfg(profile, "en").courseDays
    var editing by rememberSaveable { mutableStateOf<String?>(null) }

    SubPage("Diller", subtitle = "${langMinutes(logs, null, weekStart(today), today)} dk bu hafta · seri ${langStreak(logs, null, today)} gün") {
        if (sessionDay) {
            GlassCard(strong = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(GelisioIcons.timer, G.mint)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Seans günü: 3 saat dil", style = MaterialTheme.typography.titleMedium)
                        Text("90 dk Rusça + 90 dk İngilizce. Seans bitince ikisini birden kaydet.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(10.dp))
                PrimaryButton("Seans dilini kaydet (2 × 90 dk)", {
                    Store.addLangLog(LangLog(lang = "ru", date = today, minutes = 90, kind = "seans"))
                    Store.addLangLog(LangLog(lang = "en", date = today, minutes = 90, kind = "seans"))
                    Store.standards.value.firstOrNull { it.id == "seed_l_session" }?.let { Store.setStd(it.id, today, true) }
                    Nav.toast("3 saat dil kaydedildi")
                }, Modifier.fillMaxWidth(), icon = GelisioIcons.check)
            }
        }
        StudyPlanTodayCard()
        if (com.omeronur.gelisio.data.StudyPlan.current(today) == null) GlassButton("Dil planı · 13 hafta (Rusça + İngilizce)", { Nav.push(Screen.StudyPlan) }, Modifier.fillMaxWidth(), color = G.lavender)
        allLangs(profile).forEach { def ->
            val cfg = langCfg(profile, def.key)
            val todayMin = langMinutes(logs, def.key, today, today)
            val week = langMinutes(logs, def.key, weekStart(today), today)
            GlassCard(strong = todayMin >= cfg.goalMin && cfg.active) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(if (cfg.goalMin == 0) 0f else todayMin.toFloat() / cfg.goalMin, diameter = 58.dp, strokeWidth = 6.dp) {
                        Text(def.flag, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(def.label + if (!cfg.active) " · beklemede" else "", style = MaterialTheme.typography.titleMedium)
                        Text("Bugün $todayMin/${cfg.goalMin} dk · hafta $week dk · seri ${langStreak(logs, def.key, today)}", style = MaterialTheme.typography.bodySmall)
                        val level = cfg.level.ifBlank { def.defaults.level }
                        if (level.isNotBlank()) Text(level, style = MaterialTheme.typography.labelSmall, color = G.lavender)
                        if (cfg.courseDays.isNotEmpty()) Text("Kurs: " + cfg.courseDays.joinToString(" ") { TR_DAYS[it - 1] } + if (cfg.courseTime.isNotBlank()) " · ${cfg.courseTime}" else "", style = MaterialTheme.typography.labelSmall, color = G.textSecondary)
                    }
                    IconGlassButton(GelisioIcons.settings, { editing = if (editing == def.key) null else def.key }, size = 36.dp, color = G.textSecondary)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 20, 30).forEach { m ->
                        GlassButton("+$m dk", {
                            Store.addLangLog(LangLog(lang = def.key, date = today, minutes = m, kind = "çalışma"))
                            Store.standards.value.firstOrNull { it.id == "seed_l_daily" && !sessionDay }?.let { if (todayMin + m >= 20) Store.setStd(it.id, today, true) }
                            Nav.toast("${def.label} +$m dk")
                        }, Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(6.dp))
                val cards = Store.words.collectAsState().value.filter { it.lang == def.key }
                val dueCards = cards.count { !it.due.isAfter(today) }
                GlassButton(
                    if (cards.isEmpty()) "Kelime kartları ve konuşma" else "Kartlar · ${cards.size} kart · bugün $dueCards tekrar",
                    { Nav.push(Screen.Vocab(def.key)) }, Modifier.fillMaxWidth(), color = G.lavender,
                )
                Spacer(Modifier.height(6.dp))
                val lp = com.omeronur.gelisio.data.LifeSettings.langPlan(Store.settings.collectAsState().value, def.key)
                GlassButton("Dil planı · ${lp.level} → ${lp.target} · beceriler, yol haritası", { Nav.push(Screen.LangDetail(def.key)) }, Modifier.fillMaxWidth(), color = G.lavender)
                if (def.key == "ot") {
                    Spacer(Modifier.height(6.dp))
                    GlassButton("Harf ve kelime alıştırması", { Nav.push(Screen.Ottoman) }, Modifier.fillMaxWidth(), color = G.lavender)
                }
                Spacer(Modifier.height(6.dp))
                Text(def.tip, style = MaterialTheme.typography.bodySmall, color = G.textTertiary)
                if (editing == def.key) {
                    Spacer(Modifier.height(10.dp))
                    Divider()
                    ToggleRow("Aktif", cfg.active, { Store.saveLang(def.key, cfg.copy(active = it)) })
                    Text("Günlük hedef", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                    Stepper("${cfg.goalMin} dk", { Store.saveLang(def.key, cfg.copy(goalMin = (cfg.goalMin - 5).coerceAtLeast(5))) }, { Store.saveLang(def.key, cfg.copy(goalMin = cfg.goalMin + 5)) })
                    Spacer(Modifier.height(8.dp))
                    Text("Kurs günleri", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TR_DAYS.forEachIndexed { i, d ->
                            val day = i + 1
                            Chip(d, day in cfg.courseDays, {
                                Store.saveLang(def.key, cfg.copy(courseDays = if (day in cfg.courseDays) cfg.courseDays - day else (cfg.courseDays + day).sorted()))
                            })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TimeField("Kurs saati", cfg.courseTime, { Store.saveLang(def.key, cfg.copy(courseTime = it)) })
                    if (cfg.custom) {
                        Spacer(Modifier.height(8.dp))
                        GlassButton("${def.label} dilini kaldır", {
                            Store.removeLang(def.key); editing = null
                            Nav.toast("${def.label} kaldırıldı; geçmiş kayıtlar istatistikte kalır")
                        }, Modifier.fillMaxWidth(), color = G.warning)
                    }
                }
            }
        }

        LangAddCard(profile.langs.values.filter { it.custom }.map { it.label.lowercase() })

        SectionTitle("İngilizce konuşma hazırlığı" + if (enCourseToday) " · bugün kurs var" else "")
        GlassCard(strong = enCourseToday) {
            Text("Speaking bölümünde kaybolmamak için dersten önce 10 dakika:", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(6.dp))
            SPEAKING_PREP.forEachIndexed { i, s -> Bullet("${i + 1}. $s") }
            if (enCourseToday) {
                Spacer(Modifier.height(8.dp))
                PrimaryButton("Hazırlandım", {
                    Store.standards.value.firstOrNull { it.id == "seed_l_speak" }?.let { Store.setStd(it.id, today, true) }
                    Store.addLangLog(LangLog(lang = "en", date = today, minutes = 10, kind = "konuşma hazırlığı"))
                    Nav.toast("Hazırsın. Derste bir kez gönüllü konuş.")
                }, Modifier.fillMaxWidth(), icon = GelisioIcons.check)
            } else {
                Text("İngilizce kurs günlerini ayarlardan seç; o günler hatırlatma gelir.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
            }
        }

        if (logs.isNotEmpty()) {
            SectionTitle("Son kayıtlar")
            GlassCard(padding = 10.dp) {
                logs.take(8).forEachIndexed { i, l ->
                    val def = allLangs(profile).firstOrNull { it.key == l.lang }
                    Row(Modifier.fillMaxWidth().pressable(null, onLongClick = { Store.deleteLangLog(l.id) }).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${def?.flag ?: ""} ${def?.label ?: l.lang}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text("${l.date.trShort()} · ${l.minutes} dk", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                    }
                    if (i < minOf(logs.size, 8) - 1) Divider()
                }
            }
            Text("Silmek için kayda uzun bas.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
        }
    }
}

/** Yeni dil ekleme: hızlı öneriler ya da serbest ad + günlük hedef. */
@Composable
private fun LangAddCard(existing: List<String>) {
    var name by rememberSaveable { mutableStateOf("") }
    var goal by rememberSaveable { mutableStateOf(15) }
    val taken = existing + listOf("rusça", "ingilizce", "arapça", "osmanlıca")
    SectionTitle("Dil ekle")
    GlassCard {
        GlassField(name, { name = it }, label = "Dil adı", placeholder = "Örn. Almanca", maxLength = 30)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LANG_SUGGESTIONS.filter { it.first.lowercase() !in taken }.forEach { (n, f) -> Chip("$f $n", name.equals(n, true), { name = n }) }
        }
        Spacer(Modifier.height(8.dp))
        Text("Günlük hedef", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
        Stepper("$goal dk", { goal = (goal - 5).coerceAtLeast(5) }, { goal += 5 })
        Spacer(Modifier.height(10.dp))
        val clean = name.trim().replaceFirstChar { it.titlecase() }
        val dup = clean.lowercase() in taken
        PrimaryButton(if (dup) "$clean zaten listede" else "Dili ekle", {
            Store.addLang(clean, flagFor(clean), goal)
            Nav.toast("$clean eklendi · günlük $goal dk")
            name = ""; goal = 15
        }, Modifier.fillMaxWidth(), icon = GelisioIcons.add, enabled = clean.isNotBlank() && !dup)
    }
}

/* ---------------- Haftalık rapor ---------------- */

@Composable
fun ReportScreen(weeksAgo: Int) {
    val today = LocalDate.now()
    var back by rememberSaveable { mutableStateOf(weeksAgo) }
    val habits by Store.habits.collectAsState()
    val logs by Store.logIndex.collectAsState()
    val stds by Store.standards.collectAsState()
    val sidx by Store.stdIndex.collectAsState()
    val weights by Store.weights.collectAsState()
    val bodyDays by Store.bodyDays.collectAsState()
    val lang by Store.langLogs.collectAsState()
    val r = remember(back, habits, logs, stds, sidx, weights, bodyDays, lang) {
        weekReport(today.minusWeeks(back.toLong()), today, habits, logs, stds, sidx, weights, bodyDays, lang)
    }
    val pct = { f: Float? -> f?.let { "${(it * 100).roundToInt()}%" } ?: "—" }

    SubPage("Haftalık rapor", subtitle = "${r.start.trShort()} – ${r.end.trShort()}", actions = {
        IconGlassButton(GelisioIcons.back, { back++ }, size = 38.dp, color = G.textSecondary)
        if (back > 0) IconGlassButton(GelisioIcons.forward, { back-- }, size = 38.dp, color = G.textSecondary)
    }) {
        GlassCard(strong = true) {
            Text("O KİŞİ SKORU", style = MaterialTheme.typography.labelSmall, color = G.lavender)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(pct(r.avgScore), style = MaterialTheme.typography.displayLarge)
                Spacer(Modifier.width(12.dp))
                val diff = if (r.avgScore != null && r.prevScore != null) ((r.avgScore - r.prevScore) * 100).roundToInt() else null
                if (diff != null) Text((if (diff >= 0) "▲ " else "▼ ") + "${kotlin.math.abs(diff)} puan geçen haftaya göre", Modifier.padding(bottom = 10.dp),
                    style = MaterialTheme.typography.bodySmall, color = if (diff >= 0) G.mint else G.warning)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Kilo", r.weight?.let { "%.1f".format(it).replace('.', ',') } ?: "—",
                if (r.weight != null && r.weightPrev != null) "%+.1f kg".format(r.weight - r.weightPrev).replace('.', ',') else "hafta ortalaması", Modifier.weight(1f))
            Stat("Protein", "${r.proteinDays}/7", "hedef ≥5 gün", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Adım", if (r.stepsAvg > 0) "%,d".format(r.stepsAvg).replace(',', '.') else "—", "${r.stepDays} günlük ortalama", Modifier.weight(1f))
            Stat("Dil", "${r.langMin} dk", if (r.langPrev > 0) "geçen hafta ${r.langPrev} dk" else "bu hafta", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Hareket rutini", "${r.routineDays} gün", "yormayan rutin", Modifier.weight(1f))
            Stat("4 öğün plandan", "${r.mealsFull} gün", "Beslenme", Modifier.weight(1f))
        }

        SectionTitle("En çok kaçırılan 3")
        GlassCard {
            if (r.missed.isEmpty()) Text("Bu hafta kaçırılan yok. Böyle devam.", style = MaterialTheme.typography.bodyMedium, color = G.mint)
            r.missed.forEachIndexed { i, m ->
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", style = MaterialTheme.typography.titleLarge, color = G.lavender)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                        Text("${m.kept}/${m.due} gün", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("%${(m.rate * 100).roundToInt()}", style = MaterialTheme.typography.titleMedium, color = if (m.rate < 0.5f) G.warning else G.text)
                }
                if (i < r.missed.lastIndex) Divider()
            }
        }

        SectionTitle("Gelecek hafta neyi küçültmeli")
        GlassCard(strong = r.suggestion != null) {
            val s = r.suggestion
            if (s == null) {
                Text("Küçültülecek bir şey yok. Bir standardı büyütmeyi düşün ya da olduğu gibi koru.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(s.text, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(12.dp))
                val applied = applySuggestion(s)
                if (applied != null) {
                    PrimaryButton("Uygula", {
                        Store.saveStandard(applied)
                        Nav.toast("Küçültüldü. Kolay olan yapılır.")
                    }, Modifier.fillMaxWidth(), icon = GelisioIcons.check)
                } else {
                    GlassButton("Standardı düzenle", { s.standard?.let { Nav.push(Screen.StandardEditor(it.id)) } }, Modifier.fillMaxWidth(), icon = GelisioIcons.edit)
                }
            }
        }
        PartnerShare(r)
        val ctxShare = androidx.compose.ui.platform.LocalContext.current
        GlassButton("Raporu görsel olarak paylaş", { shareReportImage(ctxShare, r) }, Modifier.fillMaxWidth(), icon = GelisioIcons.forward)
        GlassButton("Rozetler", { Nav.push(Screen.Badges) }, Modifier.fillMaxWidth(), icon = GelisioIcons.levelUp)
    }
}

@Composable
private fun Stat(label: String, value: String, sub: String, modifier: Modifier) {
    GlassCard(modifier, padding = 14.dp) {
        Text(label.uppercase(com.omeronur.gelisio.ui.components.TR), style = MaterialTheme.typography.labelSmall, color = G.textSecondary)
        Text(value, style = MaterialTheme.typography.headlineMedium)
        Text(sub, style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}

/* ---------------- Rozetler ---------------- */

@Composable
fun BadgesScreen() {
    val today = LocalDate.now()
    val habits by Store.habits.collectAsState()
    val logs by Store.logIndex.collectAsState()
    val stds by Store.standards.collectAsState()
    val sidx by Store.stdIndex.collectAsState()
    val weights by Store.weights.collectAsState()
    val lang by Store.langLogs.collectAsState()
    val profile by Store.profile.collectAsState()
    val list = remember(habits, logs, stds, sidx, weights, lang) { badges(today, habits, logs, stds, sidx, weights, profile.startKg, lang) }
    // Yeni kazanılanları bir kez kaydet ve kutla
    LaunchedEffect(list.count { it.earned }) {
        val newly = list.filter { it.earned && it.id !in profile.badges }
        if (newly.isNotEmpty()) {
            Store.saveProfile(Store.profile.value.copy(badges = profile.badges + newly.associate { it.id to today.toString() }))
            Nav.toast("Yeni rozet: ${newly.first().title}")
        }
    }
    SubPage("Rozetler", subtitle = "${list.count { it.earned }}/${list.size} kazanıldı") {
        Text("Rozet eğlence; asıl ödül her gün o kişi olmak.", style = MaterialTheme.typography.bodySmall)
        list.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { b ->
                    GlassCard(Modifier.weight(1f).alpha(if (b.earned) 1f else 0.55f), padding = 12.dp, strong = b.earned) {
                        Text(b.icon, Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(4.dp))
                        Text(b.title, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, maxLines = 1)
                        Text(if (b.earned) (profile.badges[b.id]?.let { LocalDate.parse(it).trShort() } ?: "kazanıldı") else "${b.progress.coerceAtMost(b.goal)}/${b.goal}",
                            Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelSmall, color = if (b.earned) G.mint else G.textSecondary, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)).background(Color(0x14FFFFFF))) {
                            Box(Modifier.fillMaxWidth((b.progress.toFloat() / b.goal).coerceIn(0f, 1f)).height(4.dp).clip(RoundedCornerShape(50)).background(G.mint))
                        }
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        GlassCard {
            list.forEach { b ->
                Row(Modifier.padding(vertical = 5.dp)) {
                    Text(b.icon, Modifier.width(30.dp))
                    Text("${b.title}: ${b.desc}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
