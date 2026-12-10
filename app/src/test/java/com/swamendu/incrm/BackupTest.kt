package com.swamendu.incrm

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/** A backup must come back with every customer and the settings beside them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class BackupTest {

    private fun sample() = listOf(
        Customer(id = "a", name = "BHABESH KUMAR BAL", phone = "7008321311"),
        Customer(id = "b", name = "KALPANA GUIN", phone = "9861745485"),
        Customer(id = "c", name = "PUJARANI SAHOO", phone = "7978558384")
    )

    @Test
    fun roundTripKeepsCustomersAndPrefs() {
        val out = ByteArrayOutputStream()
        val prefs = JSONObject().put("theme_palette", "wine").put("daily_target", "40")
        Store.writeTo(out, sample(), "", prefs)

        val bytes = out.toByteArray()
        assertTrue("the file should hold the customers", bytes.size > 200)

        val back = Store.readFrom(ByteArrayInputStream(bytes))
        assertEquals("every customer must survive", 3, back?.size)
        assertEquals("BHABESH KUMAR BAL", back?.first()?.name)
        assertEquals("9861745485", back?.get(1)?.phone)

        val restoredPrefs = Store.readPrefs(ByteArrayInputStream(bytes))
        assertEquals("wine", restoredPrefs?.optString("theme_palette"))
        assertEquals("40", restoredPrefs?.optString("daily_target"))
    }

    @Test
    fun passwordProtectedRoundTrip() {
        val out = ByteArrayOutputStream()
        Store.writeTo(out, sample(), "secret", JSONObject().put("theme_palette", "navy"))
        val bytes = out.toByteArray()

        assertEquals(null, Store.readFrom(ByteArrayInputStream(bytes)))
        assertEquals(3, Store.readFrom(ByteArrayInputStream(bytes), "secret")?.size)
        assertEquals("navy", Store.readPrefs(ByteArrayInputStream(bytes), "secret")?.optString("theme_palette"))
    }

    @Test
    fun oldBackupWithoutPrefsStillRestores() {
        val out = ByteArrayOutputStream()
        Store.writeTo(out, sample(), "")
        val bytes = out.toByteArray()
        assertEquals(3, Store.readFrom(ByteArrayInputStream(bytes))?.size)
        assertEquals(null, Store.readPrefs(ByteArrayInputStream(bytes)))
    }
}
