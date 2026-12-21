
package com.example.word_learning.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {

    // ! fetching the words,choosing page,search & sort function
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

    // ? a function to get the specifications to send in to the query to fetch the data
    fun getWords(
        isCompleted: Boolean,
        searchQuery: String,
        sortBy: String,
        ascending: Boolean
    ): Flow<List<Word>>

    @Query("SELECT * FROM words WHERE id = :id")
    suspend fun getWordById(id: Int): Word? // get word by id

    @Insert
    suspend fun insertWord(word: Word) // add new word

    @Update
    suspend fun updateWord(word: Word) //update a word

    @Delete
    suspend fun deleteWord(word: Word) // delete a word

    @Query("UPDATE words SET isCompleted = :completed WHERE id = :id")
    suspend fun updateCompletion(id: Int, completed: Boolean) // update complete column

    // ! Check whether another word already uses the same title and returns a boolean.
    @Query("""
    SELECT EXISTS( 
        SELECT 1 FROM words
        WHERE title = :title COLLATE NOCASE --collate = ignore 
        AND id != :excludeId -- exculed edited on id 
    )
""")
    suspend fun doesWordExist(title: String, excludeId: Int): Boolean
}
