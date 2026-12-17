// SPDX-License-Identifier: GPL-3.0-or-later
// The user's own data. Stored only on the phone (no cloud backup, PRD P-3).
package app.deenfirst.data.db

import android.content.Context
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
)

/** How much of an Amal was done on a day ("yyyy-MM-dd", day resets at midnight, C31). */
@Entity(tableName = "amal_log", primaryKeys = ["amalId", "day"])
data class AmalLogEntity(val amalId: Long, val day: String, val count: Int)

/** An ayah (global index 0..6235) seen in the reader on a day. */
@Entity(tableName = "read_ayah", primaryKeys = ["day", "ayah"])
data class ReadAyahEntity(val day: String, val ayah: Int)

/** Active reading seconds on a day (C47: paused when idle, screen off or in background). */
@Entity(tableName = "reading_time")
data class ReadingTimeEntity(@PrimaryKey val day: String, val seconds: Int)

class Converters {
    @TypeConverter fun kindToString(k: AmalKind) = k.name
    @TypeConverter fun stringToKind(s: String) = AmalKind.valueOf(s)
    @TypeConverter fun labelToString(l: AmalLabel) = l.name
    @TypeConverter fun stringToLabel(s: String) = AmalLabel.valueOf(s)
}

@Dao
interface AmalDao {
    @Query("SELECT * FROM amal WHERE active = 1 ORDER BY sortOrder, id")
    fun activeAmal(): Flow<List<AmalEntity>>

    @Query("SELECT COUNT(*) FROM amal")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(amal: AmalEntity): Long

    @Query("UPDATE amal SET active = 0 WHERE id = :id")
    suspend fun archive(id: Long)

    @Query("SELECT * FROM amal_log WHERE day = :day")
    fun logsForDay(day: String): Flow<List<AmalLogEntity>>

    @Query("SELECT count FROM amal_log WHERE amalId = :amalId AND day = :day")
    suspend fun countFor(amalId: Long, day: String): Int?

    @Upsert
    suspend fun upsertLog(log: AmalLogEntity)
}

@Dao
interface ReadingDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markRead(rows: List<ReadAyahEntity>)

    @Query("SELECT ayah FROM read_ayah WHERE day = :day")
    fun ayahsReadOn(day: String): Flow<List<Int>>

    @Query("SELECT seconds FROM reading_time WHERE day = :day")
    fun secondsOn(day: String): Flow<Int?>

    @Query("INSERT INTO reading_time(day, seconds) VALUES(:day, :add) ON CONFLICT(day) DO UPDATE SET seconds = seconds + :add")
    suspend fun addSeconds(day: String, add: Int)
}

@Database(
    entities = [AmalEntity::class, AmalLogEntity::class, ReadAyahEntity::class, ReadingTimeEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class UserDatabase : RoomDatabase() {
    abstract fun amal(): AmalDao
    abstract fun reading(): ReadingDao

    companion object {
        fun create(context: Context): UserDatabase =
            Room.databaseBuilder(context, UserDatabase::class.java, "user.db").build()
    }
}
