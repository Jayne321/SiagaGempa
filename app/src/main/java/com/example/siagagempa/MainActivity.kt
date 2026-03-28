package com.example.siagagempa

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContent {
                val viewModel: EarthquakeViewModel = viewModel()
                val theme by viewModel.appTheme.collectAsState()
                
                SiagaGempaTheme(appTheme = theme) {
                    MainScreen(viewModel)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("SiagaGempa", "Critical Initialization Error", e)
        }
    }
}

val SpaceDark = Color(0xFF020617)
val DeepNavy = Color(0xFF0F172A)
val NeonCyan = Color(0xFF22D3EE)
val NeonRed = Color(0xFFF43F5E)
val NeonYellow = Color(0xFFFACC15)
val GlassWhite = Color(0xFFFFFFFF).copy(alpha = 0.05f)
val GlassBorder = Color(0xFFFFFFFF).copy(alpha = 0.1f)

@Composable
fun SiagaGempaTheme(appTheme: AppTheme = AppTheme.SYSTEM, content: @Composable () -> Unit) {
    val darkTheme = when (appTheme) {
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
        AppTheme.BLACK_WHITE -> true
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = when {
        appTheme == AppTheme.BLACK_WHITE -> darkColorScheme(
            primary = Color.White,
            secondary = Color.Gray,
            background = Color.Black,
            surface = Color.Black,
            onPrimary = Color.Black,
            onBackground = Color.White,
            onSurface = Color.White
        )
        darkTheme -> darkColorScheme(
            primary = NeonCyan,
            background = SpaceDark,
            surface = DeepNavy,
            error = NeonRed
        )
        else -> lightColorScheme(
            primary = Color(0xFF00668B),
            background = Color.White,
            surface = Color(0xFFF0F0F0),
            error = Color(0xFFB00020)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: EarthquakeViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showMenu by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showTipsDialog by remember { mutableStateOf(false) }
    var showScaleDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    
    val uiState by viewModel.uiState.collectAsState()
    val trends by viewModel.seismicTrends.collectAsState()
    val depthImpacts by viewModel.depthImpacts.collectAsState()
    val isMonitorRunning by viewModel.isMonitorRunning.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(isMonitorRunning) {
        try {
            val intent = Intent(context, SeismicMonitorService::class.java)
            if (isMonitorRunning) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } else {
                context.stopService(intent)
            }
        } catch (e: Exception) {
            android.util.Log.e("SiagaGempa", "Service lifecycle error", e)
        }
    }

    if (showTipsDialog) SurvivalTipsDialog(onDismiss = { showTipsDialog = false })
    if (showScaleDialog) ScaleReferenceDialog(onDismiss = { showScaleDialog = false })
    if (showHelpDialog) EmergencyHelpDialog(onDismiss = { showHelpDialog = false })
    if (showSettingsDialog) {
        SettingsDialog(
            viewModel = viewModel,
            onDismiss = { showSettingsDialog = false }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("SIAGA GEMPA", fontWeight = FontWeight.Black, letterSpacing = 2.sp, color = if (MaterialTheme.colorScheme.primary == Color.White) Color.White else NeonCyan)
                        if (isMonitorRunning) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFF00E676) else Color(0xFF2E7D32))
                                    .border(1.dp, Color.White.copy(0.3f), CircleShape)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                actions = {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, null, tint = if (MaterialTheme.colorScheme.primary == Color.White) Color.White else NeonCyan)
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                        DropdownMenuItem(
                            text = { Text("Emergency Help", color = NeonRed) }, 
                            leadingIcon = { Icon(Icons.Default.Warning, null, tint = NeonRed) },
                            onClick = { 
                                showHelpDialog = true
                                showMenu = false 
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Settings", color = MaterialTheme.colorScheme.onSurface) }, 
                            leadingIcon = { Icon(Icons.Default.Settings, null, tint = NeonCyan) },
                            onClick = { 
                                showSettingsDialog = true
                                showMenu = false 
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Scale Reference", color = MaterialTheme.colorScheme.onSurface) }, 
                            leadingIcon = { Icon(Icons.Default.Book, null, tint = NeonYellow) },
                            onClick = { 
                                showScaleDialog = true
                                showMenu = false 
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Survival Tips", color = MaterialTheme.colorScheme.onSurface) }, 
                            leadingIcon = { Icon(Icons.Default.Info, null, tint = NeonCyan) },
                            onClick = { 
                                showTipsDialog = true
                                showMenu = false 
                            }
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
                val navItems = listOf(
                    Triple("RADAR", Icons.Default.Search, 0),
                    Triple("MAP", Icons.Default.Place, 1),
                    Triple("ANALYSIS", Icons.Default.List, 2)
                )
                navItems.forEach { (label, icon, index) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, null) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = NeonCyan, indicatorColor = GlassWhite)
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            when (selectedTab) {
                0 -> EarthquakeListScreen(uiState, viewModel)
                1 -> InteractiveMapScreen(uiState)
                2 -> AnalysisScreen(trends, depthImpacts)
            }
        }
    }
}

@Composable
fun InteractiveMapScreen(state: Resource<List<Gempa>>) {
    val cameraPositionState = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(LatLng(-2.5, 118.0), 4.5f) }
    var showPlates by remember { mutableStateOf(true) }
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val currentBorderColor = if (isLight) Color.Black.copy(alpha = 0.15f) else GlassBorder
    
    Box(Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(mapType = MapType.TERRAIN),
            uiSettings = MapUiSettings(zoomControlsEnabled = false)
        ) {
            if (showPlates) {
                Polyline(points = listOf(LatLng(-10.0, 95.0), LatLng(-11.0, 110.0), LatLng(-12.0, 125.0), LatLng(-9.0, 140.0)), color = NeonCyan.copy(alpha = 0.5f), width = 8f)
                Polyline(points = listOf(LatLng(5.0, 95.0), LatLng(-1.0, 100.0), LatLng(-7.0, 105.0), LatLng(-10.0, 115.0)), color = NeonYellow.copy(alpha = 0.5f), width = 8f)
            }
            if (state is Resource.Success) {
                state.data.forEach { gempa ->
                    val coords = gempa.Coordinates.split(",")
                    if (coords.size == 2) {
                        val pos = try { LatLng(coords[0].toDouble(), coords[1].toDouble()) } catch (e: Exception) { null }
                        if (pos != null) {
                            val mag = gempa.Magnitude.toDoubleOrNull() ?: 0.0
                            val depth = gempa.Kedalaman.replace(" km", "").toDoubleOrNull() ?: 0.0
                            
                            val dangerScore = (mag * 10) + (if (depth < 70) 30 else if (depth < 300) 15 else 5)
                            val color = when {
                                dangerScore > 90 -> NeonRed
                                dangerScore > 70 -> NeonYellow
                                else -> NeonCyan
                            }
                            
                            val markerHue = when {
                                dangerScore > 90 -> BitmapDescriptorFactory.HUE_RED
                                dangerScore > 70 -> BitmapDescriptorFactory.HUE_YELLOW
                                else -> BitmapDescriptorFactory.HUE_CYAN
                            }

                            Circle(
                                center = pos,
                                radius = (mag * 20000),
                                fillColor = color.copy(0.2f),
                                strokeColor = color,
                                strokeWidth = 2f
                            )
                            Marker(
                                state = MarkerState(pos), 
                                title = "${gempa.Wilayah} (Mag: $mag)",
                                icon = BitmapDescriptorFactory.defaultMarker(markerHue)
                            )
                        }
                    }
                }
            }
        }

        // Danger Level Indicator
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface.copy(0.85f))
                .border(1.dp, currentBorderColor, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Text("DANGER LEVEL", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            DangerLegendItem("CRITICAL", NeonRed, "Mag > 7.0 / Shallow")
            DangerLegendItem("WARNING", NeonYellow, "Mag 5.0 - 7.0")
            DangerLegendItem("MONITOR", NeonCyan, "Mag < 5.0 / Deep")
        }

        // Layers Control
        Column(modifier = Modifier.align(Alignment.TopStart).padding(16.dp).background(MaterialTheme.colorScheme.surface.copy(0.8f), RoundedCornerShape(8.dp)).border(1.dp, currentBorderColor, RoundedCornerShape(8.dp)).padding(8.dp)) {
            Text("LAYERS", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = showPlates, onCheckedChange = { showPlates = it }, colors = CheckboxDefaults.colors(checkedColor = NeonCyan))
                Text("Plates", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun DangerLegendItem(label: String, color: Color, desc: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, color = color, fontSize = 9.sp, fontWeight = FontWeight.Black)
            Text(desc, color = MaterialTheme.colorScheme.onSurface.copy(0.6f), fontSize = 8.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EarthquakeListScreen(state: Resource<List<Gempa>>, viewModel: EarthquakeViewModel) {
    val sortOrder by viewModel.sortOrder.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val isMonitorRunning by viewModel.isMonitorRunning.collectAsState()
    val datePickerState = rememberDatePickerState()
    var showDatePicker by remember { mutableStateOf(false) }
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val currentBorderColor = if (isLight) Color.Black.copy(alpha = 0.15f) else GlassBorder
    
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setSelectedDate(datePickerState.selectedDateMillis)
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.setSelectedDate(null)
                    showDatePicker = false
                }) { Text("CLEAR") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "RADAR FEED", 
                    color = if (MaterialTheme.colorScheme.primary == Color.White) Color.White else NeonCyan, 
                    fontWeight = FontWeight.Black, 
                    fontSize = 12.sp
                )
                if (isMonitorRunning) {
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(4.dp).clip(CircleShape).background(if (isLight) Color(0xFF2E7D32) else Color(0xFF00E676)))
                    Spacer(Modifier.width(4.dp))
                    Text("MONITORING ACTIVE", color = if (isLight) Color(0xFF2E7D32) else Color(0xFF00E676).copy(0.8f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
            IconButton(onClick = { showDatePicker = true }) {
                Icon(
                    Icons.Default.CalendarMonth, 
                    contentDescription = "Filter by date",
                    tint = if (selectedDate != null) NeonYellow else MaterialTheme.colorScheme.onBackground
                )
            }
        }
        
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(SortOrder.values()) { order ->
                FilterChip(
                    selected = sortOrder == order,
                    onClick = { viewModel.setSortOrder(order) },
                    label = { Text(order.displayName, fontSize = 10.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(0.2f),
                        selectedLabelColor = NeonCyan,
                        labelColor = MaterialTheme.colorScheme.onSurface.copy(0.6f)
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = currentBorderColor,
                        selectedBorderColor = NeonCyan
                    )
                )
            }
        }

        if (state is Resource.Success) {
            if (state.data.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No data available", color = MaterialTheme.colorScheme.onBackground.copy(0.4f))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(state.data) { gempa ->
                        val localTime = viewModel.formatToLocalTime(gempa.DateTime)
                        EarthquakeCard(gempa, localTime)
                    }
                }
            }
        } else if (state is Resource.Loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NeonCyan)
            }
        }
    }
}

