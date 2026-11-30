package com.example.shimoradar.data

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import com.example.shimoradar.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ReportStatus(val label: String) {
    REPORTED("Reported"),
    UNDER_REPAIR("Under repair"),
    REPAIRED("Repaired")
}

data class RoadReport(
    val id: Int,
    val type: String,
    val location: String,
    val status: ReportStatus,
    val createdAt: Long,
    val severity: String = "Medium",
    val description: String = "",
    val photoPath: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val aiLabel: String? = null
) {
    @get:DrawableRes
    val iconRes: Int get() = MockData.iconFor(type)

    /** "Just now", "3 h ago", "Yesterday", "12 Nov": worked out from [createdAt]. */
    val whenText: String get() = relativeTime(createdAt)
}

fun relativeTime(createdAt: Long, now: Long = System.currentTimeMillis()): String {
    val minutes = (now - createdAt) / 60_000
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 24 * 60 -> "${minutes / 60} h ago"
        minutes < 48 * 60 -> "Yesterday"
        else -> SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(createdAt))
    }
}

object MockData {
    /** The list the screens read. It is loaded from the database at start-up. */
    val reports = mutableStateListOf<RoadReport>()

    var unseenUpdates by mutableIntStateOf(0)
        private set

    private var db: ReportDatabase? = null

    fun init(context: Context) {
        if (db != null) return
        val database = ReportDatabase(context.applicationContext)
        db = database
        reports.clear()
        reports.addAll(database.getAllReports())
        unseenUpdates = database.unseenCount()
    }

    fun nextId(): Int = (reports.maxOfOrNull { it.id } ?: 0) + 1

    fun addReport(report: RoadReport) {
        reports.add(0, report)
        db?.insertReport(report)
    }

    fun updateStatus(id: Int, status: ReportStatus) {
        val index = reports.indexOfFirst { it.id == id }
        if (index < 0 || reports[index].status == status) return
        val updated = reports[index].copy(status = status)
        reports[index] = updated
        db?.updateStatus(id, status)
        db?.insertEvent(
            id,
            "Your ${updated.type.lowercase()} report at ${updated.location} is now ${status.label.lowercase()}"
        )
        unseenUpdates = db?.unseenCount() ?: 0
    }

    fun events(): List<ReportEvent> = db?.getEvents().orEmpty()

    fun markUpdatesSeen() {
        db?.markAllSeen()
        unseenUpdates = 0
    }

    @DrawableRes
    fun iconFor(type: String): Int = when (type) {
        "Pothole" -> R.drawable.ic_pothole
        "Flooding" -> R.drawable.ic_flood
        else -> R.drawable.ic_crack
    }
}
