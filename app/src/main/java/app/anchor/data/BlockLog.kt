package app.anchor.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** One time ANCHOR pulled you out of a short-video feed. */
@Entity(tableName = "blocks")
data class BlockEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val at: Long,
    val appId: String,
    val action: String,
)

data class AppCount(val appId: String, val count: Int)
data class DayCount(val day: Int, val count: Int)

@Dao
interface BlockDao {
    @Insert suspend fun insert(event: BlockEvent)

    @Query("SELECT COUNT(*) FROM blocks WHERE at >= :since")
    fun totalSince(since: Long): Flow<Int>

    @Query("SELECT appId, COUNT(*) AS count FROM blocks WHERE at >= :since GROUP BY appId ORDER BY count DESC")
    fun perAppSince(since: Long): Flow<List<AppCount>>

    /** Counts per day index, where day 0 starts at [start] (a local midnight). */
    @Query("SELECT CAST((at - :start) / 86400000 AS INTEGER) AS day, COUNT(*) AS count FROM blocks WHERE at >= :start GROUP BY day")
    fun perDaySince(start: Long): Flow<List<DayCount>>
}

@Database(entities = [BlockEvent::class], version = 1, exportSchema = true)
abstract class AnchorDb : RoomDatabase() {
    abstract fun blocks(): BlockDao

    companion object {
        fun create(context: Context) = Room.databaseBuilder(context, AnchorDb::class.java, "anchor.db").build()
    }
}
