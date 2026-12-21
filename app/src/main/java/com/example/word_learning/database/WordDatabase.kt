
package com.example.word_learning.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// ! database configuration settings
@Database(
    entities = [Word::class],
    version = 1,
    exportSchema = false
)
abstract class WordDatabase : RoomDatabase() {

    abstract fun wordDao(): WordDao // * allow access to the queries inside wordDao

    companion object {
        @Volatile // forces read and write a variable directly from shared main memory instead of its own private CPU cache.
        private var INSTANCE: WordDatabase? = null // slot to holds the database

        // ? returns the single shared WordDatabase, if null then create one
        fun getDatabase(context: Context): WordDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WordDatabase::class.java,
                    "word_database"
                ).build() //! create the WordDatabase object

                INSTANCE = instance
                instance // return the newely created db
            }
        }
    }
}
