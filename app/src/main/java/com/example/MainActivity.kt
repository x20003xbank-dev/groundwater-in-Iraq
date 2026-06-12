package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GovernorateHydroInfo
import com.example.data.IraqHydrogeology
import com.example.network.GeminiClient
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.random.Random

// Represents a Message in our Chatbot
data class ChatMessage(
    val id: String,
    val text: String,
    val isUser: Boolean,
    val isSystemNotice: Boolean = false
)

enum class ObservatoryTab(val titleAr: String, val icon: ImageVector) {
    DASHBOARD("لوحة المؤشرات", Icons.Default.Home),
    MONITORING("الرصد والاستكشاف", Icons.Default.Place),
    AI_ANALYSIS("التحليل الذكي", Icons.Default.Star),
    CALCULATOR("حاسبة الآبار والري", Icons.Default.Build),
    ADVISOR("المستشار المائي", Icons.Default.Search)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    ObservatoryApp(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ObservatoryApp(modifier: Modifier = Modifier) {
    val coroutineScope = rememberCoroutineScope()
    val governorates = remember { IraqHydrogeology.governorates }
    
    // State management
    var selectedGov by remember { mutableStateOf(governorates.first { it.id == 1 }) } // Baghdad default
    var currentTab by remember { mutableStateOf(ObservatoryTab.DASHBOARD) }
    
    // Web-friendly Satellite Telemetry state with real-time fluctuator
    var sentinel1Moisture by remember { mutableFloatStateOf(selectedGov.surfaceSoilMoisture.toFloat()) }
    var smapGroundwater by remember { mutableFloatStateOf((selectedGov.averageDepthMin + selectedGov.averageDepthMax).toFloat() / 2f) }
    var graceAnomaly by remember { mutableFloatStateOf(selectedGov.gravityAnomalyMgall.toFloat()) }
    
    // Flashing status for connection indicator
    var pulseTrigger by remember { mutableStateOf(0) }
    
    // Sync telemetry to selected governorate changes
    LaunchedEffect(selectedGov) {
        sentinel1Moisture = selectedGov.surfaceSoilMoisture.toFloat()
        smapGroundwater = ((selectedGov.averageDepthMin + selectedGov.averageDepthMax).toFloat() / 2f)
        graceAnomaly = selectedGov.gravityAnomalyMgall.toFloat()
    }
    
    // Simulated satellite live telemetry updates
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            sentinel1Moisture = (sentinel1Moisture + Random.nextDouble(-0.15, 0.15).toFloat())
                .coerceIn(10f, 90f)
            smapGroundwater = (smapGroundwater + Random.nextDouble(-0.08, 0.08).toFloat())
                .coerceIn(selectedGov.averageDepthMin.toFloat() - 5f, selectedGov.averageDepthMax.toFloat() + 10f)
            graceAnomaly = (graceAnomaly + Random.nextDouble(-0.03, 0.03).toFloat())
                .coerceIn(-10f, 10f)
            pulseTrigger = (pulseTrigger + 1) % 2
        }
    }

    // App Layout
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A)) // Slate 900
    ) {
        // App Header Bar
        HeaderSection(pulseTrigger)

        // Custom Horizontal Governorates Selector
        GovernorateSelectorRow(
            governorates = governorates,
            selectedGov = selectedGov,
            onSelected = { selectedGov = it }
        )

        // Tab Selector Navigation (Top compact bar)
        TabNavigationBar(
            currentTab = currentTab,
            onTabSelected = { currentTab = it }
        )

        Divider(color = Color(0xFF334155), thickness = 1.dp) // Slate 700

        // Main Screen Area with Slide/Crossfade Transitions
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Crossfade(
                targetState = currentTab,
                animationSpec = tween(350),
                label = "TabTransition"
            ) { tab ->
                when (tab) {
                    ObservatoryTab.DASHBOARD -> {
                        DashboardScreen(
                            onSelectGovernorate = { gov ->
                                selectedGov = gov
                                currentTab = ObservatoryTab.MONITORING
                            }
                        )
                    }
                    ObservatoryTab.MONITORING -> {
                        MonitoringScreen(
                            selectedGov = selectedGov,
                            sentinel1Moisture = sentinel1Moisture,
                            smapGroundwater = smapGroundwater,
                            graceAnomaly = graceAnomaly,
                            onGovClicked = { selectedGov = it }
                        )
                    }
                    ObservatoryTab.AI_ANALYSIS -> {
                        AiAnalysisScreen(
                            selectedGov = selectedGov
                        )
                    }
                    ObservatoryTab.CALCULATOR -> {
                        WellCalculatorScreen(
                            selectedGov = selectedGov
                        )
                    }
                    ObservatoryTab.ADVISOR -> {
                        WaterAdvisorScreen(
                            selectedGov = selectedGov
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HeaderSection(pulseTrigger: Int) {
    val opacity by animateFloatAsState(
        targetValue = if (pulseTrigger == 0) 1f else 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blink"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1E293B)) // Slate 800
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "رَافِد",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0EA5E9), // Sky Blue-500
                    letterSpacing = 2.sp
                )
            )
            Text(
                text = "مرصد المياه الجوفية العراقية بالذكاء الاصطناعي",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFF94A3B8), // Slate 400
                    fontSize = 11.sp
                )
            )
        }

        // Live Satellite Indicator
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0F172A))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF22C55E).copy(alpha = opacity)) // Pulsing green
            )
            Text(
                text = "الأقمار الاصطناعية: نشط",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFF22C55E), // Green 500
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            )
        }
    }
}

