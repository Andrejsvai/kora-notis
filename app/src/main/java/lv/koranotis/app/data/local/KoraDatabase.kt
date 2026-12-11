package lv.koranotis.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CategoryEntity::class,
        SongEntity::class,
        ScorePageEntity::class,
        ConcertProgramEntity::class,
        ConcertProgramSongEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KoraDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun songDao(): SongDao
    abstract fun scorePageDao(): ScorePageDao
    abstract fun concertProgramDao(): ConcertProgramDao

    companion object {
        @Volatile
        private var instance: KoraDatabase? = null

        fun get(context: Context): KoraDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KoraDatabase::class.java,
                    "kora_notis.db",
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
        }
    }
}
