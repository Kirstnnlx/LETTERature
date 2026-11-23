package com.example.letterature.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [LetterEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LetterDatabase : RoomDatabase() {

    abstract fun letterDao(): LetterDao

    companion object {

        @Volatile
        private var INSTANCE: LetterDatabase? = null

        fun getDatabase(context: Context): LetterDatabase {

            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LetterDatabase::class.java,
                    "letterature_database"
                ).build()

                INSTANCE = instance

                instance
            }
        }
    }
}
