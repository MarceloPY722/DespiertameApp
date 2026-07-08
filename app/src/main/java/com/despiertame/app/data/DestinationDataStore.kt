package com.despiertame.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "destination_prefs")

class DestinationDataStore(private val context: Context) {

    companion object {
        private val KEY_LAT = doublePreferencesKey("last_lat")
        private val KEY_LNG = doublePreferencesKey("last_lng")
        private val KEY_RADIUS = floatPreferencesKey("last_radius")
        private val KEY_ALARM_ACTIVE = booleanPreferencesKey("alarm_active")
        private val KEY_DEST_NAME = stringPreferencesKey("dest_name")
    }

    data class Destination(
        val lat: Double,
        val lng: Double,
        val radius: Float,
        val name: String = ""
    )

    val destinationFlow: Flow<Destination?> = context.dataStore.data.map { prefs ->
        val lat = prefs[KEY_LAT] ?: return@map null
        val lng = prefs[KEY_LNG] ?: return@map null
        val radius = prefs[KEY_RADIUS] ?: 3f
        val name = prefs[KEY_DEST_NAME] ?: ""
        Destination(lat, lng, radius, name)
    }

    val isAlarmActiveFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_ALARM_ACTIVE] ?: false
    }

    suspend fun saveDestination(destination: Destination) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAT] = destination.lat
            prefs[KEY_LNG] = destination.lng
            prefs[KEY_RADIUS] = destination.radius
            prefs[KEY_DEST_NAME] = destination.name
        }
    }

    suspend fun setAlarmActive(active: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ALARM_ACTIVE] = active
        }
    }

    suspend fun clearDestination() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_LAT)
            prefs.remove(KEY_LNG)
            prefs.remove(KEY_RADIUS)
            prefs.remove(KEY_DEST_NAME)
        }
    }
}
