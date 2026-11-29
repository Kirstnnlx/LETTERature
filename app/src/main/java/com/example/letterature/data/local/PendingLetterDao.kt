package com.example.letterature.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingLetterDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPendingLetter(
        letter: PendingLetterEntity
    ): Long

    @Query(
        "SELECT * FROM pending_letters ORDER BY receivedAt DESC"
    )
    fun getAllPendingLetters(): Flow<List<PendingLetterEntity>>

    @Query(
        "SELECT * FROM pending_letters WHERE id = :letterId LIMIT 1"
    )
    suspend fun getPendingLetterById(
        letterId: String
    ): PendingLetterEntity?

    @Query(
        "DELETE FROM pending_letters WHERE id = :letterId"
    )
    suspend fun deletePendingLetter(
        letterId: String
    )
}
