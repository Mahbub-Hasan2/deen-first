// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import app.deenfirst.data.db.FastEntity
import app.deenfirst.data.db.FastOlderEntity
import app.deenfirst.data.db.UserDatabase
import app.deenfirst.domain.Day
import app.deenfirst.domain.FastMark
import app.deenfirst.domain.FastMarks
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** The fasting record. It stays on the phone and has nothing to do with the app lock. */
class FastingRepository(private val db: UserDatabase) {
    val marks: Flow<FastMarks> = db.fast().all().map { rows -> rows.associate { LocalDate.parse(it.day) to it.mark } }.distinctUntilChanged()

    /** Days from before this record that the user still wants to make up. */
    val older: Flow<Int> = db.fast().older().map { it ?: 0 }.distinctUntilChanged()

    val isEmpty: Flow<Boolean> = combine(marks, older) { m, o -> m.isEmpty() && o == 0 }

    /** Null takes the mark away again. */
    suspend fun set(day: LocalDate, mark: FastMark?) =
        if (mark == null) db.fast().clear(Day.key(day)) else db.fast().save(FastEntity(Day.key(day), mark))

    suspend fun setOlder(days: Int) = db.fast().saveOlder(FastOlderEntity(count = days.coerceIn(0, MAX_OLDER)))

    companion object { const val MAX_OLDER = 3_000 }
}
