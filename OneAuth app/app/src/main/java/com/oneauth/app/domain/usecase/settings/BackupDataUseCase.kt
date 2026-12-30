package com.oneauth.app.domain.usecase.settings

import com.oneauth.app.data.db.PasswordEntryDao
import com.oneauth.app.data.db.TotpAccountDao
import com.oneauth.app.data.model.BackupPayload
import com.oneauth.app.data.model.toBackup
import com.oneauth.app.data.security.CryptoManager
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

class BackupDataUseCase @Inject constructor(
    private val totpDao: TotpAccountDao,
    private val passwordDao: PasswordEntryDao,
    private val cryptoManager: CryptoManager
) {
    suspend operator fun invoke(password: String): ByteArray {
        val totps = totpDao.getAllAccounts().first()
        val passwords = passwordDao.getAllEntries().first()
        
        val payload = BackupPayload(
            totpAccounts = totps.map { it.toBackup(cryptoManager) },
            passwordEntries = passwords.map { it.toBackup(cryptoManager) }
        )
        
        val jsonString = Json.encodeToString(payload)
        return cryptoManager.encryptWithPassword(jsonString.toByteArray(Charsets.UTF_8), password.toCharArray())
    }
}

