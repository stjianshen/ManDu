package com.linxi.mandu.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY addedAt ASC")
    suspend fun all(): List<SourceEntity>

    @Query("SELECT * FROM sources ORDER BY addedAt ASC")
    fun flowAll(): Flow<List<SourceEntity>>

    @Query("SELECT * FROM sources WHERE id = :id")
    suspend fun byId(id: Long): SourceEntity?

    @Insert
    suspend fun insert(source: SourceEntity): Long

    @Update
    suspend fun update(source: SourceEntity)

    @Query("UPDATE sources SET lastScanAt = :time WHERE id = :id")
    suspend fun markScanned(id: Long, time: Long)

    @Query("DELETE FROM sources WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BookDao {
    @Query("SELECT * FROM books WHERE sourceId = :sourceId")
    suspend fun bySource(sourceId: Long): List<BookEntity>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun byId(id: Long): BookEntity?

    @Query("SELECT * FROM books WHERE sourceId = :sourceId AND path = :path")
    suspend fun byPath(sourceId: Long, path: String): BookEntity?

    @Query("SELECT * FROM books WHERE path = :path LIMIT 1")
    suspend fun byPathAny(path: String): BookEntity?

    @Query("SELECT * FROM books WHERE sourceId = :sourceId AND collectionPath IS NULL ORDER BY title")
    suspend fun topLevel(sourceId: Long): List<BookEntity>

    @Query("SELECT * FROM books WHERE collectionPath = :path ORDER BY title")
    suspend fun children(path: String): List<BookEntity>

    @Query("SELECT * FROM books WHERE status = 'OK' ORDER BY lastReadTime DESC LIMIT :limit")
    suspend fun recentlyRead(limit: Int): List<BookEntity>

    /** 某目录子树里最后读过的一本（合集封面用；prefix 需转义 % 和 _）。 */
    @Query("SELECT * FROM books WHERE path LIKE :prefix ESCAPE '\\' AND lastReadTime > 0 AND status = 'OK' ORDER BY lastReadTime DESC LIMIT 1")
    suspend fun lastReadUnder(prefix: String): BookEntity?

    @Insert
    suspend fun insert(book: BookEntity): Long

    @Update
    suspend fun update(book: BookEntity)

    @Query("UPDATE books SET lastReadEntry = :entry, lastReadPage = :page, lastReadTime = :time WHERE id = :id")
    suspend fun updateProgress(id: Long, entry: String?, page: Int, time: Long)

    @Query("UPDATE books SET pageCount = :pageCount, status = :status WHERE id = :id")
    suspend fun updatePageCountAndStatus(id: Long, pageCount: Int, status: String)

    @Query("UPDATE books SET pageCount = :pageCount, sizeBytes = :sizeBytes, dateModified = :modified, status = :status WHERE id = :id")
    suspend fun updateAfterPageDelete(
        id: Long,
        pageCount: Int,
        sizeBytes: Long,
        modified: Long,
        status: String,
    )

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun get(id: Long): BookEntity?

    @Query("SELECT * FROM books")
    fun flowAll(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books")
    suspend fun all(): List<BookEntity>

    @Query("SELECT * FROM books WHERE sourceId = :sourceId")
    fun flowBySource(sourceId: Long): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE collectionPath = :path")
    fun flowChildren(path: String): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE status = 'MISSING'")
    suspend fun missingBooks(): List<BookEntity>

    @Query("SELECT * FROM books WHERE lastReadTime > 0 AND status = 'OK' ORDER BY lastReadTime DESC LIMIT 1")
    suspend fun mostRecentlyRead(): BookEntity?

    @Query("DELETE FROM books WHERE status = 'MISSING'")
    suspend fun deleteMissing()

    @Query("DELETE FROM books WHERE sourceId = :sourceId")
    suspend fun deleteBySource(sourceId: Long)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface PageDao {
    @Query("SELECT * FROM pages WHERE bookId = :bookId ORDER BY `index` ASC")
    suspend fun byBook(bookId: Long): List<PageEntity>

    @Query("SELECT * FROM pages WHERE bookId = :bookId ORDER BY `index` ASC")
    fun flowByBook(bookId: Long): Flow<List<PageEntity>>

    @Query("SELECT * FROM pages WHERE bookId = :bookId AND `index` = :index")
    suspend fun page(bookId: Long, index: Int): PageEntity?

    @Query("SELECT COUNT(*) FROM pages WHERE bookId = :bookId")
    suspend fun count(bookId: Long): Int

    @Query("DELETE FROM pages WHERE bookId = :bookId")
    suspend fun deleteByBook(bookId: Long)

    @Query("DELETE FROM pages WHERE bookId IN (SELECT id FROM books WHERE sourceId = :sourceId)")
    suspend fun deleteBySource(sourceId: Long)

    @Query("DELETE FROM pages WHERE bookId IN (SELECT id FROM books WHERE status = 'MISSING')")
    suspend fun deletePagesOfMissing()

    @Insert
    suspend fun insertAll(pages: List<PageEntity>)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId ORDER BY pageIndex ASC")
    suspend fun byBook(bookId: Long): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE bookId = :bookId ORDER BY pageIndex ASC")
    fun flowByBook(bookId: Long): Flow<List<BookmarkEntity>>

    @Insert
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM bookmarks WHERE bookId = :bookId")
    suspend fun deleteByBook(bookId: Long)

    @Query("DELETE FROM bookmarks WHERE bookId = :bookId AND (entryPath = :entryPath OR pageIndex = :pageIndex)")
    suspend fun deleteForDeletedPage(bookId: Long, entryPath: String, pageIndex: Int)

    @Query("UPDATE bookmarks SET pageIndex = pageIndex - 1 WHERE bookId = :bookId AND pageIndex > :pageIndex")
    suspend fun shiftAfterPage(bookId: Long, pageIndex: Int)
}

@Dao
interface ArchiveSecretDao {
    @Query("SELECT * FROM archive_secrets WHERE archivePath = :path")
    suspend fun byPath(path: String): ArchiveSecretEntity?

    @Upsert
    suspend fun upsert(secret: ArchiveSecretEntity)

    @Query("DELETE FROM archive_secrets WHERE archivePath = :path")
    suspend fun delete(path: String)

    @Query("SELECT * FROM archive_secrets ORDER BY updatedAt DESC")
    suspend fun all(): List<ArchiveSecretEntity>
}

@Dao
interface ScanIgnoreDao {
    @Query("SELECT * FROM scan_ignores WHERE sourceId = :sourceId ORDER BY path")
    suspend fun bySource(sourceId: Long): List<ScanIgnoreEntity>

    @Query("SELECT * FROM scan_ignores WHERE sourceId = :sourceId ORDER BY path")
    fun flowBySource(sourceId: Long): Flow<List<ScanIgnoreEntity>>

    @Query("DELETE FROM scan_ignores WHERE sourceId = :sourceId")
    suspend fun deleteBySource(sourceId: Long)

    @Insert
    suspend fun insertAll(items: List<ScanIgnoreEntity>)
}
