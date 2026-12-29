// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app.data

import com.duljah.app.domain.CatchUp
import com.duljah.app.domain.KhatmPlan
import com.duljah.app.domain.PlanUnit
import java.time.DayOfWeek
import java.time.LocalDate
import org.json.JSONObject

/** How a Khatm plan is written into the settings. Unreadable text means no plan. */
internal object PlanText {
    fun encode(p: KhatmPlan): String = JSONObject()
        .put("start", p.startDay.toString()).put("deadline", p.deadline.toString()).put("unit", p.unit.name)
        .put("serious", p.serious).put("rest", daysText(p.restDays)).put("max", p.dailyMax)
        .put("catchUp", p.catchUp.name).put("remaining", p.startRemaining).toString()

    fun decode(text: String): KhatmPlan? = runCatching {
        val o = JSONObject(text)
        KhatmPlan(
            startDay = LocalDate.parse(o.getString("start")),
            deadline = LocalDate.parse(o.getString("deadline")),
            unit = PlanUnit.valueOf(o.getString("unit")),
            serious = o.getBoolean("serious"),
            restDays = daysOf(o.getString("rest")),
            dailyMax = o.getInt("max"),
            catchUp = CatchUp.valueOf(o.getString("catchUp")),
            startRemaining = o.getInt("remaining"),
        ).takeIf { it.restDays.size < 7 && it.dailyMax >= 0 && it.startRemaining >= 0 }
    }.getOrNull()
}

/** Days of the week as digits, 1 = Monday. */
internal fun daysText(days: Set<DayOfWeek>): String = days.sorted().joinToString("") { it.value.toString() }
internal fun daysOf(text: String): Set<DayOfWeek> = text.map { DayOfWeek.of(it.digitToInt()) }.toSet()
