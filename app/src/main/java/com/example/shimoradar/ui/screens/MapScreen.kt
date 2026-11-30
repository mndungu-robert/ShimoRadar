package com.example.shimoradar.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.shimoradar.R
import com.example.shimoradar.data.MockData
import com.example.shimoradar.data.ReportStatus
import com.example.shimoradar.ui.components.ReportCard
import com.example.shimoradar.ui.theme.Muted
import com.example.shimoradar.ui.theme.Navy
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.MapInitOptions
import com.mapbox.maps.MapView
import com.mapbox.maps.Style
import com.mapbox.maps.plugin.annotation.annotations
import com.mapbox.maps.plugin.annotation.generated.CircleAnnotationManager
import com.mapbox.maps.plugin.annotation.generated.CircleAnnotationOptions
import com.mapbox.maps.plugin.annotation.generated.OnCircleAnnotationClickListener
import com.mapbox.maps.plugin.annotation.generated.createCircleAnnotationManager

private val PinRed = Color(0xFFDC2626)
private val PinAmber = Color(0xFFF59E0B)
private val PinGreen = Color(0xFF10B981)

private val MarkerRed = 0xFFDC2626.toInt()
private val MarkerAmber = 0xFFF59E0B.toInt()
private val MarkerGreen = 0xFF10B981.toInt()

@Composable
fun MapScreen(
    onReportClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = context as LifecycleOwner
    val tokenConfigured = context.resources.getBoolean(R.bool.mapbox_token_configured)

    val reports = MockData.reports.filter { it.latitude != null && it.longitude != null }
    var selectedId by remember { mutableStateOf<Int?>(null) }
    val selected = reports.firstOrNull { it.id == selectedId }

    if (!tokenConfigured) {
        MapUnavailable(modifier = modifier)
        return
    }

    var circleManager by remember { mutableStateOf<CircleAnnotationManager?>(null) }
    val annotationReportIds = remember { mutableMapOf<String, Int>() }

    val mapView = remember {
        val start = reports.firstOrNull()
            ?.let { Point.fromLngLat(it.longitude!!, it.latitude!!) }
            ?: Point.fromLngLat(36.9600, -1.1500)
        MapView(
            context,
            MapInitOptions(
                context,
                cameraOptions = CameraOptions.Builder()
                    .center(start)
                    .zoom(14.0)
                    .pitch(0.0)
                    .bearing(0.0)
                    .build()
            )
        ).apply {
            mapboxMap.loadStyle(Style.MAPBOX_STREETS) {
                circleManager = annotations.createCircleAnnotationManager().also { manager ->
                    manager.addClickListener(OnCircleAnnotationClickListener { annotation ->
                        annotationReportIds[annotation.id]?.let { selectedId = it }
                        true
                    })
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            mapView.onStart()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            "Map",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Navy,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)
        )
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(PinRed, "Reported")
            Spacer(Modifier.width(14.dp))
            LegendDot(PinAmber, "Under repair")
            Spacer(Modifier.width(14.dp))
            LegendDot(PinGreen, "Repaired")
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 104.dp)
                .clip(RoundedCornerShape(28.dp))
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { mapView },
                update = {
                    val manager = circleManager ?: return@AndroidView
                    annotationReportIds.clear()
                    manager.deleteAll()
                    reports.forEach { report ->
                        val annotation = manager.create(
                            CircleAnnotationOptions()
                                .withPoint(Point.fromLngLat(report.longitude!!, report.latitude!!))
                                .withCircleColor(markerColor(report.status))
                                .withCircleRadius(12.0)
                                .withCircleStrokeColor(AndroidColor.WHITE)
                                .withCircleStrokeWidth(4.0)
                                .withDraggable(false)
                        )
                        annotationReportIds[annotation.id] = report.id
                    }
                }
            )
            selected?.let { report ->
                ReportCard(
                    report = report,
                    trailingText = report.severity,
                    onClick = { onReportClick(report.id) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun MapUnavailable(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        Text(
            "Map",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Navy,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Mapbox token is missing. Add MAPBOX_ACCESS_TOKEN=pk... to the .env file, then rebuild the app.",
                color = Muted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
    }
}

private fun markerColor(status: ReportStatus): Int = when (status) {
    ReportStatus.REPORTED -> MarkerRed
    ReportStatus.UNDER_REPAIR -> MarkerAmber
    ReportStatus.REPAIRED -> MarkerGreen
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
private fun MapScreenPreview() {
    com.example.shimoradar.ui.theme.ShimoradarTheme {
        MapScreen(onReportClick = {})
    }
}
