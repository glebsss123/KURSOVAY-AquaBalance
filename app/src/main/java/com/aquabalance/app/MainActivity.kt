package com.aquabalance.app

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.aquabalance.app.data.AquaBalanceDatabase
import com.aquabalance.app.data.WaterRepository
import com.aquabalance.app.logic.GoalCalculator
import com.aquabalance.app.logic.StatisticsCalculator
import com.aquabalance.app.model.WaterEntry
import com.aquabalance.app.reminder.ReminderScheduler
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {
    private val blue = Color.rgb(38, 177, 190)
    private val dark = Color.rgb(35, 57, 68)
    private val pale = Color.rgb(232, 249, 249)
    private lateinit var db: AquaBalanceDatabase
    private lateinit var repo: WaterRepository
    private lateinit var content: LinearLayout
    private var selectedTab = "Главная"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = AquaBalanceDatabase(this)
        repo = WaterRepository(db)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 55)
        }
        buildShell()
        showHome()
    }

    private fun buildShell() {
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(247, 251, 251))
        }
        val header = TextView(this).apply {
            text = "AquaBalance"; textSize = 25f; setTextColor(dark)
            setTypeface(null, Typeface.BOLD); setPadding(22, 24, 16, 18)
        }
        outer.addView(header)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(18, 4, 18, 12)
        }
        outer.addView(ScrollView(this).apply { addView(content) },
            LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this).apply {
            setBackgroundColor(Color.WHITE); gravity = Gravity.CENTER
        }
        listOf("Главная", "Статистика", "История", "Настройки").forEach { label ->
            val b = TextView(this).apply {
                text = label; textSize = 12f; gravity = Gravity.CENTER
                setTextColor(if (label == selectedTab) blue else dark)
                setPadding(5, 16, 5, 16)
                setOnClickListener {
                    selectedTab = label
                    when (label) {
                        "Главная" -> showHome()
                        "Статистика" -> showStatistics()
                        "История" -> showHistory()
                        else -> showSettings()
                    }
                    // Обновление цвета панели навигации происходит при перерисовке экрана.
                    nav.invalidate()
                }
            }
            nav.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
        }
        outer.addView(nav)
        setContentView(outer)
    }

    private fun reset(title: String) {
        content.removeAllViews()
        val h = TextView(this).apply {
            text = title; textSize = 21f; setTextColor(dark)
            setTypeface(null, Typeface.BOLD); setPadding(2, 12, 2, 16)
        }
        content.addView(h)
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(18, 18, 18, 18)
        background = rounded(Color.WHITE, 22)
        elevation = 2f
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = radius.toFloat() }

    private fun text(value: String, size: Float = 16f, color: Int = dark, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }

    private fun addCard(view: View, top: Int = 10) {
        content.addView(view, LinearLayout.LayoutParams(-1, -2).apply { topMargin = top })
    }

    private fun action(label: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label; isAllCaps = false; setTextColor(Color.WHITE)
            background = rounded(blue, 18); setOnClickListener { onClick() }
        }

    private fun showHome() {
        reset("Сегодня, ${SimpleDateFormat("d MMMM", Locale("ru")).format(Date())}")
        val consumed = repo.getDailyIntake(1)
        val goal = db.getDailyGoal()
        val progress = GoalCalculator.calculateProgress(consumed, goal)
        val hero = card()
        hero.gravity = Gravity.CENTER
        hero.addView(text("Выпито сегодня", 15f, Color.GRAY))
        hero.addView(text("$consumed мл", 34f, dark, true).apply { setPadding(0, 10, 0, 4) })
        hero.addView(text("из $goal мл", 16f, Color.GRAY))
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            this.progress = progress.progressPercent
            progressTintList = android.content.res.ColorStateList.valueOf(Color.BLUE)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(pale)
        }

        hero.addView(bar, LinearLayout.LayoutParams(-1, 14).apply { topMargin = 18; bottomMargin = 10 })
        hero.addView(text("${progress.progressPercent}% цели выполнено", 14f, blue, true))
        hero.addView(text(if (progress.remainingMl > 0) "Осталось ${progress.remainingMl} мл" else "Суточная цель достигнута!", 14f, Color.GRAY).apply { setPadding(0, 8, 0, 0) })
        addCard(hero, 4)

        val quick = card()
        quick.addView(text("Быстрое добавление", 18f, dark, true))
        val row1 = LinearLayout(this)
        listOf(150, 250, 500).forEach { ml ->
            row1.addView(action("+ $ml мл") { addWater(ml) }, LinearLayout.LayoutParams(0, 54, 1f).apply { setMargins(4, 12, 4, 4) })
        }
        quick.addView(row1)
        quick.addView(action("＋ Добавить свой объём") { showAddDialog() })
        addCard(quick)
        val summary = card()
        summary.addView(text("Ваш прогресс", 18f, dark, true))
        summary.addView(text("Записей сегодня: ${repo.getEntriesByDate(todayStart(), tomorrowStart()).size}", 15f, Color.GRAY).apply { setPadding(0, 10, 0, 0) })
        addCard(summary)
    }

    private fun addWater(ml: Int) {
        if (ml <= 0) { Toast.makeText(this, "Введите положительный объём", Toast.LENGTH_SHORT).show(); return }
        repo.addWater(1, ml)
        Toast.makeText(this, "Добавлено $ml мл", Toast.LENGTH_SHORT).show()
        showHome()
    }

    private fun showAddDialog() {
        val input = EditText(this).apply {
            hint = "Объём в миллилитрах"; inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        AlertDialog.Builder(this).setTitle("Добавить воду")
            .setMessage("Укажите выпитый объём")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                val value = input.text.toString().toIntOrNull()
                if (value == null || value <= 0) Toast.makeText(this, "Введите число больше нуля", Toast.LENGTH_LONG).show()
                else addWater(value)
            }.setNegativeButton("Отмена", null).show()
    }

    private fun showStatistics() {
        reset("Статистика за неделю")
        val entries = repo.getAllEntries()
        val days = StatisticsCalculator.weekly(entries)
        val total = days.sumOf { it.volumeMl }
        val average = total / 7
        val summary = card()
        summary.addView(text("Всего за неделю", 14f, Color.GRAY))
        summary.addView(text("$total мл", 30f, dark, true))
        summary.addView(text("Среднее за день: $average мл", 15f, blue, true).apply { setPadding(0, 6, 0, 0) })
        addCard(summary, 4)
        val chart = card()
        chart.addView(text("Потребление по дням", 18f, dark, true))
        val max = (days.maxOfOrNull { it.volumeMl } ?: 0).coerceAtLeast(2000)
        days.forEach { day ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            line.addView(text(day.label, 13f, dark), LinearLayout.LayoutParams(34, -2))
            val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                this.max = max; progress = day.volumeMl
                progressTintList = android.content.res.ColorStateList.valueOf(blue)
            }
            line.addView(bar, LinearLayout.LayoutParams(0, 18, 1f).apply { setMargins(8, 8, 8, 8) })
            line.addView(text("${day.volumeMl}", 12f, Color.GRAY))
            chart.addView(line)
        }
        addCard(chart)
        val active = days.count { it.volumeMl > 0 }
        addCard(card().apply {
            addView(text("Дней с записями: $active из 7", 16f, dark, true))
        })
    }

    private fun showHistory() {
        reset("История потребления")
        val entries = repo.getAllEntries()
        if (entries.isEmpty()) {
            addCard(card().apply { addView(text("Записей пока нет. Добавьте первую порцию воды на главном экране.", 15f, Color.GRAY)) }, 4)
            return
        }
        entries.forEach { entry ->
            val item = card()
            val date = SimpleDateFormat("dd.MM.yyyy • HH:mm", Locale("ru")).format(Date(entry.consumedAt))
            item.addView(text("${entry.volumeMl} мл", 19f, dark, true))
            item.addView(text(date, 13f, Color.GRAY).apply { setPadding(0, 4, 0, 8) })
            item.addView(action("Удалить запись") {
                AlertDialog.Builder(this).setMessage("Удалить запись ${entry.volumeMl} мл?")
                    .setPositiveButton("Удалить") { _, _ -> repo.deleteEntry(entry.id); showHistory() }
                    .setNegativeButton("Отмена", null).show()
            })
            addCard(item, 8)
        }
    }

    private fun showSettings() {
        reset("Настройки")
        val goalInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(db.getDailyGoal().toString()); hint = "Суточная цель, мл"
        }
        val goalCard = card()
        goalCard.addView(text("Суточная цель", 17f, dark, true))
        goalCard.addView(goalInput)
        goalCard.addView(action("Сохранить цель") {
            val goal = goalInput.text.toString().toIntOrNull()
            if (goal == null || goal !in 250..10000) Toast.makeText(this, "Укажите значение от 250 до 10000 мл", Toast.LENGTH_LONG).show()
            else { db.saveDailyGoal(goal); Toast.makeText(this, "Цель сохранена", Toast.LENGTH_SHORT).show() }
        })
        addCard(goalCard, 4)

        val settings = db.getReminder()
        val enabled = CheckBox(this).apply {
            text = "Включить напоминания"; isChecked = settings.getAsInteger("enabled") == 1
        }
        val interval = EditText(this).apply {
            hint = "Интервал в минутах"; inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(settings.getAsInteger("interval_minutes")?.toString() ?: "120")
        }
        val start = EditText(this).apply { isFocusable = false; setText(settings.getAsString("start_time") ?: "08:00") }
        val end = EditText(this).apply { isFocusable = false; setText(settings.getAsString("end_time") ?: "22:00") }
        fun timePicker(target: EditText) {
            val parts = target.text.toString().split(":")
            TimePickerDialog(this, { _, h, m -> target.setText(String.format(Locale.US, "%02d:%02d", h, m)) },
                parts.getOrNull(0)?.toIntOrNull() ?: 8, parts.getOrNull(1)?.toIntOrNull() ?: 0, true).show()
        }
        start.setOnClickListener { timePicker(start) }; end.setOnClickListener { timePicker(end) }
        val reminderCard = card()
        reminderCard.addView(text("Напоминания", 17f, dark, true))
        reminderCard.addView(enabled)
        reminderCard.addView(text("Интервал (минуты)", 14f, Color.GRAY))
        reminderCard.addView(interval)
        reminderCard.addView(text("Время начала", 14f, Color.GRAY))
        reminderCard.addView(start)
        reminderCard.addView(text("Время окончания", 14f, Color.GRAY))
        reminderCard.addView(end)
        reminderCard.addView(action("Сохранить настройки") {
            val minutes = interval.text.toString().toIntOrNull()
            if (minutes == null || minutes < 15) {
                Toast.makeText(this, "Минимальный интервал — 15 минут", Toast.LENGTH_LONG).show()
            } else {
                db.saveReminder(enabled.isChecked, minutes, start.text.toString(), end.text.toString())
                if (enabled.isChecked) ReminderScheduler.schedule(this, minutes) else ReminderScheduler.cancel(this)
                Toast.makeText(this, "Настройки сохранены", Toast.LENGTH_SHORT).show()
            }
        })
        addCard(reminderCard)
    }

    private fun todayStart(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    private fun tomorrowStart(): Long = Calendar.getInstance().apply {
        timeInMillis = todayStart(); add(Calendar.DAY_OF_MONTH, 1)
    }.timeInMillis

    override fun onDestroy() {
        db.close()
        super.onDestroy()
    }
}
