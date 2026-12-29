// SPDX-License-Identifier: GPL-3.0-or-later
package com.duljah.app

import com.duljah.app.data.BackupCrypto
import com.duljah.app.data.InvalidBackupException
import com.duljah.app.data.WrongPasswordException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class BackupCryptoTest {
    private val plain = """{"app":"duljah","format":2,"text":"ইস্তিগফার أستغفر"}"""
    private val fast = 100_000
    private val locked = BackupCrypto.encrypt(plain, "a good password".toCharArray(), fast)

    private fun changed(change: (JSONObject) -> Unit) = JSONObject(locked).also { change(it.getJSONObject("encrypted")) }.toString()
    private fun open(text: String, password: String = "a good password") = BackupCrypto.decrypt(text, password.toCharArray())

    @Test fun theRightPasswordOpensIt() {
        assertEquals(plain, open(locked))
        assertEquals("with the full strength", plain, open(BackupCrypto.encrypt(plain, "a good password".toCharArray())))
        assertEquals(600_000, JSONObject(BackupCrypto.encrypt(plain, "a good password".toCharArray())).getJSONObject("encrypted").getInt("iterations"))
    }

    @Test fun nothingOfTheContentOrPasswordCanBeRead() {
        assertFalse("ইস্তিগফার" in locked || "text" in locked || "password" in locked)
        assertTrue(BackupCrypto.isEncrypted(locked))
        assertFalse(BackupCrypto.isEncrypted(plain) || BackupCrypto.isEncrypted("") || BackupCrypto.isEncrypted("photo"))
    }

    @Test fun aWrongPasswordIsToldApartFromADamagedFile() {
        listOf("a good passwore", "A good password", "", "x").forEach { p -> assertThrows(WrongPasswordException::class.java) { open(locked, p) } }
        val damaged = listOf(
            changed { e -> e.getString("data").let { d -> e.put("data", (if (d[40] == 'A') "B" else "A").let { d.replaceRange(40, 41, it) }) } },
            changed { e -> e.put("data", e.getString("data").dropLast(8)) },
            changed { e -> e.put("data", "") },
            changed { e -> e.put("data", "%%%") },
            changed { e -> e.put("iv", JSONObject(BackupCrypto.encrypt(plain, "a good password".toCharArray(), fast)).getJSONObject("encrypted").getString("iv")) },
            changed { e -> e.put("iterations", 1) },
            changed { e -> e.put("iterations", Int.MAX_VALUE) },
            changed { e -> e.put("cipher", "none") },
            changed { e -> e.remove("salt") },
            JSONObject(locked).put("format", 4).toString(),
            locked.dropLast(30), "", "{}",
        )
        damaged.forEach { t -> assertThrows(t.take(80), InvalidBackupException::class.java) { open(t) } }
    }

    @Test fun twoFilesNeverShareTheirKeyOrStart() {
        val a = JSONObject(locked).getJSONObject("encrypted")
        val b = JSONObject(BackupCrypto.encrypt(plain, "a good password".toCharArray(), fast)).getJSONObject("encrypted")
        listOf("salt", "iv", "check", "data").forEach { assertNotEquals(it, a.getString(it), b.getString(it)) }
    }

    @Test fun aPasswordInAnyScriptWorks() {
        val text = BackupCrypto.encrypt(plain, "আমার গোপন ড়".toCharArray(), fast)
        assertEquals(plain, open(text, "আমার গোপন ড়"))
        assertEquals("the same letter written as two code points", plain, open(text, "আমার গোপন \u09A1\u09BC"))
    }

    @Test fun aShortPasswordIsRefused() { assertThrows(IllegalArgumentException::class.java) { BackupCrypto.encrypt(plain, "1234567".toCharArray(), fast) } }
}
