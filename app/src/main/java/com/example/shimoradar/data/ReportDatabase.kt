package com.example.shimoradar.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

private const val HOUR = 3_600_000L

data class ReportEvent(
    val id: Int,
    val reportId: Int,
    val message: String,
    val createdAt: Long,
    val seen: Boolean
)

class ReportDatabase(context: Context) : SQLiteOpenHelper(context, "shimoradar.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE reports (
                id INTEGER PRIMARY KEY,
                type TEXT NOT NULL,
                location TEXT NOT NULL,
                status TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                severity TEXT NOT NULL,
                description TEXT NOT NULL,
                photo_path TEXT,
                latitude REAL,
                longitude REAL,
                ai_label TEXT
            )"""
        )
        db.execSQL(
            """CREATE TABLE events (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                report_id INTEGER NOT NULL,
                message TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                seen INTEGER NOT NULL DEFAULT 0
            )"""
        )
        // The sample reports are inserted only once, when the database is first created.
        seedReports(System.currentTimeMillis()).forEach { db.insert("reports", null, it.toValues()) }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS events")
        db.execSQL("DROP TABLE IF EXISTS reports")
        onCreate(db)
    }

    fun getAllReports(): List<RoadReport> {
        val list = ArrayList<RoadReport>()
        readableDatabase.query("reports", null, null, null, null, null, "created_at DESC").use { c ->
            while (c.moveToNext()) list.add(c.toReport())
        }
        return list
    }

    fun insertReport(report: RoadReport) {
        writableDatabase.insert("reports", null, report.toValues())
    }

    fun updateStatus(id: Int, status: ReportStatus) {
        val values = ContentValues().apply { put("status", status.name) }
        writableDatabase.update("reports", values, "id = ?", arrayOf(id.toString()))
    }

    fun insertEvent(reportId: Int, message: String) {
        val values = ContentValues().apply {
            put("report_id", reportId)
            put("message", message)
            put("created_at", System.currentTimeMillis())
            put("seen", 0)
        }
        writableDatabase.insert("events", null, values)
    }

    fun getEvents(): List<ReportEvent> {
        val list = ArrayList<ReportEvent>()
        readableDatabase.query("events", null, null, null, null, null, "created_at DESC").use { c ->
            while (c.moveToNext()) {
                list.add(
                    ReportEvent(
                        id = c.getInt(c.getColumnIndexOrThrow("id")),
                        reportId = c.getInt(c.getColumnIndexOrThrow("report_id")),
                        message = c.getString(c.getColumnIndexOrThrow("message")),
                        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
                        seen = c.getInt(c.getColumnIndexOrThrow("seen")) == 1
                    )
                )
            }
        }
        return list
    }

    fun unseenCount(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM events WHERE seen = 0", null).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun markAllSeen() {
        writableDatabase.execSQL("UPDATE events SET seen = 1")
    }
}

private fun RoadReport.toValues() = ContentValues().apply {
    put("id", id)
    put("type", type)
    put("location", location)
    put("status", status.name)
    put("created_at", createdAt)
    put("severity", severity)
    put("description", description)
    put("photo_path", photoPath)
    put("latitude", latitude)
    put("longitude", longitude)
    put("ai_label", aiLabel)
}

private fun Cursor.toReport(): RoadReport {
    fun text(column: String): String = getString(getColumnIndexOrThrow(column))
    fun textOrNull(column: String): String? {
        val i = getColumnIndexOrThrow(column)
        return if (isNull(i)) null else getString(i)
    }
    fun doubleOrNull(column: String): Double? {
        val i = getColumnIndexOrThrow(column)
        return if (isNull(i)) null else getDouble(i)
    }
    return RoadReport(
        id = getInt(getColumnIndexOrThrow("id")),
        type = text("type"),
        location = text("location"),
        status = runCatching { ReportStatus.valueOf(text("status")) }.getOrDefault(ReportStatus.REPORTED),
        createdAt = getLong(getColumnIndexOrThrow("created_at")),
        severity = text("severity"),
        description = text("description"),
        photoPath = textOrNull("photo_path"),
        latitude = doubleOrNull("latitude"),
        longitude = doubleOrNull("longitude"),
        aiLabel = textOrNull("ai_label")
    )
}

private fun seedReports(now: Long) = listOf(
    RoadReport(
        id = 1, type = "Pothole", location = "Eastern Bypass, Ruiru Junction",
        status = ReportStatus.REPORTED, createdAt = now - 3 * HOUR, severity = "High",
        latitude = -1.1458, longitude = 36.9631
    ),
    RoadReport(
        id = 2, type = "Alligator crack", location = "Lang'ata Rd, near T-Mall",
        status = ReportStatus.UNDER_REPAIR, createdAt = now - 26 * HOUR, severity = "Medium",
        latitude = -1.1521, longitude = 36.9547
    ),
    RoadReport(
        id = 3, type = "Longitudinal crack", location = "Madaraka Est, Ole Sangale Rd",
        status = ReportStatus.REPAIRED, createdAt = now - 14 * 24 * HOUR, severity = "Low",
        latitude = -1.1389, longitude = 36.9702
    )
)
