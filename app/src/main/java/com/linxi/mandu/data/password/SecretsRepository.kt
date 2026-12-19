package com.linxi.mandu.data.password

import com.linxi.mandu.data.db.AppDatabase
import com.linxi.mandu.data.db.ArchiveSecretEntity
import com.linxi.mandu.data.db.SourceEntity

/**
 * 压缩包密码仓库：
 * 1. 先查该压缩包自己的密码（ArchiveSecret）；
 * 2. 再回退到来源目录的默认密码（Source.defaultPasswordCipher）。
 */
class SecretsRepository(private val db: AppDatabase) {

    suspend fun passwordForArchive(source: SourceEntity, archivePath: String): CharArray? {
        db.archiveSecretDao().byPath(archivePath)?.let { secret ->
            PasswordCipher.decrypt(secret.passwordCipher)?.let { return it }
        }
        return PasswordCipher.decrypt(source.defaultPasswordCipher)
    }

    suspend fun saveArchivePassword(archivePath: String, sourceId: Long, password: CharArray) {
        val cipher = PasswordCipher.encrypt(password) ?: return
        db.archiveSecretDao().upsert(
            ArchiveSecretEntity(
                archivePath = archivePath,
                sourceId = sourceId,
                passwordCipher = cipher,
            )
        )
    }

    suspend fun deleteArchivePassword(archivePath: String) {
        db.archiveSecretDao().delete(archivePath)
    }

    suspend fun saveSourceDefault(sourceId: Long, password: CharArray?) {
        val source = db.sourceDao().byId(sourceId) ?: return
        val cipher = password?.let { PasswordCipher.encrypt(it) }
        db.sourceDao().update(source.copy(defaultPasswordCipher = cipher))
    }

    suspend fun listSecrets(): List<ArchiveSecretEntity> = db.archiveSecretDao().all()
}