@Composable
fun GovernorateSelectorRow(
    governorates: List<GovernorateHydroInfo>,
    selectedGov: GovernorateHydroInfo,
    onSelected: (GovernorateHydroInfo) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A))
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = "اختر المحافظة لاستشارة المخزون الجغرافي:",
            style = MaterialTheme.typography.bodySmall.copy(
                color = Color(0xFF64748B),
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
            textAlign = TextAlign.Right
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            items(governorates) { gov ->
                val isSelected = gov.id == selectedGov.id
                val chipBg = if (isSelected) Color(0xFF0D9488) else Color(0xFF1E293B) // Teal vs Slate
                val chipBorder = if (isSelected) Color(0xFF2DD4BF) else Color(0xFF475569)
                val textColor = if (isSelected) Color.White else Color(0xFF94A3B8)

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(chipBg)
                        .border(1.dp, chipBorder, RoundedCornerShape(16.dp))
                        .clickable { onSelected(gov) }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = "selected",
                            tint = Color.White,
                            modifier = Modifier
                                .size(14.dp)
                                .padding(end = 2.dp)
                        )
                    }
                    Text(
                        text = gov.nameAr,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = textColor
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun TabNavigationBar(
    currentTab: ObservatoryTab,
    onTabSelected: (ObservatoryTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF162035)) // Darker blue slate
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        ObservatoryTab.values().forEach { tab ->
            val isSelected = currentTab == tab
            val tintColor = if (isSelected) Color(0xFF38BDF8) else Color(0xFF64748B) // Sky 400 vs Slate
            
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onTabSelected(tab) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.titleAr,
                    tint = tintColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tab.titleAr,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = tintColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isSelected) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.dp)
                            .background(Color(0xFF38BDF8), RoundedCornerShape(1.dp))
                    )
                }
            }
        }
    }
}

@Composable
fun MonitoringScreen(
    selectedGov: GovernorateHydroInfo,
    sentinel1Moisture: Float,
    smapGroundwater: Float,
    graceAnomaly: Float,
    onGovClicked: (GovernorateHydroInfo) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Map Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF334155))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "محاكاة خريطة رادار الرصد الطبوغرافية لبلاد الرافدين",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8)
                        ),
                        textAlign = TextAlign.Right
                    )
                    Text(
                        text = "انقر على نقاط المدن أو الأنهار لتحديث الرصد الفوري",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B)),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    IraqInteractiveMap(
                        selectedGov = selectedGov,
                        onGovSelected = onGovClicked
                    )
                }
            }
        }

        // Live Satellite Feeds / Anomaly Gauges
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF162035)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF1E293B))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "بث مقاييس الأقمار الاصطناعية المباشر",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0EA5E9)
                            )
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "حالة الإرسال: ممتازة",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF22C55E), fontSize = 10.sp)
                            )
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "syncing",
                                tint = Color(0xFF22C55E),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    // Sentinel-1 gauge
                    SatelliteGaugeItem(
                        titleAr = "قمر Sentinel-1 الراداري (مؤشر رطوبة السطح المتغير)",
                        value = "${String.format("%.1f", sentinel1Moisture)}%",
                        metricName = "البصمة الرادارية للتربة الطينية والجزيرة",
                        progress = sentinel1Moisture / 100f,
                        color = Color(0xFF0D9488)
                    )

                    // SMAP gauge
                    val smapMax = selectedGov.averageDepthMax.toFloat() + 10f
                    val smapPercentage = (smapGroundwater / smapMax).coerceIn(0.1f, 0.95f)
                    SatelliteGaugeItem(
                        titleAr = "قمر NASA SMAP (مستوى تماسك المياه الجوفية الضحلة)",
                        value = "${String.format("%.1f", smapGroundwater)}m عمق",
                        metricName = "تقديرات ارتشاح التربة العلوية",
                        progress = smapPercentage,
                        color = Color(0xFF0EA5E9)
                    )

                    // GRACE-FO gauge
                    // Maps -10mgal to +10mgal into 0f to 1f
                    val graceProgress = ((graceAnomaly + 10f) / 20f).coerceIn(0f, 1f)
                    val signStr = if (graceAnomaly > 0) "+" else ""
                    val graceColor = if (graceAnomaly < -3.0f) Color(0xFFEF4444) else if (graceAnomaly < 0) Color(0xFFD97706) else Color(0xFF22C55E)
                    SatelliteGaugeItem(
                        titleAr = "مهمة GRACE-FO للجاذبية (شحن احتياطي المياه الجوفية المعلق)",
                        value = "$signStr${String.format("%.2f", graceAnomaly)} mGal",
                        metricName = "الانحراف الكتلي المائي السنوي للخزان الرئيسي",
                        progress = graceProgress,
                        color = graceColor
                    )
                }
            }
        }

        // Selected Governorate stats card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF334155))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "المؤشرات الهيدرولوجية لـ محيط ${selectedGov.nameAr}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2DD4BF)
                        )
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GovStatWidget(
                            modifier = Modifier.weight(1f),
                            title = "عمق المياه التقريبي",
                            value = "${selectedGov.averageDepthMin.toInt()}-${selectedGov.averageDepthMax.toInt()} م",
                            subtext = "بين مستوى مائي علوي وسفلي",
                            icon = Icons.Default.KeyboardArrowDown,
                            iconColor = Color(0xFF38BDF8)
                        )
                        GovStatWidget(
                            modifier = Modifier.weight(1f),
                            title = "الملوحة الإجمالية",
                            value = "${selectedGov.averageTds.toInt()} ppm",
                            subtext = getSalinityLabel(selectedGov.averageTds),
                            icon = Icons.Default.Warning,
                            iconColor = getSalinityColor(selectedGov.averageTds)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GovStatWidget(
                            modifier = Modifier.weight(1f),
                            title = "وتيرة التغذية السنوية",
                            value = selectedGov.rechargeRateAr,
                            subtext = "تجدد الطبقة المائية لـ ${selectedGov.nameAr}",
                            icon = Icons.Default.Refresh,
                            iconColor = Color(0xFF10B981)
                        )
                        GovStatWidget(
                            modifier = Modifier.weight(1f),
                            title = "السحب الآمن المسموح",
                            value = "${selectedGov.safeAnnualExtractionMcm} MCM",
                            subtext = "مليون متر مكعب سنوي كحد أقصى",
                            icon = Icons.Default.Warning,
                            iconColor = Color(0xFFF59E0B)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Brief description
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0F172A))
                            .padding(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "الخزان الجغرافي: ${selectedGov.aquiferNameAr}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF38BDF8)
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = selectedGov.descriptionAr,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color(0xFF94A3B8),
                                    lineHeight = 18.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SatelliteGaugeItem(
    titleAr: String,
    value: String,
    metricName: String,
    progress: Float,
    color: Color
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = titleAr,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            )
        }
        
        LinearProgressIndicator(
            progress = progress,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = color,
            trackColor = Color(0xFF1E293B)
        )

        Text(
            text = metricName,
            style = MaterialTheme.typography.bodySmall.copy(
                color = Color(0xFF64748B),
                fontSize = 10.sp
            )
        )
    }
}

