package com.omeronur.gelisio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.omeronur.gelisio.data.Area
import com.omeronur.gelisio.data.BodyDay
import com.omeronur.gelisio.data.Cue
import com.omeronur.gelisio.data.IdleEvent
import com.omeronur.gelisio.data.OutfitLog
import com.omeronur.gelisio.data.Seeds
import com.omeronur.gelisio.data.Standard
import com.omeronur.gelisio.data.StdLog
import com.omeronur.gelisio.data.WeightEntry
import com.omeronur.gelisio.data.stdIndex
import com.omeronur.gelisio.data.DayDoc
import com.omeronur.gelisio.data.DeepBlock
import com.omeronur.gelisio.data.Dimension
import com.omeronur.gelisio.data.Goal
import com.omeronur.gelisio.data.Habit
import com.omeronur.gelisio.data.HabitLog
import com.omeronur.gelisio.data.Identity
import com.omeronur.gelisio.data.LeadMeasure
import com.omeronur.gelisio.data.LogStatus
import com.omeronur.gelisio.data.Milestone
import com.omeronur.gelisio.data.Profile
import com.omeronur.gelisio.data.Project
import com.omeronur.gelisio.data.RoleGoal
import com.omeronur.gelisio.data.Session
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.Week
import com.omeronur.gelisio.data.WorkPhilosophy
import com.omeronur.gelisio.data.index
import com.omeronur.gelisio.data.quarterKey
import com.omeronur.gelisio.data.weekKey
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Tabs
import com.omeronur.gelisio.ui.components.GlassBackground
import com.omeronur.gelisio.ui.components.LocalHaze
import com.omeronur.gelisio.ui.screens.DeepSessionScreen
import com.omeronur.gelisio.ui.screens.HabitDetailScreen
import com.omeronur.gelisio.ui.screens.HabitWizardScreen
import com.omeronur.gelisio.ui.screens.ProjectDetailScreen
import com.omeronur.gelisio.ui.theme.GelisioTheme
import dev.chrisbanes.haze.HazeState
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** Cihazsız ekran görüntüleri: sahte veriyle her sekme ve ana alt ekranlar. */
class ScreensTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(softButtons = false),
        theme = "android:Theme.Material.NoActionBar",
        maxPercentDifference = 1.0,
    )

    private val today = LocalDate.now()

    @Before
    fun data() {
        Nav.stack.clear()
        Store.profile.value = Profile(
            mission = "İşletmelere insan gibi büyümeyi öğretmek.",
            roles = listOf("Girişimci", "Partner", "Sporcu"),
            values = listOf("Dürüstlük", "Ustalık"),
            workPhilosophy = WorkPhilosophy.RHYTHMIC,
            deepBlocks = (1..5).map { DeepBlock(it, "08:00", 90, "p1") },
            onboarded = true,
            futureSelf = "68 kiloda, stilini bilen, sözünü tutan biri",
            futureWhy = "Aynada gördüğümle söylediğim aynı olsun.",
            bodyStart = today.minusDays(24),
            seeded = listOf("kilo", "stil"),
        )
        Store.identities.value = listOf(Identity("i1", "her gün okuyan biriyim"), Identity("i2", "sağlığına yatırım yapan biriyim"))
        val created = today.minusDays(40)
        Store.habits.value = listOf(
            Habit("h1", "Okumak", "i1", "30 dakika okumak", "1 sayfa okumak", Cue("time", "07:30", "Salondaki koltuk"), "Kahve", createdAt = created),
            Habit("h2", "Yürüyüş", "i2", "45 dakika telefonsuz yürüyüş", "Ayakkabıları giymek", Cue("time", "18:00", "Sahil"), createdAt = created),
            Habit("h3", "Günlük", "i1", "Sayfa dolusu yazmak", "Bir cümle yazmak", Cue("stack", afterHabitId = "h1"), createdAt = created),
        )
        val logs = mutableListOf<HabitLog>()
        for (i in 1..39) {
            val d = today.minusDays(i.toLong())
            if (i % 9 != 0) logs += HabitLog("h1", d, if (i % 5 == 0) LogStatus.MIN else LogStatus.FULL)
            if (i % 4 != 0 && i != 1 && i != 2) logs += HabitLog("h2", d, LogStatus.FULL)
            if (i % 3 != 0) logs += HabitLog("h3", d, LogStatus.FULL)
        }
        logs += HabitLog("h1", today, LogStatus.FULL)
        Store.logs.value = logs
        Store.javaClass.getDeclaredField("_logIndex").apply { isAccessible = true }
            .let { (it.get(Store) as kotlinx.coroutines.flow.MutableStateFlow<Any>).value = logs.index() }
        Store.goals.value = listOf(Goal("g1", "Q4'te 3 partnerlik paketi sat", quarterKey(today), "Girişimci", LeadMeasure("derin saat", 10.0)))
        Store.projects.value = listOf(
            Project("p1", "project", "Excentri lansmanı", "g1", "Girişimci",
                listOf(Milestone("Teklif şablonu", true), Milestone("İlk 5 görüşme", true), Milestone("Pilot müşteri"), Milestone("Fiyat testi")),
                LeadMeasure("derin saat", 6.0), today.plusDays(38)),
            Project("p2", "hobby", "Suluboya", identityId = "i1", dimension = Dimension.SPIRITUAL, skillLevel = 3, weeklyPracticeMin = 120, outputType = "Tablo"),
        )
        val zone = ZoneId.systemDefault()
        val sessions = mutableListOf<Session>()
        for (w in 0..7) for (d in 0..3) {
            val date = today.minusWeeks(w.toLong()).minusDays(d.toLong())
            sessions += Session("s$w$d", if (d % 2 == 0) "p1" else "", date.atTime(8, 0).atZone(zone).toInstant().toEpochMilli(), 90 + (w * 13) % 60)
        }
        for (d in 0..60 step 2) sessions += Session("pr$d", "p2", today.minusDays(d.toLong()).atTime(20, 0).atZone(zone).toInstant().toEpochMilli(), 20 + d % 40, kind = "practice")
        Store.sessions.value = sessions.sortedByDescending { it.startMillis }
        val wk = weekKey(today)
        Store.weeks.value = mapOf(wk to Week(wk, listOf(
            RoleGoal("a", "Girişimci", "Partnerlik teklif setini bitir", 2, 2, true),
            RoleGoal("b", "Girişimci", "3 keşif görüşmesi", 2, 3),
            RoleGoal("c", "Partner", "Cumartesi akşamı birlikte yemek", 2, 6),
            RoleGoal("d", "Sporcu", "3 kuvvet antrenmanı", 2, 0),
            RoleGoal("e", "Girişimci", "Fatura takibi", 1, 1, true),
        )))
        Store.days.value = mapOf(today to DayDoc(today, setOf(Dimension.PHYSICAL)))
        // Dönüşüm: tohum standartlar + 3 haftalık kayıt
        val start = today.minusDays(24)
        val stds = (Seeds.body(Store.profile.value) + Seeds.style()).map { it.copy(createdAt = start) } +
            Standard("m1", "Sabah ilk 1 saat telefona bakmaz", area = Area.MIND, kind = "dont", time = "08:00", createdAt = start)
        Store.standards.value = stds
        val slogs = mutableListOf<StdLog>()
        for (i in 1..24) {
            val d = today.minusDays(i.toLong())
            stds.forEachIndexed { j, st ->
                if (!st.periodic && d.dayOfWeek.value in st.days && (i + j) % 5 != 0) slogs += StdLog(st.id, d, (i + j) % 11 != 0)
            }
        }
        stds.filter { it.periodic }.forEachIndexed { j, st -> slogs += StdLog(st.id, today.minusDays((st.everyDays + j % 2).toLong()), true) }
        listOf("seed_b_breakfast", "seed_s_hair", "seed_s_spf", "seed_s_outfit", "seed_s_clothes").forEach { slogs += StdLog(it, today, true) }
        Store.stdLogs.value = slogs
        Store.stdIndex.value = slogs.stdIndex()
        Store.weights.value = listOf(82.0, 81.6, 81.5, 80.9, 80.6, 80.1, 79.8).mapIndexed { i, kg -> WeightEntry(start.plusDays(i * 4L), kg, "Seans sonrası") }
        Store.outfits.value = (0..10).associate { i -> today.minusDays(i + 1L) to OutfitLog(today.minusDays(i + 1L), "winter", (i * 2) % 6) }
        Store.bodyDays.value = mapOf(today to BodyDay(today, listOf(IdleEvent("15:40", "Can sıkıntısı", "geçti")), snackKcal = 150, offPlan = 1))
        com.omeronur.gelisio.data.Catalog.data.value = com.omeronur.gelisio.data.Catalog.parse(java.io.File("src/main/assets/catalog.json").readText(), "test")
        Store.bodyDays.value = mapOf(today to BodyDay(today, listOf(IdleEvent("15:40", "Can sıkıntısı", "geçti")), snackKcal = 150, offPlan = 1, eaten = setOf("breakfast"), moves = setOf("m1", "m2")))
        Store.langLogs.value = (1..9).flatMap { i -> listOf(com.omeronur.gelisio.data.LangLog("r$i", "ru", today.minusDays(i.toLong()), 20 + i * 3), com.omeronur.gelisio.data.LangLog("e$i", "en", today.minusDays(i.toLong()), 15)) } +
            com.omeronur.gelisio.data.LangLog("r0", "ru", today, 20)
        Store.profile.value = Store.profile.value.copy(dialysisDays = listOf(2, 4, 6))
        Store.life.value = (0..27).associate { i ->
            val d = today.minusDays(i.toLong())
            d to mapOf("sleep_h" to 6.5 + (i % 3) * 0.5, "bed_t" to (23 * 60 + (i % 4) * 15).toDouble(), "wake_t" to (7 * 60 + (i % 2) * 20).toDouble(),
                "screen_off" to (if (i % 4 == 0) 0.0 else 1.0), "energy" to (3 + i % 3).toDouble(), "clean" to 2.0, "protein" to 85.0, "sugar" to (i % 3).toDouble(),
                "social" to 40.0 + i * 3, "learn" to 25.0, "worship" to 1.0, "emotional" to 4.0, "mental" to (3 + i % 2).toDouble(), "control" to 3.0, "unwind" to (i % 2).toDouble(), "k_manifesto" to (if (i % 5 == 0) 0.0 else 1.0), "k_r_is" to 7.0, "k_h_enerji" to (6 + i % 4).toDouble())
        }
        Store.lifeMonths.value = mapOf(java.time.YearMonth.from(today).toString() to mapOf("income" to 60000.0, "saved" to 9000.0, "essential" to 24000.0))
        Store.lifeGoals.value = listOf(
            com.omeronur.gelisio.data.LifeGoal("g1", "career", "fin", "Aylık ciro", "₺", 150000.0, progress = mapOf(java.time.YearMonth.from(today).toString() to 90000.0)),
            com.omeronur.gelisio.data.LifeGoal("g2", "assets", "save", "Acil durum fonu", "₺", 120000.0, progress = mapOf(java.time.YearMonth.from(today).toString() to 40000.0)),
        )
        com.omeronur.gelisio.ui.theme.Hue.h.floatValue = com.omeronur.gelisio.ui.theme.Hue.START
        Store.settings.value = Store.settings.value + mapOf(
            "revenue" to mapOf("goal" to 150000.0, "avgDeal" to 30000.0, "cm" to 20.0, "mo" to 50.0, "oc" to 30.0, "workDays" to 22),
            "level" to 1,
            "seasons" to listOf(mapOf("id" to "s1", "start" to com.omeronur.gelisio.data.weekStart(today.minusWeeks(3)).toString(), "theme" to "Gelir sezonu", "goal" to "Ayda 150.000 ₺ ciro", "kpis" to listOf("i_fin", "i_musteri", "plan30"))),
            "brothers" to listOf(mapOf("name" to "Ahmet", "phone" to "05551112233")),
        )
        Store.life.value = Store.life.value.mapValues { (d, m) -> if (d == today) m + mapOf("rev_contact" to 6.0, "rev_meeting" to 1.0, "str_0" to 18.0) else m + mapOf("rev_contact" to 5.0, "str_0" to 12.0 + d.dayOfMonth % 5) }
        Store.loaded.value = true
    }

    @Composable
    private fun Frame(content: @Composable () -> Unit) {
        GelisioTheme {
            val haze = remember { HazeState() }
            GlassBackground(haze) { CompositionLocalProvider(LocalHaze provides haze) { content() } }
        }
    }

    private fun tab(i: Int) {
        Nav.tab.intValue = i
        paparazzi.snapshot { Frame { Tabs() } }
    }

    @Test fun t0_today() = tab(0)
    @Test fun t1_body() = tab(1)
    @Test fun t2_style() = tab(2)
    @Test fun t3_growth() = tab(3)
    @Test fun t4_work() = tab(4)
    @Test fun t5_me() = tab(5)
    @Test fun s_langs() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.LanguagesScreen() } }
    @Test fun s_report() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.ReportScreen(0) } }
    @Test fun s_badges() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.BadgesScreen() } }
    @Test fun s_avatar() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.AvatarEditScreen() } }
    @Test fun s_nutrition() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.NutritionScreen() } }
    @Test fun s_moves() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.MovesScreen() } }
    @Test fun s_body() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.BodyScreen() } }
    @Test fun s_style() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.StyleScreen() } }
    @Test fun s_idle() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.IdleScreen() } }
    @Test fun s_standard() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.StandardEditorScreen("seed_s_contour", null) } }
    @Test fun s_habitDetail() = paparazzi.snapshot { Frame { HabitDetailScreen("h1") } }
    @Test fun s_wizard() = paparazzi.snapshot { Frame { HabitWizardScreen(null, null) } }
    @Test fun s_project() = paparazzi.snapshot { Frame { ProjectDetailScreen("p1") } }
    @Test fun s_hobby() = paparazzi.snapshot { Frame { ProjectDetailScreen("p2") } }
    @Test fun l_hub() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.LifeHubScreen() } }
    @Test fun l_daily() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.LifeDailyScreen("sleep") } }
    @Test fun l_report() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.MonthReportScreen(java.time.YearMonth.from(LocalDate.now()).toString()) } }
    @Test fun l_monthly() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.LifeMonthlyScreen(null) } }
    @Test fun l_lang() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.LangDetailScreen("ru") } }
    @Test fun l_targets() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.LifeTargetsScreen() } }
    @Test fun k_0() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.KpiScreen(0) } }
    @Test fun k_1() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.KpiScreen(1) } }
    @Test fun k_2() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.KpiScreen(2) } }
    @Test fun k_3() = paparazzi.snapshot {
        val owner = object : androidx.activity.result.ActivityResultRegistryOwner {
            override val activityResultRegistry = object : androidx.activity.result.ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: androidx.activity.result.contract.ActivityResultContract<I, O>, input: I, options: androidx.core.app.ActivityOptionsCompat?) {}
            }
        }
        CompositionLocalProvider(androidx.activity.compose.LocalActivityResultRegistryOwner provides owner) { Frame { com.omeronur.gelisio.ui.screens.KpiScreen(3) } }
    }
    @Test fun c_today() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.TodayTab() } }
    @Test fun c_pano() = paparazzi.snapshot { com.omeronur.gelisio.ui.theme.Hue.h.floatValue = 200f; Frame { com.omeronur.gelisio.ui.screens.PanoTab() } }
    @Test fun c_revenue() = paparazzi.snapshot { com.omeronur.gelisio.ui.theme.Hue.h.floatValue = 150f; Frame { com.omeronur.gelisio.ui.screens.RevenueScreen() } }
    @Test fun c_weekly() = paparazzi.snapshot { com.omeronur.gelisio.ui.theme.Hue.h.floatValue = 40f; Frame { com.omeronur.gelisio.ui.screens.WeeklyBatchScreen() } }
    @Test fun c_levels() = paparazzi.snapshot { com.omeronur.gelisio.ui.theme.Hue.h.floatValue = 280f; Frame { com.omeronur.gelisio.ui.screens.LevelsScreen() } }
    @Test fun c_bro() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.BrotherhoodScreen() } }
    @Test fun c_strength() = paparazzi.snapshot { com.omeronur.gelisio.ui.theme.Hue.h.floatValue = 100f; Frame { com.omeronur.gelisio.ui.screens.StrengthScreen() } }
    @Test fun v_today() = tab(0)
    @Test fun v_me() = tab(4)
    @Test fun v_logo() = paparazzi.snapshot {
        com.omeronur.gelisio.ui.theme.Hue.h.floatValue = 200f
        Frame { com.omeronur.gelisio.ui.screens.LevelsScreen() }
    }
    @Test fun v_plan() = paparazzi.snapshot {
        Store.settings.value = Store.settings.value + mapOf("studyPlanDone" to listOf("w1ru1", "w1en1", "w2ru1"))
        Frame { com.omeronur.gelisio.ui.screens.StudyPlanScreen() }
    }
    @Test fun v_health() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.HealthPlanScreen() } }
    @Test fun v_nutrition() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.NutritionScreen() } }
    @Test fun v_reports() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.ReportsScreen() } }
    @Test fun ch_1() = charts(setOf("disc", "scores", "money"))
    @Test fun ch_2() = charts(setOf("sleep", "mood", "social"))
    @Test fun ch_3() = charts(setOf("funnel", "cats"))
    private fun charts(only: Set<String>) {
        com.omeronur.gelisio.ui.screens.ChartsDebug.sync = true
        com.omeronur.gelisio.ui.screens.ChartsDebug.only = only
        val t = LocalDate.now()
        Store.life.value = Store.life.value + (0L..29L).associate { b ->
            val d = t.minusDays(b); val w = kotlin.math.sin(b / 4.0)
            d to (Store.life.value[d].orEmpty() + mapOf("sleep_h" to 7.0 + w, "social" to 50.0 - b, "energy" to 3.6 + w / 2, "emotional" to 3.9, "mental" to 3.5 - w / 3, "rev_contact" to 5.0, "rev_meeting" to (b % 3).toDouble(), "rev_offer" to (if (b % 6 == 0L) 1.0 else 0.0)))
        }
        val owner = object : androidx.activity.result.ActivityResultRegistryOwner {
            override val activityResultRegistry = object : androidx.activity.result.ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: androidx.activity.result.contract.ActivityResultContract<I, O>, input: I, options: androidx.core.app.ActivityOptionsCompat?) {}
            }
        }
        paparazzi.snapshot { CompositionLocalProvider(androidx.activity.compose.LocalActivityResultRegistryOwner provides owner) { Frame { com.omeronur.gelisio.ui.screens.ChartsScreen() } } }
    }
    @Test fun c_seasons() = paparazzi.snapshot { Frame { com.omeronur.gelisio.ui.screens.SeasonsScreen() } }
    @Test fun s_deep() = paparazzi.snapshot { Frame { DeepSessionScreen(null) } }
}
