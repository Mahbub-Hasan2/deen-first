// SPDX-License-Identifier: GPL-3.0-or-later
// The user's own data. Stored only on the phone (no cloud backup, PRD P-3).
package com.duljah.app.data.db

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.duljah.app.domain.AmalParts
import com.duljah.app.domain.FastMark
import com.duljah.app.domain.Prayer
import com.duljah.app.domain.SalahCompany
import com.duljah.app.domain.SalahState
import kotlinx.coroutines.flow.Flow

enum class AmalKind { COUNTER, CHECK }

/** Ruling label shown with every Amal (C12). User-created Amal default to PERSONAL. */
enum class AmalLabel { FARD, SUNNAH, MUSTAHAB, PERSONAL }

@Entity(tableName = "amal")
data class AmalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: AmalKind,
    /** Daily target count (1 for CHECK). */
    val dailyTarget: Int,
    val label: AmalLabel = AmalLabel.PERSONAL,
    /** Counts towards the app-lock target (C30) or is tracking-only. */
    val lockTarget: Boolean = false,
    val active: Boolean = true,
    val sortOrder: Int = 0,
    /** Its own reminder, in minutes after midnight; null for none. */
    val reminderMinute: Int? = null,
    /** Shared out over the five prayers instead of any time of the day; see [inParts]. */
    @ColumnInfo(defaultValue = "0") val shared: Boolean = false,
) {
    /** A yes/no Amal and a very small goal cannot be shared out, whatever was chosen before. */
    val inParts: Boolean get() = shared && kind == AmalKind.COUNTER && dailyTarget >= AmalParts.LEAST
}

/** How much of an Amal was done on a day ("yyyy-MM-dd", day resets at midnight, C31). */
@Entity(tableName = "amal_log", primaryKeys = ["amalId", "day"])
data class AmalLogEntity(
    val amalId: Long,
    val day: String,
    val count: Int,
    /** So many of [count] are not for the lock: a typed number can be more than was read while the app looked on. Never above [count]. */
    @ColumnInfo(defaultValue = "0") val aside: Int = 0,
) {
    val forLock: Int get() = count - aside
}

/** An ayah (global index 0..6235) seen in the reader on a day. */
@Entity(tableName = "read_ayah", primaryKeys = ["day", "ayah"])
data class ReadAyahEntity(val day: String, val ayah: Int)

/** Active reading seconds on a day (C47: paused when idle, screen off or in background). */
@Entity(tableName = "reading_time")
data class ReadingTimeEntity(@PrimaryKey val day: String, val seconds: Int)

/** One reading of the whole Quran. The newest row is the current one; [completedDay] is null until it is finished. */
@Entity(tableName = "khatm")
data class KhatmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedDay: String,
    val completedDay: String? = null,
)

/** An ayah (global index 0..6235) read in the unfinished Khatm. Removed once that Khatm is finished. */
@Entity(tableName = "khatm_ayah", primaryKeys = ["khatmId", "ayah"])
data class KhatmAyahEntity(
    val khatmId: Long,
    val ayah: Int,
    /** The day it was first read in this Khatm; empty when unknown or counted as read before the Khatm began. */
    @ColumnInfo(defaultValue = "''") val day: String = "",
)

/** A personal commitment made with an emergency unlock (C35). Later days' lock includes it until it is done (C36). */
@Entity(tableName = "make_up")
data class MakeUpEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: AmalKind,
    val target: Int,
    val done: Int = 0,
    val createdDay: String,
)

enum class LockEventType { OPEN_ANYWAY, EMERGENCY, REASON }

/** What happened on the Duljah screen. [reason] is the optional answer to "Why are you opening this?" (C18). */
@Entity(tableName = "lock_event")
data class LockEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: String,
    val type: LockEventType,
    val reason: String? = null,
)

/** A goal the user paused on a day; [goalId] is the Amal, or 0 for the Quran. No reason is asked. */
@Entity(tableName = "pause_day", primaryKeys = ["goalId", "day"])
data class PauseDayEntity(val goalId: Long, val day: String)

/** How many of the day's goals were done, as they were on that day. Later goal changes do not rewrite the past. */
@Entity(tableName = "day_result")
data class DayResultEntity(@PrimaryKey val day: String, val done: Int, val total: Int)

