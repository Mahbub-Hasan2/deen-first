// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import app.deenfirst.DeenFirstApp
import app.deenfirst.MainActivity
import app.deenfirst.R
import app.deenfirst.domain.Day
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.nextPrayer
import app.deenfirst.ui.clock
import app.deenfirst.ui.prayer.nameOf
import app.deenfirst.ui.quran.numberIn
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The next prayer and the share of today's goals, on the phone's home screen. */
class TodayWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val app = context.applicationContext as DeenFirstApp
        val result = goAsync()
        app.scope.launch {
            // Setting the alarm again also draws the widget and lets the alarm know when it changes next.
            try { app.reminders.reschedule() } finally { result?.finish() }
        }
    }
}

class TodayWidgetUpdater(private val app: DeenFirstApp) {
    private val manager: AppWidgetManager? get() = AppWidgetManager.getInstance(app)
    private val drawing = Mutex()
    private fun ids(): IntArray = manager?.getAppWidgetIds(ComponentName(app, TodayWidget::class.java)) ?: IntArray(0)

    /** Draws the widget again whenever a goal of today changes. */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun follow() = flow { while (true) { emit(Day.key()); delay(60_000) } }.distinctUntilChanged()
        .flatMapLatest { app.lockStatus.asked(it) }
        .distinctUntilChanged()
        .collect { update() }

    /**
     * Returns when the widget has something new to show without the user doing anything; null when there is no widget.
     * One at a time, so that an older picture never replaces a newer one.
     */
    suspend fun update(now: Instant = Instant.now()): Instant? = drawing.withLock {
        val ids = ids()
        if (ids.isEmpty()) return@withLock null
        val choices = app.prayerPrefs.choices.first()
        val next = choices.toSettings()?.let { nextPrayer(now, choices.zone, it) }
        val asked = app.lockStatus.asked(Day.key()).first()
        val views = draw(next?.let { it.first to it.second.atZone(choices.zone).toLocalTime() }, asked.count { it.complete }, asked.size)
        manager?.updateAppWidget(ids, views)
        val midnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()
        listOfNotNull(next?.second, midnight).min()
    }

    private fun draw(next: Pair<Prayer, LocalTime>?, done: Int, all: Int): RemoteViews {
        val c = ContextCompat.getContextForLanguage(app)
        val locale = c.resources.configuration.locales[0]
        return RemoteViews(app.packageName, R.layout.widget_today).apply {
            // The app's language can differ from the phone's, and with it the direction.
            setInt(R.id.widget, "setLayoutDirection", if (c.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR)
            setTextViewText(R.id.widget_label, c.getString(if (next == null) R.string.widget_title else R.string.today_next_prayer))
            setViewVisibility(R.id.widget_prayer, if (next == null) View.GONE else View.VISIBLE)
            next?.let { (prayer, time) ->
                setTextViewText(R.id.widget_name, c.getString(nameOf(prayer)))
                setTextViewText(R.id.widget_time, clock(time, locale))
            }
            setTextViewText(R.id.widget_goals, c.getString(R.string.today_done_of, numberIn(locale, done), numberIn(locale, all)))
            setProgressBar(R.id.widget_bar, all.coerceAtLeast(1), done, false)
            setOnClickPendingIntent(
                R.id.widget,
                PendingIntent.getActivity(app, 300, MainActivity.intent(app, MainActivity.OPEN_TODAY), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
        }
    }
}