@Composable
fun GovStatWidget(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtext: String,
    icon: ImageVector,
    iconColor: Color
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF162035)),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFF1E293B)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(14.dp)
                )
            }

            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            )

            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFF64748B),
                    fontSize = 9.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun getSalinityLabel(tds: Double): String {
    return when {
        tds < 500 -> "عذبة صالحة للشرب"
        tds < 1200 -> "صالح لمعظم الزراعات"
        tds < 2000 -> "ملوحة متزايدة (القمح والنخيل)"
        tds < 3500 -> "مالحة (ري محدود بالتنقيط)"
        else -> "شديد الملوحة (تحتاج RO)"
    }
}

fun getSalinityColor(tds: Double): Color {
    return when {
        tds < 500 -> Color(0xFF22C55E) // Green
        tds < 1200 -> Color(0xFF10B981) // Emerald
        tds < 2000 -> Color(0xFFF59E0B) // Amber
        tds < 3500 -> Color(0xFFD97706) // Orange
        else -> Color(0xFFEF4444) // Red
    }
}

@Composable
fun IraqInteractiveMap(
    selectedGov: GovernorateHydroInfo,
    onGovSelected: (GovernorateHydroInfo) -> Unit
) {
    val governorates = remember { IraqHydrogeology.governorates }
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    
    // Pulse animation for selected node
    val pulseSize by infiniteTransition.animateFloat(
        initialValue = 8.dp.value,
        targetValue = 28.dp.value,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mapPulse"
    )

    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mapPulseAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
            .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val width = size.width.toFloat()
                        val height = size.height.toFloat()

                        // Find closest governorate coordinates clicked
                        var closestGov: GovernorateHydroInfo? = null
                        var minDistance = 200f // Threshold pixel radius

                        governorates.forEach { gov ->
                            val (xPerc, yPerc) = getGovCoords(gov.id)
                            val targetX = xPerc * width
                            val targetY = yPerc * height
                            val dx = offset.x - targetX
                            val dy = offset.y - targetY
                            val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                            if (dist < minDistance) {
                                minDistance = dist
                                closestGov = gov
                            }
                        }

                        closestGov?.let { onGovSelected(it) }
                    }
                }
        ) {
            val width = size.width
            val height = size.height

            // 1. Draw stylized Iraqi geological plain backdrop
            val path = Path().apply {
                moveTo(width * 0.12f, height * 0.40f) // West border
                lineTo(width * 0.32f, height * 0.10f) // Northwest border
                lineTo(width * 0.58f, height * 0.12f) // Northeast peak
                lineTo(width * 0.72f, height * 0.28f) // Erbil/Suly mountains
                lineTo(width * 0.65f, height * 0.52f) // East hills
                lineTo(width * 0.72f, height * 0.74f) // Basra marsh interface
                lineTo(width * 0.68f, height * 0.88f) // Fao gulf tip
                lineTo(width * 0.45f, height * 0.86f) // Deep south border
                lineTo(width * 0.32f, height * 0.75f) // Muthanna badia border
                lineTo(width * 0.08f, height * 0.55f) // Deep Anbar corner
                close()
            }
            drawPath(
                path = path,
                color = Color(0xFF1E293B), // Soft slate background
                style = androidx.compose.ui.graphics.drawscope.Fill
            )
            drawPath(
                path = path,
                color = Color(0xFF475569).copy(alpha = 0.5f), // Outer border
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            // 2. Draw majestic Tigris River
            val tigrisPoints = listOf(
                Offset(width * 0.22f, height * 0.15f), // Nineveh start
                Offset(width * 0.33f, height * 0.24f),
                Offset(width * 0.42f, height * 0.38f), // Saladin
                Offset(width * 0.44f, height * 0.48f), // Baghdad
                Offset(width * 0.54f, height * 0.55f), // Wasit
                Offset(width * 0.64f, height * 0.62f), // Maysan
                Offset(width * 0.66f, height * 0.72f)  // Qurna junction
            )
            val tigrisPath = Path().apply {
                moveTo(tigrisPoints[0].x, tigrisPoints[0].y)
                for (i in 1 until tigrisPoints.size) {
                    lineTo(tigrisPoints[i].x, tigrisPoints[i].y)
                }
            }
            drawPath(
                path = tigrisPath,
                color = Color(0xFF0EA5E9).copy(alpha = 0.8f), // Glowing teal-blue
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // 3. Draw majestic Euphrates River
            val euphratesPoints = listOf(
                Offset(width * 0.12f, height * 0.42f), // Anbar entry
                Offset(width * 0.28f, height * 0.49f),
                Offset(width * 0.32f, height * 0.53f),
                Offset(width * 0.35f, height * 0.58f), // Karbala
                Offset(width * 0.41f, height * 0.56f), // Babil
                Offset(width * 0.45f, height * 0.62f), // Qadisiyah
                Offset(width * 0.39f, height * 0.74f), // Muthanna
                Offset(width * 0.54f, height * 0.70f), // Dhi Qar marshes
                Offset(width * 0.66f, height * 0.72f)  // Joining Tigris
            )
            val euphratesPath = Path().apply {
                moveTo(euphratesPoints[0].x, euphratesPoints[0].y)
                for (i in 1 until euphratesPoints.size) {
                    lineTo(euphratesPoints[i].x, euphratesPoints[i].y)
                }
            }
            drawPath(
                path = euphratesPath,
                color = Color(0xFF0284C7).copy(alpha = 0.7f), // Light blue
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Shatt al-Arab to Basra
            drawLine(
                color = Color(0xFF0EA5E9),
                start = Offset(width * 0.66f, height * 0.72f),
                end = Offset(width * 0.68f, height * 0.83f),
                strokeWidth = 4.dp.toPx()
            )

            // 4. Draw lakes (Tharthar, Habbaniyah, Razzaza)
            drawCircle(
                color = Color(0xFF0F172A), // Ground cutout
                radius = 12.dp.toPx(),
                center = Offset(width * 0.34f, height * 0.42f) // Tharthar
            )
            drawCircle(
                color = Color(0xFF1E3A8A).copy(alpha = 0.6f),
                radius = 11.dp.toPx(),
                center = Offset(width * 0.34f, height * 0.42f)
            )

            drawCircle(
                color = Color(0xFF1E3A8A).copy(alpha = 0.6f),
                radius = 7.dp.toPx(),
                center = Offset(width * 0.32f, height * 0.58f) // Razzaza
            )

            // 5. Draw governorates as clickable radar nodes
            governorates.forEach { gov ->
                val (xPerc, yPerc) = getGovCoords(gov.id)
                val targetX = xPerc * width
                val targetY = yPerc * height
                val isSelected = gov.id == selectedGov.id

                val nodeColor = if (isSelected) Color(0xFF2DD4BF) else {
                    getSalinityColor(gov.averageTds)
                }

                // If selected, draw the glowing radar ring
                if (isSelected) {
                    drawCircle(
                        color = nodeColor.copy(alpha = pulseAlpha),
                        radius = pulseSize.dp.toPx(),
                        center = Offset(targetX, targetY)
                    )
                }

                // Draw solid inner core node
                drawCircle(
                    color = Color.Black,
                    radius = 5.dp.toPx(),
                    center = Offset(targetX, targetY)
                )
                drawCircle(
                    color = nodeColor,
                    radius = 4.dp.toPx(),
                    center = Offset(targetX, targetY)
                )
            }
        }

        // Selected Governorate Overlay Label
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0F172A).copy(alpha = 0.9f))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(getSalinityColor(selectedGov.averageTds))
                )
                Text(
                    text = "${selectedGov.nameAr} - عمق: ${selectedGov.averageDepthMin.toInt()}m-${selectedGov.averageDepthMax.toInt()}m",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                )
            }
        }

        // North compass indicator
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(CircleShape)
                .background(Color(0xFF0F172A).copy(alpha = 0.8f))
                .size(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "N",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color(0xFF0EA5E9),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp
                )
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "north",
                tint = Color(0xFF0EA5E9),
                modifier = Modifier
                    .size(10.dp)
                    .graphicsLayer(rotationZ = 180f)
            )
        }
    }
}

