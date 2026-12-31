package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "browser_tabs")
data class BrowserTabEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val isIncognito: Boolean = false,
    val lastAccessed: Long = System.currentTimeMillis(),
    val position: Int = 0
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val category: String = "Favorites",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "adblock_stats")
data class AdBlockStatEntity(
    @PrimaryKey val id: Int = 1,
    val adsBlocked: Long = 0,
    val trackersBlocked: Long = 0,
    val estimatedBytesSaved: Long = 0,
    val timeSavedMs: Long = 0
)

@Entity(tableName = "adblock_whitelist")
data class WhitelistDomainEntity(
    @PrimaryKey val domain: String,
    val addedAt: Long = System.currentTimeMillis()
)
