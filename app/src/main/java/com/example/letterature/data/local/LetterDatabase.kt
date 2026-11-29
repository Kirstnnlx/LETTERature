package com.example.letterature.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LetterEntity::class,
        PendingLetterEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class LetterDatabase : RoomDatabase() {

    abstract fun letterDao(): LetterDao

    abstract fun pendingLetterDao(): PendingLetterDao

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

        // Upgrade database from Version 2 to Version 3
        // Preserve existing letters and add pending requests.

        private val MIGRATION_2_3 = object : Migration(2, 3) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pending_letters (
                        id TEXT NOT NULL,
                        encodedLetter TEXT NOT NULL,
                        senderAddress TEXT NOT NULL,
                        receivedAt INTEGER NOT NULL,
                        PRIMARY KEY(id)
                    )
                    """.trimIndent()
                )
            }
        }

        // Upgrade database from Version 3 to Version 4
        // Preserve existing letters and add sticker customization.

        private val MIGRATION_3_4 = object : Migration(3, 4) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    "ALTER TABLE letters ADD COLUMN stickersJson TEXT NOT NULL DEFAULT '[]'"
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
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4
                    )
                    .build()
                    .also { instance ->

                        INSTANCE = instance
                    }
            }
        }
    }
}