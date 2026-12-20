package br.geoshift

import android.content.Context
import android.security.keystore.*
import com.wireguard.android.backend.*
import com.wireguard.config.Config
import java.security.KeyStore
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec
import android.util.Base64
import java.util.concurrent.Executors

object Vault : Tunnel {
    val worker = Executors.newSingleThreadExecutor()
    @Volatile var active = ""
    @Volatile var busy = false
    @Volatile var message = ""
    private var engine: GoBackend? = null
    override fun getName() = "GeoShift"
    override fun onStateChange(newState: Tunnel.State) {
        if (newState == Tunnel.State.DOWN) active = ""
    }
    private fun key(): SecretKey {
        val alias = "GeoShiftVPN"
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return store.getKey(alias,null) as? SecretKey ?:
            KeyGenerator.getInstance("AES","AndroidKeyStore").run {
                init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes("GCM").setEncryptionPaddings("NoPadding").build())
                generateKey()
            }
    }
    private fun prefs(c: Context) = c.getSharedPreferences("profiles",0)
    fun names(c: Context) = prefs(c).all.keys.sorted()
    fun delete(c: Context, name: String) {
        require(name != active)
        prefs(c).edit().remove(name).apply()
    }
    fun save(c: Context,name: String, bytes: ByteArray) {
        require(name.isNotBlank() && name !in names(c))
        Config.parse(bytes.inputStream())
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key())
        cipher.updateAAD(name.toByteArray())
        check(prefs(c).edit().putString(name,Base64.encodeToString(cipher.iv+cipher.doFinal(bytes),Base64.NO_WRAP)).commit())
    }
    fun switch(c: Context,name: String) {
        val backend = engine ?: GoBackend(c.applicationContext).also { engine = it }
        if (name.isEmpty()) {
            backend.setState(this,Tunnel.State.DOWN,null)
            active = ""
            return
        }
        val data = Base64.decode(prefs(c).getString(name,null)!!,Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,data,0,12))
        cipher.updateAAD(name.toByteArray())
        val config = Config.parse(cipher.doFinal(data,12,data.size-12).inputStream())
        check(backend.setState(this,Tunnel.State.UP,config) == Tunnel.State.UP)
        active = name
    }
    fun stats() = engine?.getStatistics(this)?.let { "↓ ${it.totalRx()} B    ↑ ${it.totalTx()} B" } ?: "—"
}