// Maps Governorates in Iraq to Coordinate Percentaphies
fun getGovCoords(id: Int): Pair<Float, Float> {
    return when (id) {
        10 -> Pair(0.32f, 0.12f) // Dahuk (دهوك)
        3  -> Pair(0.44f, 0.15f) // Erbil (أربيل)
        9  -> Pair(0.58f, 0.21f) // Sulaymaniyah (السليمانية)
        8  -> Pair(0.22f, 0.22f) // Nineveh (نينوى)
        14 -> Pair(0.45f, 0.29f) // Kirkuk (كركوك)
        12 -> Pair(0.36f, 0.38f) // Saladin (صلاح الدين)
        13 -> Pair(0.51f, 0.42f) // Diyala (ديالى)
        2  -> Pair(0.18f, 0.48f) // Anbar (الأنبار)
        1  -> Pair(0.44f, 0.48f) // Baghdad (بغداد)
        16 -> Pair(0.55f, 0.54f) // Wasit (واسط)
        15 -> Pair(0.41f, 0.55f) // Babil (بابل)
        7  -> Pair(0.34f, 0.58f) // Karbala (كربلاء)
        17 -> Pair(0.46f, 0.62f) // Qadisiyah (القادسية)
        6  -> Pair(0.31f, 0.68f) // Najaf (النجف)
        18 -> Pair(0.64f, 0.64f) // Maysan (ميسان)
        11 -> Pair(0.54f, 0.70f) // Dhi Qar (ذي قار)
        5  -> Pair(0.38f, 0.78f) // Muthanna (المثنى)
        4  -> Pair(0.68f, 0.78f) // Basra (البصرة)
        else -> Pair(0.5f, 0.5f)
    }
}

