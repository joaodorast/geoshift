package br.geoshift

import android.content.Context
import android.util.Base64
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.security.SecureRandom

class StorageTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun profileLifecycle() {
        val name = "test-" + System.nanoTime()
        val secret = Base64.encodeToString(ByteArray(32).also { SecureRandom().nextBytes(it) },Base64.NO_WRAP)
        val data = "[Interface]\nPrivateKey = $secret\nAddress = 192.0.2.4/32\n"
        assertTrue(runCatching { Vault.save(app,name,"invalid".toByteArray()) }.isFailure)
        assertFalse(name in Vault.names(app))
        try {
            Vault.save(app,name,data.toByteArray())
            assertTrue(name in Vault.names(app))
            val raw = app.getSharedPreferences("profiles",Context.MODE_PRIVATE).getString(name,null)!!
            assertFalse(raw.contains(secret))
            assertFalse(String(Base64.decode(raw,Base64.NO_WRAP)).contains(secret))
            assertTrue(runCatching { Vault.save(app,name,data.toByteArray()) }.isFailure)
        } finally { Vault.delete(app,name) }
        assertFalse(name in Vault.names(app))
    }

    @Test fun catalog() {
        val files=app.assets.list("br")!!
        assertTrue(files.size >= 600)
        var rj=0
        for(file in files) {
            val fields=app.assets.open("br/$file").bufferedReader().use { it.readText().trim().split("|") }
            Point(fields[0].toDouble(),fields[1].toDouble(),fields[2])
            if(fields[2].endsWith(" · RJ")) rj++
        }
        assertEquals(92,rj)
    }

    @Test fun favoritesRoundTrip() {
        val places = Places(app)
        val key = "instrumentation"
        try {
            places.write(key,rio+rio)
            assertEquals(rio,Places(app).read(key))
            assertTrue(runCatching { places.decode("[[99,0,\"x\"]]") }.isFailure)
        } finally { places.prefs.edit().remove(key).commit() }
    }
}
