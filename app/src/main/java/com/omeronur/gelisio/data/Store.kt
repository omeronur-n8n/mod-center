package com.omeronur.gelisio.data

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

/**
 * Tek veri kaynağı: users/{uid} altındaki koleksiyonları gerçek zamanlı dinler.
 * Telefonda işaretlenen her şey diğer cihazda anında görünür; Firestore çevrimdışı önbelleği açık.
 */
object Store {
    private val regs = mutableListOf<ListenerRegistration>()
    private var uid: String? = null
    var onChange: (() -> Unit)? = null

    val loaded = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val profile = MutableStateFlow(Profile())
    val identities = MutableStateFlow<List<Identity>>(emptyList())
    /** Profil belgesi en az bir kez sunucudan geldiyse true; false kalırsa yalnızca önbellek görülüyor. */
    val serverSynced = MutableStateFlow(false)
    /** Son sunucu hatası (kod + mesaj); banner kapatılsa da teşhis için kalır. */
    val syncIssue = MutableStateFlow<String?>(null)
    val pendingWrites = MutableStateFlow(false)
    val probing = MutableStateFlow(false)
    @Volatile private var dead = false
    fun currentUid(): String? = uid
    val habits = MutableStateFlow<List<Habit>>(emptyList())
    val logs = MutableStateFlow<List<HabitLog>>(emptyList())
    val goals = MutableStateFlow<List<Goal>>(emptyList())
    val projects = MutableStateFlow<List<Project>>(emptyList())
    val sessions = MutableStateFlow<List<Session>>(emptyList())
    val weeks = MutableStateFlow<Map<String, Week>>(emptyMap())
    val scorecard = MutableStateFlow<List<ScoreItem>>(emptyList())
    val outputs = MutableStateFlow<List<Output>>(emptyList())
    val quotes = MutableStateFlow<List<CustomQuote>>(emptyList())
    val days = MutableStateFlow<Map<LocalDate, DayDoc>>(emptyMap())
    val standards = MutableStateFlow<List<Standard>>(emptyList())
    val stdLogs = MutableStateFlow<List<StdLog>>(emptyList())
    val stdIndex = MutableStateFlow<StdIndex>(emptyMap())
    val weights = MutableStateFlow<List<WeightEntry>>(emptyList())
    val bodyDays = MutableStateFlow<Map<LocalDate, BodyDay>>(emptyMap())
    val outfits = MutableStateFlow<Map<LocalDate, OutfitLog>>(emptyMap())
    val langLogs = MutableStateFlow<List<LangLog>>(emptyList())
    val words = MutableStateFlow<List<VocabCard>>(emptyList())
    val decisions = MutableStateFlow<List<Decision>>(emptyList())
    val pitches = MutableStateFlow<List<Pitch>>(emptyList())
    val life = MutableStateFlow<Map<LocalDate, Map<String, Double>>>(emptyMap())
    val lifeMonths = MutableStateFlow<Map<String, Map<String, Double>>>(emptyMap())
    val lifeGoals = MutableStateFlow<List<LifeGoal>>(emptyList())
    /** users/{uid}/settings/app: küçük ayarlar (ör. haftalık reddedilme hedefi). */
    val settings = MutableStateFlow<Map<String, Any?>>(emptyMap())

    val logIndex: StateFlow<LogIndex> get() = _logIndex
    private val _logIndex = MutableStateFlow<LogIndex>(emptyMap())

    private fun user() = Backend.db.collection("users").document(uid ?: error("oturum yok"))
    private fun col(name: String): CollectionReference = user().collection(name)

