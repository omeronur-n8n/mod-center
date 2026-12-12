package com.omeronur.gelisio.ui.screens

import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.omeronur.gelisio.data.Grade
import com.omeronur.gelisio.data.LangLog
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.VocabCard
import com.omeronur.gelisio.data.allLangs
import com.omeronur.gelisio.data.langTag
import com.omeronur.gelisio.data.review
import com.omeronur.gelisio.data.scoreSpeech
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Screen
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.components.Chip
import com.omeronur.gelisio.ui.components.Divider
import com.omeronur.gelisio.ui.components.GlassButton
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.GlassField
import com.omeronur.gelisio.ui.components.PrimaryButton
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.components.TextAction
import com.omeronur.gelisio.ui.components.pressable
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G
import java.time.LocalDate
import java.util.Locale

/** Sesli okuma: ekran açıkken tek motor. */
@Composable
fun rememberTts(): TextToSpeech? {
    val ctx = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        val t = TextToSpeech(ctx) { }
        tts = t
        onDispose { t.stop(); t.shutdown() }
    }
    return tts
}

fun TextToSpeech.say(text: String, tag: String?): Boolean {
    if (tag == null) return false
    val r = setLanguage(Locale.forLanguageTag(tag))
    if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) return false
    speak(text, TextToSpeech.QUEUE_FLUSH, null, "g")
    return true
}

private fun langLabel(key: String) = allLangs(Store.profile.value).firstOrNull { it.key == key }?.let { "${it.flag} ${it.label}" } ?: key
private fun tagOf(key: String) = langTag(key, allLangs(Store.profile.value).firstOrNull { it.key == key }?.label.orEmpty())

