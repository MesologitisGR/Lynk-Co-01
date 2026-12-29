package com.example.lynkdash

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class Repository(private val store: TokenStore) {
    private val http = OkHttpClient.Builder()
        .callTimeout(30, TimeUnit.SECONDS).build()

    /** Επιστρέφει τα δεδομένα οχήματος ως επίπεδο map. Καλείται σε background. */
    fun fetch(): Flat {
        if (LynkConfig.USE_DEMO) return DemoData.sample()
        return try { load() } catch (e: UnauthorizedException) {
            if (Auth.refresh(store)) load() else throw e
        }
    }

    private fun load(): Flat {
        val vin = store.vin
        require(vin.isNotBlank()) { "Λείπει το VIN" }
        val record = get(LynkConfig.VDS_BASE + "$vin/data/record")
        val shadow = get(LynkConfig.VDS_BASE + "$vin/data/shadow")
        val root = JSONObject().put("vehicle_record", record).put("vehicle_shadow", shadow)

        // Διεύθυνση από τις συντεταγμένες (όπως στο original)
        val pos = record.optJSONObject("position")
        val lat = pos?.opt("latitude"); val lon = pos?.opt("longitude")
        val address = if (lat != null && lon != null) runCatching {
            val url = LynkConfig.ADDRESS_URL.toHttpUrl().newBuilder()
                .addQueryParameter("latitude", lat.toString())
                .addQueryParameter("longitude", lon.toString()).build().toString()
            val comps = get(url).getJSONArray("addressComponents")
            (0 until comps.length()).joinToString(", ") { comps.getJSONObject(it).getString("longName") }
        }.getOrDefault("Μη διαθέσιμη") else "Μη διαθέσιμη"
        root.put("vehicle_address", address)
        return flatten(root)
    }

    private fun get(url: String): JSONObject {
        val req = Request.Builder().url(url)
            .header("Authorization", "Bearer ${Auth.cccToken(store)}")
            .header("Content-Type", "application/json").build()
        val resp = try { Net.client(req.url.host).newCall(req).execute() }
        catch (e: java.io.IOException) {
            throw java.io.IOException("${req.url.host}${req.url.encodedPath} → ${e.javaClass.simpleName}: ${e.message}", e)
        }
        resp.use { r ->
            if (r.code == 401) throw UnauthorizedException()
            val txt = r.body?.string().orEmpty()
            if (!r.isSuccessful) error("HTTP ${r.code} ${req.url.host}${req.url.encodedPath}: ${txt.take(300)}")
            return JSONObject(txt)
        }
    }
}

class UnauthorizedException : Exception("401")
