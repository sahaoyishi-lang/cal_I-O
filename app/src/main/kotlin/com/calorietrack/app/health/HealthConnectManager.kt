package com.calorietrack.app.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

data class HealthSyncResult(
    val activeCaloriesKcal: Int,
    val totalCaloriesKcal: Int,
    val steps: Int,
    val statusMessage: String
)

enum class HealthConnectAvailability {
    AVAILABLE,
    NEEDS_UPDATE,
    NOT_INSTALLED
}

/**
 * Reads walking steps and active/total kilocalories burned from Android Health Connect,
 * which receives synced smartwatch workouts from Da Fit, Google Fit, Samsung Health, etc.
 */
object HealthConnectManager {

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
    )

    fun checkAvailability(context: Context): HealthConnectAvailability {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthConnectAvailability.NOT_INSTALLED
        }
        return when (HealthConnectClient.getSdkStatus(context, "com.google.android.apps.healthdata")) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.NEEDS_UPDATE
            else -> HealthConnectAvailability.NOT_INSTALLED
        }
    }

    suspend fun hasAllPermissions(context: Context): Boolean {
        if (checkAvailability(context) != HealthConnectAvailability.AVAILABLE) return false
        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(requiredPermissions)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun readTodayActivity(context: Context): Result<HealthSyncResult> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return Result.failure(IllegalStateException("Health Connect requires Android 8.0 or newer."))
        }
        if (checkAvailability(context) != HealthConnectAvailability.AVAILABLE) {
            return Result.failure(IllegalStateException("Health Connect is not installed or needs an update."))
        }

        return try {
            val client = HealthConnectClient.getOrCreate(context)
            val zone = ZoneId.systemDefault()
            val startOfDay: Instant = LocalDate.now(zone).atStartOfDay(zone).toInstant()
            val now: Instant = Instant.now()

            val response = client.aggregate(
                AggregateRequest(
                    metrics = setOf(
                        StepsRecord.COUNT_TOTAL,
                        ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL,
                        TotalCaloriesBurnedRecord.ENERGY_TOTAL
                    ),
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
                )
            )

            val steps = (response[StepsRecord.COUNT_TOTAL] ?: 0L).toInt()
            val activeKcal = (response[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0).roundToInt()
            val totalKcal = (response[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories ?: 0.0).roundToInt()

            // If a watch only pushed steps without active calorie records, estimate walking burn (~0.04 kcal per step)
            val effectiveActiveKcal = when {
                activeKcal > 0 -> activeKcal
                steps > 0 -> (steps * 0.04f).roundToInt()
                else -> 0
            }

            val msg = when {
                activeKcal > 0 -> "Synced $activeKcal kcal & $steps steps from Health Connect!"
                steps > 0 -> "Synced $steps steps (~$effectiveActiveKcal kcal walking burn) from Health Connect!"
                else -> "Connected! No steps or watch burn recorded in Health Connect today yet. Make sure Da Fit / Google Fit sync is enabled."
            }

            Result.success(
                HealthSyncResult(
                    activeCaloriesKcal = effectiveActiveKcal,
                    totalCaloriesKcal = totalKcal,
                    steps = steps,
                    statusMessage = msg
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openHealthConnectOrPlayStore(context: Context) {
        try {
            val intent = Intent("android.health.connect.action.HEALTH_HOME_SETTINGS").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val playIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=com.google.android.apps.healthdata")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(playIntent)
            } catch (_: Exception) {
            }
        }
    }
}
