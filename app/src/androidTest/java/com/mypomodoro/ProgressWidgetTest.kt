package com.mypomodoro

import android.content.Context
import android.util.SizeF
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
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

        layouts.forEach { (size, widget) ->
            val root = widget.apply(context, FrameLayout(context)) as ViewGroup
            val density = context.resources.displayMetrics.density
            val width = (size.width * density).toInt()
            val height = (size.height * density).toInt()
            root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
            root.layout(0, 0, width, height)
            assertEquals("Cấp 1 Tân Thủ", root.findViewById<TextView>(R.id.widget_level).text.toString())
            assertEquals("1 ngày", root.findViewById<TextView>(R.id.widget_streak).text.toString())
            listOf(android.R.id.background, R.id.widget_summary, R.id.widget_focus, R.id.widget_meditation).forEach { id ->
                val view = root.findViewById<View>(id)
                assertTrue(view.hasOnClickListeners())
                val bounds = Rect(0, 0, view.width, view.height)
                if (view !== root) root.offsetDescendantRectToMyCoords(view, bounds)
                assertTrue("View $id clipped in $size: $bounds", Rect(0, 0, width, height).contains(bounds))
            }
        }

        val week = layouts.getValue(SizeF(244f, 108f)).apply(context, FrameLayout(context))
        assertNotNull(week.findViewById<ImageView>(R.id.flame1).drawable)
        assertNotNull(week.findViewById<View>(R.id.day1).background)
        assertTrue(week.findViewById<View>(R.id.widget_week_days).hasOnClickListeners())
    }
}
