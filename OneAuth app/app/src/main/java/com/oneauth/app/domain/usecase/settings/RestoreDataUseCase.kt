package com.oneauth.app.domain.usecase.settings

import androidx.room.withTransaction
import com.oneauth.app.data.db.OneAuthDatabase
import com.oneauth.app.data.model.BackupPayload
import com.oneauth.app.data.model.toEntity
import com.oneauth.app.data.security.CryptoManager
import kotlinx.serialization.json.Json
import javax.inject.Inject

class RestoreDataUseCase @Inject constructor(
    private val database: OneAuthDatabase,
    private val cryptoManager: CryptoManager
) {
    suspend operator fun invoke(encryptedData: ByteArray, password: String) {
        val decryptedBytes = cryptoManager.decryptWithPassword(encryptedData, password.toCharArray())
        val jsonString = decryptedBytes.toString(Charsets.UTF_8)
        val payload = Json.decodeFromString<BackupPayload>(jsonString)
        
        val totpDao = database.totpAccountDao()
        val passwordDao = database.passwordEntryDao()
        
        database.withTransaction {
            database.clearAllTables()
            totpDao.insertAccounts(payload.totpAccounts.map { it.toEntity(cryptoManager) })
            passwordDao.insertEntries(payload.passwordEntries.map { it.toEntity(cryptoManager) })
        }
    }
}

