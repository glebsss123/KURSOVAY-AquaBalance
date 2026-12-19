package com.aquabalance.app.data

import android.content.ContentValues
import com.aquabalance.app.model.WaterEntry
import java.util.Calendar

class WaterRepository(private val dbHelper: AquaBalanceDatabase) {
    fun addWater(profileId: Long, volumeMl: Int): Long {
        require(volumeMl > 0) { "Объём воды должен быть больше нуля" }
        val values = ContentValues().apply {
            put("profile_id", profileId); put("volume_ml", volumeMl)
            put("consumed_at", System.currentTimeMillis())
        }
        return dbHelper.writableDatabase.insertOrThrow("water_entries", null, values)
    }

    fun getAllEntries(): List<WaterEntry> {
        val list = mutableListOf<WaterEntry>()
        dbHelper.readableDatabase.rawQuery(
            "SELECT id, profile_id, volume_ml, consumed_at FROM water_entries ORDER BY consumed_at DESC", null
        ).use { c ->
            while (c.moveToNext()) list.add(WaterEntry(c.getLong(0), c.getLong(1), c.getInt(2), c.getLong(3)))
        }
        return list
    }

    fun getEntriesByDate(start: Long, end: Long): List<WaterEntry> =
        getAllEntries().filter { it.consumedAt in start until end }

    fun getDailyIntake(profileId: Long): Int {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_MONTH, 1)
        val end = cal.timeInMillis
        return dbHelper.readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(volume_ml),0) FROM water_entries WHERE profile_id=? AND consumed_at>=? AND consumed_at<?",
            arrayOf(profileId.toString(), start.toString(), end.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }
    }

    fun deleteEntry(id: Long) {
        dbHelper.writableDatabase.delete("water_entries", "id=?", arrayOf(id.toString()))
    }

    fun getUserProfile() = com.aquabalance.app.model.UserProfile(dailyGoalMl = dbHelper.getDailyGoal())
}
