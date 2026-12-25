package com.bookshelf.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [BookEntity::class, DecorationEntity::class, ReadingSessionEntity::class],
    version = 11,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class BookshelfDatabase : RoomDatabase() {

    abstract fun bookDao(): BookDao

    abstract fun decorationDao(): DecorationDao

    abstract fun readingSessionDao(): ReadingSessionDao

    companion object {
        private const val DATABASE_NAME = "bookshelf.db"

        /**
         * v1 → v2: add the user-driven shelf order (`position` on books) and the
         * `decorations` table. Existing books keep their relative order by
         * `addedAt`; everything starts at position 0 afterwards.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN position INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS decorations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        kind TEXT NOT NULL,
                        position INTEGER NOT NULL DEFAULT 0,
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent(),
                )
                // Renumber existing books in addedAt order so shelf order is stable.
                val cursor = db.query("SELECT id FROM books ORDER BY addedAt ASC")
                var index = 0
                while (cursor.moveToNext()) {
                    db.execSQL(
                        "UPDATE books SET position = ? WHERE id = ?",
                        arrayOf<Any>(index, cursor.getLong(0)),
                    )
                    index++
                }
                cursor.close()
            }
        }

        /** v2 → v3: per-book "face forward" display flag. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE books ADD COLUMN faceForward INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        /** v3 → v4: reading progress (`currentPage`) and session totals (`readingMinutes`). */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE books ADD COLUMN currentPage INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL(
                    "ALTER TABLE books ADD COLUMN readingMinutes INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        /** v4 → v5: per-book `isFavorite` flag for the Favourites shelf tab. */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE books ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        /** v5 → v6: per-tab `shelfTab` on decorations so each shelf page has its own decor. */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE decorations ADD COLUMN shelfTab TEXT NOT NULL DEFAULT 'TO_READ'",
                )
            }
        }

        /** v6 → v7: custom `coverUrl` (URL or local file path) on books. */
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE books ADD COLUMN coverUrl TEXT",
                )
            }
        }

        /** v7 → v8: `reading_sessions` table for logging every reading session. */
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reading_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        bookId INTEGER NOT NULL,
                        bookTitle TEXT NOT NULL,
                        startedAt INTEGER NOT NULL,
                        endedAt INTEGER NOT NULL,
                        durationSeconds INTEGER NOT NULL,
                        startPage INTEGER NOT NULL,
                        endPage INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reading_sessions_bookId ON reading_sessions (bookId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reading_sessions_endedAt ON reading_sessions (endedAt)")
                db.execSQL("ALTER TABLE books ADD COLUMN heightCm REAL")
                db.execSQL("ALTER TABLE books ADD COLUMN thicknessCm REAL")
            }
        }

        /** v8 → v9: per-item `shelfIndex` so items can be placed freely onto any shelf row. */
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN shelfIndex INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE decorations ADD COLUMN shelfIndex INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** v9 → v10: exact horizontal `offsetXdp` on books and decorations for free placement. */
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN offsetXdp REAL NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE decorations ADD COLUMN offsetXdp REAL NOT NULL DEFAULT -1")
            }
        }

        /** v10 → v11: custom `spineUrl` photo path on books. */
        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE books ADD COLUMN spineUrl TEXT")
            }
        }

        fun create(context: Context): BookshelfDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                BookshelfDatabase::class.java,
                DATABASE_NAME,
            )
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11,
                )
                .build()
    }
}