package com.omeronur.gelisio.integr

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Health Connect: Samsung Health, Google Fit, saat uygulamaları vb.nin ortak deposu.
 * Adım, uyku, egzersiz (koşu dahil) ve tartı yalnızca okunur.
 */
object Health {
    val permissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
    )

    fun available(ctx: Context) = HealthConnectClient.getSdkStatus(ctx) == HealthConnectClient.SDK_AVAILABLE

    fun client(ctx: Context): HealthConnectClient? = if (available(ctx)) HealthConnectClient.getOrCreate(ctx) else null

    suspend fun granted(ctx: Context): Set<String> =
        client(ctx)?.permissionController?.getGrantedPermissions().orEmpty()

    private val zone get() = ZoneId.systemDefault()
    private fun dayRange(d: LocalDate) = TimeRangeFilter.between(d.atStartOfDay(zone).toInstant(), d.plusDays(1).atStartOfDay(zone).toInstant())

    suspend fun steps(ctx: Context, d: LocalDate = LocalDate.now()): Long? = runCatching {
        client(ctx)!!.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), dayRange(d)))[StepsRecord.COUNT_TOTAL]
    }.getOrNull()

    /** Gece → uyuduğu süre (dk); uyanış gününe yazılır. */
    suspend fun sleepByDay(ctx: Context, days: Int = 56): Map<LocalDate, Int> = runCatching {
        val from = LocalDate.now().minusDays(days.toLong()).atStartOfDay(zone).toInstant()
        val recs = client(ctx)!!.readRecords(ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.after(from))).records
        recs.groupBy { it.endTime.atZone(zone).toLocalDate() }
            .mapValues { (_, l) -> l.sumOf { Duration.between(it.startTime, it.endTime).toMinutes() }.toInt() }
    }.getOrDefault(emptyMap())

    data class Workout(val date: LocalDate, val title: String, val minutes: Int, val type: Int)

    suspend fun workouts(ctx: Context, days: Int = 14): List<Workout> = runCatching {
        val from = Instant.now().minus(Duration.ofDays(days.toLong()))
        client(ctx)!!.readRecords(ReadRecordsRequest(ExerciseSessionRecord::class, TimeRangeFilter.after(from))).records
            .map { r ->
                Workout(
                    r.startTime.atZone(zone).toLocalDate(),
                    r.title?.takeIf { it.isNotBlank() } ?: typeName(r.exerciseType),
                    Duration.between(r.startTime, r.endTime).toMinutes().toInt(),
                    r.exerciseType,
                )
            }.sortedByDescending { it.date }
    }.getOrDefault(emptyList())

    suspend fun weights(ctx: Context, days: Int = 120): Map<LocalDate, Double> = runCatching {
        val from = Instant.now().minus(Duration.ofDays(days.toLong()))
        client(ctx)!!.readRecords(ReadRecordsRequest(WeightRecord::class, TimeRangeFilter.after(from))).records
            .associate { it.time.atZone(zone).toLocalDate() to it.weight.inKilograms }
    }.getOrDefault(emptyMap())

    private fun typeName(t: Int) = when (t) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Koşu"
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Yürüyüş"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Bisiklet"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL, ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Yüzme"
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING, ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> "Kuvvet"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
        else -> "Egzersiz"
    }
}
