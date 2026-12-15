
package com.example.word_learning.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "words")
data class Word(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val title: String,
    val meaning: String,
    val synonyms: String,
    val details: String,

    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
