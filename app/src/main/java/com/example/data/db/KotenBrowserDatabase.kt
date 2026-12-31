package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.BrowserDao
import com.example.data.model.AdBlockStatEntity
import com.example.data.model.BookmarkEntity
import com.example.data.model.BrowserTabEntity
import com.example.data.model.HistoryEntity
import com.example.data.model.WhitelistDomainEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        BrowserTabEntity::class,
        BookmarkEntity::class,
        HistoryEntity::class,
        AdBlockStatEntity::class,
        WhitelistDomainEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KotenBrowserDatabase : RoomDatabase() {

    abstract fun browserDao(): BrowserDao

    companion object {
        @Volatile
        private var INSTANCE: KotenBrowserDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): KotenBrowserDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KotenBrowserDatabase::class.java,
                    "koten_browser.db"
                )
                    .addCallback(DatabaseCallback(scope))
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateInitialData(database.browserDao())
                    }
                }
            }

            private suspend fun populateInitialData(dao: BrowserDao) {
                // Initialize stats
                dao.insertOrUpdateStats(
                    AdBlockStatEntity(
                        id = 1,
                        adsBlocked = 18,
                        trackersBlocked = 42,
                        estimatedBytesSaved = 1048576 * 3, // ~3MB
                        timeSavedMs = 1250
                    )
                )

                // Add starter bookmarks (Rust documentation, Tech, Search, Indonesian news, etc.)
                dao.insertBookmark(
                    BookmarkEntity(
                        title = "Rust Programming Language",
                        url = "https://www.rust-lang.org",
                        category = "Rust Core"
                    )
                )
                dao.insertBookmark(
                    BookmarkEntity(
                        title = "The Rust Book",
                        url = "https://doc.rust-lang.org/book/",
                        category = "Rust Core"
                    )
                )
                dao.insertBookmark(
                    BookmarkEntity(
                        title = "DuckDuckGo Privacy Search",
                        url = "https://duckduckgo.com",
                        category = "Search"
                    )
                )
                dao.insertBookmark(
                    BookmarkEntity(
                        title = "GitHub",
                        url = "https://github.com",
                        category = "Development"
                    )
                )
                dao.insertBookmark(
                    BookmarkEntity(
                        title = "Wikipedia (Bahasa Indonesia)",
                        url = "https://id.wikipedia.org",
                        category = "Favorites"
                    )
                )
            }
        }
    }
}
