// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import android.util.SizeF
import com.duljah.app.widget.TodayWidgetUpdater
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WidgetSizeTest {
    private fun layout(width: Int, height: Int, prayer: Boolean = true) = TodayWidgetUpdater.layoutFor(SizeF(width.toFloat(), height.toFloat()), prayer)

    @Test fun theDrawnSizesHaveTheirOwnArrangement() {
        assertEquals(R.layout.widget_prayer, layout(165, 165))
        assertEquals(R.layout.widget_goals, layout(165, 165, prayer = false))
        assertEquals(R.layout.widget_wide, layout(350, 165))
    }

    /** Where the wide drawing has no room, nothing of what the widget says is lost. */
    @Test fun betweenThemEverythingIsStillThere() {
        assertEquals(R.layout.widget_today, layout(250, 140))
        assertEquals(R.layout.widget_today, layout(350, 110))
        assertEquals(R.layout.widget_today, layout(180, 100))
    }
}
