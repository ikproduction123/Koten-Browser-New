package com.example.data.repository

import com.example.data.dao.BrowserDao
import com.example.data.model.AdBlockStatEntity
import com.example.data.model.BookmarkEntity
import com.example.data.model.BrowserTabEntity
import com.example.data.model.HistoryEntity
import com.example.data.model.WhitelistDomainEntity
import kotlinx.coroutines.flow.Flow

class BrowserRepository(private val dao: BrowserDao) {

    val allTabs: Flow<List<BrowserTabEntity>> = dao.getAllTabs()
    val allBookmarks: Flow<List<BookmarkEntity>> = dao.getAllBookmarks()
    val allHistory: Flow<List<HistoryEntity>> = dao.getAllHistory()
    val adBlockStats: Flow<AdBlockStatEntity?> = dao.getAdBlockStats()
    val whitelistedDomains: Flow<List<String>> = dao.getWhitelistedDomains()

    suspend fun saveTab(tab: BrowserTabEntity) = dao.insertTab(tab)
    suspend fun removeTab(tabId: String) = dao.deleteTab(tabId)
    suspend fun clearTabs() = dao.clearAllTabs()

    suspend fun isBookmarked(url: String): Boolean {
        return dao.findBookmarkByUrl(url) != null
    }

    suspend fun toggleBookmark(title: String, url: String, category: String = "Favorites"): Boolean {
        val existing = dao.findBookmarkByUrl(url)
        return if (existing != null) {
            dao.deleteBookmark(existing.id)
            false
        } else {
            dao.insertBookmark(BookmarkEntity(title = title.ifBlank { url }, url = url, category = category))
            true
        }
    }

    suspend fun deleteBookmark(id: Long) = dao.deleteBookmark(id)

    suspend fun recordHistory(title: String, url: String) {
        if (url.isNotBlank() && !url.startsWith("about:") && !url.startsWith("data:")) {
            dao.insertHistory(HistoryEntity(title = title.ifBlank { url }, url = url))
        }
    }

    suspend fun deleteHistory(id: Long) = dao.deleteHistory(id)
    suspend fun clearHistory() = dao.clearHistory()
    fun searchHistory(query: String): Flow<List<HistoryEntity>> = dao.searchHistory(query)

    suspend fun incrementBlockedAds(ads: Long, trackers: Long, bytes: Long, timeSavedMs: Long) {
        dao.incrementAdBlockStats(ads, trackers, bytes, timeSavedMs)
    }

    suspend fun addToWhitelist(domain: String) {
        dao.addWhitelistedDomain(WhitelistDomainEntity(domain))
    }

    suspend fun removeFromWhitelist(domain: String) {
        dao.removeWhitelistedDomain(domain)
    }
}
