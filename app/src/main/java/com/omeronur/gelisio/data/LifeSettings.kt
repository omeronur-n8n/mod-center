package com.omeronur.gelisio.data

import java.time.LocalDate

/** settings/app belgesinde tutulan yaşam karnesi ayarları. */
object LifeSettings {
    fun targets(s: Map<String, Any?>): Map<String, Double> =
        (s["lifeTargets"] as? Map<*, *>).orEmpty().mapNotNull { (k, v) -> (k as? String)?.let { key -> (v as? Number)?.let { key to it.toDouble() } } }.toMap()

    fun setTarget(key: String, v: Double?) {
        val cur = targets(Store.settings.value)
        Store.setSetting("lifeTargets", if (v == null) cur - key else cur + (key to v))
    }

    fun off(s: Map<String, Any?>): Set<String> = (s["lifeOff"] as? List<*>).orEmpty().filterIsInstance<String>().toSet()

    fun toggle(cat: String) {
        val cur = off(Store.settings.value)
        Store.setSetting("lifeOff", (if (cat in cur) cur - cat else cur + cat).toList())
    }

    fun hobbies(s: Map<String, Any?>): List<String> = (s["hobbies"] as? List<*>).orEmpty().filterIsInstance<String>()

    fun setHobbies(l: List<String>) = Store.setSetting("hobbies", l)

    fun langPlan(s: Map<String, Any?>, key: String): LangPlan {
        val m = ((s["langPlans"] as? Map<*, *>)?.get(key) as? Map<*, *>) ?: return LangPlan()
        return LangPlan(
            level = m["level"] as? String ?: "A1",
            target = m["target"] as? String ?: "B1",
            targetDate = (m["targetDate"] as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            why = m["why"] as? String ?: "",
            resources = (m["resources"] as? List<*>).orEmpty().filterIsInstance<String>(),
            skills = (m["skills"] as? Map<*, *>).orEmpty().mapNotNull { (k, v) -> (k as? String)?.let { sk -> (v as? Number)?.let { sk to it.toInt() } } }.toMap(),
            done = (m["done"] as? List<*>).orEmpty().filterIsInstance<String>().toSet(),
        )
    }

    fun saveLangPlan(key: String, p: LangPlan) {
        @Suppress("UNCHECKED_CAST")
        val all = (Store.settings.value["langPlans"] as? Map<String, Any?>).orEmpty()
        Store.setSetting(
            "langPlans",
            all + (key to mapOf(
                "level" to p.level, "target" to p.target, "targetDate" to p.targetDate?.toString(), "why" to p.why,
                "resources" to p.resources, "skills" to p.skills, "done" to p.done.toList(),
            )),
        )
    }

    /** Hobi önerileri: alana göre. */
    val HOBBY_IDEAS: List<Pair<String, List<String>>> = listOf(
        "Ekransız dinlenme" to listOf("Doğa yürüyüşü", "Bisiklet", "Bahçe / saksı bitkisi", "Balık tutma", "Kamp"),
        "Üretmek" to listOf("Resim / suluboya", "Hat sanatı", "Ahşap işleri", "Fotoğrafçılık", "Yemek denemeleri", "Ebru"),
        "Zihin" to listOf("Satranç", "Bulmaca / sudoku", "Kitap kulübü", "Tarih okumaları", "Hafıza teknikleri"),
        "Beden" to listOf("Yüzme", "Okçuluk", "Masa tenisi", "Halı saha", "Tırmanma duvarı"),
        "Sosyal" to listOf("Gönüllülük", "Topluluk buluşmaları", "Kurs (dil, sanat)", "Sohbet / kahve grubu", "Mentorluk"),
        "Ses ve müzik" to listOf("Bağlama / ud / gitar", "Ney", "Podcast hazırlamak", "Koro"),
    )
}
