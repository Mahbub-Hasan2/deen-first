// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.domain

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** A calculated date (Umm al-Qura calendar). The local moon sighting can differ, so the user can shift it. */
data class Hijri(val day: Int, val month: Int, val year: Int) {
    companion object {
        fun of(date: LocalDate, offsetDays: Int = 0): Hijri? = runCatching {
            val h = HijrahDate.from(date.plusDays(offsetDays.toLong()))
            Hijri(h.get(ChronoField.DAY_OF_MONTH), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.YEAR))
        }.getOrNull()
    }
}