@Composable
fun AiAnalysisScreen(
    selectedGov: GovernorateHydroInfo
) {
    val coroutineScope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var reportText by remember { mutableStateOf("") }
    var loadingStep by remember { mutableStateOf("") }

    val mockSteps = listOf(
        "جاري إطلاق طلب الاتصال الهيدرولوجي...",
        "جاري قراءة تباين النظرة الرادارية للأقمار الاصطناعية...",
        "جاري استخراج السجلات التاريخية لشبكات نينوى وبابل وبحيرات الفرات الجوفية...",
        "جاري معالجة البيانات الجيولوجية ومؤشر TDS عبر خبير الذكاء الاصطناعي...",
        "جاري صياغة التقرير الهيدرولوجي الميداني المعتمد..."
    )

    LaunchedEffect(selectedGov) {
        // Reset report on location change to demand new analysis
        reportText = ""
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF334155))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "AI",
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color(0xFF2D2318), CircleShape)
                            .padding(8.dp)
                    )

                    Text(
                        text = "تقارير هيدرولوجية ناتجة عن الذكاء الاصطناعي والأقمار الاصطناعية",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        ),
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "استخدم خبير الخوارزميات (Gemini 3.5 Flash) لتقييم مخزون ${selectedGov.nameAr} الجغرافي وتقدير النفوذية السطحية وتخمين ملائمة ري المحاصيل والآبار.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFF94A3B8),
                            lineHeight = 18.sp
                        ),
                        textAlign = TextAlign.Center
                    )

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                isLoading = true
                                var stepIdx = 0
                                // Show steps sequentially to give highly professional interactive feel
                                while (stepIdx < mockSteps.size) {
                                    loadingStep = mockSteps[stepIdx]
                                    delay(1000)
                                    stepIdx++
                                }
                                reportText = GeminiClient.analyzeGroundwater(selectedGov)
                                isLoading = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)), // Teal 700
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(imageVector = Icons.Default.Refresh, contentDescription = "produce", modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = if (isLoading) "جاري التحليل اللاسلكي..." else "إنشاء تحليل الموقع بالذكاء الاصطناعي",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        // Report Card displaying result or placeholder
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            ) {
                if (isLoading) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(color = Color(0xFF38BDF8))
                            Text(
                                text = loadingStep,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color(0xFF38BDF8),
                                    fontWeight = FontWeight.Bold
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else if (reportText.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFF0D9488)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "تقرير الهيدرولوجيا الذكي المعتمد لحقل: ${selectedGov.nameAr}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2DD4BF)
                                    )
                                )
                                Badge(
                                    containerColor = Color(0xFF0F766E),
                                    contentColor = Color.White
                                ) {
                                    Text("معتمد علمياً", modifier = Modifier.padding(2.dp))
                                }
                            }

                            Divider(color = Color(0xFF334155))

                            // Display report contents nicely formatted
                            Text(
                                text = reportText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color(0xFFE2E8F0),
                                    lineHeight = 24.sp
                                ),
                                textAlign = TextAlign.Right
                            )
                        }
                    }
                } else {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFF334155)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "اضغط على الزر أعلاه لإرسال قراءات الأقمار الاصطناعية لـ ${selectedGov.nameAr} إلى خبير الذكاء الاصطناعي وبدء كتابة التقرير.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF64748B)),
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WellCalculatorScreen(
    selectedGov: GovernorateHydroInfo
) {
    // Inputs initialized based on selected governorate constants
    var targetDepth by remember(selectedGov) { mutableFloatStateOf(((selectedGov.averageDepthMin + selectedGov.averageDepthMax) / 2).toFloat()) }
    var pipeDiameterInches by remember { mutableFloatStateOf(6f) }
    var useSolarSystem by remember { mutableStateOf(true) }
    var soilTectonicsRequirement by remember { mutableStateOf("clay") } // clay, sand, rock

    // Calculations
    val recommendedPumpHP = remember(targetDepth, pipeDiameterInches) {
        // Simple mechanical formula: Depth * (Diameter/2) * Constant
        val baseHPEstimate = (targetDepth * (pipeDiameterInches / 2f) * 0.12f).coerceIn(1.5f, 75f)
        Math.round(baseHPEstimate * 10) / 10f
    }

    val recommendedPumpType = if (targetDepth > 35) "مضخة غاطسة عميقة متعددة المراحل (Submersible)" else "مضخة طرد مركزي سطحية (Centrifugal)"

    // Costs calculations in Iraq Dinars (IQD)
    val drillingCostPerMeter = when (soilTectonicsRequirement) {
        "clay" -> 25000L
        "sand" -> 35000L
        else -> 55000L // rock / limestone
    }
    val aggregateDrillingCost = (targetDepth * drillingCostPerMeter).toLong()
    val aggregateCasingCost = (targetDepth * pipeDiameterInches * 7000L).toLong()
    val powerSourceSetupCost = if (useSolarSystem) 6500000L else 3200000L // Solar smart grid vs Diesel generator

    val cumulativeCostIqd = aggregateDrillingCost + aggregateCasingCost + powerSourceSetupCost
    val conversionRate = 1310L
    val cumulativeCostUsd = cumulativeCostIqd / conversionRate

    // Feasibility rating based on depth, salinity, energy system
    val feasibilityPair = remember(targetDepth, selectedGov.averageTds, useSolarSystem) {
        when {
            selectedGov.averageTds > 3000 -> Pair("جدوى حرجة (ملوحة شديدة)", Color(0xFFEF4444))
            targetDepth > 150 -> Pair("جدوى متوسطة (باهظة الكلفة)", Color(0xFFF59E0B))
            useSolarSystem -> Pair("جدوى ممتازة بيئية ومستدامة", Color(0xFF22C55E))
            else -> Pair("جدوى جيدة جداً لغايات الري", Color(0xFF10B981))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF334155))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        text = "محاكاة حاسبة آبار الرافدين والري الجغرافي",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8)
                        )
                    )

                    // Depth input
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "العمق المستهدف للحفر (متر):",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
                            )
                            Text(
                                text = "${targetDepth.toInt()} متر",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                            )
                        }
                        Slider(
                            value = targetDepth,
                            onValueChange = { targetDepth = it },
                            valueRange = 5f..300f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF38BDF8),
                                activeTrackColor = Color(0xFF38BDF8),
                                inactiveTrackColor = Color(0xFF334155)
                            )
                        )
                        Text(
                            text = "* المدى الجغرافي المتوسط في ${selectedGov.nameAr} هو: ${selectedGov.averageDepthMin.toInt()}-${selectedGov.averageDepthMax.toInt()} م.",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF0EA5E9), fontSize = 10.sp)
                        )
                    }

                    // Diameter selection
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "قطر أنبوب التغليف المقترح:",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
                            )
                            Text(
                                text = "${pipeDiameterInches.toInt()} بوصة (Inches)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                            )
                        }
                        Slider(
                            value = pipeDiameterInches,
                            onValueChange = { pipeDiameterInches = it },
                            valueRange = 4f..12f,
                            steps = 3, // Snap to 4, 6, 8, 10, 12 inches
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF0D9488),
                                activeTrackColor = Color(0xFF0D9488)
                            )
                        )
                    }

                    // Soil structure
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "تركيبة الطبقة الصخرية للتربة:",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            mapOf("clay" to "سهل طمي لحقي", "sand" to "رمل حصوي دبدبة", "rock" to "حجر جيري صلب").forEach { (key, value) ->
                                val selected = soilTectonicsRequirement == key
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) Color(0xFF1E3A8A) else Color(0xFF0F172A))
                                        .border(1.dp, if (selected) Color(0xFF3B82F6) else Color(0xFF334155), RoundedCornerShape(8.dp))
                                        .clickable { soilTectonicsRequirement = key }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = if (selected) Color.White else Color(0xFF94A3B8),
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 11.sp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Energy system choice
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0F172A))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "اعتماد منظومة طاقة شمسية ذكية للهيدروليك",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = Color.White)
                            )
                            Text(
                                text = "تخفيض تكلفة التشغيل ونسبة انبعاثات الكربون",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B), fontSize = 10.sp)
                            )
                        }
                        Switch(
                            checked = useSolarSystem,
                            onCheckedChange = { useSolarSystem = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF10B981),
                                checkedTrackColor = Color(0xFF065F46)
                            )
                        )
                    }
                }
            }
        }

        // Output Result card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF162035)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF1E293B))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "جدوى الحفر والتجهيز الميكانيكي",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                    )

                    // Feasibility Badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "مؤشر الجدوى الفنية لرأس المال:",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
                        )
                        Text(
                            text = feasibilityPair.first,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = feasibilityPair.second
                            )
                        )
                    }

                    Divider(color = Color(0xFF1E293B))

                    // Pump recommendation
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = recommendedPumpType,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = Color.White)
                            )
                            Text(
                                text = "قدرة الحصان المطلوبة: $recommendedPumpHP HP",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B), fontSize = 10.sp)
                            )
                        }
                        Badge(
                            containerColor = Color(0xFF1E3A8A),
                            contentColor = Color(0xFF93C5FD)
                        ) {
                            Text("المضخة الموصى بها", modifier = Modifier.padding(2.dp))
                        }
                    }

                    Divider(color = Color(0xFF1E293B))

                    // Cost breakdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "التكلفة التقريبية التقديرية الحالية:",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
                            )
                            Text(
                                text = "${String.format("%,d", cumulativeCostIqd)} دينار عراقي",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF2DD4BF)
                                )
                            )
                            Text(
                                text = "ما يعادل تقريباً: \$${String.format("%,d", cumulativeCostUsd)} دولار أمريكي",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8), fontSize = 11.sp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "info",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WaterAdvisorScreen(
    selectedGov: GovernorateHydroInfo
) {
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    // Chat states
    var textInput by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var isAILoading by remember { mutableStateOf(false) }

    // Starter welcome message
    LaunchedEffect(Unit) {
        if (messages.isEmpty()) {
            messages.add(
                ChatMessage(
                    id = "welcome",
                    text = """
                        مرحباً بك في بوابة المستشار المائي العراقي الذكي لبلاد الرافدين. 
                        أنا خبير هيدرولوجي مائي مبرمج ببيانات الهيئة الوطنية للمياه في العراق. 
                        
                        صاحب البئر في محافظة **${selectedGov.nameAr}**، يمكنك طرح أي سؤال مجهول حول:
                        - شروط الحصول على رخصة حفر قانونية.
                        - نوعية و ملوحة المياه الجوفية (${selectedGov.averageTds} ppm) لرى النخيل والكروم.
                        - أفضل عمق للحفر وأساليب تصفية الكبريت.
                        
                        يسعدني جداً توجيهك للممارسات المستدامة الصحيحة.
                    """.trimIndent(),
                    isUser = false
                )
            )
        }
    }

    // Recommended sample questions
    val sampleQuestions = listOf(
        "ما شروط رخص حفر بئر رسمي في العراق؟",
        "كيف نوائم ري بساتين النخيل لملوحة واضحة؟",
        "ما هي أهم ميزات خزان الدمام الحجري في الهضبة؟"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Chat panel
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1E293B))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Scrollable messages
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    reverseLayout = false
                ) {
                    items(messages) { msg ->
                        ChatBubble(msg)
                    }

                    if (isAILoading) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF0F172A))
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(color = Color(0xFF38BDF8), modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp)
                                        Text(
                                            text = "جاري تجميع الإجابة الهيدرولوجية...",
                                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Sample questions row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.background(Color(0xFF162035))
                ) {
                    items(sampleQuestions) { question ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0F172A))
                                .border(1.dp, Color(0xFF0D9488), RoundedCornerShape(12.dp))
                                .clickable(enabled = !isAILoading) {
                                    coroutineScope.launch {
                                        keyboardController?.hide()
                                        submitUserMessage(question, selectedGov, messages) { isAILoading = it }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = question,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color(0xFF2DD4BF),
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }
                }

                // Divider
                Divider(color = Color(0xFF334155))

                // Send layout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("اطرح سؤالك المائي هنا...", fontSize = 12.sp, color = Color(0xFF64748B)) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF0F172A),
                            unfocusedContainerColor = Color(0xFF0F172A),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp)),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (textInput.isNotBlank() && !isAILoading) {
                                coroutineScope.launch {
                                    val promptToSend = textInput
                                    textInput = ""
                                    keyboardController?.hide()
                                    submitUserMessage(promptToSend, selectedGov, messages) { isAILoading = it }
                                }
                            }
                        }),
                        singleLine = true
                    )

                    IconButton(
                        onClick = {
                            if (textInput.isNotBlank() && !isAILoading) {
                                coroutineScope.launch {
                                    val promptToSend = textInput
                                    textInput = ""
                                    keyboardController?.hide()
                                    submitUserMessage(promptToSend, selectedGov, messages) { isAILoading = it }
                                }
                            }
                        },
                        modifier = Modifier
                            .background(Color(0xFF0D9488), CircleShape)
                            .size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "send",
                            tint = Color.White,
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer(rotationZ = 180f)
                        )
                    }
                }
            }
        }
    }
}

