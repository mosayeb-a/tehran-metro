package com.ma.tehro.feature.map.city

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import com.binayshaw7777.leaflekt.LeaflektCameraPosition
import com.binayshaw7777.leaflekt.LeaflektGeoJsonOverlay
import com.binayshaw7777.leaflekt.LeaflektLatLng
import com.binayshaw7777.leaflekt.LeaflektMapProperties
import com.binayshaw7777.leaflekt.LeaflektMapStyle
import com.binayshaw7777.leaflekt.LeaflektMapUiSettings
import com.binayshaw7777.leaflekt.compose.LeaflektMap
import com.binayshaw7777.leaflekt.compose.LeaflektMarker
import com.binayshaw7777.leaflekt.compose.rememberLeaflektCameraPositionState
import com.ma.tehro.shared.R

private const val TEHRAN_LAT = 35.6892
private const val TEHRAN_LON = 51.3890

@Composable
actual fun StationsMap(
    modifier: Modifier,
    viewState: MapUiState,
    isSelection: Boolean,
    onMarkerCenterChanged: ((Double, Double) -> Unit)?,
) {
    val cameraState = rememberLeaflektCameraPositionState {
        position = LeaflektCameraPosition(
            target = LeaflektLatLng(TEHRAN_LAT, TEHRAN_LON),
            zoom = 12.0,
        )
    }

    val properties = remember {
        LeaflektMapProperties(
            mapStyle = LeaflektMapStyle.OpenFreeMapLiberty,
            geoJsonOverlay = LeaflektGeoJsonOverlay.None,
        )
    }
    val uiSettings = remember { LeaflektMapUiSettings(zoomControlsEnabled = false) }

    val onCenterChanged by rememberUpdatedState(onMarkerCenterChanged)
    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    val tier by remember { derivedStateOf { StationMarkerIcons.tierForZoom(cameraState.position.zoom) } }

    LaunchedEffect(viewState.myLocationLat, viewState.myLocationLon) {
        val lat = viewState.myLocationLat ?: return@LaunchedEffect
        val lon = viewState.myLocationLon ?: return@LaunchedEffect
        cameraState.animateTo(LeaflektLatLng(lat, lon), zoom = 15.0, durationMillis = 1000)
    }

    fun reportCenter() {
        val t = cameraState.position.target
        onCenterChanged?.invoke(t.latitude, t.longitude)
    }

    Box(modifier = modifier.fillMaxSize()) {
        LeaflektMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            properties = properties,
            uiSettings = uiSettings,
            onReady = { controller -> LeaflektRtl.enable(controller) },
            onMapClick = { selectedIndex = null },
            onCameraMove = { reportCenter() },
            onCameraIdle = { reportCenter() },
        ) {
            viewState.stations.forEachIndexed { index, station ->
                key(index) {
                    val isSelected = selectedIndex == index
                    val icon = remember(station.lines, tier, isSelected) {
                        StationMarkerIcons.forLines(
                            station.lines,
                            if (isSelected) MarkerTier.PIN else tier,
                        )
                    }
                    LeaflektMarker(
                        position = LeaflektLatLng(station.lat, station.lon),
                        icon = icon,
                        id = "station-$index",
                        zIndex = if (isSelected) 1000 else 0,
                        onClick = {
                            selectedIndex = if (isSelected) null else index
                            true
                        },
                    )
                }
            }

            selectedIndex?.let { index ->
                viewState.stations.getOrNull(index)?.let { station ->
                    val bubble = remember(station) {
                        StationMarkerIcons.bubble(station.name.fa, station.lines)
                    }
                    LeaflektMarker(
                        position = LeaflektLatLng(station.lat, station.lon),
                        icon = bubble,
                        id = "station-bubble",
                        zIndex = 2000,
                        onClick = {
                            selectedIndex = null
                            true
                        },
                    )
                }
            }
        }

        if (isSelection) {
            var pinHeight by remember { mutableIntStateOf(0) }
            Image(
                painter = painterResource(R.drawable.map_marker_red),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.Center)
                    .onSizeChanged { pinHeight = it.height }
                    .offset { IntOffset(0, -pinHeight / 2) },
            )
        }
    }
}