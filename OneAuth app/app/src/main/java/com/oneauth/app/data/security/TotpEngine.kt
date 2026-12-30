package com.oneauth.app.data.security

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

/**
 * RFC 6238 TOTP + RFC 4226 HOTP implementation from scratch.
 */
object TotpEngine {

    /**
     * Generate a TOTP code for the given secret and current time.
     *
     * @param secret  Base32-encoded shared secret string
     * @param timeStep  Time step in seconds (default 30)
     * @param digits  Number of digits in the OTP (6 or 8)
     * @param algorithm  HMAC algorithm: "SHA1", "SHA256", or "SHA512"
     */
    fun generateTotp(
        secret: String,
        timeStep: Long = 30L,
        digits: Int = 6,
        algorithm: String = "SHA1"
    ): String {
        val secretBytes = decodeBase32(secret)
        return generateTotpFromBytes(secretBytes, timeStep, digits, algorithm)
    }

    fun generateTotpFromBytes(
        secret: ByteArray,
        timeStep: Long = 30L,
        digits: Int = 6,
        algorithm: String = "SHA1"
    ): String {
        val timeCounter = System.currentTimeMillis() / 1000L / timeStep
        return hotp(secret, timeCounter, digits, algorithm)
    }

    /**
     * RFC 4226 HOTP algorithm.
     */
    private fun hotp(key: ByteArray, counter: Long, digits: Int, algorithm: String): String {
        val hmacAlgorithm = when (algorithm.uppercase()) {
            "SHA256" -> "HmacSHA256"
            "SHA512" -> "HmacSHA512"
            else -> "HmacSHA1"
        }

        val mac = Mac.getInstance(hmacAlgorithm)
        mac.init(SecretKeySpec(key, hmacAlgorithm))

        val msg = ByteArray(8)
        var c = counter
        for (i in 7 downTo 0) {
            msg[i] = (c and 0xFF).toByte()
            c = c shr 8
        }

        val hash = mac.doFinal(msg)

        // Dynamic truncation
        val offset = hash.last().toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)

        val otp = binary % 10.0.pow(digits).toInt()
        return otp.toString().padStart(digits, '0')
    }

    /**
     * Returns seconds remaining in the current time window.
     */
    fun getSecondsRemaining(timeStep: Long = 30L): Int {
        val epochSeconds = System.currentTimeMillis() / 1000L
        return (timeStep - (epochSeconds % timeStep)).toInt()
    }

    /**
     * Returns progress fraction 0..1 for the timer arc (1=full, 0=empty).
     */
    fun getTimerProgress(timeStep: Long = 30L): Float {
        return getSecondsRemaining(timeStep).toFloat() / timeStep.toFloat()
    }

    /**
     * Decode a Base32 string into a byte array.
     * Supports upper/lowercase, strips spaces and =.
     */
    fun decodeBase32(input: String): ByteArray {
        val base32Chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val cleaned = input.uppercase().replace(" ", "").replace("=", "")

        var buffer = 0
        var bitsLeft = 0
        val result = mutableListOf<Byte>()

        for (ch in cleaned) {
            val value = base32Chars.indexOf(ch)
            if (value < 0) continue  // skip invalid chars gracefully

            buffer = buffer shl 5
            buffer = buffer or value
            bitsLeft += 5

            if (bitsLeft >= 8) {
                bitsLeft -= 8
                result.add(((buffer shr bitsLeft) and 0xFF).toByte())
            }
        }

        return result.toByteArray()
    }

    /**
     * Parse an otpauth:// URI into components.
     */
    fun parseOtpAuthUri(uri: String): OtpAuthParams? {
        return try {
            val android = android.net.Uri.parse(uri)
            if (android.scheme != "otpauth") return null

            val type = android.host ?: "totp"
            val label = android.path?.trimStart('/') ?: ""
            val secret = android.getQueryParameter("secret") ?: return null
            val issuer = android.getQueryParameter("issuer") ?: ""
            val algorithm = android.getQueryParameter("algorithm") ?: "SHA1"
            val digits = android.getQueryParameter("digits")?.toIntOrNull() ?: 6
            val period = android.getQueryParameter("period")?.toLongOrNull() ?: 30L

            // Label may be "issuer:account" or just "account"
            val parts = label.split(":", limit = 2)
            val accountName = if (parts.size == 2) parts[1] else label
            val providerName = if (parts.size == 2) parts[0] else (if (issuer.isNotBlank()) issuer else label)

            OtpAuthParams(
                type = type,
                providerName = providerName.ifBlank { issuer },
                accountName = accountName,
                secret = secret,
                algorithm = algorithm,
                digits = digits,
                period = period
            )
        } catch (e: Exception) {
            null
        }
    }
}

data class OtpAuthParams(
    val type: String,
    val providerName: String,
    val accountName: String,
    val secret: String,
    val algorithm: String = "SHA1",
    val digits: Int = 6,
    val period: Long = 30L
)
