package com.linxi.mandu.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

const val BOOK_TYPE_COMIC = "COMIC"
const val BOOK_TYPE_COLLECTION = "COLLECTION"

const val BOOK_STATUS_OK = "OK"
const val BOOK_STATUS_MISSING = "MISSING"
const val BOOK_STATUS_EMPTY = "EMPTY"

const val SOURCE_ACCESS_PATH = "PATH"
const val SOURCE_ACCESS_SAF = "SAF"

@Entity(tableName = "sources")
data class SourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val path: String,
    val accessMode: String = SOURCE_ACCESS_PATH,
    val defaultPasswordCipher: String? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val lastScanAt: Long = 0,
)

@Entity(
    tableName = "books",
    indices = [
        Index(value = ["sourceId", "path"], unique = true),
        Index(value = ["collectionPath"]),
        Index(value = ["sourceId"]),
    ],
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String,
    val sourceId: Long,
    val path: String,
    val collectionPath: String? = null,
    val isEncrypted: Boolean = false,
    val needsPassword: Boolean = false,
    val pageCount: Int = 0,
    val coverPath: String? = null,
    val sizeBytes: Long = 0,
    val dateAdded: Long = System.currentTimeMillis(),
    val dateModified: Long = 0,
    val lastReadEntry: String? = null,
    val lastReadPage: Int = 0,
    val lastReadTime: Long = 0,
    val status: String = BOOK_STATUS_OK,
)

@Entity(tableName = "pages", primaryKeys = ["bookId", "index"], indices = [Index("bookId")])
data class PageEntity(
    val bookId: Long,
    val index: Int,
    val entryPath: String,
    val mime: String,
    val size: Long,
)

@Entity(tableName = "bookmarks", indices = [Index("bookId")])
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val pageIndex: Int,
    val entryPath: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "archive_secrets")
data class ArchiveSecretEntity(
    @PrimaryKey val archivePath: String,
    val sourceId: Long,
    val passwordCipher: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "scan_ignores", indices = [Index("sourceId")])
data class ScanIgnoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceId: Long,
    val path: String,
    val reason: String,
    val detail: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)
