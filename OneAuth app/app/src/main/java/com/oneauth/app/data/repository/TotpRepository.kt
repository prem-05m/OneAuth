package com.oneauth.app.data.repository

import com.oneauth.app.data.db.TotpAccountDao
import com.oneauth.app.data.model.TotpAccount
import com.oneauth.app.data.model.TotpAccountUi
import com.oneauth.app.data.security.CryptoManager
import com.oneauth.app.data.security.EncryptedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TotpRepository @Inject constructor(
    private val dao: TotpAccountDao,
    private val crypto: CryptoManager
) {

    /** Stream of decrypted TOTP accounts for the UI. */
    val accounts: Flow<List<TotpAccountUi>> = dao.getAllAccounts().map { list ->
        list.mapNotNull { entity ->
            try {
                val secret = crypto.decryptString(
                    EncryptedData(entity.secretIv, entity.encryptedSecret)
                )
                TotpAccountUi(
                    id = entity.id,
                    providerName = entity.providerName,
                    accountName = entity.accountName,
                    secret = secret,
                    algorithm = entity.algorithm,
                    digits = entity.digits,
                    period = entity.period,
                    providerIconResId = entity.providerIconResId,
                    customIconUri = entity.customIconUri,
                    sortOrder = entity.sortOrder,
                    isShared = entity.isShared
                )
            } catch (e: Exception) {
                null  // skip corrupted entries
            }
        }
    }

    suspend fun addAccount(
        providerName: String,
        accountName: String,
        secret: String,
        algorithm: String = "SHA1",
        digits: Int = 6,
        period: Long = 30L,
        providerIconResId: Int? = null,
        isShared: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val encrypted = crypto.encryptString(secret)
        val entity = TotpAccount(
            providerName = providerName,
            accountName = accountName,
            encryptedSecret = encrypted.ciphertext,
            secretIv = encrypted.iv,
            algorithm = algorithm,
            digits = digits,
            period = period,
            providerIconResId = providerIconResId,
            isShared = isShared
        )
        dao.insertAccount(entity)
    }

    suspend fun deleteAccount(id: String) = withContext(Dispatchers.IO) {
        dao.deleteAccountById(id)
    }

    suspend fun updateSortOrder(id: String, order: Int) = withContext(Dispatchers.IO) {
        dao.updateSortOrder(id, order)
    }

    suspend fun getCount(): Int = withContext(Dispatchers.IO) {
        dao.getCount()
    }

    /** For backup: returns raw entities (still encrypted) — single snapshot. */
    suspend fun getAllRaw(): List<TotpAccount> = withContext(Dispatchers.IO) {
        dao.getAllAccounts().first()
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        dao.deleteAll()
    }
}
