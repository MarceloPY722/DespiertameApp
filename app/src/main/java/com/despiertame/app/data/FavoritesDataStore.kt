package com.despiertame.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.favoritesStore: DataStore<Preferences> by preferencesDataStore(name = "favorites_prefs")

data class Favorite(
    val id: String,
    val name: String,
    val lat: Double,
    val lng: Double,
    val radius: Float
)

class FavoritesDataStore(private val context: Context) {

    companion object {
        private const val MAX_FAVORITES = 10
        private val KEY_FAVORITES = stringPreferencesKey("favorites_json")
        private const val JSON_ID = "id"
        private const val JSON_NAME = "name"
        private const val JSON_LAT = "lat"
        private const val JSON_LNG = "lng"
        private const val JSON_RADIUS = "radius"
    }

    val favoritesFlow: Flow<List<Favorite>> = context.favoritesStore.data.map { prefs ->
        val json = prefs[KEY_FAVORITES] ?: return@map emptyList()
        parseFavorites(json)
    }

    suspend fun addFavorite(name: String, lat: Double, lng: Double, radius: Float): Boolean {
        var added = false
        context.favoritesStore.edit { prefs ->
            val current = parseFavorites(prefs[KEY_FAVORITES] ?: "[]")
            if (current.size >= MAX_FAVORITES) return@edit

            val newFavorite = Favorite(
                id = UUID.randomUUID().toString(),
                name = name,
                lat = lat,
                lng = lng,
                radius = radius
            )
            val updated = current + newFavorite
            prefs[KEY_FAVORITES] = serializeFavorites(updated)
            added = true
        }
        return added
    }

    suspend fun removeFavorite(id: String) {
        context.favoritesStore.edit { prefs ->
            val current = parseFavorites(prefs[KEY_FAVORITES] ?: "[]")
            val updated = current.filter { it.id != id }
            prefs[KEY_FAVORITES] = serializeFavorites(updated)
        }
    }

    suspend fun updateFavorite(favorite: Favorite) {
        context.favoritesStore.edit { prefs ->
            val current = parseFavorites(prefs[KEY_FAVORITES] ?: "[]")
            val updated = current.map { if (it.id == favorite.id) favorite else it }
            prefs[KEY_FAVORITES] = serializeFavorites(updated)
        }
    }

    private fun parseFavorites(json: String): List<Favorite> {
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            Favorite(
                id = obj.getString(JSON_ID),
                name = obj.optString(JSON_NAME, ""),
                lat = obj.getDouble(JSON_LAT),
                lng = obj.getDouble(JSON_LNG),
                radius = obj.optDouble(JSON_RADIUS, 3.0).toFloat()
            )
        }
    }

    private fun serializeFavorites(favorites: List<Favorite>): String {
        val arr = JSONArray()
        favorites.forEach { f ->
            arr.put(JSONObject().apply {
                put(JSON_ID, f.id)
                put(JSON_NAME, f.name)
                put(JSON_LAT, f.lat)
                put(JSON_LNG, f.lng)
                put(JSON_RADIUS, f.radius)
            })
        }
        return arr.toString()
    }
}
