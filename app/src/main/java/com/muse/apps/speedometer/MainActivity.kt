package com.muse.apps.speedometer

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF121212),
                    surface = Color(0xFF1E1E1E),
                    primary = Color(0xFF00E676),
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SpeedometerScreen()
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun SpeedometerScreen() {
    val context = LocalContext.current
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasLocationPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    var currentSpeedMps by remember { mutableStateOf(0f) }
    var maxSpeedMps by remember { mutableStateOf(0f) }
    var distanceMeters by remember { mutableStateOf(0f) }
    var isMetric by remember { mutableStateOf(true) } // true = km/h, false = mph

    // Location updates listener
    DisposableEffect(hasLocationPermission) {
        if (!hasLocationPermission) return@DisposableEffect object : androidx.compose.runtime.DisposableEffectResult {
            override fun dispose() {}
        }

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        var lastLocation: Location? = null

        val locationListener = LocationListener { location ->
            val speed = if (location.hasSpeed()) location.speed else 0f
            currentSpeedMps = speed
            if (speed > maxSpeedMps) {
                maxSpeedMps = speed
            }
            lastLocation?.let { prev ->
                distanceMeters += prev.distanceTo(location)
            }
            lastLocation = location
        }

        try {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000L,
                1f,
                locationListener
            )
            // Get last known if available
            locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let { loc ->
                if (loc.hasSpeed()) currentSpeedMps = loc.speed
            }
        } catch (_: Exception) {}

        onDispose {
            locationManager.removeUpdates(locationListener)
        }
    }

    val speedFactor = if (isMetric) 3.6f else 2.23694f
    val speedUnit = if (isMetric) "km/h" else "mph"
    val distUnit = if (isMetric) "km" else "mi"
    val distValue = if (isMetric) distanceMeters / 1000f else distanceMeters / 1609.34f

    val currentSpeedNum = currentSpeedMps * speedFactor
    val maxSpeedNum = maxSpeedMps * speedFactor

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header / Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "GPS SPEEDOMETER",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(4.dp)
            ) {
                Button(
                    onClick = { isMetric = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMetric) MaterialTheme.colorScheme.primary else Color.Transparent,
                        contentColor = if (isMetric) Color.Black else Color.White
                    ),
                    modifier = Modifier.height(36.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Text("KM/H", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { isMetric = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!isMetric) MaterialTheme.colorScheme.primary else Color.Transparent,
                        contentColor = if (!isMetric) Color.Black else Color.White
                    ),
                    modifier = Modifier.height(36.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Text("MPH", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (!hasLocationPermission) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Location permission is required to track speed.",
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Button(onClick = {
                        permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }) {
                        Text("Grant Permission")
                    }
                }
            }
        } else {
            // Speedometer Gauge Dial
            Box(
                modifier = Modifier
                    .size(280.dp)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f - 20f

                    // Draw outer arc
                    drawArc(
                        color = Color.DarkGray,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 16f, cap = StrokeCap.Round)
                    )

                    // Draw speed progress arc (max scale 160 km/h or 100 mph)
                    val maxScale = if (isMetric) 160f else 100f
                    val sweep = (currentSpeedNum.coerceIn(0f, maxScale) / maxScale) * 270f
                    drawArc(
                        color = Color(0xFF00E676),
                        startAngle = 135f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 16f, cap = StrokeCap.Round)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "%.0f".format(currentSpeedNum),
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = speedUnit,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                }
            }

            // Stats Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("MAX SPEED", fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "%.1f".format(maxSpeedNum),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(speedUnit, fontSize = 12.sp, color = Color.Gray)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("DISTANCE", fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "%.2f".format(distValue),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(distUnit, fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
        }

        // Footer reset button
        Button(
            onClick = {
                maxSpeedMps = 0f
                distanceMeters = 0f
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("RESET TRIP", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
