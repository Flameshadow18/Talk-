package com.example.data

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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "speeches")
data class SpeechEntity(
    @PrimaryKey val id: String,
    val talkNumber: String,
    val title: String,
    val objective: String,
    val targetDurationMinutes: Int = 0,
    val updatedAt: Long,
    val branchesJson: String
)

@Dao
interface SpeechDao {
    @Query("SELECT * FROM speeches ORDER BY updatedAt DESC")
    fun getAllSpeeches(): Flow<List<SpeechEntity>>

    @Query("SELECT COUNT(*) FROM speeches")
    suspend fun getSpeechCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSpeech(speech: SpeechEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(speeches: List<SpeechEntity>)

    @Query("DELETE FROM speeches WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(entities = [SpeechEntity::class], version = 2, exportSchema = false)
abstract class SpeechDatabase : RoomDatabase() {
    abstract fun speechDao(): SpeechDao

    companion object {
        @Volatile
        private var INSTANCE: SpeechDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE speeches ADD COLUMN targetDurationMinutes INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun getInstance(context: Context): SpeechDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SpeechDatabase::class.java,
                    "orateur_mind.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
