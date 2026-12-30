package com.oneauth.app.data.model

import kotlinx.serialization.Serializable
import android.util.Base64
import com.oneauth.app.data.security.CryptoManager

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val totpAccounts: List<TotpAccountBackup>,
    val passwordEntries: List<PasswordEntryBackup>
)

@Serializable
data class TotpAccountBackup(
    val id: String,
    val providerName: String,
    val accountName: String,
    val encryptedSecretBase64: String,
    val secretIvBase64: String, // Kept for backwards compatibility but not needed for plaintext
    val algorithm: String,
    val digits: Int,
    val period: Long,
    val providerIconResId: Int?,
    val customIconUri: String?,
    val sortOrder: Int,
    val createdAt: Long,
    val isShared: Boolean
)

@Serializable
data class PasswordEntryBackup(
    val id: String,
    val title: String,
    val providerId: String,
    val encryptedUsernameBase64: String,
    val usernameIvBase64: String,
    val encryptedPasswordBase64: String,
    val passwordIvBase64: String,
    val encryptedNotesBase64: String?,
    val notesIvBase64: String?,
    val websiteUrl: String?,
    val tags: String,
    val createdAt: Long,
    val updatedAt: Long
)

// In Backup, we store PLAINTEXT secrets (base64 encoded) so they are portable across devices and PC.
// The entire JSON payload is then encrypted before storage/transit.

fun TotpAccount.toBackup(cryptoManager: CryptoManager): TotpAccountBackup {
    val secretPlaintext = cryptoManager.decryptString(com.oneauth.app.data.security.EncryptedData(secretIv, encryptedSecret))
    return TotpAccountBackup(
        id = id,
        providerName = providerName,
        accountName = accountName,
        encryptedSecretBase64 = Base64.encodeToString(secretPlaintext.toByteArray(Charsets.UTF_8), Base64.NO_WRAP),
        secretIvBase64 = "",
        algorithm = algorithm,
        digits = digits,
        period = period,
        providerIconResId = providerIconResId,
        customIconUri = customIconUri,
        sortOrder = sortOrder,
        createdAt = createdAt,
        isShared = isShared
    )
}

fun TotpAccountBackup.toEntity(cryptoManager: CryptoManager): TotpAccount {
    val secretPlaintext = String(Base64.decode(encryptedSecretBase64, Base64.DEFAULT), Charsets.UTF_8)
    val encrypted = cryptoManager.encryptString(secretPlaintext)
    return TotpAccount(
        id = id,
        providerName = providerName,
        accountName = accountName,
        encryptedSecret = encrypted.ciphertext,
        secretIv = encrypted.iv,
        algorithm = algorithm,
        digits = digits,
        period = period,
        providerIconResId = providerIconResId,
        customIconUri = customIconUri,
        sortOrder = sortOrder,
        createdAt = createdAt,
        isShared = isShared
    )
}

fun PasswordEntry.toBackup(cryptoManager: CryptoManager): PasswordEntryBackup {
    val userPlaintext = cryptoManager.decryptString(com.oneauth.app.data.security.EncryptedData(usernameIv, encryptedUsername))
    val passPlaintext = cryptoManager.decryptString(com.oneauth.app.data.security.EncryptedData(passwordIv, encryptedPassword))
    val notesPlaintext = if (encryptedNotes != null && notesIv != null) cryptoManager.decryptString(com.oneauth.app.data.security.EncryptedData(notesIv, encryptedNotes)) else null

    return PasswordEntryBackup(
        id = id,
        title = title,
        providerId = providerId,
        encryptedUsernameBase64 = Base64.encodeToString(userPlaintext.toByteArray(Charsets.UTF_8), Base64.NO_WRAP),
        usernameIvBase64 = "",
        encryptedPasswordBase64 = Base64.encodeToString(passPlaintext.toByteArray(Charsets.UTF_8), Base64.NO_WRAP),
        passwordIvBase64 = "",
        encryptedNotesBase64 = notesPlaintext?.let { Base64.encodeToString(it.toByteArray(Charsets.UTF_8), Base64.NO_WRAP) },
        notesIvBase64 = "",
        websiteUrl = websiteUrl,
        tags = tags,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun PasswordEntryBackup.toEntity(cryptoManager: CryptoManager): PasswordEntry {
    val userPlaintext = String(Base64.decode(encryptedUsernameBase64, Base64.DEFAULT), Charsets.UTF_8)
    val passPlaintext = String(Base64.decode(encryptedPasswordBase64, Base64.DEFAULT), Charsets.UTF_8)
    val notesPlaintext = encryptedNotesBase64?.let { String(Base64.decode(it, Base64.DEFAULT), Charsets.UTF_8) }

    val encUser = cryptoManager.encryptString(userPlaintext)
    val encPass = cryptoManager.encryptString(passPlaintext)
    val encNotes = notesPlaintext?.let { cryptoManager.encryptString(it) }

    return PasswordEntry(
        id = id,
        title = title,
        providerId = providerId,
        encryptedUsername = encUser.ciphertext,
        usernameIv = encUser.iv,
        encryptedPassword = encPass.ciphertext,
        passwordIv = encPass.iv,
        encryptedNotes = encNotes?.ciphertext,
        notesIv = encNotes?.iv,
        websiteUrl = websiteUrl,
        tags = tags,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}


