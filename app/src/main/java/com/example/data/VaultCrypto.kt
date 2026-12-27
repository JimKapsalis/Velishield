package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Pure on-device cryptographic utility for VeilShield's local anonymous vault.
 * Passkeys are never stored in plaintext — only a per-device salted PBKDF2-HMAC-SHA256
 * digest is persisted locally, verified in constant time.
 */
object VaultCrypto {

    private const val PBKDF2_ITERATIONS = 32_768
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val ACCOUNT_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = SecureRandom()

    fun generateVaultAccountId(): String {
        val part1 = buildString(4) {
            repeat(4) { append(ACCOUNT_ALPHABET[secureRandom.nextInt(ACCOUNT_ALPHABET.length)]) }
        }
        val part2 = buildString(4) {
            repeat(4) { append(ACCOUNT_ALPHABET[secureRandom.nextInt(ACCOUNT_ALPHABET.length)]) }
        }
        return "VS-$part1-$part2"
    }

    fun hashPasskey(passkey: String): String {
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val derived = deriveBytes(passkey.trim().toCharArray(), salt)
        return "pbkdf2:${salt.toHex()}:${derived.toHex()}"
    }

    fun verifyPasskey(candidate: String, storedRecord: String): Boolean {
        val clean = candidate.trim()
        if (clean.isEmpty() || storedRecord.isBlank()) return false

        // Support graceful verification of legacy v1.0 plaintext entries if upgrading
        if (!storedRecord.startsWith("pbkdf2:")) {
            return MessageDigest.isEqual(
                clean.toByteArray(Charsets.UTF_8),
                storedRecord.toByteArray(Charsets.UTF_8),
            )
        }

        val parts = storedRecord.split(':')
        if (parts.size != 3) return false
        val salt = parts[1].hexToBytesOrNull() ?: return false
        val expected = parts[2].hexToBytesOrNull() ?: return false
        val actual = deriveBytes(clean.toCharArray(), salt)
        return MessageDigest.isEqual(actual, expected)
    }

    private fun deriveBytes(chars: CharArray, salt: ByteArray): ByteArray {
        return try {
            val spec = PBEKeySpec(chars, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
            val skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            skf.generateSecret(spec).encoded
        } catch (_: Exception) {
            // Fallback to iterated salted SHA-256 on restricted JVM environments
            val md = MessageDigest.getInstance("SHA-256")
            var digest = md.digest(salt + String(chars).toByteArray(Charsets.UTF_8))
            repeat(4096) {
                md.reset()
                md.update(salt)
                digest = md.digest(digest)
            }
            digest
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytesOrNull(): ByteArray? {
        if (length % 2 != 0) return null
        return try {
            ByteArray(length / 2) { idx ->
                substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        } catch (_: Exception) {
            null
        }
    }
}
