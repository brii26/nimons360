package com.tit.nimonsapp.ui.analytics

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.fragment.findNavController
import com.tit.nimonsapp.model.LocationHistory
import com.tit.nimonsapp.ui.theme.nimonsTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

class AnalyticsFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View =
        ComposeView(requireContext()).apply {
            setContent {
                nimonsTheme {
                    analyticsScreen(onBack = { findNavController().popBackStack() })
                }
            }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun analyticsScreen(
    onBack: () -> Unit,
    viewModel: AnalyticsViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(Unit) { viewModel.loadAnalytics() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Analytics", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
            )
        },
        containerColor = Color(0xFFF2F2F2),
    ) { padding ->
        if (uiState.meta.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF4CAF50))
            }
            return@Scaffold
        }

        val summary = uiState.summary
        var showAllLocations by remember { mutableStateOf(false) }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { heroCard(summary?.thisMonthKm ?: 0.0) }
            item { statsRow(summary?.totalKm ?: 0.0, summary?.dailyAvgKm ?: 0.0, summary?.activeDays ?: 0) }
            item { dailyDistanceChart(summary?.dailyDistances ?: emptyList()) }
            item {
                recentLocationsSection(
                    locations = summary?.recentLocations ?: emptyList(),
                    showAll = showAllLocations,
                    onSeeAll = { showAllLocations = true },
                )
            }
            item {
                OutlinedButton(
                    onClick = { viewModel.exportCsv { context.startActivity(android.content.Intent.createChooser(it, "Export CSV")) } },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF4CAF50)),
                ) {
                    Icon(Icons.Default.Download, null, tint = Color(0xFF4CAF50), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export to CSV", color = Color(0xFF256B29), fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun heroCard(thisMonthKm: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1565C0)),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                "THIS MONTH",
                color = Color.White.copy(alpha = 1.0f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text("%.1f km".format(thisMonthKm), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)
            Text("You've walked %.1f km this month".format(thisMonthKm), color = Color.White.copy(alpha = 1.0f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun statsRow(
    totalKm: Double,
    dailyAvgKm: Double,
    activeDays: Int,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        statCard(
            "Total km",
            "%.1f".format(totalKm),
            Icons.Default.LocationOn,
            "Total distance: %.1f kilometers".format(totalKm),
            Modifier.weight(1f),
        )
        statCard(
            "Avg/day km",
            "%.1f".format(dailyAvgKm),
            Icons.Default.Speed,
            "Average kilometers per day: %.1f".format(dailyAvgKm),
            Modifier.weight(1f),
        )
        statCard(
            "Active days",
            activeDays.toString(),
            Icons.Default.DateRange,
            "Total active days: $activeDays",
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun statCard(
    label: String,
    value: String,
    icon: ImageVector,
    valueContentDescription: String? = null,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = Color(0xFF1565C0), modifier = Modifier.size(16.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier =
                    Modifier.semantics {
                        contentDescription = valueContentDescription ?: "$value $label"
                    },
                color = Color.Black,
            )
            Text(label, fontSize = 11.sp, color = Color.Black)
        }
    }
}

@Composable
private fun dailyDistanceChart(dailyDistances: List<Pair<Int, Double>>) {
    val maxKm = dailyDistances.maxOfOrNull { it.second }.takeIf { it != null && it > 0.0 } ?: 1.0
    val zone = ZoneId.systemDefault()
    val today = remember { LocalDate.now(zone).dayOfMonth }
    val lastDay = remember { YearMonth.now(zone).lengthOfMonth() }
    val monthLabel =
        remember {
            val ym = YearMonth.now(zone)
            ym.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault()) + " " + ym.year
        }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Daily Distance", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(monthLabel, color = Color(0xFF1565C0), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(12.dp))
            if (dailyDistances.any { it.second > 0.0 }) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(140.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    dailyDistances.forEach { (day, km) ->
                        val frac = (km / maxKm).coerceIn(0.0, 1.0).toFloat()
                        val barColor = Color(0xFF1565C0).copy(alpha = if (day == today) 1f else 0.4f)
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            if (frac > 0f) {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(frac)
                                            .background(barColor, RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)),
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    dailyDistances.forEach { (day, _) ->
                        Box(modifier = Modifier.weight(1f)) {
                            if (day == 1 || day % 5 == 0) {
                                Text(
                                    day.toString(),
                                    fontSize = 8.sp,
                                    color = Color.Gray,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Visible,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }
                        }
                    }
                }
            } else {
                Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                    Text("No distance data yet", color = Color.Black, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun recentLocationsSection(
    locations: List<LocationHistory>,
    showAll: Boolean,
    onSeeAll: () -> Unit,
) {
    val displayed = if (showAll) locations else locations.take(5)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Recent Locations", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        if (!showAll && locations.size > 5) {
            TextButton(
                onClick = onSeeAll,
                contentPadding =
                    androidx.compose.foundation.layout
                        .PaddingValues(horizontal = 4.dp),
            ) {
                Text("See All", color = Color(0xFF1565C0), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            if (locations.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                    Text("No location history yet", color = Color.Gray, fontSize = 13.sp)
                }
            } else {
                displayed.forEachIndexed { index, loc ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(8.dp).background(
                                if (index == 0) Color(0xFF4CAF50) else Color(0xFF1565C0),
                                CircleShape,
                            ),
                        )
                        Spacer(Modifier.width(12.dp))
                        val coordinateValue = "%.4f, %.4f".format(loc.latitude, loc.longitude)

                        val accessibilityLabel =
                            if (index == 0) {
                                "Most recent position at $coordinateValue"
                            } else {
                                "Historical position entry ${index + 1} at $coordinateValue"
                            }

                        Text(
                            text = coordinateValue,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .semantics { contentDescription = accessibilityLabel },
                            fontSize = 13.sp,
                            color = Color.Black,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            relativeTime(loc.recordedAt),
                            fontSize = 12.sp,
                            color = Color.Black,
                        )
                    }
                    if (index < displayed.lastIndex) {
                        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}

private fun relativeTime(epochMillis: Long): String {
    val diff = System.currentTimeMillis() - epochMillis
    val minutes = diff / 60_000
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "${minutes}m ago"
        else -> "${minutes / 60}h ${minutes % 60}m ago"
    }
}
