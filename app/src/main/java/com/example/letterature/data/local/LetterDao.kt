package com.example.letterature.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LetterDao {

    // Save a letter or update an existing letter
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLetter(letter: LetterEntity)

    // Retrieve all received letters, newest first
    @Query(
        "SELECT * FROM letters " +
                "WHERE isReceived = 1 " +
                "ORDER BY createdAt DESC"
    )
    fun getReceivedLetters(): Flow<List<LetterEntity>>

    // Retrieve all sent letters, newest first
    @Query(
        "SELECT * FROM letters " +
                "WHERE isReceived = 0 " +
                "ORDER BY createdAt DESC"
    )
    fun getSentLetters(): Flow<List<LetterEntity>>

    // Find a specific letter using its ID
    @Query("SELECT * FROM letters WHERE id = :letterId LIMIT 1")
    suspend fun getLetterById(letterId: String): LetterEntity?

    // Delete a letter using its ID
    @Query("DELETE FROM letters WHERE id = :letterId")
    suspend fun deleteLetter(letterId: String)
}
