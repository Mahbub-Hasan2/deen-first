// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import app.deenfirst.data.db.SalahEntity
import app.deenfirst.data.db.UserDatabase
import app.deenfirst.domain.Day
import app.deenfirst.domain.Prayer
import app.deenfirst.domain.Salah
import app.deenfirst.domain.SalahMark
import app.deenfirst.domain.SalahMarks
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** The prayer record. It stays on the phone and has nothing to do with the app lock. */
class SalahRepository(private val db: UserDatabase) {
    fun since(day: LocalDate): Flow<SalahMarks> = db.salah().since(Day.key(day)).map { rows ->
        rows.groupBy { LocalDate.parse(it.day) }.mapValues { (_, r) -> r.associate { it.prayer to SalahMark(it.state, it.company) } }
    }.distinctUntilChanged()

    val isEmpty: Flow<Boolean> = db.salah().count().map { it == 0 }

    /** Null takes the mark away again. */
    suspend fun set(day: LocalDate, prayer: Prayer, mark: SalahMark?) {
        require(prayer in Salah.PRAYERS)
        if (mark == null) db.salah().clear(Day.key(day), prayer)
        else db.salah().save(SalahEntity(Day.key(day), prayer, mark.state, mark.company))
    }
}
