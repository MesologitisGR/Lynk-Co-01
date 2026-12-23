package com.example.lynkdash

import android.content.Context
import android.content.SharedPreferences
import okhttp3.OkHttpClient
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * Τα hosts του connected-car API της Lynk δεν έχουν πιστοποιητικό που να εμπιστεύεται το Android.
 * Αντί να απενεργοποιήσουμε τον έλεγχο, για ΑΥΤΑ ΜΟΝΟ τα hosts κάνουμε "trust on first use":
 *  - Αν το πιστοποιητικό είναι κανονικά έγκυρο -> περνάει.
 *  - Αλλιώς, την 1η φορά αποθηκεύεται το SHA-256 αποτύπωμά του. Μετά πρέπει να ταιριάζει.
 * Το hostname ελέγχεται πάντα κανονικά. Η 1η σύνδεση δεν επαληθεύεται· κάνε την σε έμπιστο δίκτυο.
 */
object Net {
    private val pinnedHosts = setOf(
        "user-lifecycle-tls.aion.connectedcar.cloud",
        "delegated-driver-tls.aion.connectedcar.cloud",
        "vehicle-data-tls.aion.connectedcar.cloud",
        "geospatial-locator-tls.aion.connectedcar.cloud",
        "iam-service-prod.westeurope.cloudapp.azure.com",
    )
    private var prefs: SharedPreferences? = null
    private val cache = HashMap<String, OkHttpClient>()
    private val plain: OkHttpClient = base().build()

    private fun base() = OkHttpClient.Builder()
        .callTimeout(30, TimeUnit.SECONDS)

    fun init(ctx: Context) { prefs = ctx.applicationContext.getSharedPreferences("pins", Context.MODE_PRIVATE) }

    fun clearPins() { prefs?.edit()?.clear()?.apply(); cache.clear() }

    @Synchronized
    fun client(host: String): OkHttpClient {
        val p = prefs
        if (host !in pinnedHosts || p == null) return plain
        return cache.getOrPut(host) {
            val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            tmf.init(null as KeyStore?)
            val def = tmf.trustManagers.filterIsInstance<X509TrustManager>().first()
            val tm = TofuTrust(host, p, def)
            val ssl = SSLContext.getInstance("TLS").apply { init(null, arrayOf(tm), null) }
            base().sslSocketFactory(ssl.socketFactory, tm).build()
        }
    }

    private class TofuTrust(
        private val host: String,
        private val prefs: SharedPreferences,
        private val def: X509TrustManager,
    ) : X509TrustManager {
        override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) =
            def.checkClientTrusted(chain, authType)

        override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
            try {
                def.checkServerTrusted(chain, authType)
            } catch (e: CertificateException) {
                val fp = MessageDigest.getInstance("SHA-256").digest(chain[0].encoded)
                    .joinToString("") { "%02x".format(it) }
                val pinned = prefs.getString("pin_$host", null)
                if (pinned == null) {
                    prefs.edit().putString("pin_$host", fp).apply()
                } else if (pinned != fp) {
                    throw CertificateException(
                        "Το πιστοποιητικό του $host άλλαξε. Αν δεν το περίμενες, μη συνδεθείς. " +
                            "Αλλιώς κάνε Αποσύνδεση και ξανασύνδεση.", e)
                }
            }
        }

        override fun getAcceptedIssuers(): Array<X509Certificate> = def.acceptedIssuers
    }
}