    fun start(uid: String) {
        if (this.uid == uid) return
        stop()
        this.uid = uid
        regs += user().addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { s, e ->
            if (handle(e)) return@addSnapshotListener
            if (s != null && !s.metadata.isFromCache) { serverSynced.value = true; syncIssue.value = null }
            if (s != null) pendingWrites.value = s.metadata.hasPendingWrites()
            profile.value = s?.toProfile() ?: Profile()
            loaded.value = true
            onChange?.invoke()
        }
        listen("identities") { identities.value = it.map { d -> Identity(d.id, d.str("statement")) } }
        listen("habits") { habits.value = it.map { d -> d.toHabit() }.sortedBy { h -> h.cue.time.ifBlank { "99" } } }
        listen("habitLogs") {
            logs.value = it.mapNotNull { d ->
                val st = LogStatus.of(d.getString("status")) ?: return@mapNotNull null
                val date = d.date("date") ?: return@mapNotNull null
                HabitLog(d.str("habitId"), date, st)
            }
            _logIndex.value = logs.value.index()
        }
        listen("goals") { goals.value = it.map { d -> d.toGoal() } }
        listen("projects") { projects.value = it.map { d -> d.toProject() } }
        listen("sessions") { sessions.value = it.map { d -> d.toSession() }.sortedByDescending { s -> s.startMillis } }
        listen("weeks") { weeks.value = it.associate { d -> d.id to d.toWeek() } }
        listen("scorecard") {
            scorecard.value = it.map { d -> ScoreItem(d.id, d.str("text"), d.str("mark", "="), d.int("order")) }.sortedBy { s -> s.order }
        }
        listen("outputs") { outputs.value = it.map { d -> Output(d.id, d.str("projectId"), d.str("note"), d.date("date") ?: LocalDate.now()) }.sortedByDescending { o -> o.date } }
        listen("quotes") { quotes.value = it.map { d -> CustomQuote(d.id, d.str("context"), d.str("text")) } }
        listen("standards") {
            standards.value = it.map { d -> d.toStandard() }.sortedWith(compareBy({ s -> s.area.ordinal }, { s -> s.time.ifBlank { "99" } }, { s -> s.order }))
        }
        listen("standardLogs") {
            stdLogs.value = it.mapNotNull { d ->
                val date = d.date("date") ?: return@mapNotNull null
                StdLog(d.str("standardId"), date, d.getBoolean("kept") ?: true)
            }
            stdIndex.value = stdLogs.value.stdIndex()
        }
        listen("weights") {
            weights.value = it.mapNotNull { d ->
                val date = runCatching { LocalDate.parse(d.id) }.getOrNull() ?: return@mapNotNull null
                WeightEntry(date, d.getDouble("kg") ?: return@mapNotNull null, d.str("note"))
            }.sortedBy { w -> w.date }
        }
        listen("bodyDays") {
            bodyDays.value = it.mapNotNull { d ->
                val date = runCatching { LocalDate.parse(d.id) }.getOrNull() ?: return@mapNotNull null
                @Suppress("UNCHECKED_CAST")
                val idle = (d.get("idle") as? List<Map<String, Any?>>).orEmpty().map { m -> IdleEvent(m.s("time"), m.s("feel"), m.s("choice")) }
                @Suppress("UNCHECKED_CAST")
                val meals = (d.get("meals") as? Map<String, Any?>).orEmpty().mapValues { (_, v) -> v as? String ?: "" }.filterValues { v -> v.isNotBlank() }
                @Suppress("UNCHECKED_CAST")
                val eaten = (d.get("eaten") as? List<String>).orEmpty().toSet()
                @Suppress("UNCHECKED_CAST")
                val moves = (d.get("moves") as? List<String>).orEmpty().toSet()
                date to BodyDay(date, idle, d.int("snackKcal"), d.int("offPlan"), d.getBoolean("treat") ?: false, meals, eaten, moves, d.int("steps"))
            }.toMap()
        }
        listen("outfits") {
            outfits.value = it.mapNotNull { d ->
                val date = runCatching { LocalDate.parse(d.id) }.getOrNull() ?: return@mapNotNull null
                date to OutfitLog(date, d.str("season", "winter"), d.int("idx"), d.str("note"))
            }.toMap()
        }
        listen("langLogs") {
            langLogs.value = it.mapNotNull { d ->
                val date = d.date("date") ?: return@mapNotNull null
                LangLog(d.id, d.str("lang"), date, d.int("minutes"), d.int("words"), d.str("kind"))
            }.sortedByDescending { l -> l.date }
        }
        listen("words") {
            words.value = it.mapNotNull { d ->
                VocabCard(
                    d.id, d.str("lang"), d.str("front"), d.str("back"),
                    d.date("due") ?: LocalDate.now(), d.int("interval"), d.int("reps"), d.int("lapses"),
                    d.date("createdAt") ?: LocalDate.now(),
                ).takeIf { c -> c.front.isNotBlank() }
            }
        }
        listen("decisions") {
            decisions.value = it.map { d ->
                Decision(d.id, d.date("date") ?: LocalDate.now(), d.str("title"), d.str("why"), d.str("expect"),
                    d.date("reviewAt") ?: LocalDate.now(), d.str("outcome"), d.str("lesson"))
            }.sortedByDescending { x -> x.date }
        }
        listen("pitches") {
            pitches.value = it.map { d -> Pitch(d.id, d.date("date") ?: LocalDate.now(), d.str("who"), d.str("result", "pending")) }
                .sortedByDescending { x -> x.date }
        }
        listen("life") {
            life.value = it.mapNotNull { d ->
                val date = runCatching { LocalDate.parse(d.id) }.getOrNull() ?: return@mapNotNull null
                date to d.data.orEmpty().mapNotNull { (k, v) -> (v as? Number)?.let { n -> k to n.toDouble() } }.toMap()
            }.toMap()
        }
        listen("lifeMonths") {
            lifeMonths.value = it.associate { d -> d.id to d.data.orEmpty().mapNotNull { (k, v) -> (v as? Number)?.let { n -> k to n.toDouble() } }.toMap() }
        }
        listen("lifeGoals") {
            lifeGoals.value = it.map { d ->
                LifeGoal(
                    d.id, d.str("cat", "career"), d.str("group", "fin"), d.str("title"), d.str("unit"), d.getDouble("target") ?: 0.0,
                    d.date("deadline"), d.map("progress").mapNotNull { (k, v) -> (v as? Number)?.let { n -> k to n.toDouble() } }.toMap(),
                    d.getBoolean("archived") ?: false,
                )
            }.sortedBy { g -> g.title }
        }
        regs += col("settings").document("app").addSnapshotListener { s, e ->
            if (handle(e)) return@addSnapshotListener
            settings.value = s?.data.orEmpty()
            onChange?.invoke()
        }
        listen("days") {
            days.value = it.mapNotNull { d ->
                val date = runCatching { LocalDate.parse(d.id) }.getOrNull() ?: return@mapNotNull null
                @Suppress("UNCHECKED_CAST")
                val r = (d.get("renewal") as? List<String>).orEmpty().map { k -> Dimension.of(k) }.toSet()
                @Suppress("UNCHECKED_CAST")
                val c = (d.get("closing") as? Map<String, Any?>).orEmpty()
                date to DayDoc(date, r, Closing(c.s("good"), c.s("bad"), c.s("top")), d.str("priority"))
            }.toMap()
        }
    }

