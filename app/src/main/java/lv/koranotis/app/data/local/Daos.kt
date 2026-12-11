package lv.koranotis.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class SongWithCategory(
    val id: Long,
    val title: String,
    val categoryId: Long?,
    val categoryName: String?,
    val sourceType: String,
    val pageCount: Int,
    val updatedAt: Long,
)

data class ProgramSongRow(
    val songId: Long,
    val title: String,
    val sortOrder: Int,
    val pageCount: Int,
)

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)
}

@Dao
interface SongDao {
    @Query(
        """
        SELECT s.id, s.title, s.categoryId, c.name AS categoryName, s.sourceType,
               (SELECT COUNT(*) FROM score_pages p WHERE p.songId = s.id) AS pageCount,
               s.updatedAt
        FROM songs s
        LEFT JOIN categories c ON c.id = s.categoryId
        ORDER BY s.updatedAt DESC
        """,
    )
    fun observeLibrary(): Flow<List<SongWithCategory>>

    @Query(
        """
        SELECT s.id, s.title, s.categoryId, c.name AS categoryName, s.sourceType,
               (SELECT COUNT(*) FROM score_pages p WHERE p.songId = s.id) AS pageCount,
               s.updatedAt
        FROM songs s
        LEFT JOIN categories c ON c.id = s.categoryId
        WHERE (:categoryId IS NULL AND s.categoryId IS NULL) OR s.categoryId = :categoryId
        ORDER BY s.title ASC
        """,
    )
    fun observeByCategory(categoryId: Long?): Flow<List<SongWithCategory>>

    @Query("SELECT * FROM songs WHERE id = :id")
    suspend fun getById(id: Long): SongEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(song: SongEntity): Long

    @Update
    suspend fun update(song: SongEntity)

    @Query("DELETE FROM songs WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ScorePageDao {
    @Query("SELECT * FROM score_pages WHERE songId = :songId ORDER BY pageIndex ASC")
    fun observePages(songId: Long): Flow<List<ScorePageEntity>>

    @Query("SELECT * FROM score_pages WHERE songId = :songId ORDER BY pageIndex ASC")
    suspend fun getPages(songId: Long): List<ScorePageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(pages: List<ScorePageEntity>)

    @Query("DELETE FROM score_pages WHERE songId = :songId")
    suspend fun deleteForSong(songId: Long)

    @Update
    suspend fun update(page: ScorePageEntity)
}

@Dao
interface ConcertProgramDao {
    @Query("SELECT * FROM concert_programs ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ConcertProgramEntity>>

    @Query("SELECT * FROM concert_programs WHERE id = :id")
    suspend fun getById(id: Long): ConcertProgramEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(program: ConcertProgramEntity): Long

    @Update
    suspend fun update(program: ConcertProgramEntity)

    @Query("DELETE FROM concert_programs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        """
        SELECT cps.songId, s.title, cps.sortOrder,
               (SELECT COUNT(*) FROM score_pages p WHERE p.songId = s.id) AS pageCount
        FROM concert_program_songs cps
        INNER JOIN songs s ON s.id = cps.songId
        WHERE cps.programId = :programId
        ORDER BY cps.sortOrder ASC
        """,
    )
    fun observeProgramSongs(programId: Long): Flow<List<ProgramSongRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgramSong(entry: ConcertProgramSongEntity)

    @Query("DELETE FROM concert_program_songs WHERE programId = :programId AND songId = :songId")
    suspend fun removeSong(programId: Long, songId: Long)

    @Query("DELETE FROM concert_program_songs WHERE programId = :programId")
    suspend fun clearSongs(programId: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM concert_program_songs WHERE programId = :programId")
    suspend fun maxSortOrder(programId: Long): Int

    @Transaction
    suspend fun replaceOrder(programId: Long, songIds: List<Long>) {
        clearSongs(programId)
        songIds.forEachIndexed { index, songId ->
            insertProgramSong(
                ConcertProgramSongEntity(
                    programId = programId,
                    songId = songId,
                    sortOrder = index,
                ),
            )
        }
    }
}
