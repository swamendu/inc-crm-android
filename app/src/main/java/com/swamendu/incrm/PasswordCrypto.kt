package com.swamendu.incrm

import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import java.security.SecureRandom

/**
 * Password-based encryption for a backup file that leaves the phone.
 * PBKDF2-SHA256 (120,000 rounds, random 16-byte salt) then AES-256-GCM.
 *
 * Format:  INCRMPW1:<base64 salt>:<base64 iv>:<base64 ciphertext>
 * Nothing is stored on the device — lose the password and the file is gone.
 */
object PasswordCrypto {

    private const val PREFIX = "INCRMPW1:"
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128

    fun isProtected(raw: String): Boolean = raw.startsWith(PREFIX)

    fun encrypt(plain: String, password: String): String {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val key = derive(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return PREFIX + Base64.encode(salt) + ":" + Base64.encode(iv) + ":" + Base64.encode(body)
    }

    /** null when the password is wrong — GCM authentication fails. */
    fun decrypt(payload: String, password: String): String? = runCatching {
        require(isProtected(payload)) { "not a protected file" }
        val parts = payload.removePrefix(PREFIX).split(':')
        require(parts.size == 3) { "malformed" }
        val salt = Base64.decode(parts[0])
        val iv = Base64.decode(parts[1])
        val body = Base64.decode(parts[2])
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, derive(password, salt), GCMParameterSpec(TAG_BITS, iv))
        String(cipher.doFinal(body), Charsets.UTF_8)
    }.getOrNull()

    private fun derive(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(raw, "AES")
    }
}
