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

    // Retrieve received letters, excluding drafts
    @Query(
        "SELECT * FROM letters " +
                "WHERE isReceived = 1 AND isDraft = 0 " +
                "ORDER BY createdAt DESC"
    )
    fun getReceivedLetters(): Flow<List<LetterEntity>>

    // Retrieve sent letters, excluding drafts
    @Query(
        "SELECT * FROM letters " +
                "WHERE isReceived = 0 AND isDraft = 0 " +
                "ORDER BY createdAt DESC"
    )
    fun getSentLetters(): Flow<List<LetterEntity>>

    // Retrieve saved drafts, newest first
    @Query(
        "SELECT * FROM letters " +
                "WHERE isDraft = 1 " +
                "ORDER BY createdAt DESC"
    )
    fun getDraftLetters(): Flow<List<LetterEntity>>

    // Retrieve favorite letters, excluding drafts
    @Query(
        "SELECT * FROM letters " +
                "WHERE isFavorite = 1 AND isDraft = 0 " +
                "ORDER BY createdAt DESC"
    )
    fun getFavoriteLetters(): Flow<List<LetterEntity>>

    // Add or remove a letter from favorites
    @Query(
        "UPDATE letters SET isFavorite = :isFavorite " +
                "WHERE id = :letterId AND isDraft = 0"
    )
    suspend fun updateFavorite(
        letterId: String,
        isFavorite: Boolean
    )

    // Find a specific letter using its ID
    @Query("SELECT * FROM letters WHERE id = :letterId LIMIT 1")
    suspend fun getLetterById(letterId: String): LetterEntity?

    // Delete a letter using its ID
    @Query("DELETE FROM letters WHERE id = :letterId")
    suspend fun deleteLetter(letterId: String)
}