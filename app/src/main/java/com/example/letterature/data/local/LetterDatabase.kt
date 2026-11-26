package com.example.letterature.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [LetterEntity::class],
    version = 2,
    exportSchema = false
)
abstract class LetterDatabase : RoomDatabase() {

    abstract fun letterDao(): LetterDao

    companion object {

        @Volatile
        private var INSTANCE: LetterDatabase? = null

        // Upgrade database from Version 1 to Version 2
        private val MIGRATION_1_2 = object : Migration(1, 2) {

            override fun migrate(db: SupportSQLiteDatabase) {

                // Paper customization
                db.execSQL(
                    "ALTER TABLE letters ADD COLUMN paperColor INTEGER"
                )

                db.execSQL(
                    "ALTER TABLE letters ADD COLUMN paperTintOpacity INTEGER NOT NULL DEFAULT 40"
                )

                // Text customization
                db.execSQL(
                    "ALTER TABLE letters ADD COLUMN textColor INTEGER NOT NULL DEFAULT -13096155"
                )

                db.execSQL(
                    "ALTER TABLE letters ADD COLUMN textColorChosen INTEGER NOT NULL DEFAULT 0"
                )

                db.execSQL(
                    "ALTER TABLE letters ADD COLUMN fontId TEXT NOT NULL DEFAULT 'builtin/classic'"
                )

                db.execSQL(
                    "ALTER TABLE letters ADD COLUMN fontSize INTEGER NOT NULL DEFAULT 18"
                )

                // Text formatting
                db.execSQL(
                    "ALTER TABLE letters ADD COLUMN bold INTEGER NOT NULL DEFAULT 0"
                )

                db.execSQL(
                    "ALTER TABLE letters ADD COLUMN italic INTEGER NOT NULL DEFAULT 0"
                )

                db.execSQL(
                    "ALTER TABLE letters ADD COLUMN underline INTEGER NOT NULL DEFAULT 0"
                )

                db.execSQL(
                    "ALTER TABLE letters ADD COLUMN alignment INTEGER NOT NULL DEFAULT 1"
                )

                // Letter collection management
                db.execSQL(
                    "ALTER TABLE letters ADD COLUMN isDraft INTEGER NOT NULL DEFAULT 0"
                )

                db.execSQL(
                    "ALTER TABLE letters ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun getDatabase(context: Context): LetterDatabase {

            return INSTANCE ?: synchronized(this) {

                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LetterDatabase::class.java,
                    "letterature_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance ->
                        INSTANCE = instance
                    }
            }
        }
    }
}