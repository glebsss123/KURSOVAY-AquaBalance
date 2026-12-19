package com.aquabalance.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class AquaBalanceDatabase(context: Context) :
    SQLiteOpenHelper(context, "aquabalance.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE user_profile (id INTEGER PRIMARY KEY, daily_goal_ml INTEGER NOT NULL)")
        db.execSQL("INSERT INTO user_profile(id, daily_goal_ml) VALUES (1, 2000)")
        db.execSQL("""
            CREATE TABLE water_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                profile_id INTEGER NOT NULL,
                volume_ml INTEGER NOT NULL CHECK(volume_ml > 0),
                consumed_at INTEGER NOT NULL,
                FOREIGN KEY(profile_id) REFERENCES user_profile(id)
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE reminder_settings (
                id INTEGER PRIMARY KEY,
                profile_id INTEGER NOT NULL UNIQUE,
                enabled INTEGER NOT NULL DEFAULT 0,
                interval_minutes INTEGER NOT NULL DEFAULT 120,
                start_time TEXT NOT NULL DEFAULT '08:00',
                end_time TEXT NOT NULL DEFAULT '22:00',
                FOREIGN KEY(profile_id) REFERENCES user_profile(id)
            )
        """.trimIndent())
        db.execSQL("INSERT INTO reminder_settings(id, profile_id, enabled, interval_minutes, start_time, end_time) VALUES (1,1,0,120,'08:00','22:00')")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // При изменении схемы здесь добавляются миграции базы данных.
    }

    fun saveDailyGoal(goal: Int) {
        require(goal in 250..10000)
        writableDatabase.update("user_profile",
            ContentValues().apply { put("daily_goal_ml", goal) }, "id = ?", arrayOf("1"))
    }

    fun getDailyGoal(): Int =
        readableDatabase.rawQuery("SELECT daily_goal_ml FROM user_profile WHERE id=1", null)
            .use { if (it.moveToFirst()) it.getInt(0) else 2000 }

    fun saveReminder(enabled: Boolean, interval: Int, start: String, end: String) {
        val values = ContentValues().apply {
            put("enabled", if (enabled) 1 else 0)
            put("interval_minutes", interval)
            put("start_time", start)
            put("end_time", end)
        }
        writableDatabase.update("reminder_settings", values, "id=1", null)
    }

    fun getReminder(): android.content.ContentValues {
        val values = android.content.ContentValues()
        readableDatabase.rawQuery("SELECT enabled, interval_minutes, start_time, end_time FROM reminder_settings WHERE id=1", null).use {
            if (it.moveToFirst()) {
                values.put("enabled", it.getInt(0)); values.put("interval_minutes", it.getInt(1))
                values.put("start_time", it.getString(2)); values.put("end_time", it.getString(3))
            }
        }
        return values
    }
}
