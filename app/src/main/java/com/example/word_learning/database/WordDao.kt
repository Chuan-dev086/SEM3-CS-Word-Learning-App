
package com.example.word_learning.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {

    @Query("""
        SELECT * FROM words
        WHERE isCompleted = :isCompleted
        AND (
            title LIKE '%' || :searchQuery || '%'
            OR meaning LIKE '%' || :searchQuery || '%'
            OR synonyms LIKE '%' || :searchQuery || '%'
            OR details LIKE '%' || :searchQuery || '%'
        )
        ORDER BY
        CASE WHEN :sortBy = 'title' AND :ascending = 1 THEN title END ASC,
        CASE WHEN :sortBy = 'title' AND :ascending = 0 THEN title END DESC,
        CASE WHEN :sortBy = 'date' AND :ascending = 1 THEN createdAt END ASC,
        CASE WHEN :sortBy = 'date' AND :ascending = 0 THEN createdAt END DESC
    """)
    fun getWords(
        isCompleted: Boolean,
        searchQuery: String,
        sortBy: String,
        ascending: Boolean
    ): Flow<List<Word>>

    @Query("SELECT * FROM words WHERE id = :id")
    suspend fun getWordById(id: Int): Word?

    @Insert
    suspend fun insertWord(word: Word)

    @Update
    suspend fun updateWord(word: Word)

    @Delete
    suspend fun deleteWord(word: Word)

    @Query("UPDATE words SET isCompleted = :completed WHERE id = :id")
    suspend fun updateCompletion(id: Int, completed: Boolean)

    // Check whether another word already uses the same title.
// excludeId allows the current word to keep its own title when updating.
    @Query("""
    SELECT EXISTS(
        SELECT 1 FROM words
        WHERE title = :title COLLATE NOCASE
        AND id != :excludeId
    )
""")
    suspend fun doesWordExist(title: String, excludeId: Int): Boolean
}
