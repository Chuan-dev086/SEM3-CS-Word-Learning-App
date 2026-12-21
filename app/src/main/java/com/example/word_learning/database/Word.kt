
package com.example.word_learning.database

import androidx.room.Entity
import androidx.room.PrimaryKey

// ! creates a database table words
@Entity(tableName = "words")
data class Word(
    @PrimaryKey(autoGenerate = true) // auto generate primary key for each row
    val id: Int = 0, // = 0 auto assign a generated primary key

    val title: String,
    val meaning: String,
    val synonyms: String,
    val details: String,

    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis() // auto saves the time it's created in ms
)