    fun stop() {
        regs.forEach { it.remove() }
        regs.clear()
        uid = null
        loaded.value = false
    }

    /** Sunucuya doğrudan sorar; dinleyiciler kopmuşsa yeniden kurar. */
    fun probe() {
        val id = uid ?: return
        probing.value = true
        runCatching { Backend.db.enableNetwork() }
        user().get(com.google.firebase.firestore.Source.SERVER).addOnCompleteListener { t ->
            probing.value = false
            if (t.isSuccessful) {
                serverSynced.value = true; syncIssue.value = null
                // Hata dinleyicileri kalıcı kapatır: sorun giderildiyse yeniden bağlan.
                if (dead) { dead = false; this.uid = null; start(id) }
            } else {
                serverSynced.value = false
                syncIssue.value = describe(t.exception)
            }
        }
    }

    fun describe(e: Exception?): String {
        val fe = e as? FirebaseFirestoreException ?: (e?.cause as? FirebaseFirestoreException)
        return when (fe?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Erişim reddedildi (PERMISSION_DENIED): Firestore kuralları okumayı engelliyor. Test modu kuralları 30 günde sona erer."
            FirebaseFirestoreException.Code.UNAVAILABLE -> "Sunucuya ulaşılamıyor (UNAVAILABLE): internet, VPN, özel DNS / reklam engelleyici ya da arka plan veri kısıtı."
            FirebaseFirestoreException.Code.UNAUTHENTICATED -> "Oturum geçersiz (UNAUTHENTICATED): çıkış yapıp tekrar giriş yap."
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED -> "Firebase kotası doldu (RESOURCE_EXHAUSTED)."
            FirebaseFirestoreException.Code.FAILED_PRECONDITION -> "Firestore veritabanı yok ya da kapalı (FAILED_PRECONDITION)."
            null -> e?.message ?: "Bilinmeyen hata"
            else -> "${fe.code}: ${fe.message}"
        }
    }