private suspend fun submitUserMessage(
    prompt: String,
    selectedGov: GovernorateHydroInfo,
    messageList: MutableList<ChatMessage>,
    onLoadingStateChanged: (Boolean) -> Unit
) {
    messageList.add(
        ChatMessage(
            id = Random.nextInt().toString(),
            text = prompt,
            isUser = true
        )
    )
    onLoadingStateChanged(true)
    
    try {
        val response = GeminiClient.analyzeGroundwater(selectedGov, prompt)
        messageList.add(
            ChatMessage(
                id = Random.nextInt().toString(),
                text = response,
                isUser = false
            )
        )
    } catch (e: Exception) {
        messageList.add(
            ChatMessage(
                id = Random.nextInt().toString(),
                text = "عذراً، حدث عائق تقني أثناء توليد الجواب العلمي. يرجى الاتصال الماشي مرة أخرى.",
                isUser = false
            )
        )
    } finally {
        onLoadingStateChanged(false)
    }
}

@Composable
fun ChatBubble(msg: ChatMessage) {
    val alignment = if (msg.isUser) Alignment.End else Alignment.Start
    val bubbleColor = if (msg.isUser) Color(0xFF0F766E) else Color(0xFF0F172A) // Teal vs Dark Slate
    val borderStroke = if (msg.isUser) null else BorderStroke(1.dp, Color(0xFF334155))
    val textColor = Color.White

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = bubbleColor),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (msg.isUser) 16.dp else 2.dp,
                bottomEnd = if (msg.isUser) 2.dp else 16.dp
            ),
            border = borderStroke,
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // User / Advisor name header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (msg.isUser) "أنت (مستفسر)" else "الخبير الجيولوجي",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = if (msg.isUser) Color(0xFF2DD4BF) else Color(0xFF38BDF8),
                            fontSize = 10.sp
                        )
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = textColor,
                        lineHeight = 20.sp
                    ),
                    textAlign = TextAlign.Right
                )
            }
        }
    }
}

