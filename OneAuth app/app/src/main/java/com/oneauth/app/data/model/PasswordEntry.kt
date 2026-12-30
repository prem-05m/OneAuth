package com.oneauth.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "password_entries")
data class PasswordEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val providerId: String,
    val encryptedUsername: ByteArray,
    val usernameIv: ByteArray,
    val encryptedPassword: ByteArray,
    val passwordIv: ByteArray,
    val encryptedNotes: ByteArray? = null,
    val notesIv: ByteArray? = null,
    val websiteUrl: String? = null,
    val tags: String = "[]",          // JSON array of strings
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as PasswordEntry
        return id == other.id &&
            title == other.title &&
            providerId == other.providerId &&
            encryptedPassword.contentEquals(other.encryptedPassword)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + providerId.hashCode()
        result = 31 * result + encryptedPassword.contentHashCode()
        return result
    }
}

/** Decrypted view-model friendly version */
data class PasswordEntryUi(
    val id: String,
    val title: String,
    val providerId: String,
    val username: String,
    val password: String,
    val notes: String? = null,
    val websiteUrl: String? = null,
    val tags: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
