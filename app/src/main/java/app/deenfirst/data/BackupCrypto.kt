// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import java.nio.CharBuffer
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.Normalizer
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONException
import org.json.JSONObject

class WrongPasswordException : Exception("Wrong password")

/**
 * Locks a backup with a password. Only standard parts of the platform are used:
 * PBKDF2 with HMAC-SHA256 makes the key slow to guess, AES-256-GCM encrypts and notices every changed byte.
 *
 * The password is never stored or logged, and without it nobody can open the file, the developer included.
 * A short check value tells a wrong password from a damaged file; it is as slow to guess as the key itself.
 */
object BackupCrypto {
    const val MIN_PASSWORD = 8
    const val ITERATIONS = 600_000
    /** Files of an older version hold 1 or 2; an app that does not know 3 says that the file is from a newer version. */
    private const val FORMAT = 3
    private const val KDF = "PBKDF2-HMAC-SHA256"
    private const val CIPHER = "AES-256-GCM"
    /** A changed file must not be able to keep the phone busy for hours, nor to weaken the key. */
    private val ALLOWED_ITERATIONS = 100_000..5_000_000

    fun isEncrypted(text: String): Boolean = runCatching { JSONObject(text).run { optString("app") == "deenfirst" && has("encrypted") } }.getOrDefault(false)

    fun encrypt(plain: String, password: CharArray, iterations: Int = ITERATIONS, random: SecureRandom = SecureRandom()): String {
        require(password.size >= MIN_PASSWORD)
        val salt = ByteArray(16).also(random::nextBytes)
        val iv = ByteArray(12).also(random::nextBytes)
        val keys = Keys(password, salt, iterations)
        try {
            val head = header(iterations, salt, iv, keys.check)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keys.encrypt, "AES"), GCMParameterSpec(128, iv))
            cipher.updateAAD(head)
            val data = cipher.doFinal(plain.toByteArray())
            return JSONObject().put("app", "deenfirst").put("format", FORMAT).put(
                "encrypted",
                JSONObject().put("kdf", KDF).put("iterations", iterations).put("salt", b64(salt)).put("cipher", CIPHER)
                    .put("iv", b64(iv)).put("check", b64(keys.check)).put("data", b64(data)),
            ).toString()
        } finally {
            keys.wipe()
        }
    }

    /** Throws [WrongPasswordException] or, for a file that was changed or cut short, [InvalidBackupException]. */
    fun decrypt(text: String, password: CharArray): String {
        try {
            val root = JSONObject(text)
            if (root.getInt("format") != FORMAT) throw InvalidBackupException("Backup from a newer version")
            val e = root.getJSONObject("encrypted")
            if (e.getString("kdf") != KDF || e.getString("cipher") != CIPHER) throw InvalidBackupException("Unknown encryption")
            val iterations = e.getInt("iterations")
            if (iterations !in ALLOWED_ITERATIONS) throw InvalidBackupException("Unexpected iterations")
            val salt = unb64(e.getString("salt"))
            val iv = unb64(e.getString("iv"))
            val check = unb64(e.getString("check"))
            val data = unb64(e.getString("data"))
            if (salt.size != 16 || iv.size != 12 || check.size != 32) throw InvalidBackupException("Unexpected header")
            val keys = Keys(password, salt, iterations)
            try {
                if (!MessageDigest.isEqual(check, keys.check)) throw WrongPasswordException()
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keys.encrypt, "AES"), GCMParameterSpec(128, iv))
                cipher.updateAAD(header(iterations, salt, iv, check))
                return String(cipher.doFinal(data))
            } finally {
                keys.wipe()
            }
        } catch (e: JSONException) {
            throw InvalidBackupException("Unreadable backup", e)
        } catch (e: IllegalArgumentException) {
            throw InvalidBackupException("Unreadable backup", e)
        } catch (e: GeneralSecurityException) {
            throw InvalidBackupException("Damaged backup", e)
        }
    }

    /** Everything beside the data, so that a change there is noticed too. */
    private fun header(iterations: Int, salt: ByteArray, iv: ByteArray, check: ByteArray) =
        listOf("deenfirst", FORMAT, KDF, iterations, b64(salt), CIPHER, b64(iv), b64(check)).joinToString("|").toByteArray()

    /** One slow step, then two independent keys from it. */
    private class Keys(password: CharArray, salt: ByteArray, iterations: Int) {
        val encrypt: ByteArray
        val check: ByteArray

        init {
            val master = pbkdf2(password, salt, iterations)
            encrypt = hmac(master).doFinal("deenfirst backup encrypt".toByteArray())
            check = hmac(master).doFinal("deenfirst backup check".toByteArray())
            master.fill(0)
        }

        fun wipe() = encrypt.fill(0)
    }

    private fun hmac(key: ByteArray) = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(key, "HmacSHA256")) }

    private fun pbkdf2(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        // The same word typed on another keyboard can arrive as other code points; NFKC makes them equal.
        val normal = Normalizer.normalize(CharBuffer.wrap(password), Normalizer.Form.NFKC).toCharArray()
        val spec = PBEKeySpec(normal, salt, iterations, 256)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            normal.fill('0')
        }
    }

    private fun b64(b: ByteArray): String = Base64.getEncoder().encodeToString(b)
    private fun unb64(s: String): ByteArray = Base64.getDecoder().decode(s)
}