/** A prayer the user marked as prayed. A prayer without a row is not marked, and nothing more is known about it. */
@Entity(tableName = "salah", primaryKeys = ["day", "prayer"])
data class SalahEntity(val day: String, val prayer: Prayer, val state: SalahState, val company: SalahCompany? = null)

/** A sura that stayed open in the reader; [ayah] when the user went to that very ayah. Not a record of reading. */
@Entity(tableName = "opened")
data class OpenedEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val at: Long, val sura: Int, val ayah: Int? = null)

/** What the user wrote about a day of fasting. A day without a row is simply not marked. */
@Entity(tableName = "fast")
data class FastEntity(@PrimaryKey val day: String, val mark: FastMark)

/** Fasts from before the record began that the user still wants to make up. One row at most. */
@Entity(tableName = "fast_older")
data class FastOlderEntity(@PrimaryKey val id: Int = 1, val count: Int)

class Converters {
    @TypeConverter fun fastToString(m: FastMark) = m.name
    @TypeConverter fun stringToFast(s: String) = FastMark.valueOf(s)
    @TypeConverter fun prayerToString(p: Prayer) = p.name
    @TypeConverter fun stringToPrayer(s: String) = Prayer.valueOf(s)
    @TypeConverter fun salahToString(s: SalahState) = s.name
    @TypeConverter fun stringToSalah(s: String) = SalahState.valueOf(s)
    @TypeConverter fun companyToString(c: SalahCompany?) = c?.name
    @TypeConverter fun stringToCompany(s: String?) = s?.let(SalahCompany::valueOf)
    @TypeConverter fun kindToString(k: AmalKind) = k.name
    @TypeConverter fun stringToKind(s: String) = AmalKind.valueOf(s)
    @TypeConverter fun labelToString(l: AmalLabel) = l.name
    @TypeConverter fun stringToLabel(s: String) = AmalLabel.valueOf(s)
    @TypeConverter fun eventToString(t: LockEventType) = t.name
    @TypeConverter fun stringToEvent(s: String) = LockEventType.valueOf(s)
}

@Dao
interface AmalDao {
    @Query("SELECT * FROM amal WHERE active = 1 ORDER BY sortOrder, id")
    fun activeAmal(): Flow<List<AmalEntity>>

    @Query("SELECT COUNT(*) FROM amal")
    suspend fun count(): Int

    @Query("SELECT * FROM amal WHERE id = :id")
    suspend fun byId(id: Long): AmalEntity?

    @Upsert
    suspend fun upsert(amal: AmalEntity): Long

    @Query("UPDATE amal SET active = 0 WHERE id = :id")
    suspend fun archive(id: Long)

    @Query("SELECT * FROM amal_log WHERE day = :day")
    fun logsForDay(day: String): Flow<List<AmalLogEntity>>

    @Query("SELECT * FROM amal_log WHERE amalId = :amalId AND day = :day")
    suspend fun logFor(amalId: Long, day: String): AmalLogEntity?

    @Query("SELECT * FROM amal_log WHERE day >= :day")
    fun logsSince(day: String): Flow<List<AmalLogEntity>>

    @Upsert
    suspend fun upsertLog(log: AmalLogEntity)

    @Query("SELECT goalId FROM pause_day WHERE day = :day")
    fun pausedOn(day: String): Flow<List<Long>>

    @Query("SELECT * FROM pause_day WHERE day >= :day")
    fun pausesSince(day: String): Flow<List<PauseDayEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun pause(days: List<PauseDayEntity>)

    @Query("DELETE FROM pause_day WHERE goalId = :goalId AND day >= :from")
    suspend fun unpause(goalId: Long, from: String)
}

@Dao
interface LockDao {
    @Insert
    suspend fun addEvent(e: LockEventEntity)

    @Query("SELECT * FROM lock_event WHERE day >= :day")
    fun eventsSince(day: String): Flow<List<LockEventEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM lock_event)")
    fun anyEvent(): Flow<Boolean>

    @Insert
    suspend fun addMakeUp(m: MakeUpEntity)

    @Query("SELECT * FROM make_up WHERE done < target OR createdDay = :day ORDER BY id")
    fun makeUps(day: String): Flow<List<MakeUpEntity>>

    @Query("UPDATE make_up SET done = MAX(0, MIN(target, done + :delta)) WHERE id = :id")
    suspend fun addToMakeUp(id: Long, delta: Int)
}

