package com.tit.nimonsapp.data.repository

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.tit.nimonsapp.model.DatabaseHelper
import com.tit.nimonsapp.model.LocationHistory
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class AnalyticsSummary(
    val thisMonthKm: Double,
    val totalKm: Double,
    val dailyAvgKm: Double,
    val activeDays: Int,
    val dailyDistances: List<Pair<Int, Double>>,
    val recentLocations: List<LocationHistory>,
)

class LocationHistoryRepository(
    private val context: Context,
) {
    private val db = DatabaseHelper.getInstance(context)

    fun getSummary(): AnalyticsSummary {
        val allPoints = db.getLocationHistoryAsc()
        val totalKm = sumDistances(allPoints)

        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val yearMonth = YearMonth.now(zone)
        val monthStart =
            yearMonth
                .atDay(1)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()
        val monthEnd =
            yearMonth
                .atEndOfMonth()
                .plusDays(1)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()

        val monthPoints = db.getLocationHistoryInRange(monthStart, monthEnd)
        val thisMonthKm = sumDistances(monthPoints)

        val activeDays = db.getActiveDaysCount()
        val dailyAvgKm = if (activeDays > 0) totalKm / activeDays else 0.0

        val dailyDistances =
            (1..yearMonth.lengthOfMonth()).map { day ->
                val dayStart =
                    yearMonth
                        .atDay(day)
                        .atStartOfDay(zone)
                        .toInstant()
                        .toEpochMilli()
                val dayEnd =
                    yearMonth
                        .atDay(day)
                        .plusDays(1)
                        .atStartOfDay(zone)
                        .toInstant()
                        .toEpochMilli()
                val dayPoints = monthPoints.filter { it.recordedAt >= dayStart && it.recordedAt < dayEnd }
                day to sumDistances(dayPoints)
            }

        return AnalyticsSummary(
            thisMonthKm = thisMonthKm,
            totalKm = totalKm,
            dailyAvgKm = dailyAvgKm,
            activeDays = activeDays,
            dailyDistances = dailyDistances,
            recentLocations = db.getRecentLocationHistory(20),
        )
    }

    fun exportCsv(): Intent {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val summary = getSummary()
        val file = File(context.cacheDir, "analytics_export.csv")

        FileWriter(file).use { writer ->
            writer.appendLine("timestamp,latitude,longitude")
            db.getLocationHistoryAsc().forEach { loc ->
                writer.appendLine("${sdf.format(Date(loc.recordedAt))},${loc.latitude},${loc.longitude}")
            }
            writer.appendLine()
            writer.appendLine("metric,value")
            writer.appendLine("total_distance_km,${summary.totalKm.fmt()}")
            writer.appendLine("monthly_distance_km,${summary.thisMonthKm.fmt()}")
            writer.appendLine("daily_avg_km,${summary.dailyAvgKm.fmt()}")
            writer.appendLine("active_days,${summary.activeDays}")
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun sumDistances(points: List<LocationHistory>): Double =
        points.zipWithNext().sumOf { (a, b) -> haversine(a.latitude, a.longitude, b.latitude, b.longitude) }

    private fun haversine(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double,
    ): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a =
            sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return r * 2 * asin(sqrt(a))
    }

    private fun Double.fmt() = String.format(Locale.US, "%.2f", this)
}
