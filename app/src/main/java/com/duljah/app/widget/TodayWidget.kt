// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.os.BundleCompat
import com.duljah.app.DuljahApp
import com.duljah.app.MainActivity
import com.duljah.app.R
import com.duljah.app.data.NextGoal
import com.duljah.app.domain.Day
import com.duljah.app.domain.DayPart
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.PrayerTimes
import com.duljah.app.domain.nextPrayer
import com.duljah.app.ui.amal.partName
import com.duljah.app.ui.clock
import com.duljah.app.ui.components.WidgetArt
import com.duljah.app.ui.prayer.nameOf
import com.duljah.app.ui.quran.commaIn
import com.duljah.app.ui.quran.numberIn
import com.duljah.app.ui.shortIn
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
        val app = context.applicationContext as DuljahApp
        val result = goAsync()
        app.scope.launch {
            // Setting the alarm again also draws the widget and lets the alarm know when it changes next.
            try { app.reminders.reschedule() } finally { result?.finish() }
        }
    }

    /** Another size needs another ground, and perhaps another arrangement. Nothing else has changed. */
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        val app = context.applicationContext as DuljahApp
        val result = goAsync()
        app.scope.launch { try { app.widget.update() } finally { result?.finish() } }
    }
}

class TodayWidgetUpdater(private val app: DuljahApp) {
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
        // Nothing wakes the widget at sunrise, so the morning has the light of the day from the start.
        val part = choices.toSettings()?.let { PrayerTimes.on(now.atZone(choices.zone).toLocalDate(), it) }?.let { DayPart.at(now, it) }?.let { if (it == DayPart.DAWN) DayPart.DAY else it }
        val shown = Shown(next?.let { it.first to it.second.atZone(choices.zone).toLocalTime() }, choices.placeName, part, asked.count { it.complete }, asked.size, app.lockStatus.nextGoal(Day.key()).first())
        ids.forEach { manager?.updateAppWidget(it, views(shown, manager?.getAppWidgetOptions(it) ?: Bundle.EMPTY)) }
        val midnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()
        listOfNotNull(next?.second, midnight).min()
    }

    /** What the widget says, in whichever size. */
    private class Shown(val next: Pair<Prayer, LocalTime>?, val place: String?, val part: DayPart?, val done: Int, val all: Int, val after: NextGoal?)

    /** From Android 12 on the home screen names every size the widget can have, and picks between them itself. Before that there is one arrangement. */
    private fun views(shown: Shown, options: Bundle): RemoteViews {
        if (Build.VERSION.SDK_INT >= 31) {
            val sizes = BundleCompat.getParcelableArrayList(options, AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java).orEmpty().filter { it.width > 0 && it.height > 0 }.distinct().take(MOST_SIZES)
            if (sizes.isNotEmpty()) return RemoteViews(sizes.associateWith { draw(shown, it, layoutFor(it.forLetters(), shown.next != null)) })
        }
        val wide = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: 250
        val high = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: 140
        return draw(shown, SizeF(wide.toFloat(), high.toFloat()), R.layout.widget_today)
    }

    /** Large letters need the room of a smaller widget. */
    private fun SizeF.forLetters() = app.resources.configuration.fontScale.coerceAtLeast(1f).let { SizeF(width / it, height / it) }

    private fun draw(shown: Shown, size: SizeF, layout: Int): RemoteViews {
        val c = ContextCompat.getContextForLanguage(app)
        val locale = c.resources.configuration.locales[0]
        val rtl = c.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        // Twice the size in dp is sharp enough for a ground without fine lines, and keeps the pictures small.
        val unit = c.resources.displayMetrics.density.coerceAtMost(2f)
        val next = shown.next
        val room = size.forLetters()
        return RemoteViews(app.packageName, layout).apply {
            // The app's language can differ from the phone's, and with it the direction.
            setInt(R.id.widget, "setLayoutDirection", if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR)
            setImageViewBitmap(R.id.widget_picture, WidgetArt.ground(size.width, size.height, unit, shown.part, rtl))
            val count = c.getString(R.string.widget_count, numberIn(locale, shown.done), numberIn(locale, shown.all))
            val done = c.getString(if (layout == R.layout.widget_wide) R.string.amal_today else R.string.today_done_of, numberIn(locale, shown.done), numberIn(locale, shown.all))
            when (layout) {
                R.layout.widget_goals -> {
                    setTextViewText(R.id.widget_label, c.getString(R.string.today_goals))
                    setTextViewText(R.id.widget_name, count)
                    val after = shown.after?.let { g -> (g.name ?: c.getString(R.string.today_quran_title)) + g.shared?.part?.let { commaIn(locale) + c.getString(partName(it)) }.orEmpty() }
                    setTextViewText(R.id.widget_place, after?.let { c.getString(R.string.focus_next, it) }.orEmpty())
                    setViewVisibility(R.id.widget_place, if (after == null || room.height < ROOM_FOR_PLACE) View.GONE else View.VISIBLE)
                }
                R.layout.widget_wide -> {
                    val place = shown.place
                    setTextViewText(R.id.widget_label, if (next == null) c.getString(R.string.today_goals) else if (place == null) c.getString(R.string.today_next_prayer) else c.getString(R.string.widget_next_place, place))
                    setTextViewText(R.id.widget_name, next?.let { c.getString(nameOf(it.first)) } ?: count)
                    setImageViewBitmap(R.id.widget_door, WidgetArt.door(if (shown.all == 0) 0f else shown.done.toFloat() / shown.all, unit))
                    setViewVisibility(R.id.widget_goals, if (next == null) View.GONE else View.VISIBLE)
                }
                else -> {
                    setTextViewText(R.id.widget_label, c.getString(if (next == null) R.string.widget_title else R.string.today_next_prayer))
                    next?.let { setTextViewText(R.id.widget_name, c.getString(nameOf(it.first))) }
                }
            }
            if (layout == R.layout.widget_prayer || layout == R.layout.widget_goals) {
                setTextViewTextSize(R.id.widget_name, TypedValue.COMPLEX_UNIT_SP, if (room.width < NARROW) 21f else 27f)
                setViewVisibility(R.id.widget_label, if (room.height < LOW) View.GONE else View.VISIBLE)
            }
            if (layout == R.layout.widget_today) {
                setViewVisibility(R.id.widget_prayer, if (next == null) View.GONE else View.VISIBLE)
                // A low widget has no room for four lines; the name and the time say what they are.
                setViewVisibility(R.id.widget_label, if (next != null && room.height < LOW) View.GONE else View.VISIBLE)
            }
            if (layout == R.layout.widget_prayer) {
                setTextViewText(R.id.widget_place, shown.place.orEmpty())
                setViewVisibility(R.id.widget_place, if (shown.place == null || room.height < ROOM_FOR_PLACE) View.GONE else View.VISIBLE)
            }
            if (layout != R.layout.widget_goals) {
                next?.let { setTextViewText(R.id.widget_time, if (layout == R.layout.widget_prayer) shortIn(it.second, locale, c) else clock(it.second, locale)) }
                setViewVisibility(R.id.widget_time, if (next == null) View.GONE else View.VISIBLE)
            }
            if (layout == R.layout.widget_today || layout == R.layout.widget_wide) setTextViewText(R.id.widget_goals, done)
            if (layout == R.layout.widget_today || layout == R.layout.widget_goals) setProgressBar(R.id.widget_bar, shown.all.coerceAtLeast(1), shown.done, false)
            setOnClickPendingIntent(
                R.id.widget,
                PendingIntent.getActivity(app, 300, MainActivity.intent(app, MainActivity.OPEN_TODAY), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
        }
    }

    companion object {
        private const val MOST_SIZES = 6
        private const val LOW = 130f
        private const val NARROW = 150f
        private const val ROOM_FOR_PLACE = 150f

        /** The three drawings, and the arrangement with everything where neither the square nor the wide one fits. */
        internal fun layoutFor(size: SizeF, prayer: Boolean): Int = when {
            size.width >= 290 && size.height >= 156 -> R.layout.widget_wide
            size.width >= 180 -> R.layout.widget_today
            prayer -> R.layout.widget_prayer
            else -> R.layout.widget_goals
        }
    }
}
