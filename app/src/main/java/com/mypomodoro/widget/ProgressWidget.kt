package com.mypomodoro.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.SizeF
import android.widget.RemoteViews
import com.mypomodoro.MainActivity
import com.mypomodoro.PomodoroApp
import com.mypomodoro.R
import com.mypomodoro.domain.usecase.completedStreak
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
        private val refreshActions = setOf(
            AppWidgetManager.ACTION_APPWIDGET_UPDATE, AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED,
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
        private val dayCells = listOf(R.id.day1, R.id.day2, R.id.day3, R.id.day4, R.id.day5, R.id.day6, R.id.day7)

        fun refresh(context: Context) {
            context.sendBroadcast(Intent(context, ProgressWidget::class.java)
                .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE))
        }

        private suspend fun render(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(android.content.ComponentName(context, ProgressWidget::class.java))
            if (ids.isEmpty()) return
            val days = (context as PomodoroApp).repository.days.first()
            val today = LocalDate.now()
            val monday = today.minusDays(today.dayOfWeek.value - 1L)
            val click = PendingIntent.getActivity(context, 19,
                Intent(context, MainActivity::class.java).setAction(MainActivity.OPEN_STREAK)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            fun card(layout: Int) = RemoteViews(context.packageName, layout).apply {
                setOnClickPendingIntent(R.id.widget_card, click)
                setTextViewText(R.id.widget_streak, "${completedStreak(days, today)} ngày")
                setTextViewText(R.id.widget_goal,
                    if (days[today]?.complete == true) "★  Hôm nay" else "Thiền 5p hoặc tập trung 60p")
            }
            val wide = card(R.layout.widget_week).apply {
                dayCells.forEachIndexed { index, id ->
                    val date = monday.plusDays(index.toLong())
                    val done = days[date]?.complete == true
                    val label = if (index == 6) "CN" else "T${index + 2}"
                    setTextViewText(id, "$label\n${if (done) "★" else if (date == today) "◉" else "○"}")
                    setTextColor(id, context.getColor(if (done) R.color.widget_star else R.color.widget_ink))
                    setContentDescription(id, "$label ${date.dayOfMonth}, ${if (done) "đã hoàn thành" else "chưa hoàn thành"}")
                }
            }
            manager.updateAppWidget(ids, RemoteViews(mapOf(
                SizeF(110f, 84f) to card(R.layout.widget_small),
                SizeF(250f, 100f) to wide
            )))
        }
    }
}
