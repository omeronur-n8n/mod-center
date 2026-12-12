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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.StyleGuide
import com.omeronur.gelisio.data.isDue
import com.omeronur.gelisio.data.seasonOf
import com.omeronur.gelisio.data.suggestOutfit
import com.omeronur.gelisio.data.wornWithin14
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.components.Chip
import com.omeronur.gelisio.ui.components.Divider
import com.omeronur.gelisio.ui.components.GIcon
import com.omeronur.gelisio.ui.components.GlassButton
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.IconBadge
import com.omeronur.gelisio.ui.components.PrimaryButton
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.components.Tag
import com.omeronur.gelisio.ui.components.pressable
import com.omeronur.gelisio.ui.components.trShort
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G
import java.time.LocalDate

@Composable
fun StyleScreen(asTab: Boolean = false) {
    val today = LocalDate.now()
    val outfits by Store.outfits.collectAsState()
    val profile by Store.profile.collectAsState()
    val stds by Store.standards.collectAsState()
    val sidx by Store.stdIndex.collectAsState()
    var season by rememberSaveable { mutableStateOf(seasonOf(today)) }
    var showAll by remember { mutableStateOf(false) }
    var mixTop by rememberSaveable { mutableStateOf(0) }

    val list = StyleGuide.list(season)
    val wornToday = outfits[today]?.takeIf { it.season == season }
    val idx = wornToday?.idx ?: suggestOutfit(season, list.size, outfits, today)
    val o = list[idx]

    fun wear(i: Int) {
        val prev = wornWithin14(season, i, outfits, today)
        Store.wearOutfit(today, season, i)
        stds.firstOrNull { it.metric == "outfit" }?.let { Store.setStd(it.id, today, true) }
        Nav.toast(if (prev != null) "Kural bozuldu: #${i + 1}'i ${prev.trShort()} giydin (2 hafta dolmadı)" else "#${i + 1} kaydedildi")
    }

    com.omeronur.gelisio.ui.Page(asTab, "Stil", subtitle = "Kombin ve bakım") {
        AvatarCard()
        GlassCard {
            Text(StyleGuide.goal, style = MaterialTheme.typography.titleSmall)
            Text(StyleGuide.rotationRule, style = MaterialTheme.typography.bodySmall)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Kış", season == "winter", { season = "winter" }, icon = GelisioIcons.evening)
            Chip("Yaz", season == "summer", { season = "summer" }, icon = GelisioIcons.morning)
        }
        WeatherCard { season = it }

        GlassCard(strong = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (wornToday != null) "BUGÜN GİYDİN" else "BUGÜNÜN KOMBİNİ", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = if (wornToday != null) G.mint else G.lavender)
                Tag("#${idx + 1} / ${list.size}", G.lavender)
            }
            Spacer(Modifier.height(10.dp))
            OutfitBody(o)
            PiecePhotos(listOf(o.top, o.bottom, o.shoes))
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (wornToday == null) {
                    PrimaryButton("Bunu giydim", { wear(idx) }, Modifier.weight(1f), icon = GelisioIcons.check)
                } else {
                    GlassButton("Geri al", { Store.clearOutfit(today) }, Modifier.weight(1f))
                }
                GlassButton(if (showAll) "Kapat" else "Başka seç", { showAll = !showAll }, Modifier.weight(1f))
            }
        }

        if (showAll) {
            list.forEachIndexed { i, x ->
                val prev = wornWithin14(season, i, outfits, today)
                GlassCard(onClick = { wear(i); showAll = false }, padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("#${i + 1}", style = MaterialTheme.typography.titleMedium, color = G.lavender)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${x.top} + ${x.bottom}", style = MaterialTheme.typography.titleSmall)
                            Text(listOf(x.shoes, x.place).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                        }
                        if (prev != null) Tag(prev.trShort(), G.warning)
                    }
                }
            }
        }

        val cat by com.omeronur.gelisio.data.Catalog.data.collectAsState()
        val ideas = cat.outfits.filter { it.season == season }
        if (ideas.isNotEmpty()) {
            SectionTitle("Yeni öneriler · internetten")
            Text(cat.notes["outfits"].orEmpty(), style = MaterialTheme.typography.bodySmall)
            val uri = androidx.compose.ui.platform.LocalUriHandler.current
            ideas.forEach { x ->
                GlassCard(padding = 16.dp) {
                    Text(x.name, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    listOf("Üst" to x.top, "Alt" to x.bottom, "Ayakkabı" to x.shoes, "Ek" to x.outer).filter { it.second.isNotBlank() }.forEach { (l, v) ->
                        Row(Modifier.padding(vertical = 3.dp)) {
                            Text(l.uppercase(com.omeronur.gelisio.ui.components.TR), Modifier.width(78.dp).padding(top = 2.dp), style = MaterialTheme.typography.labelSmall, color = G.lavender)
                            Text(v, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(x.why, style = MaterialTheme.typography.bodySmall)
                    if (x.buy.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { x.buy.forEach { Tag("Alınacak: $it", G.warning) } }
                    }
                    if (x.source.isNotBlank()) {
                        com.omeronur.gelisio.ui.components.TextAction(
                            "Kaynak: " + (runCatching { java.net.URI(x.source).host.removePrefix("www.") }.getOrNull() ?: "bağlantı"),
                            { runCatching { uri.openUri(x.source) } }, color = G.textSecondary,
                        )
                    }
                }
            }
        }

        UnwornCard(season)

        SectionTitle("Son 14 gün")
        GlassCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 13 downTo 0) {
                    val d = today.minusDays(i.toLong())
                    val w = outfits[d]
                    Box(
                        Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(6.dp))
                            .background(if (w == null) Color(0x0DFFFFFF) else if (w.season == "winter") G.lavender.copy(alpha = 0.35f) else G.mint.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (w == null) "" else "${w.idx + 1}", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Kutudaki sayı giyilen kombin. Aynı sayı 14 gün içinde iki kez görünmemeli.", style = MaterialTheme.typography.bodySmall, color = G.textTertiary)
        }

        SectionTitle("Karışım kontrolü")
        GlassCard {
            Text("Üstü seç:", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StyleGuide.mix.forEachIndexed { i, m -> Chip(m.top, mixTop == i, { mixTop = i }) }
            }
            Spacer(Modifier.height(12.dp))
            val m = StyleGuide.mix[mixTop]
            StyleGuide.bottoms.forEachIndexed { i, b ->
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val ok = m.ok[i]
                    Box(Modifier.size(26.dp).clip(CircleShape).background(if (ok) G.mint.copy(alpha = 0.2f) else G.critical.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                        GIcon(if (ok) GelisioIcons.check else GelisioIcons.close, size = 12.sp, color = if (ok) G.mint else G.critical)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(b, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (ok) G.text else G.textTertiary)
                    Text(if (ok) "uyar" else "giyme", style = MaterialTheme.typography.labelMedium, color = if (ok) G.mint else G.critical)
                }
            }
            Divider()
            Text("Ayakkabı: ${m.shoes}", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium)
            if (m.note.isNotBlank()) Text(m.note, style = MaterialTheme.typography.bodySmall, color = G.warning)
            Spacer(Modifier.height(8.dp))
            Text(StyleGuide.mixRule, style = MaterialTheme.typography.bodySmall)
        }

        SectionTitle("Bakım rutini")
        val care = stds.filter { it.area == com.omeronur.gelisio.data.Area.STYLE && !it.archived && it.metric != "outfit" }
        if (care.isEmpty()) GlassCard { Text("Bakım standartları silinmiş. Dönüşüm'den yeniden ekleyebilirsin.", style = MaterialTheme.typography.bodySmall) }
        care.sortedBy { if (isDue(it, sidx, today)) 0 else 1 }.forEach { s -> StandardRow(s, sidx, today, dueToday = isDue(s, sidx, today)) }

        Expandable("Giyim kuralları", GelisioIcons.shirt) { Pairs(StyleGuide.rules) }
        Expandable("Stil dışı parçaları kullanma", GelisioIcons.sparkles) {
            Text(StyleGuide.offStyleMethod, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            StyleGuide.offStyle.forEachIndexed { i, p ->
                Column(Modifier.padding(vertical = 6.dp)) {
                    Text("${p.piece} ${p.combo}", style = MaterialTheme.typography.titleSmall)
                    Text("${p.shoes} · ${p.note}", style = MaterialTheme.typography.bodySmall)
                }
                if (i < StyleGuide.offStyle.lastIndex) Divider()
            }
        }

        SectionTitle("Alışveriş listesi")
        GlassCard(padding = 10.dp) {
            StyleGuide.shopping.forEachIndexed { i, item ->
                val done = item.id in profile.shopDone
                Row(
                    Modifier.fillMaxWidth().pressable({
                        val next = if (done) profile.shopDone - item.id else profile.shopDone + item.id
                        Store.saveProfile(Store.profile.value.copy(shopDone = next))
                    }).padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(if (done) G.mint else Color(0x14FFFFFF)), contentAlignment = Alignment.Center) {
                        if (done) GIcon(GelisioIcons.check, size = 11.sp, color = G.onAccent)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(item.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (done) G.textTertiary else G.text)
                    Tag(item.priority, when (item.priority) { "Yüksek" -> G.critical; "Orta" -> G.warning; else -> G.textSecondary })
                }
                if (i < StyleGuide.shopping.lastIndex) Divider()
            }
        }

        SectionTitle("Sağlık notları")
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(GelisioIcons.warning, G.warning, size = 32.dp)
                Spacer(Modifier.width(12.dp))
                Text("Tıraş ve kontur görevleri yalnızca Pzt, Çar, Cum listeye düşer.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Pairs(StyleGuide.health)
        }
    }
}

@Composable
private fun OutfitBody(o: com.omeronur.gelisio.data.Outfit) {
    listOf("Üst" to o.top, "Alt" to o.bottom, "Ayakkabı" to o.shoes).forEach { (label, text) ->
        Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
            Text(label.uppercase(com.omeronur.gelisio.ui.components.TR), Modifier.width(78.dp).padding(top = 3.dp), style = MaterialTheme.typography.labelSmall, color = G.lavender)
            Text(text, style = MaterialTheme.typography.titleMedium)
        }
    }
    if (o.place.isNotBlank()) {
        Spacer(Modifier.height(4.dp))
        Text("Ortam: ${o.place}", style = MaterialTheme.typography.bodySmall)
    }
}