/** Dilin kart destesi: bugünkü tekrar, konuşma pratiği, kart ekleme ve liste. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VocabScreen(lang: String) {
    val words by Store.words.collectAsState()
    val today = LocalDate.now()
    val deck = words.filter { it.lang == lang }
    val due = deck.filter { !it.due.isAfter(today) }
    val sentences = deck.filter { it.isSentence }
    var front by rememberSaveable { mutableStateOf("") }
    var back by rememberSaveable { mutableStateOf("") }
    var showAll by rememberSaveable { mutableStateOf(false) }
    val tts = rememberTts()

    SubPage("Kartlar · ${langLabel(lang)}", subtitle = "${deck.size} kart · bugün ${due.size} tekrar") {
        GlassCard(strong = true) {
            Text(if (due.isEmpty()) "Bugünlük tekrar bitti" else "${due.size} kart seni bekliyor", style = MaterialTheme.typography.titleMedium)
            Text("Unutmak üzere olduğun kartlar öne gelir; bildiklerin seyrekleşir.", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(10.dp))
            PrimaryButton("Tekrara başla", { Nav.push(Screen.VocabReview(lang)) }, Modifier.fillMaxWidth(), enabled = due.isNotEmpty(), icon = GelisioIcons.play)
            Spacer(Modifier.height(8.dp))
            GlassButton(
                "Konuşma pratiği (${sentences.size} cümle)", { Nav.push(Screen.SpeakPractice(lang)) },
                Modifier.fillMaxWidth(), enabled = tagOf(lang) != null, color = G.lavender,
            )
            if (tagOf(lang) == null) Text("Bu dil için konuşma tanıma yok.", style = MaterialTheme.typography.bodySmall)
        }

        SectionTitle("Kart ekle")
        GlassCard {
            GlassField(front, { front = it }, label = "Kelime ya da cümle", placeholder = if (lang == "en") "I'd like to ask a question" else "")
            Spacer(Modifier.height(8.dp))
            GlassField(back, { back = it }, label = "Anlamı", placeholder = "Türkçesi / notun")
            Spacer(Modifier.height(10.dp))
            PrimaryButton("Ekle", {
                Store.saveWord(VocabCard(lang = lang, front = front, back = back))
                front = ""; back = ""
                Nav.toast("Kart eklendi")
            }, Modifier.fillMaxWidth(), enabled = front.isNotBlank(), icon = GelisioIcons.add)
            Text(
                "İpucu: Okunuo, Chrome ya da herhangi bir uygulamada metni seçip menüden \"Gelisio'ya kelime ekle\"ye dokun.",
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp),
            )
        }

        if (deck.isNotEmpty()) {
            SectionTitle("Deste", action = if (showAll) "Daralt" else "Tümü", onAction = { showAll = !showAll })
            GlassCard(padding = 8.dp) {
                val list = deck.sortedBy { it.due }.let { if (showAll) it else it.take(8) }
                list.forEachIndexed { i, c ->
                    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c.front, style = MaterialTheme.typography.titleSmall)
                            if (c.back.isNotBlank()) Text(c.back, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            if (!c.due.isAfter(today)) "bugün" else "${java.time.temporal.ChronoUnit.DAYS.between(today, c.due)} g",
                            style = MaterialTheme.typography.labelSmall, color = G.textSecondary,
                        )
                        TextAction("🔊", { tts?.say(c.front, tagOf(lang)) })
                        TextAction("Sil", { Store.deleteWord(c.id) }, color = G.textTertiary)
                    }
                    if (i < list.lastIndex) Divider()
                }
            }
        }
    }
}

/** Tekrar oturumu: ön yüz → çevir → Tekrar/Zor/İyi/Kolay. */
@Composable
fun VocabReviewScreen(lang: String) {
    val words by Store.words.collectAsState()
    val today = LocalDate.now()
    // Oturum başındaki sıra sabit kalır; "Tekrar" denen kart sona eklenir
    var queue by remember { mutableStateOf(words.filter { it.lang == lang && !it.due.isAfter(today) }.shuffled().map { it.id }) }
    var revealed by remember { mutableStateOf(false) }
    var reviewed by remember { mutableIntStateOf(0) }
    val started = remember { System.currentTimeMillis() }
    val tts = rememberTts()
    val current = queue.firstOrNull()?.let { id -> words.firstOrNull { it.id == id } }

    fun finish() {
        val mins = ((System.currentTimeMillis() - started) / 60_000).toInt().coerceAtLeast(1)
        if (reviewed > 0) Store.addLangLog(LangLog(lang = lang, date = today, minutes = mins, words = reviewed, kind = "kart"))
        Nav.pop()
    }

    SubPage("Tekrar · ${langLabel(lang)}", subtitle = "${queue.size} kart kaldı · $reviewed tekrar") {
        if (current == null) {
            GlassCard(strong = true) {
                Text("Bitti", style = MaterialTheme.typography.headlineMedium)
                Text("$reviewed kart tekrar edildi.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                PrimaryButton("Kaydet ve çık", { finish() }, Modifier.fillMaxWidth(), icon = GelisioIcons.check)
            }
            return@SubPage
        }
        GlassCard(strong = true, onClick = { revealed = true }) {
            Text(current.front, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp))
            if (revealed) {
                Divider()
                Text(current.back.ifBlank { "(anlam girilmemiş)" }, style = MaterialTheme.typography.titleMedium, color = G.lavender,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp))
            } else {
                Text("Hatırlamaya çalış, sonra dokun", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("🔊 Dinle", { tts?.say(current.front, tagOf(lang)) }, Modifier.weight(1f))
            if (!revealed) PrimaryButton("Göster", { revealed = true }, Modifier.weight(1f))
        }
        if (revealed) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Grade.entries.forEach { g ->
                    GlassButton(g.label, {
                        Store.saveWord(current.review(g, today))
                        reviewed++
                        revealed = false
                        queue = queue.drop(1).let { if (g == Grade.AGAIN) it + current.id else it }
                    }, Modifier.weight(1f), color = if (g == Grade.AGAIN) G.critical else if (g == Grade.EASY) G.mint else G.text)
                }
            }
        }
        TextAction("Oturumu bitir", { finish() }, color = G.textSecondary)
    }
}