@Dao
interface ReadingDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markRead(rows: List<ReadAyahEntity>)

    @Query("SELECT ayah FROM read_ayah WHERE day = :day")
    fun ayahsReadOn(day: String): Flow<List<Int>>

    @Query("SELECT seconds FROM reading_time WHERE day = :day")
    fun secondsOn(day: String): Flow<Int?>

    @Query("SELECT * FROM read_ayah WHERE day >= :day")
    fun ayahsReadSince(day: String): Flow<List<ReadAyahEntity>>

    @Query("SELECT * FROM reading_time WHERE day >= :day")
    fun secondsSince(day: String): Flow<List<ReadingTimeEntity>>

    @Query("SELECT COUNT(*) FROM read_ayah")
    fun totalAyahs(): Flow<Int>

    @Query("SELECT COALESCE(SUM(seconds), 0) FROM reading_time")
    fun totalSeconds(): Flow<Int>

    /** Days on which something was read or done. */
    @Query("SELECT day FROM read_ayah UNION SELECT day FROM amal_log WHERE count > 0")
    fun activeDays(): Flow<List<String>>

    @Upsert
    suspend fun saveResult(r: DayResultEntity)

    @Query("SELECT * FROM day_result WHERE day >= :day")
    fun resultsSince(day: String): Flow<List<DayResultEntity>>

    @Query("INSERT INTO reading_time(day, seconds) VALUES(:day, :add) ON CONFLICT(day) DO UPDATE SET seconds = seconds + :add")
    suspend fun addSeconds(day: String, add: Int)
}

@Dao
interface KhatmDao {
    @Query("SELECT * FROM khatm ORDER BY id DESC LIMIT 1")
    fun latest(): Flow<KhatmEntity?>

    @Query("SELECT * FROM khatm ORDER BY id DESC LIMIT 1")
    suspend fun latestNow(): KhatmEntity?

    @Query("SELECT COUNT(*) FROM khatm WHERE completedDay IS NOT NULL")
    fun completedCount(): Flow<Int>

    @Query("SELECT * FROM khatm_ayah WHERE khatmId = :khatmId")
    fun ayahs(khatmId: Long): Flow<List<KhatmAyahEntity>>

    @Query("SELECT COUNT(*) FROM khatm_ayah WHERE khatmId = :khatmId")
    suspend fun ayahCount(khatmId: Long): Int

    @Insert
    suspend fun insert(khatm: KhatmEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addAyahs(rows: List<KhatmAyahEntity>)

    @Query("UPDATE khatm SET completedDay = :day WHERE id = :id")
    suspend fun complete(id: Long, day: String)

    @Query("DELETE FROM khatm WHERE completedDay IS NULL")
    suspend fun deleteUnfinished()

    @Query("DELETE FROM khatm_ayah")
    suspend fun clearAyahs()
}

@Dao
interface SalahDao {
    @Query("SELECT * FROM salah WHERE day >= :day")
    fun since(day: String): Flow<List<SalahEntity>>

    @Query("SELECT COUNT(*) FROM salah")
    fun count(): Flow<Int>

    @Upsert
    suspend fun save(mark: SalahEntity)

    @Query("DELETE FROM salah WHERE day = :day AND prayer = :prayer")
    suspend fun clear(day: String, prayer: Prayer)
}

@Dao
interface FastDao {
    @Query("SELECT * FROM fast ORDER BY day")
    fun all(): Flow<List<FastEntity>>

    @Upsert
    suspend fun save(mark: FastEntity)

    @Query("DELETE FROM fast WHERE day = :day")
    suspend fun clear(day: String)

    @Query("SELECT MAX(count) FROM fast_older")
    fun older(): Flow<Int?>

    @Upsert
    suspend fun saveOlder(older: FastOlderEntity)
}

@Dao
interface OpenedDao {
    @Query("SELECT * FROM opened ORDER BY at DESC")
    fun all(): Flow<List<OpenedEntity>>

    @Query("SELECT MAX(at) FROM opened WHERE sura = :sura AND ayah IS NULL")
    suspend fun lastOfSura(sura: Int): Long?

