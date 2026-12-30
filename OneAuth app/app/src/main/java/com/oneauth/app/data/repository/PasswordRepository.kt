package com.oneauth.app.data.repository

import com.oneauth.app.data.db.PasswordEntryDao
import com.oneauth.app.data.model.PasswordEntry
import com.oneauth.app.data.model.PasswordEntryUi
import com.oneauth.app.data.security.CryptoManager
import com.oneauth.app.data.security.EncryptedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PasswordRepository @Inject constructor(
    private val dao: PasswordEntryDao,
    private val crypto: CryptoManager
) {

    val entries: Flow<List<PasswordEntryUi>> = dao.getAllEntries().map { list ->
        list.mapNotNull { entity -> entity.toUi() }
    }

    fun searchEntries(query: String): Flow<List<PasswordEntryUi>> =
        dao.searchEntries(query).map { list ->
            list.mapNotNull { entity -> entity.toUi() }
        }

    private fun PasswordEntry.toUi(): PasswordEntryUi? {
        return try {
            val username = crypto.decryptString(EncryptedData(usernameIv, encryptedUsername))
            val password = crypto.decryptString(EncryptedData(passwordIv, encryptedPassword))
            val notes = if (encryptedNotes != null && notesIv != null) {
                crypto.decryptString(EncryptedData(notesIv, encryptedNotes))
            } else null
            val tagsList = try {
                Json.decodeFromString<List<String>>(tags)
            } catch (e: Exception) { emptyList() }

            PasswordEntryUi(
                id = id,
                title = title,
                providerId = providerId,
                username = username,
                password = password,
                notes = notes,
                websiteUrl = websiteUrl,
                tags = tagsList,
                createdAt = createdAt,
                updatedAt = updatedAt
            )
        } catch (e: Exception) {
            null
        }
    }

    suspend fun addEntry(
        title: String,
        providerId: String,
        username: String,
        password: String,
        notes: String? = null,
        websiteUrl: String? = null,
        tags: List<String> = emptyList()
    ) = withContext(Dispatchers.IO) {
        val encUser = crypto.encryptString(username)
        val encPass = crypto.encryptString(password)
        val encNotes = notes?.let { crypto.encryptString(it) }

        val entity = PasswordEntry(
            title = title,
            providerId = providerId,
            encryptedUsername = encUser.ciphertext,
            usernameIv = encUser.iv,
            encryptedPassword = encPass.ciphertext,
            passwordIv = encPass.iv,
            encryptedNotes = encNotes?.ciphertext,
            notesIv = encNotes?.iv,
            websiteUrl = websiteUrl,
            tags = Json.encodeToString(tags)
        )
        dao.insertEntry(entity)
    }

    suspend fun updateEntry(ui: PasswordEntryUi) = withContext(Dispatchers.IO) {
        val encUser = crypto.encryptString(ui.username)
        val encPass = crypto.encryptString(ui.password)
        val encNotes = ui.notes?.let { crypto.encryptString(it) }

        val entity = PasswordEntry(
            id = ui.id,
            title = ui.title,
            providerId = ui.providerId,
            encryptedUsername = encUser.ciphertext,
            usernameIv = encUser.iv,
            encryptedPassword = encPass.ciphertext,
            passwordIv = encPass.iv,
            encryptedNotes = encNotes?.ciphertext,
            notesIv = encNotes?.iv,
            websiteUrl = ui.websiteUrl,
            tags = Json.encodeToString(ui.tags),
            createdAt = ui.createdAt,
            updatedAt = System.currentTimeMillis()
        )
        dao.updateEntry(entity)
    }

    suspend fun deleteEntry(id: String) = withContext(Dispatchers.IO) {
        dao.deleteEntryById(id)
    }

    suspend fun getCount(): Int = withContext(Dispatchers.IO) {
        dao.getCount()
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        dao.deleteAll()
    }
}
