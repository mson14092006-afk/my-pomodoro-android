package com.mypomodoro

import android.content.Context
import android.util.SizeF
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mypomodoro.domain.usecase.DayProgress
import com.mypomodoro.widget.ProgressWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class ProgressWidgetTest {
    @Test
    fun launcherCanInflateBothSizesAndBindNavigation() {
        var result: Result<Unit>? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            result = runCatching { verifyLayouts() }
        }
        requireNotNull(result).getOrThrow()
    }

    private fun verifyLayouts() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val today = LocalDate.of(2026, 12, 28)
        val layouts = ProgressWidget.layouts(context, mapOf(today to DayProgress(meditation = 5)), today)
        assertEquals(2, layouts.size)

        layouts.values.forEach { widget ->
            val root = widget.apply(context, FrameLayout(context))
            assertEquals("1 ngày", root.findViewById<TextView>(R.id.widget_streak).text.toString())
            listOf(R.id.widget_card, R.id.widget_summary, R.id.widget_focus, R.id.widget_meditation).forEach { id ->
                assertTrue(root.findViewById<View>(id).hasOnClickListeners())
            }
        }

        val week = layouts.getValue(SizeF(244f, 116f)).apply(context, FrameLayout(context))
        assertNotNull(week.findViewById<ImageView>(R.id.flame1).drawable)
        assertNotNull(week.findViewById<View>(R.id.day1).background)
        assertTrue(week.findViewById<View>(R.id.widget_week_days).hasOnClickListeners())
    }
}
