package com.mypomodoro

import android.content.Context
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
import kotlin.math.roundToInt

@RunWith(AndroidJUnit4::class)
class ProgressWidgetTest {
    @Test
    fun launcherCanInflateAllSizesAndKeepTodayClearOfButtons() {
        var result: Result<Unit>? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            result = runCatching { verifyLayouts() }
        }
        requireNotNull(result).getOrThrow()
    }

    private fun verifyLayouts() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val today = LocalDate.of(2026, 12, 27)
        val layouts = ProgressWidget.layouts(context, mapOf(today to DayProgress(meditation = 5)), today)
        assertEquals(3, layouts.size)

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
                val bounds = boundsIn(root, view)
                assertTrue("View $id has no visible area in $size", !bounds.isEmpty)
                assertTrue("View $id clipped in $size: $bounds", Rect(0, 0, width, height).contains(bounds))
            }
            root.findViewById<View>(R.id.widget_week_days)?.let { week ->
                val sunday = root.findViewById<View>(R.id.day7)
                val flame = root.findViewById<ImageView>(R.id.flame7)
                val todayBounds = boundsIn(root, sunday)
                val buttonBounds = boundsIn(root, root.findViewById(R.id.widget_meditation))
                assertTrue(week.hasOnClickListeners())
                assertNotNull(sunday.background)
                assertNotNull(flame.drawable)
                assertTrue(boundsIn(root, week).contains(todayBounds))
                assertTrue(todayBounds.contains(boundsIn(root, root.findViewById(R.id.label7))))
                assertTrue(todayBounds.contains(boundsIn(root, flame)))
                assertTrue("Sunday touches the meditation button in $size",
                    buttonBounds.top - todayBounds.bottom >= (7 * density).roundToInt())
            }
        }
    }

    private fun boundsIn(root: ViewGroup, view: View): Rect {
        val bounds = Rect(0, 0, view.width, view.height)
        if (view !== root) root.offsetDescendantRectToMyCoords(view, bounds)
        return bounds
    }
}
