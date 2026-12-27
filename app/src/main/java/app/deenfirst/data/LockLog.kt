// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import androidx.room.withTransaction
import app.deenfirst.data.db.AmalKind
import app.deenfirst.data.db.LockEventEntity
import app.deenfirst.data.db.LockEventType
import app.deenfirst.data.db.MakeUpEntity
import app.deenfirst.data.db.UserDatabase
import app.deenfirst.domain.Day
import app.deenfirst.domain.Emergency
import app.deenfirst.domain.LockDay
import app.deenfirst.domain.LockRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The optional answers to "Why are you opening this?" (C18). */
enum class OpenReason { CONTACT, WORK, HABIT, OTHER }

/** What the user makes up for one emergency unlock, chosen from their own list (C35). */
data class MakeUpChoice(val name: String, val kind: AmalKind, val target: Int)

/** What happened on the Deen First screen, and the personal commitments from it. Never leaves the phone. */
class LockLog(private val db: UserDatabase, private val prefs: LockPrefs) {
    fun day(day: String): Flow<LockDay> = combine(db.lock().eventsSince(day), db.lock().makeUps(day)) { events, makeUps ->
        LockDay(
            opens = events.count { it.day == day && it.type == LockEventType.OPEN_ANYWAY },
            emergencies = events.count { it.day == day && it.type == LockEventType.EMERGENCY },
            overdue = makeUps.any { it.done < it.target && it.createdDay < day },
        )
    }

    /** Unfinished commitments, and those made on [day]. */
    fun makeUps(day: String): Flow<List<MakeUpEntity>> = db.lock().makeUps(day)
    suspend fun addToMakeUp(id: Long, delta: Int) = db.lock().addToMakeUp(id, delta)

    suspend fun saveReason(reason: OpenReason, day: String = Day.key()) =
        db.lock().addEvent(LockEventEntity(day = day, type = LockEventType.REASON, reason = reason.name))

    fun reasonsSince(day: String): Flow<Map<OpenReason, Int>> = db.lock().eventsSince(day).map { all ->
        all.mapNotNull { e -> OpenReason.entries.find { it.name == e.reason } }.groupingBy { it }.eachCount()
    }

    /** How often an app was opened all the same since [day]; null while the lock was never on. */
    fun opensSince(day: String): Flow<Int?> = combine(prefs.settings, db.lock().anyEvent(), db.lock().eventsSince(day)) { s, any, events ->
        if (!s.enabled && !any) null else events.count { it.type == LockEventType.OPEN_ANYWAY }
    }

    /** False when the mode does not offer it any more, e.g. after a double tap. */
    suspend fun openAnyway(app: String, day: String = Day.key()): Boolean {
        val allowed = db.withTransaction {
            val ok = LockRules.options(prefs.settings.first(), day(day).first()).openAnyway
            if (ok) db.lock().addEvent(LockEventEntity(day = day, type = LockEventType.OPEN_ANYWAY))
            ok
        }
        if (allowed) prefs.startPass(app)
        return allowed
    }

    suspend fun emergency(makeUp: MakeUpChoice, day: String = Day.key()): Boolean {
        val allowed = db.withTransaction {
            val ok = LockRules.options(prefs.settings.first(), day(day).first()).emergency == Emergency.READY
            if (ok) {
                db.lock().addEvent(LockEventEntity(day = day, type = LockEventType.EMERGENCY))
                db.lock().addMakeUp(MakeUpEntity(name = makeUp.name, kind = makeUp.kind, target = makeUp.target, createdDay = day))
            }
            ok
        }
        if (allowed) prefs.startEmergency()
        return allowed
    }
}