    private fun handle(e: FirebaseFirestoreException?): Boolean {
        if (e == null) return false
        syncIssue.value = describe(e)
        serverSynced.value = false
        dead = true
        error.value = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            "Firestore kuralları erişimi engelliyor. Ben → Hakkında'daki kuralları Firebase konsoluna yapıştır."
        } else {
            e.message
        }
        return true
    }

    private fun listen(name: String, onDocs: (List<DocumentSnapshot>) -> Unit) {
        regs += col(name).addSnapshotListener { s, e ->
            if (handle(e)) return@addSnapshotListener
            onDocs(s?.documents.orEmpty())
            onChange?.invoke()
        }
    }

    fun newId(collection: String): String = col(collection).document().id

    // ---------- Profil ----------
    fun saveProfile(p: Profile) {
        user().set(
            mapOf(
                "mission" to p.mission,
                "roles" to p.roles.take(7),
                "values" to p.values,
                "workPhilosophy" to p.workPhilosophy?.key,
                "deepBlocks" to p.deepBlocks.map { mapOf("day" to it.day, "time" to it.time, "minutes" to it.minutes, "projectId" to it.projectId) },
                "notifBudget" to p.notifBudget,
                "quietHours" to mapOf("start" to p.quietStart, "end" to p.quietEnd),
                "eveningTime" to p.eveningTime,
                "sundayPlanning" to p.sundayPlanning,
                "onboarded" to p.onboarded,
                "futureSelf" to p.futureSelf,
                "futureWhy" to p.futureWhy,
                "nagLevel" to p.nagLevel,
                "sticky" to p.sticky,
                "wakeTime" to p.wakeTime,
                "dialysisDays" to p.dialysisDays.sorted(),
                "body" to mapOf(
                    "heightCm" to p.heightCm, "startKg" to p.startKg, "targetKg" to p.targetKg,
                    "start" to p.bodyStart?.key(), "weighDays" to p.weighDays.sorted(), "weighTime" to p.weighTime,
                    "idleTimes" to p.idleTimes,
                ),
                "shopDone" to p.shopDone,
                "seeded" to p.seeded,
                "langs" to p.langs.mapValues { (_, c) ->
                    mapOf("active" to c.active, "goalMin" to c.goalMin, "goalWords" to c.goalWords, "courseDays" to c.courseDays.sorted(), "courseTime" to c.courseTime, "level" to c.level, "label" to c.label, "flag" to c.flag, "custom" to c.custom)
                },
                "badges" to p.badges,
                "avatar" to mapOf("skin" to p.avatar.skin, "hair" to p.avatar.hair, "glasses" to p.avatar.glasses, "beard" to p.avatar.beard),
                "schemaVersion" to 3,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        )
    }

    fun touchUser(displayName: String?, email: String?) {
        user().set(
            mapOf("displayName" to displayName, "email" to email, "lastSeenAt" to FieldValue.serverTimestamp()),
            SetOptions.merge(),
        )
    }

    // ---------- Kimlikler ----------
    fun saveIdentity(i: Identity): String {
        val id = i.id.ifBlank { newId("identities") }
        col("identities").document(id).set(mapOf("statement" to i.statement.trim()))
        return id
    }

    fun deleteIdentity(id: String) = col("identities").document(id).delete()

    // ---------- Alışkanlıklar ----------
    fun saveHabit(h: Habit): String {
        val id = h.id.ifBlank { newId("habits") }
        col("habits").document(id).set(
            mapOf(
                "name" to h.name.trim(),
                "identityId" to h.identityId,
                "type" to "build",
                "fullVersion" to h.fullVersion.trim(),
                "twoMinVersion" to h.twoMinVersion.trim(),
                "cue" to mapOf("type" to h.cue.type, "time" to h.cue.time, "place" to h.cue.place, "afterHabitId" to h.cue.afterHabitId),
                "reward" to h.reward.trim(),
                "days" to h.days.sorted(),
                "difficulty" to h.difficulty,
                "projectId" to h.projectId,
                "archived" to h.archived,
                "createdAt" to h.createdAt.key(),
                "goldilocksAt" to h.goldilocksAt?.key(),
            ),
        )
        return id
    }

    fun deleteHabit(id: String) {
        col("habits").document(id).delete()
        logs.value.filter { it.habitId == id }.forEach { col("habitLogs").document(logId(id, it.date)).delete() }
    }

    private fun logId(habitId: String, date: LocalDate) = "${habitId}_${date.key()}"

    /** Belge kimliği habitId_tarih: aynı gün için çift kayıt olmaz. null = kaydı sil. */
    fun setLog(habitId: String, date: LocalDate, status: LogStatus?) {
        val ref = col("habitLogs").document(logId(habitId, date))
        if (status == null) {
            ref.delete()
        } else {
            ref.set(mapOf("habitId" to habitId, "date" to date.key(), "status" to status.key, "at" to FieldValue.serverTimestamp()))
        }
    }

    // ---------- Hedefler, projeler, seanslar ----------
    fun saveGoal(g: Goal): String {
        val id = g.id.ifBlank { newId("goals") }
        col("goals").document(id).set(
            mapOf(
                "title" to g.title.trim(),
                "quarter" to g.quarter,
                "role" to g.role,
                "leadMeasure" to mapOf("unit" to g.leadMeasure.unit, "weeklyTarget" to g.leadMeasure.weeklyTarget),
                "valueCheck" to mapOf("reality" to g.valueCheck.reality, "constructive" to g.valueCheck.constructive, "controllable" to g.valueCheck.controllable),
            ),
        )
        return id
    }

    fun deleteGoal(id: String) = col("goals").document(id).delete()

    fun saveProject(p: Project): String {
        val id = p.id.ifBlank { newId("projects") }
        col("projects").document(id).set(
            mapOf(
                "kind" to p.kind,
                "title" to p.title.trim(),
                "goalId" to p.goalId,
                "role" to p.role,
                "milestones" to p.milestones.map { mapOf("title" to it.title, "done" to it.done) },
                "leadMeasure" to mapOf("unit" to p.leadMeasure.unit, "weeklyTarget" to p.leadMeasure.weeklyTarget),
                "dueDate" to p.dueDate?.key(),
                "identityId" to p.identityId,
                "dimension" to p.dimension.key,
                "skillLevel" to p.skillLevel,
                "weeklyPracticeMin" to p.weeklyPracticeMin,
                "outputType" to p.outputType,
                "archived" to p.archived,
            ),
        )
        return id
    }

    fun deleteProject(id: String) = col("projects").document(id).delete()

    fun addSession(s: Session) {
        col("sessions").document(s.id.ifBlank { newId("sessions") }).set(
            mapOf(
                "projectId" to s.projectId,
                "start" to s.startMillis,
                "end" to s.startMillis + s.minutes * 60_000L,
                "minutes" to s.minutes,
                "ritualChecks" to s.ritual,
                "kind" to s.kind,
            ),
        )
    }

    fun deleteSession(id: String) = col("sessions").document(id).delete()

    // ---------- Hafta ----------
    fun saveWeek(w: Week) {
        col("weeks").document(w.key).set(
            mapOf(
                "roleGoals" to w.goals.map {
                    mapOf("id" to it.id, "role" to it.role, "title" to it.title, "quadrant" to it.quadrant, "day" to it.day, "done" to it.done)
                },
                "quadrant2Pct" to q2Pct(w),
                "review" to mapOf("worked" to w.review.worked, "didnt" to w.review.didnt, "change" to w.review.change),
            ),
        )
    }

    // ---------- Skor kartı, üretimler, cümleler, gün ----------
    fun saveScoreItem(i: ScoreItem) {
        col("scorecard").document(i.id.ifBlank { newId("scorecard") })
            .set(mapOf("text" to i.text.trim(), "mark" to i.mark, "order" to i.order))
    }

    fun deleteScoreItem(id: String) = col("scorecard").document(id).delete()

    fun addOutput(o: Output) {
        col("outputs").document(newId("outputs")).set(mapOf("projectId" to o.projectId, "note" to o.note.trim(), "date" to o.date.key(), "photoUrl" to null))
    }

    fun deleteOutput(id: String) = col("outputs").document(id).delete()

    fun saveQuote(q: CustomQuote) {
        col("quotes").document(q.id.ifBlank { newId("quotes") }).set(mapOf("context" to q.context, "text" to q.text.trim()))
    }

    fun deleteQuote(id: String) = col("quotes").document(id).delete()

    fun setRenewal(date: LocalDate, dims: Set<Dimension>) {
        col("days").document(date.key()).set(mapOf("renewal" to dims.map { it.key }), SetOptions.merge())
    }

    // ---------- Dönüşüm: standartlar ----------
    fun saveStandard(st: Standard): String {
        val id = st.id.ifBlank { newId("standards") }
        col("standards").document(id).set(
            mapOf(
                "title" to st.title.trim(), "why" to st.why.trim(), "area" to st.area.key, "kind" to st.kind,
                "days" to st.days.sorted(), "everyDays" to st.everyDays, "time" to st.time, "metric" to st.metric,
                "source" to st.source, "order" to st.order, "archived" to st.archived, "createdAt" to st.createdAt.key(),
            ),
        )
        return id
    }

    fun deleteStandard(id: String) {
        col("standards").document(id).delete()
        stdLogs.value.filter { it.standardId == id }.forEach { col("standardLogs").document("${id}_${it.date.key()}").delete() }
    }

    /** true = yaptım/tuttum, false = yapamadım, null = kaydı geri al. */
    fun setStd(id: String, date: LocalDate, kept: Boolean?) {
        val ref = col("standardLogs").document("${id}_${date.key()}")
        if (kept == null) ref.delete()
        else ref.set(mapOf("standardId" to id, "date" to date.key(), "kept" to kept, "at" to FieldValue.serverTimestamp()))
    }

    /** Tohum paketlerini bir kez yükler (sabit kimlikler: çift kayıt olmaz). */
    fun seedIfNeeded() {
        val p = profile.value
        if (!loaded.value) return
        val missing = listOf("kilo", "stil", "hareket", "dil").filter { it !in p.seeded }
        if (missing.isEmpty()) return
        val today = LocalDate.now()
        if ("kilo" in missing) Seeds.body(p).forEach { saveStandard(it.copy(createdAt = today)) }
        if ("stil" in missing) Seeds.style().forEach { saveStandard(it.copy(createdAt = today)) }
        if ("hareket" in missing) Seeds.moves().forEach { saveStandard(it.copy(createdAt = today)) }
        if ("dil" in missing) Seeds.langs(p).forEach { saveStandard(it.copy(createdAt = today)) }
        // Israrcı mod: akşam standartları susmasın diye sessiz saat başlangıcı 23:30'a alınır (bir kez).
        val quiet = if (p.quietStart == "22:00") "23:30" else p.quietStart
        saveProfile(p.copy(seeded = (p.seeded + missing).distinct(), quietStart = quiet, bodyStart = p.bodyStart ?: today))
    }

    // ---------- Beden ----------
    fun saveWeight(date: LocalDate, kg: Double, note: String = "") {
        col("weights").document(date.key()).set(mapOf("kg" to kg, "note" to note))
    }

    fun deleteWeight(date: LocalDate) = col("weights").document(date.key()).delete()

    fun saveBodyDay(b: BodyDay) {
        col("bodyDays").document(b.date.key()).set(
            mapOf(
                "idle" to b.idle.map { mapOf("time" to it.time, "feel" to it.feel, "choice" to it.choice) },
                "snackKcal" to b.snackKcal, "offPlan" to b.offPlan, "treat" to b.treat,
                "meals" to b.meals, "eaten" to b.eaten.toList(), "moves" to b.moves.toList(),
            ),
            SetOptions.merge(), // adım alanı (steps) sadece adım sayarından yazılır, ezilmesin
        )
    }

    // ---------- Akşam kapanışı ----------
    /** Günü kapatır; yarının önceliği ertesi günün belgesine yazılır (sabah brifinginde ilk satır). */
    fun saveClosing(date: LocalDate, c: Closing) {
        col("days").document(date.key()).set(mapOf("closing" to mapOf("good" to c.good.trim(), "bad" to c.bad.trim(), "top" to c.top.trim())), SetOptions.merge())
        col("days").document(date.plusDays(1).key()).set(mapOf("priority" to c.top.trim()), SetOptions.merge())
    }

    fun setPriority(date: LocalDate, text: String) {
        col("days").document(date.key()).set(mapOf("priority" to text.trim()), SetOptions.merge())
    }

    // ---------- Kelime kartları ----------
    fun saveWord(c: VocabCard): String {
        val id = c.id.ifBlank { newId("words") }
        col("words").document(id).set(
            mapOf(
                "lang" to c.lang, "front" to c.front.trim(), "back" to c.back.trim(), "due" to c.due.key(),
                "interval" to c.interval, "reps" to c.reps, "lapses" to c.lapses, "createdAt" to c.createdAt.key(),
            ),
        )
        return id
    }

    fun deleteWord(id: String) = col("words").document(id).delete()

    // ---------- Karar günlüğü ----------
    fun saveDecision(d: Decision): String {
        val id = d.id.ifBlank { newId("decisions") }
        col("decisions").document(id).set(
            mapOf("date" to d.date.key(), "title" to d.title.trim(), "why" to d.why.trim(), "expect" to d.expect.trim(),
                "reviewAt" to d.reviewAt.key(), "outcome" to d.outcome, "lesson" to d.lesson.trim()),
        )
        return id
    }

    fun deleteDecision(id: String) = col("decisions").document(id).delete()

    // ---------- Reddedilme kotası ----------
    fun savePitch(p: Pitch): String {
        val id = p.id.ifBlank { newId("pitches") }
        col("pitches").document(id).set(mapOf("date" to p.date.key(), "who" to p.who.trim(), "result" to p.result))
        return id
    }

    fun deletePitch(id: String) = col("pitches").document(id).delete()

    fun setSetting(key: String, value: Any?) {
        col("settings").document("app").set(mapOf(key to value), SetOptions.merge())
    }

    // ---------- Yaşam karnesi ----------
    fun setLife(date: LocalDate, key: String, value: Double?) {
        val cur = life.value[date].orEmpty()
        life.value = life.value + (date to (if (value == null) cur - key else cur + (key to value)))
        col("life").document(date.key()).set(mapOf(key to (value ?: FieldValue.delete())), SetOptions.merge())
    }

    /** Otomatik değerleri (uyku, ekran süresi) yalnızca değiştiyse yazar. */
    fun setLifeAuto(date: LocalDate, values: Map<String, Double>) {
        val cur = life.value[date].orEmpty()
        val changed = values.filter { (k, v) -> cur[k] != v }
        if (changed.isEmpty()) return
        life.value = life.value + (date to cur + changed)
        col("life").document(date.key()).set(changed, SetOptions.merge())
    }

    /** Yedekten geri yükleme: bir günün tüm değerlerini birleştirerek yazar. */
    fun putLifeDay(date: LocalDate, values: Map<String, Double>) {
        if (values.isEmpty()) return
        life.value = life.value + (date to life.value[date].orEmpty() + values)
        col("life").document(date.key()).set(values, SetOptions.merge())
    }

    fun putLifeMonth(ym: String, values: Map<String, Double>) {
        if (values.isEmpty()) return
        lifeMonths.value = lifeMonths.value + (ym to lifeMonths.value[ym].orEmpty() + values)
        col("lifeMonths").document(ym).set(values, SetOptions.merge())
    }

    fun setLifeMonth(ym: String, key: String, value: Double?) {
        val cur = lifeMonths.value[ym].orEmpty()
        lifeMonths.value = lifeMonths.value + (ym to (if (value == null) cur - key else cur + (key to value)))
        col("lifeMonths").document(ym).set(mapOf(key to (value ?: FieldValue.delete())), SetOptions.merge())
    }

    fun saveLifeGoal(g: LifeGoal): String {
        val id = g.id.ifBlank { newId("lifeGoals") }
        col("lifeGoals").document(id).set(
            mapOf(
                "cat" to g.cat, "group" to g.group, "title" to g.title, "unit" to g.unit, "target" to g.target,
                "deadline" to g.deadline?.key(), "progress" to g.progress, "archived" to g.archived,
            ),
        )
        return id
    }

    fun deleteLifeGoal(id: String) = col("lifeGoals").document(id).delete()

    // ---------- Diller ----------
    fun addLangLog(l: LangLog) {
        col("langLogs").document(newId("langLogs")).set(mapOf("lang" to l.lang, "date" to l.date.key(), "minutes" to l.minutes, "words" to l.words, "kind" to l.kind))
    }

    fun deleteLangLog(id: String) = col("langLogs").document(id).delete()

    /** İngilizce kurs günleri değişince konuşma hazırlığı standardı o günlere bağlanır. */
    fun saveLang(key: String, cfg: LangCfg) {
        val p = profile.value
        saveProfile(p.copy(langs = p.langs + (key to cfg)))
        if (key == "en") {
            val existing = standards.value.firstOrNull { it.id == "seed_l_speak" }
            if (cfg.courseDays.isEmpty()) {
                existing?.let { saveStandard(it.copy(archived = true)) }
            } else {
                val t = parseTime(cfg.courseTime)?.minusMinutes(60)?.let { "%02d:%02d".format(it.hour, it.minute) } ?: "17:00"
                saveStandard(
                    (existing ?: Standard("seed_l_speak", "İngilizce kurs öncesi 10 dk konuşma hazırlığı", "Konuyu tahmin et, 5 cümle hazırla, 2 soru yaz.", Area.MIND, metric = "speak", source = "dil", order = 3))
                        .copy(days = cfg.courseDays, time = t, archived = false),
                )
            }
        }
    }

    /** Yeni dil ekler; anahtar eklenme zamanından üretilir, böylece sıra korunur. */
    fun addLang(name: String, flag: String, goalMin: Int = 15): String {
        val key = "c_" + System.currentTimeMillis().toString(36)
        saveLang(key, LangCfg(active = true, goalMin = goalMin, goalWords = 5, label = name.trim(), flag = flag, custom = true))
        return key
    }

    /** Eklenen dili kaldırır; geçmiş dakika kayıtları istatistikte kalır. */
    fun removeLang(key: String) {
        val p = profile.value
        profile.value = p.copy(langs = p.langs - key)
        user().update(com.google.firebase.firestore.FieldPath.of("langs", key), FieldValue.delete())
    }

    // ---------- Stil ----------
    fun wearOutfit(date: LocalDate, season: String, idx: Int) {
        col("outfits").document(date.key()).set(mapOf("season" to season, "idx" to idx))
    }

    fun clearOutfit(date: LocalDate) = col("outfits").document(date.key()).delete()

    // ---------- Eşleme ----------
    private fun DocumentSnapshot.str(k: String, def: String = "") = getString(k) ?: def
    private fun DocumentSnapshot.int(k: String, def: Int = 0) = getLong(k)?.toInt() ?: def
    private fun DocumentSnapshot.date(k: String) = getString(k)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.map(k: String) = (get(k) as? Map<String, Any?>).orEmpty()

    private fun Map<String, Any?>.s(k: String, def: String = "") = (this[k] as? String) ?: def
    private fun Map<String, Any?>.n(k: String, def: Double = 0.0) = (this[k] as? Number)?.toDouble() ?: def
    private fun Map<String, Any?>.b(k: String, def: Boolean = true) = (this[k] as? Boolean) ?: def

    private fun lead(m: Map<String, Any?>) =
        if (m.isEmpty()) LeadMeasure() else LeadMeasure(m.s("unit", "derin saat"), m.n("weeklyTarget", 10.0))

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toProfile(): Profile {
        val quiet = map("quietHours")
        val body = map("body")
        return Profile(
            mission = str("mission"),
            roles = (get("roles") as? List<String>).orEmpty(),
            values = (get("values") as? List<String>).orEmpty(),
            workPhilosophy = WorkPhilosophy.of(getString("workPhilosophy")),
            deepBlocks = (get("deepBlocks") as? List<Map<String, Any?>>).orEmpty().map {
                DeepBlock(it.n("day", 1.0).toInt(), it.s("time", "09:00"), it.n("minutes", 90.0).toInt(), it.s("projectId"))
            },
            notifBudget = int("notifBudget", 4),
            quietStart = quiet.s("start", "22:00"),
            quietEnd = quiet.s("end", "07:00"),
            eveningTime = str("eveningTime", "21:00"),
            sundayPlanning = getBoolean("sundayPlanning") ?: true,
            onboarded = getBoolean("onboarded") ?: false,
            futureSelf = str("futureSelf"),
            futureWhy = str("futureWhy"),
            nagLevel = str("nagLevel", "brutal"),
            sticky = getBoolean("sticky") ?: true,
            wakeTime = str("wakeTime", "07:30"),
            dialysisDays = (get("dialysisDays") as? List<Number>)?.map { it.toInt() } ?: listOf(2, 4, 6),
            heightCm = body.n("heightCm", 168.0).toInt(),
            startKg = body.n("startKg", 82.0),
            targetKg = body.n("targetKg", 68.0),
            bodyStart = (body["start"] as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            weighDays = (body["weighDays"] as? List<Number>)?.map { it.toInt() } ?: listOf(1, 5),
            weighTime = body.s("weighTime", "08:00"),
            idleTimes = (body["idleTimes"] as? List<String>) ?: listOf("15:30", "21:30"),
            shopDone = (get("shopDone") as? List<String>).orEmpty(),
            seeded = (get("seeded") as? List<String>).orEmpty(),
            langs = (get("langs") as? Map<String, Map<String, Any?>>).orEmpty().mapValues { (_, m) ->
                LangCfg(
                    m.b("active", true), m.n("goalMin", 30.0).toInt(), m.n("goalWords", 10.0).toInt(),
                    (m["courseDays"] as? List<Number>)?.map { it.toInt() }.orEmpty(), m.s("courseTime"), m.s("level"),
                    m.s("label"), m.s("flag"), m.b("custom", false),
                )
            },
            badges = (get("badges") as? Map<String, String>).orEmpty(),
            avatar = map("avatar").let { a -> if (a.isEmpty()) AvatarCfg() else AvatarCfg(a.s("skin", "#E6BC9E"), a.s("hair", "#241A16"), a.b("glasses", true), a.b("beard", true)) },
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toHabit(): Habit {
        val c = map("cue")
        return Habit(
            id = id,
            name = str("name"),
            identityId = str("identityId"),
            fullVersion = str("fullVersion"),
            twoMinVersion = str("twoMinVersion"),
            cue = Cue(c.s("type", "time"), c.s("time"), c.s("place"), c.s("afterHabitId")),
            reward = str("reward"),
            days = (get("days") as? List<Number>)?.map { it.toInt() } ?: listOf(1, 2, 3, 4, 5, 6, 7),
            difficulty = int("difficulty", 1),
            projectId = str("projectId"),
            archived = getBoolean("archived") ?: false,
            createdAt = date("createdAt") ?: LocalDate.now(),
            goldilocksAt = date("goldilocksAt"),
        )
    }

    private fun DocumentSnapshot.toGoal(): Goal {
        val v = map("valueCheck")
        return Goal(
            id = id,
            title = str("title"),
            quarter = str("quarter"),
            role = str("role"),
            leadMeasure = lead(map("leadMeasure")),
            valueCheck = ValueCheck(v.b("reality"), v.b("constructive"), v.b("controllable")),
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toProject() = Project(
        id = id,
        kind = str("kind", "project"),
        title = str("title"),
        goalId = str("goalId"),
        role = str("role"),
        milestones = (get("milestones") as? List<Map<String, Any?>>).orEmpty().map { Milestone(it.s("title"), it.b("done", false)) },
        leadMeasure = lead(map("leadMeasure")),
        dueDate = date("dueDate"),
        identityId = str("identityId"),
        dimension = Dimension.of(getString("dimension")),
        skillLevel = int("skillLevel", 1),
        weeklyPracticeMin = int("weeklyPracticeMin", 120),
        outputType = str("outputType"),
        archived = getBoolean("archived") ?: false,
    )

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toStandard() = Standard(
        id = id,
        title = str("title"),
        why = str("why"),
        area = Area.of(getString("area")),
        kind = str("kind", "do"),
        days = (get("days") as? List<Number>)?.map { it.toInt() } ?: (1..7).toList(),
        everyDays = int("everyDays"),
        time = str("time"),
        metric = str("metric"),
        source = str("source"),
        order = int("order"),
        archived = getBoolean("archived") ?: false,
        createdAt = date("createdAt") ?: LocalDate.now(),
    )

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toSession() = Session(
        id = id,
        projectId = str("projectId"),
        startMillis = getLong("start") ?: 0L,
        minutes = int("minutes"),
        ritual = (get("ritualChecks") as? List<String>).orEmpty(),
        kind = str("kind", "deep"),
    )

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toWeek(): Week {
        val r = map("review")
        return Week(
            key = id,
            goals = (get("roleGoals") as? List<Map<String, Any?>>).orEmpty().map {
                RoleGoal(it.s("id"), it.s("role"), it.s("title"), it.n("quadrant", 2.0).toInt(), it.n("day", 0.0).toInt(), it.b("done", false))
            },
            review = Review(r.s("worked"), r.s("didnt"), r.s("change")),
        )
    }
}
