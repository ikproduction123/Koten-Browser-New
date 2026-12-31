package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AdBlockStatEntity
import com.example.data.model.BookmarkEntity
import com.example.data.model.BrowserTabEntity
import com.example.data.model.HistoryEntity
import com.example.data.model.WhitelistDomainEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BrowserDao {

    // --- Tabs ---
    @Query("SELECT * FROM browser_tabs WHERE isIncognito = 0 ORDER BY position ASC, lastAccessed DESC")
    fun getAllTabs(): Flow<List<BrowserTabEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTab(tab: BrowserTabEntity)

    @Update
    suspend fun updateTab(tab: BrowserTabEntity)

    @Query("DELETE FROM browser_tabs WHERE id = :tabId")
    suspend fun deleteTab(tabId: String)

    @Query("DELETE FROM browser_tabs WHERE isIncognito = 0")
    suspend fun clearAllTabs()

    // --- Bookmarks ---
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    suspend fun findBookmarkByUrl(url: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("DELETE FROM bookmarks WHERE url = :url")
    suspend fun deleteBookmarkByUrl(url: String)

    // --- History ---
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT 300")
    fun getAllHistory(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE title LIKE '%' || :query || '%' OR url LIKE '%' || :query || '%' ORDER BY visitedAt DESC LIMIT 50")
    fun searchHistory(query: String): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: HistoryEntity)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteHistory(id: Long)

    @Query("DELETE FROM history")
    suspend fun clearHistory()

    // --- AdBlock Stats ---
    @Query("SELECT * FROM adblock_stats WHERE id = 1")
    fun getAdBlockStats(): Flow<AdBlockStatEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateStats(stats: AdBlockStatEntity)

    @Query("""
        UPDATE adblock_stats 
        SET adsBlocked = adsBlocked + :ads,
            trackersBlocked = trackersBlocked + :trackers,
            estimatedBytesSaved = estimatedBytesSaved + :bytes,
            timeSavedMs = timeSavedMs + :timeMs
        WHERE id = 1
    """)
    suspend fun incrementAdBlockStats(ads: Long, trackers: Long, bytes: Long, timeMs: Long)

    // --- Whitelist ---
    @Query("SELECT domain FROM adblock_whitelist")
    fun getWhitelistedDomains(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addWhitelistedDomain(domain: WhitelistDomainEntity)

    @Query("DELETE FROM adblock_whitelist WHERE domain = :domain")
    suspend fun removeWhitelistedDomain(domain: String)
}
