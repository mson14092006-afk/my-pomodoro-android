package com.mypomodoro.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.SizeF
import android.util.TypedValue
import android.widget.RemoteViews
import com.mypomodoro.MainActivity
import com.mypomodoro.PomodoroApp
import com.mypomodoro.R
import com.mypomodoro.domain.usecase.DayProgress
import com.mypomodoro.domain.usecase.totalXp
import com.mypomodoro.domain.usecase.completedStreak
import com.mypomodoro.domain.usecase.level
import com.mypomodoro.domain.usecase.rank
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class ProgressWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action !in refreshActions) return
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeout(8_000) { render(context.applicationContext) }
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        private const val REFRESH = "com.mypomodoro.REFRESH_WIDGET"
        private val refreshActions = setOf(
            REFRESH, AppWidgetManager.ACTION_APPWIDGET_UPDATE, AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED,
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
        private data class DayCell(val card: Int, val label: Int, val flame: Int)

        private val dayCells = listOf(
            DayCell(R.id.day1, R.id.label1, R.id.flame1),
            DayCell(R.id.day2, R.id.label2, R.id.flame2),
            DayCell(R.id.day3, R.id.label3, R.id.flame3),
            DayCell(R.id.day4, R.id.label4, R.id.flame4),
            DayCell(R.id.day5, R.id.label5, R.id.flame5),
            DayCell(R.id.day6, R.id.label6, R.id.flame6),
            DayCell(R.id.day7, R.id.label7, R.id.flame7),
        )

        fun refresh(context: Context) {
            context.sendBroadcast(Intent(context, ProgressWidget::class.java)
                .setAction(REFRESH))
        }

        private suspend fun render(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(android.content.ComponentName(context, ProgressWidget::class.java))
            if (ids.isEmpty()) return
            val days = (context as PomodoroApp).repository.days.first()
            manager.updateAppWidget(ids, RemoteViews(layouts(context, days, LocalDate.now())))
        }

        internal fun layouts(
            context: Context,
            days: Map<LocalDate, DayProgress>,
            today: LocalDate,
        ): Map<SizeF, RemoteViews> {
            val monday = today.minusDays(today.dayOfWeek.value - 1L)
            val xp = totalXp(days.values)
            val streak = "${completedStreak(days, today)} ngày"
            val tier = "Cấp ${level(xp)}"
            val title = rank(xp).title

            fun open(action: String) = PendingIntent.getActivity(context, 19,
                Intent(context, MainActivity::class.java).setAction(action)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

            val openStreak = open(MainActivity.OPEN_STREAK)
            val openFocus = open(MainActivity.OPEN_FOCUS)
            val openMeditation = open(MainActivity.OPEN_MEDITATION)
            fun card(layout: Int) = RemoteViews(context.packageName, layout).apply {
                setOnClickPendingIntent(android.R.id.background, openStreak)
                setOnClickPendingIntent(R.id.widget_summary, openStreak)
                setOnClickPendingIntent(R.id.widget_focus, openFocus)
                setOnClickPendingIntent(R.id.widget_meditation, openMeditation)
                setTextViewText(R.id.widget_level, "$tier $title")
                setTextViewText(R.id.widget_streak, streak)
                setContentDescription(R.id.widget_summary, "$tier, $title, $streak")
            }
            val wide = card(R.layout.widget_week).apply {
                setOnClickPendingIntent(R.id.widget_week_days, openStreak)
                dayCells.forEachIndexed { index, cell ->
                    val date = monday.plusDays(index.toLong())
                    val done = days[date]?.complete == true
                    val label = if (index == 6) "CN" else "T${index + 2}"
                    setTextViewText(cell.label, label)
                    setImageViewResource(cell.flame, if (done) R.drawable.widget_flame_lit else R.drawable.widget_flame_idle)
                    setInt(cell.card, "setBackgroundResource", if (date == today) R.drawable.widget_today else 0)
                    val state = if (done) "đã hoàn thành" else "chưa hoàn thành"
                    setContentDescription(cell.card, "$label ${date.dayOfMonth}, $state${if (date == today) ", hôm nay" else ""}")
                }
            }
            val tall = RemoteViews(wide).apply {
                setViewLayoutHeight(R.id.widget_level, 19f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.widget_streak, 29f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.widget_week_days, 43f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.widget_focus, 33f, TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.widget_meditation, 33f, TypedValue.COMPLEX_UNIT_DIP)
            }
            return mapOf(
                SizeF(110f, 84f) to card(R.layout.widget_small),
                SizeF(244f, 108f) to wide,
                SizeF(244f, 144f) to tall,
            )
        }
    }
}
