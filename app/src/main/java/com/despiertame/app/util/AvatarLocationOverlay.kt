package com.despiertame.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

class AvatarLocationOverlay(
    context: Context,
    mapView: MapView,
    private val tintColor: Color
) : MyLocationNewOverlay(GpsMyLocationProvider(context), mapView) {

    private var ctx = context

    init {
        updateAvatar(path = null, nickname = null)
        enableMyLocation()
    }

    fun updateAvatar(path: String?, nickname: String?) {
        mPersonBitmap = AvatarDrawable.createMarkerBitmap(
            context = ctx,
            avatarPath = path,
            tintColor = tintColor,
            nickname = nickname
        )
    }

    fun centerOnLastFix(mapView: MapView) {
        lastFix?.let { loc ->
            mapView.controller.animateTo(
                org.osmdroid.util.GeoPoint(loc.latitude, loc.longitude),
                14.0, 1000L
            )
        }
    }
}