@Composable
fun EarthquakeCard(gempa: Gempa, localTime: String) {
    val mag = gempa.Magnitude.toDoubleOrNull() ?: 0.0
    val depth = gempa.Kedalaman.replace(" km", "").toDoubleOrNull() ?: 0.0
    
    val dangerScore = (mag * 10) + (if (depth < 70) 30 else if (depth < 300) 15 else 5)
    val riskColor = when {
        dangerScore > 90 -> NeonRed
        dangerScore > 70 -> NeonYellow
        else -> NeonCyan
    }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val currentBorderColor = if (isLight) Color.Black.copy(alpha = 0.15f) else GlassBorder

    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(GlassWhite).border(1.dp, currentBorderColor, RoundedCornerShape(16.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).background(riskColor.copy(0.1f)).border(1.dp, riskColor.copy(0.5f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(gempa.Magnitude, color = riskColor, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    Text("MAG", color = riskColor.copy(0.7f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(gempa.Wilayah, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(gempa.Tanggal, color = MaterialTheme.colorScheme.onSurface.copy(0.6f), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Default.Schedule, null, tint = MaterialTheme.colorScheme.onSurface.copy(0.4f), modifier = Modifier.size(10.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(localTime, color = MaterialTheme.colorScheme.onSurface.copy(0.5f), fontSize = 10.sp)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(gempa.Kedalaman, color = NeonYellow, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("DEPTH", color = MaterialTheme.colorScheme.onSurface.copy(0.3f), fontSize = 8.sp)
            }
        }
    }
}

@Composable
fun AnalysisScreen(trends: List<SeismicPressure>, depthImpacts: List<DepthImpact>) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("GEOGRAPHICAL ANALYSIS", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("Academic study of crustal deformation & depth impact", color = MaterialTheme.colorScheme.onSurface.copy(0.5f), fontSize = 10.sp)
            Spacer(Modifier.height(24.dp))
        }
        item { DepthImpactScanner(depthImpacts); Spacer(Modifier.height(32.dp)) }
        item { Text("REGIONAL SEISMIC LOAD", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp); Spacer(Modifier.height(16.dp)) }
        items(trends) { trend -> PressureCard(trend) }
        item {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = { }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, NeonCyan.copy(0.3f)), shape = RoundedCornerShape(8.dp)) {
                Icon(Icons.Default.Share, null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("EXPORT DATA FOR GIS (.CSV)", color = NeonCyan, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun DepthImpactScanner(impacts: List<DepthImpact>) {
    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(GlassWhite).border(1.dp, GlassBorder, RoundedCornerShape(24.dp)).padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(100.dp)) {
                impacts.forEachIndexed { index, impact ->
                    CircularProgressIndicator(progress = impact.impactFactor, modifier = Modifier.size(100.dp - (index * 20).dp), color = Color(android.graphics.Color.parseColor(impact.color)), strokeWidth = 4.dp, trackColor = Color.White.copy(0.05f), strokeCap = StrokeCap.Round)
                }
            }
            Spacer(Modifier.width(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                impacts.forEach { impact ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(impact.color))))
                        Spacer(Modifier.width(8.dp))
                        Text("${impact.category}: ${(impact.impactFactor * 100).toInt()}%", color = MaterialTheme.colorScheme.onSurface, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun PressureCard(trend: SeismicPressure) {
    val color = when { trend.pressureLevel > 0.8 -> NeonRed; trend.pressureLevel > 0.5 -> NeonYellow; else -> NeonCyan }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(GlassWhite).border(1.dp, GlassBorder, RoundedCornerShape(16.dp)).padding(16.dp)) {
        Column {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(trend.region.uppercase(), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text(trend.trend.uppercase(), color = color, fontSize = 10.sp)
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(0.1f))) {
                Box(Modifier.fillMaxWidth(trend.pressureLevel.toFloat()).fillMaxHeight().clip(CircleShape).background(color))
            }
        }
    }
}

@Composable
fun EmergencyHelpDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val contacts = listOf(
        "BNPB (Emergency)" to "117",
        "BASARNAS (SAR)" to "115",
        "POLICE" to "110",
        "AMBULANCE" to "118",
        "FIRE DEPT" to "113"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("EMERGENCY CONTACTS", color = NeonRed, fontWeight = FontWeight.Black) },
        text = {
            Column {
                Text("Tap to call official Indonesian authorities.", color = MaterialTheme.colorScheme.onSurface.copy(0.6f), fontSize = 11.sp)
                Spacer(Modifier.height(16.dp))
                contacts.forEach { contact ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable {
                            try {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.second}"))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                android.util.Log.e("SiagaGempa", "Dialer Error", e)
                            }
                        },
                        colors = CardDefaults.cardColors(containerColor = GlassWhite)
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Phone, null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text(contact.first, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(contact.second, color = NeonCyan, fontSize = 14.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("CLOSE", color = MaterialTheme.colorScheme.onSurface) } },
        modifier = Modifier.border(1.dp, NeonRed.copy(0.3f), RoundedCornerShape(28.dp))
    )
}

@Composable
fun ScaleReferenceDialog(onDismiss: () -> Unit) {
    var selectedScale by remember { mutableStateOf("Richter") }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface,
        title = { Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("SEISMIC SCALES", color = NeonCyan, fontWeight = FontWeight.Black)
            IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, null, tint = MaterialTheme.colorScheme.onSurface.copy(0.5f)) }
        }},
        text = {
            Column {
                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(GlassWhite)) {
                    TabButton("Richter", selectedScale == "Richter") { selectedScale = "Richter" }
                    TabButton("Mercalli", selectedScale == "Mercalli") { selectedScale = "Mercalli" }
                }
                Spacer(Modifier.height(16.dp))
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    if (selectedScale == "Richter") item { RichterContent() } else item { MercalliContent() }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("STUDY COMPLETE", color = NeonCyan) } },
        modifier = Modifier.border(1.dp, GlassBorder, RoundedCornerShape(28.dp))
    )
}

@Composable
fun RowScope.TabButton(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(modifier = Modifier.weight(1f).clickable { onClick() }.background(if (isSelected) NeonCyan.copy(0.2f) else Color.Transparent).padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(text, color = if (isSelected) NeonCyan else MaterialTheme.colorScheme.onSurface.copy(0.6f), fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
fun RichterContent() {
    Column {
        RichterItem("2.0-2.9", "Minor", "Not felt, but recorded.")
        RichterItem("4.0-4.9", "Light", "Felt by most, slight damage.")
        RichterItem("6.0-6.9", "Strong", "Destructive in populated areas.")
        RichterItem("8.0+", "Great", "Total destruction of community.")
    }
}

@Composable
fun RichterItem(mag: String, cat: String, desc: String) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row { Text(mag, color = NeonYellow, fontWeight = FontWeight.Bold); Spacer(Modifier.width(8.dp)); Text(cat.uppercase(), color = MaterialTheme.colorScheme.onSurface, fontSize = 10.sp) }
        Text(desc, color = MaterialTheme.colorScheme.onSurface.copy(0.7f), fontSize = 11.sp)
    }
}

@Composable
fun MercalliContent() {
    Column {
        MercalliItem("I-II", "Weak", "Felt only by a few.")
        MercalliItem("V-VI", "Strong", "Felt by all; furniture moved.")
        MercalliItem("IX-X", "Violent", "General panic; structures destroyed.")
    }
}

@Composable
fun MercalliItem(mmi: String, intensity: String, desc: String) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row { Text(mmi, color = NeonRed, fontWeight = FontWeight.Bold); Spacer(Modifier.width(8.dp)); Text(intensity.uppercase(), color = MaterialTheme.colorScheme.onSurface, fontSize = 10.sp) }
        Text(desc, color = MaterialTheme.colorScheme.onSurface.copy(0.7f), fontSize = 11.sp)
    }
}

@Composable
fun SurvivalTipsDialog(onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface, title = { Text("PROTOCOL", color = NeonRed) },
        text = { Text("DROP, COVER, HOLD ON.", color = MaterialTheme.colorScheme.onSurface) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK", color = NeonCyan) } },
        modifier = Modifier.border(1.dp, GlassBorder, RoundedCornerShape(28.dp))
    )
}

@Composable
fun SettingsDialog(viewModel: EarthquakeViewModel, onDismiss: () -> Unit) {
    val isMonitorRunning by viewModel.isMonitorRunning.collectAsState()
    val currentTheme by viewModel.appTheme.collectAsState()

    AlertDialog(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface, title = { Text("SETTINGS", color = NeonCyan) },
        text = { 
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Monitoring Service", color = MaterialTheme.colorScheme.onSurface)
                    Switch(checked = isMonitorRunning, onCheckedChange = { viewModel.toggleMonitor(it) }, colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan))
                }
                
                Divider(color = GlassBorder)
                
                Text("Theme", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                
                AppTheme.entries.forEach { theme ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { viewModel.setTheme(theme) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = currentTheme == theme, onClick = { viewModel.setTheme(theme) })
                        Spacer(Modifier.width(8.dp))
                        Text(theme.displayName, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("CLOSE", color = NeonCyan) } },
        modifier = Modifier.border(1.dp, GlassBorder, RoundedCornerShape(28.dp))
    )
}