/** Konuşma pratiği: cümleyi dinle → söyle → kelime kelime puan. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeakPracticeScreen(lang: String) {
    val ctx = LocalContext.current
    val words by Store.words.collectAsState()
    val today = LocalDate.now()
    val tag = tagOf(lang)
    val pool = remember(words) { words.filter { it.lang == lang && it.isSentence }.shuffled() }
    var idx by remember { mutableIntStateOf(0) }
    var custom by rememberSaveable { mutableStateOf("") }
    var heard by remember { mutableStateOf<String?>(null) }
    var attempts by remember { mutableIntStateOf(0) }
    var best by remember { mutableIntStateOf(0) }
    val started = remember { System.currentTimeMillis() }
    val tts = rememberTts()
    val target = custom.trim().ifBlank { pool.getOrNull(idx % pool.size.coerceAtLeast(1))?.front.orEmpty() }
    val meaning = if (custom.isBlank()) pool.getOrNull(idx % pool.size.coerceAtLeast(1))?.back.orEmpty() else ""

    val recognizer = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val list = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        // Tanıyıcının birkaç tahmininden en iyi eşleşeni al
        heard = list?.maxByOrNull { scoreSpeech(target, it).pct }
        heard?.let { h -> attempts++; best = maxOf(best, scoreSpeech(target, h).pct) }
    }

    fun listen() {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, target)
        runCatching { recognizer.launch(i) }.onFailure { Nav.toast("Telefonda konuşma tanıma yok") }
    }

    fun leave() {
        val mins = ((System.currentTimeMillis() - started) / 60_000).toInt()
        if (attempts > 0 && mins >= 1) Store.addLangLog(LangLog(lang = lang, date = today, minutes = mins, kind = "konuşma"))
        Nav.pop()
    }

    SubPage("Konuşma · ${langLabel(lang)}", subtitle = if (attempts > 0) "$attempts deneme · en iyi %$best" else "Dinle, tekrar et, puanını gör") {
        if (pool.isEmpty() && custom.isBlank()) {
            GlassCard {
                Text("Desteye cümle ekle", style = MaterialTheme.typography.titleMedium)
                Text("3 ve daha uzun kelimelik kartlar konuşma pratiğine girer. Ya da aşağıya bir cümle yaz.", style = MaterialTheme.typography.bodySmall)
            }
        }
        GlassField(custom, { custom = it; heard = null }, label = "Kendi cümlen (isteğe bağlı)", placeholder = "Dersteki konu için bir cümle", singleLine = false)
        if (target.isNotBlank()) {
            GlassCard(strong = true) {
                Text(target, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp))
                if (meaning.isNotBlank()) Text(meaning, style = MaterialTheme.typography.bodyMedium, color = G.lavender, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("🔊 Dinle", {
                    if (tts?.say(target, tag) != true) Nav.toast("Telefonda bu dilin sesi yok (Ayarlar → Metin okuma)")
                }, Modifier.weight(1f))
                PrimaryButton("🎤 Söyle", { listen() }, Modifier.weight(1f))
            }
            heard?.let { h ->
                val sc = scoreSpeech(target, h)
                GlassCard {
                    Text("%${sc.pct}", style = MaterialTheme.typography.displaySmall, color = if (sc.pct >= 80) G.mint else if (sc.pct >= 50) G.warning else G.critical)
                    Text(
                        buildAnnotatedString {
                            sc.words.forEach { (w, ok) ->
                                withStyle(SpanStyle(color = if (ok) G.text else G.critical, fontWeight = if (ok) FontWeight.Normal else FontWeight.Bold)) { append(w) }
                                append(' ')
                            }
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Duyulan: $h", style = MaterialTheme.typography.bodySmall)
                    Text(
                        when {
                            sc.pct >= 90 -> "Çok iyi. Bir sonrakine geç."
                            sc.pct >= 60 -> "Kırmızı kelimeleri dinle ve tekrar et."
                            else -> "Önce dinle, sonra yavaş ve parça parça söyle."
                        },
                        style = MaterialTheme.typography.bodySmall, color = G.textSecondary,
                    )
                }
            }
            if (custom.isBlank() && pool.size > 1) {
                GlassButton("Sonraki cümle", { idx++; heard = null }, Modifier.fillMaxWidth(), icon = GelisioIcons.forward)
            }
        }
        TextAction("Bitir", { leave() }, color = G.textSecondary)
    }
}

/** Seçili metni kart olarak ekleme (AddWordActivity) için doğrudan Firestore yazımı. */
fun addWordDirect(ctx: Context, lang: String, front: String, back: String, done: (Boolean) -> Unit) {
    val uid = runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
    if (uid == null) return done(false)
    val col = com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(uid).collection("words")
    val today = LocalDate.now().toString()
    col.document().set(
        mapOf("lang" to lang, "front" to front.trim(), "back" to back.trim(), "due" to today, "interval" to 0, "reps" to 0, "lapses" to 0, "createdAt" to today),
    )
    // Çevrimdışı önbelleğe hemen yazılır; sunucu onayını beklemeye gerek yok
    done(true)
}
