package com.oneauth.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "totp_accounts")
data class TotpAccount(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val providerName: String,
    val accountName: String,
    val encryptedSecret: ByteArray,
    val secretIv: ByteArray,
    val algorithm: String = "SHA1",
    val digits: Int = 6,
    val period: Long = 30L,
    val providerIconResId: Int? = null,
    val customIconUri: String? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val isShared: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as TotpAccount
        return id == other.id &&
            providerName == other.providerName &&
            accountName == other.accountName &&
            encryptedSecret.contentEquals(other.encryptedSecret) &&
            secretIv.contentEquals(other.secretIv) &&
            algorithm == other.algorithm &&
            digits == other.digits &&
            period == other.period
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + providerName.hashCode()
        result = 31 * result + accountName.hashCode()
        result = 31 * result + encryptedSecret.contentHashCode()
        result = 31 * result + secretIv.contentHashCode()
        return result
    }
}

/** Decrypted view-model friendly version */
data class TotpAccountUi(
    val id: String,
    val providerName: String,
    val accountName: String,
    val secret: String,         // plain-text base32 secret
    val algorithm: String = "SHA1",
    val digits: Int = 6,
    val period: Long = 30L,
    val providerIconResId: Int? = null,
    val customIconUri: String? = null,
    val sortOrder: Int = 0,
    val isShared: Boolean = false
)