    @Query("SELECT MAX(at) FROM opened WHERE ayah = :ayah")
    suspend fun lastOfAyah(ayah: Int): Long?

    @Insert
    suspend fun add(o: OpenedEntity)

    @Query("DELETE FROM opened WHERE at < :time")
    suspend fun forgetBefore(time: Long)

    @Query("DELETE FROM opened")
    suspend fun clear()
}

/** Adds the Khatm. Everything already read counts towards the first one, so nobody loses progress. */
private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `khatm` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `startedDay` TEXT NOT NULL, `completedDay` TEXT)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `khatm_ayah` (`khatmId` INTEGER NOT NULL, `ayah` INTEGER NOT NULL, PRIMARY KEY(`khatmId`, `ayah`))")
        db.execSQL("INSERT INTO khatm(id, startedDay) SELECT 1, MIN(day) FROM read_ayah HAVING COUNT(*) > 0")
        db.execSQL("INSERT INTO khatm_ayah(khatmId, ayah) SELECT DISTINCT 1, ayah FROM read_ayah")
    }
}

/** Lock modes, make-up Amal, pauses, day results, Amal reminders and the day of each Khatm ayah. */
private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE amal ADD COLUMN reminderMinute INTEGER")
        db.execSQL("ALTER TABLE khatm_ayah ADD COLUMN day TEXT NOT NULL DEFAULT ''")
        db.execSQL(
            "UPDATE khatm_ayah SET day = COALESCE((SELECT MIN(r.day) FROM read_ayah r WHERE r.ayah = khatm_ayah.ayah " +
                "AND r.day >= (SELECT startedDay FROM khatm WHERE id = khatm_ayah.khatmId)), '')",
        )
        db.execSQL("CREATE TABLE IF NOT EXISTS `make_up` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `kind` TEXT NOT NULL, `target` INTEGER NOT NULL, `done` INTEGER NOT NULL, `createdDay` TEXT NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `lock_event` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `day` TEXT NOT NULL, `type` TEXT NOT NULL, `reason` TEXT)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `pause_day` (`goalId` INTEGER NOT NULL, `day` TEXT NOT NULL, PRIMARY KEY(`goalId`, `day`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `day_result` (`day` TEXT NOT NULL, `done` INTEGER NOT NULL, `total` INTEGER NOT NULL, PRIMARY KEY(`day`))")
    }
}

/** The prayer record. */
private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `salah` (`day` TEXT NOT NULL, `prayer` TEXT NOT NULL, `state` TEXT NOT NULL, `company` TEXT, PRIMARY KEY(`day`, `prayer`))")
    }
}

/** Which suras were opened. */
private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `opened` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `at` INTEGER NOT NULL, `sura` INTEGER NOT NULL, `ayah` INTEGER)")
    }
}

/** Adds the fasting record. Nothing that exists is touched. */
internal val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `fast` (`day` TEXT NOT NULL, `mark` TEXT NOT NULL, PRIMARY KEY(`day`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `fast_older` (`id` INTEGER NOT NULL, `count` INTEGER NOT NULL, PRIMARY KEY(`id`))")
    }
}

/** Amal shared over the prayers, and what of a count is not for the lock. Every row stays as it is and gets the default. */
internal val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE amal ADD COLUMN shared INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE amal_log ADD COLUMN aside INTEGER NOT NULL DEFAULT 0")
    }
}

@Database(
    entities = [
        AmalEntity::class, AmalLogEntity::class, ReadAyahEntity::class, ReadingTimeEntity::class,
        KhatmEntity::class, KhatmAyahEntity::class,
        MakeUpEntity::class, LockEventEntity::class, PauseDayEntity::class, DayResultEntity::class, SalahEntity::class, OpenedEntity::class,
        FastEntity::class, FastOlderEntity::class,
    ],
    version = 7,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class UserDatabase : RoomDatabase() {
    abstract fun amal(): AmalDao
    abstract fun reading(): ReadingDao
    abstract fun khatm(): KhatmDao
    abstract fun lock(): LockDao
    abstract fun salah(): SalahDao
    abstract fun opened(): OpenedDao
    abstract fun fast(): FastDao

    companion object {
        fun create(context: Context): UserDatabase =
            Room.databaseBuilder(context, UserDatabase::class.java, "user.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                .build()
    }
}
