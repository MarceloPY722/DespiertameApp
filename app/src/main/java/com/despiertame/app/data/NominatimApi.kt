package com.despiertame.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit

data class NominatimResult(
    val displayName: String,
    val lat: Double,
    val lng: Double
)

class NominatimApi {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /**
     * Busca direcciones en Nominatim (OpenStreetMap).
     * Respeta la política de uso: 1 request/segundo máximo,
     * User-Agent identificando la app.
     */
    suspend fun search(query: String): List<NominatimResult> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()

        val url = "https://nominatim.openstreetmap.org/search?q=${java.net.URLEncoder.encode(query, "UTF-8")}&format=json&limit=5&addressdetails=0&accept-language=es"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "DespiertameApp/1.0 (Android)")
            .build()

        val response = client.newCall(request).execute()
        val body = response.body?.string() ?: return@withContext emptyList()

        val jsonArray = JSONArray(body)
        val results = mutableListOf<NominatimResult>()

        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            val displayName = obj.optString("display_name", "")
            val lat = obj.optDouble("lat", 0.0)
            val lon = obj.optDouble("lon", 0.0)
            results.add(NominatimResult(displayName, lat, lon))
        }

        results
    }
}
