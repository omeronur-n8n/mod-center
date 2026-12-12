package com.omeronur.gelisio

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.FirebaseApp
import com.omeronur.gelisio.data.LANGS
import com.omeronur.gelisio.ui.components.Chip
import com.omeronur.gelisio.ui.components.GlassField
import com.omeronur.gelisio.ui.screens.addWordDirect
import com.omeronur.gelisio.ui.theme.G
import com.omeronur.gelisio.ui.theme.GelisioTheme

/** Herhangi bir uygulamada seçilen metni kelime kartı olarak ekler (Android metin seçimi menüsü). */
class AddWordActivity : ComponentActivity() {
    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()?.trim().orEmpty()
        if (FirebaseApp.getApps(this).isEmpty()) runCatching { FirebaseApp.initializeApp(this) }
        val sp = getSharedPreferences("gelisio_addword", MODE_PRIVATE)
        setContent {
            GelisioTheme {
                var front by remember { mutableStateOf(text.take(200)) }
                var back by remember { mutableStateOf("") }
                var lang by remember { mutableStateOf(sp.getString("last", guess(text)) ?: "en") }
                AlertDialog(
                    onDismissRequest = { finish() },
                    shape = RoundedCornerShape(24.dp),
                    containerColor = G.bgTop,
                    title = { Text("Kelime kartı ekle", color = G.text) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LANGS.forEach { d -> Chip("${d.flag} ${d.label}", lang == d.key, { lang = d.key }) }
                            }
                            GlassField(front, { front = it }, label = "Kelime / cümle", singleLine = false)
                            GlassField(back, { back = it }, label = "Anlamı", placeholder = "Türkçesi")
                            Spacer(Modifier.height(2.dp))
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            addWordDirect(this, lang, front, back) { ok ->
                                sp.edit().putString("last", lang).apply()
                                android.widget.Toast.makeText(
                                    this, if (ok) "Gelisio'ya eklendi" else "Önce Gelisio'da giriş yap", android.widget.Toast.LENGTH_SHORT,
                                ).show()
                                finish()
                            }
                        }, enabled = front.isNotBlank()) { Text("Ekle", color = G.mint) }
                    },
                    dismissButton = { TextButton(onClick = { finish() }) { Text("Vazgeç", color = G.textSecondary) } },
                )
            }
        }
    }

    /** Harflerden kaba dil tahmini: Kiril → Rusça, Arap harfi → Arapça, yoksa İngilizce. */
    private fun guess(s: String): String = when {
        s.any { it in 'Ѐ'..'ӿ' } -> "ru"
        s.any { it in '؀'..'ۿ' } -> "ar"
        else -> "en"
    }
}