@Composable
fun DashboardScreen(
    onSelectGovernorate: (GovernorateHydroInfo) -> Unit
) {
    val governorates = remember { IraqHydrogeology.governorates }
    var searchQuery by remember { mutableStateOf("") }
    
    // Vitals calculations
    val averageDepth = remember(governorates) { 
        governorates.map { (it.averageDepthMin + it.averageDepthMax) / 2.0 }.average() 
    }
    val averageTds = remember(governorates) { 
        governorates.map { it.averageTds }.average() 
    }
    val totalSafeMcm = remember(governorates) { 
        governorates.map { it.safeAnnualExtractionMcm }.sum() 
    }
    val fossilCount = remember(governorates) { 
        governorates.count { it.isFossilWater } 
    }
    val renewableCount = governorates.size - fossilCount

    // Filtering
    val filteredGovs = remember(searchQuery, governorates) {
        if (searchQuery.isBlank()) {
            governorates
        } else {
            governorates.filter { 
                it.nameAr.contains(searchQuery) || 
                it.nameEn.lowercase().contains(searchQuery.lowercase()) 
            }
        }
    }

    // Top Sweet/Highly Productive List & Top Deep/Critical List
    val bestQualityGovs = remember(governorates) {
        governorates.sortedBy { it.averageTds }.take(3)
    }
    val criticalGovs = remember(governorates) {
        governorates.sortedByDescending { it.averageDepthMax }.take(3)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Dashboard Banner Header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF334155))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "لوحة المؤشرات الوطنية الشاملة لعراقنا الحبيب 🇮🇶",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2DD4BF) // Teal 400
                            ),
                            textAlign = TextAlign.Right
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color(0xFF2DD4BF),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "ترحب بكم المنصة الوطنية لرصد واستكشاف المياه الجوفية في السهل الرسوبي والهضاب وعموم العراق. نستعرض هنا مؤشرات هيدرولوجية مجمعة للرصد والتحليل المائي الإحصائي الفوري.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color(0xFFCBD5E1),
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        ),
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 2. Critical National Vitals
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "المؤشرات الحيوية على المستوى الوطني",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFCBD5E1)
                    ),
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                )

                // First row of cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Average Depth Card (National)
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF162035)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF1E293B))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "متوسط العمق الوطني",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8)),
                                textAlign = TextAlign.Right
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val dispDepth = ((averageDepth * 10).toInt() / 10.0)
                            Text(
                                text = "$dispDepth م",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF38BDF8)
                                ),
                                textAlign = TextAlign.Right
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "مستقر ضمن الطبقات المتوسطة",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B), fontSize = 10.sp),
                                textAlign = TextAlign.Right
                            )
                        }
                    }

                    // Average Salinity Card (National)
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF162035)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF1E293B))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "متوسط الملوحة الكلي",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8)),
                                textAlign = TextAlign.Right
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${averageTds.toInt()} ppm",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFB923C) // Orange 400
                                ),
                                textAlign = TextAlign.Right
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "مقبول للزراعة وصلاح البستنة",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B), fontSize = 10.sp),
                                textAlign = TextAlign.Right
                            )
                        }
                    }
                }

                // Second row of cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Safe Annual Extraction Card
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF162035)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF1E293B))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "مجموع الضخ الآمن",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8)),
                                textAlign = TextAlign.Right
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${totalSafeMcm.toInt()} مليون م³",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF4ADE80) // Green 400
                                ),
                                textAlign = TextAlign.Right
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "الحد السنوي الموصى به هيدرولوجياً",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B), fontSize = 10.sp),
                                textAlign = TextAlign.Right
                            )
                        }
                    }

                    // Sustainability Index
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF162035)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF1E293B))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "استدامة الخزانات العظمى",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8)),
                                textAlign = TextAlign.Right
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$renewableCount متجددة",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFF472B6) // Pink 400
                                ),
                                textAlign = TextAlign.Right
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "مقابل $fossilCount خزانات أحفورية مغلقة",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B), fontSize = 10.sp),
                                textAlign = TextAlign.Right
                            )
                        }
                    }
                }
            }
        }

        // 3. Highlight Panels
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Best Aquifers (Lowest TDS)
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF334155))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "الأعلى عذوبة (أدنى ملوحة)",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF4ADE80),
                                fontWeight = FontWeight.Bold
                            ),
                            textAlign = TextAlign.Right
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        bestQualityGovs.forEach { gov ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${gov.averageTds.toInt()} ppm",
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFCBD5E1), fontWeight = FontWeight.SemiBold),
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = gov.nameAr,
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                // Critical Deep Aquifers
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF334155))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "الأعمق احتياجاً للحفر ومكلف",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFFFB7185),
                                fontWeight = FontWeight.Bold
                            ),
                            textAlign = TextAlign.Right
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        criticalGovs.forEach { gov ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "تصل إلى ${gov.averageDepthMax.toInt()} م",
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFCBD5E1), fontWeight = FontWeight.SemiBold),
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = gov.nameAr,
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Interactive Search Bar
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "مؤشرات وأعماق المياه لكل فاد وجغرافية بالمحافظات",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    ),
                    textAlign = TextAlign.Right,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { 
                        Text(
                            text = "ابحث عن محافظة عراقية (مثال: نينوى، البصرة)...", 
                            color = Color(0xFF64748B),
                            fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Right
                        ) 
                    },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF162035),
                        unfocusedContainerColor = Color(0xFF162035),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)),
                    singleLine = true
                )
            }
        }

        // 5. Render Governorate cards
        if (filteredGovs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لا توجد نتائج مطابقة لبحثك في الخريطة الجوفية العراقية.",
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(filteredGovs) { gov ->
                GovernorateStatusDashboardCard(
                    gov = gov,
                    onExploreClick = { onSelectGovernorate(gov) }
                )
            }
        }
    }
}

@Composable
fun GovernorateStatusDashboardCard(
    gov: GovernorateHydroInfo,
    onExploreClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF162035)),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFF1E293B)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            // Title and badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Badge of water type
                val badgeColor = if (gov.isFossilWater) Color(0xFF7C2D12) else Color(0xFF064E3B) // Burnt orange vs green
                val badgeText = if (gov.isFossilWater) "أحفور غير متجدد" else "شحن متجدد"
                val badgeTextColor = if (gov.isFossilWater) Color(0xFFFFEDD5) else Color(0xFFD1FAE5)

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = badgeTextColor,
                            fontSize = 10.sp
                        )
                    )
                }

                // Governor name and aquifer name
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "محافظة ${gov.nameAr}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        ),
                        textAlign = TextAlign.Right
                    )
                    Text(
                        text = gov.aquiferNameAr,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFF38BDF8),
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Right
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Water Depth Progress/Indicator
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${gov.averageDepthMin.toInt()} - ${gov.averageDepthMax.toInt()} متر",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "نطاق عمق المياه التقريبي:",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF94A3B8))
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                
                // Visual slider metric
                val maxDepthInIraq = 260f 
                val ratioMin = (gov.averageDepthMin.toFloat() / maxDepthInIraq).coerceIn(0.02f, 0.98f)
                val ratioMax = (gov.averageDepthMax.toFloat() / maxDepthInIraq).coerceIn(ratioMin, 0.98f)
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF334155))
                ) {
                    // Highlight selected range
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratioMax)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF38BDF8))
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Salinity & Temperature & Safe Extraction Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Temp
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "الحرارة النمطية",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B), fontSize = 10.sp),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${gov.typicalTemp.toInt()}°C",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                }

                // Safe Extraction
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "الاستخلاص الآمن",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B), fontSize = 10.sp),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${gov.safeAnnualExtractionMcm.toInt()} مليون م³",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                }

                // Salinity
                val salinityColor = when {
                    gov.averageTds < 600 -> Color(0xFF4ADE80) // Green
                    gov.averageTds < 2000 -> Color(0xFFFB923C) // Orange
                    else -> Color(0xFFEF4444) // Red
                }
                val salinityLabel = when {
                    gov.averageTds < 600 -> "عذبة وممتازة"
                    gov.averageTds < 2000 -> "متوسطة الملوحة"
                    else -> "عالية الملوحة جداً"
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "الملوحة الإجمالية (TDS)",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF64748B), fontSize = 10.sp),
                        textAlign = TextAlign.Right
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = salinityLabel,
                            style = MaterialTheme.typography.bodySmall.copy(color = salinityColor, fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                            modifier = Modifier.padding(end = 4.dp),
                            textAlign = TextAlign.Right
                        )
                        Text(
                            text = "${gov.averageTds.toInt()} ppm",
                            style = MaterialTheme.typography.bodySmall.copy(color = salinityColor, fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Right
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Button: Explore
            Button(
                onClick = onExploreClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)), // Teal 700
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "استكشاف تفاصيل الأقمار الاصطناعية ومعلومات الحوض للمحافظة 📡",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }
    }
}
