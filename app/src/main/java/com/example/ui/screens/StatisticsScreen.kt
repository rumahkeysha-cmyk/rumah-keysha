package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Transaction
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentRed
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.PrimaryPurple
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StatisticsScreen(
    transactions: List<Transaction>
) {
    var chartTypeTab by remember { mutableStateOf(0) } // 0: Batang, 1: Garis, 2: Pie (Sektor)
    val scrollState = rememberScrollState()

    // Calculate aggregated stats
    val totalIncome = transactions.filter { it.type == "PEMASUKAN" }.sumOf { it.amount }
    val totalExpense = transactions.filter { it.type == "PENGELUARAN" }.sumOf { it.amount }

    // Aggregate category slices for Pie Chart
    val expenseCategories = transactions.filter { it.type == "PENGELUARAN" }
        .groupBy { it.categoryName }
        .mapValues { entry -> entry.value.sumOf { it.amount } }
        .toList()
        .sortedByDescending { it.second }

    val pieColors = listOf(
        Color(0xFFFFB4AB), // Coral Red
        Color(0xFFD0BCFF), // Light Purple
        Color(0xFF82B1FF), // Bright Blue
        Color(0xFFFFD54F), // Amber
        Color(0xFF4DB6AC), // Teal
        Color(0xFFBA68C8)  // Lavender
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(scrollState)
            .testTag("statistics_screen_container"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Title
        Text(
            text = "Analisis Statistik",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Type Segmented Switcher
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            SegmentedButton(
                selected = chartTypeTab == 0,
                onClick = { chartTypeTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3)
            ) {
                Text("Batang")
            }
            SegmentedButton(
                selected = chartTypeTab == 1,
                onClick = { chartTypeTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3)
            ) {
                Text("Garis")
            }
            SegmentedButton(
                selected = chartTypeTab == 2,
                onClick = { chartTypeTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3)
            ) {
                Text("Lingkaran")
            }
        }

        // Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Total Income", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Rp ${String.format("%,.0f", totalIncome)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AccentGreen)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Total Expense", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Rp ${String.format("%,.0f", totalExpense)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AccentRed)
                }
            }
        }

        // MAIN GRAPH CANVAS CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = when (chartTypeTab) {
                        0 -> "Perbandingan Alur Keuangan (Batang)"
                        1 -> "Trend Pengeluaran Mingguan (Garis)"
                        else -> "Distribusi Kategori Pengeluaran (Pie Chart)"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (chartTypeTab) {
                        0 -> {
                            // --- BAR CHART ---
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val borderSpacing = 40.dp.toPx()
                                val chartWidth = size.width - borderSpacing * 2
                                val chartHeight = size.height - borderSpacing * 2
                                
                                // Draw axis grids
                                drawLine(Color.Gray.copy(alpha = 0.2f), Offset(borderSpacing, borderSpacing), Offset(borderSpacing + chartWidth, borderSpacing), strokeWidth = 2f)
                                drawLine(Color.Gray.copy(alpha = 0.2f), Offset(borderSpacing, borderSpacing + chartHeight / 2), Offset(borderSpacing + chartWidth, borderSpacing + chartHeight / 2), strokeWidth = 2f)
                                drawLine(Color.Gray.copy(alpha = 0.5f), Offset(borderSpacing, borderSpacing + chartHeight), Offset(borderSpacing + chartWidth, borderSpacing + chartHeight), strokeWidth = 3f)

                                // Mock periodic compare values (Income vs Expense)
                                val data = listOf(
                                    Pair(1.2f, 0.8f), // Jan
                                    Pair(1.5f, 1.1f), // Feb
                                    Pair(1.8f, 1.4f), // Mar
                                    Pair(1.6f, 1.3f), // Apr
                                    Pair(2.1f, 1.7f)  // May
                                )
                                val maxVal = 2.5f
                                val colWidth = chartWidth / (data.size * 2 + 1)

                                data.forEachIndexed { index, pair ->
                                    val incHeight = (pair.first / maxVal) * chartHeight
                                    val expHeight = (pair.second / maxVal) * chartHeight
                                    
                                    val xInc = borderSpacing + colWidth * (index * 2 + 1)
                                    val yInc = borderSpacing + chartHeight - incHeight
                                    
                                    val xExp = xInc + colWidth
                                    val yExp = borderSpacing + chartHeight - expHeight

                                    // Income Bar
                                    drawRoundRect(
                                        color = AccentGreen,
                                        topLeft = Offset(xInc, yInc),
                                        size = Size(colWidth - 6f, incHeight),
                                        cornerRadius = CornerRadius(8f, 8f)
                                    )

                                    // Expense Bar
                                    drawRoundRect(
                                        color = AccentRed,
                                        topLeft = Offset(xExp, yExp),
                                        size = Size(colWidth - 6f, expHeight),
                                        cornerRadius = CornerRadius(8f, 8f)
                                    )
                                }
                            }
                        }
                        1 -> {
                            // --- LINE CHART ---
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val borderSpacing = 30.dp.toPx()
                                val chartWidth = size.width - borderSpacing * 2
                                val chartHeight = size.height - borderSpacing * 2
                                
                                val points = listOf(0.4f, 0.6f, 0.9f, 0.5f, 0.75f, 0.3f, 0.5f)
                                val path = Path()
                                val stepX = chartWidth / (points.size - 1)

                                points.forEachIndexed { index, valPct ->
                                    val x = borderSpacing + index * stepX
                                    val y = borderSpacing + chartHeight - (valPct * chartHeight)
                                    if (index == 0) {
                                        path.moveTo(x, y)
                                    } else {
                                        path.lineTo(x, y)
                                    }
                                }

                                // Draw vertical grid lines
                                points.forEachIndexed { index, _ ->
                                    val x = borderSpacing + index * stepX
                                    drawLine(
                                        color = Color.Gray.copy(alpha = 0.15f),
                                        start = Offset(x, borderSpacing),
                                        end = Offset(x, borderSpacing + chartHeight),
                                        strokeWidth = 2f
                                    )
                                }

                                // Draw background glow under spline
                                val fillPath = Path().apply {
                                    addPath(path)
                                    lineTo(borderSpacing + chartWidth, borderSpacing + chartHeight)
                                    lineTo(borderSpacing, borderSpacing + chartHeight)
                                    close()
                                }

                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(PrimaryPurple.copy(alpha = 0.3f), Color.Transparent)
                                    )
                                )

                                // Draw main line
                                drawPath(
                                    path = path,
                                    color = PrimaryPurple,
                                    style = Stroke(width = 8f)
                                )

                                // Draw indicator dots
                                points.forEachIndexed { index, valPct ->
                                    val x = borderSpacing + index * stepX
                                    val y = borderSpacing + chartHeight - (valPct * chartHeight)
                                    drawCircle(
                                        color = Color.White,
                                        radius = 10f,
                                        center = Offset(x, y)
                                    )
                                    drawCircle(
                                        color = PrimaryPurple,
                                        radius = 6f,
                                        center = Offset(x, y)
                                    )
                                }
                            }
                        }
                        2 -> {
                            // --- PIE CHART (LINGKARAN) ---
                            if (expenseCategories.isEmpty()) {
                                Text(
                                    text = "Belum ada data pengeluaran untuk dianalisis.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val total = expenseCategories.sumOf { it.second }
                                    var startAngle = -90f
                                    val center = Offset(size.width / 2, size.height / 2)
                                    val radius = size.height * 0.42f

                                    expenseCategories.forEachIndexed { index, item ->
                                        val sweepAngle = ((item.second / total) * 360f).toFloat()
                                        val color = pieColors[index % pieColors.size]

                                        drawArc(
                                            color = color,
                                            startAngle = startAngle,
                                            sweepAngle = sweepAngle,
                                            useCenter = true,
                                            topLeft = Offset(center.x - radius, center.y - radius),
                                            size = Size(radius * 2, radius * 2)
                                        )
                                        startAngle += sweepAngle
                                    }

                                    // Draw center hollow circle for beautiful donut effect
                                    drawCircle(
                                        color = DarkSurface, // Same as card background
                                        radius = radius * 0.45f,
                                        center = center
                                    )
                                }
                            }
                        }
                    }
                }

                // Legend Section
                Spacer(modifier = Modifier.height(16.dp))
                if (chartTypeTab == 0) {
                    // Bar chart legend
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(12.dp).background(AccentGreen, shape = MaterialTheme.shapes.small))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pemasukan", style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(modifier = Modifier.width(24.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(12.dp).background(AccentRed, shape = MaterialTheme.shapes.small))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pengeluaran", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                } else if (chartTypeTab == 2 && expenseCategories.isNotEmpty()) {
                    // Pie chart categories legend list
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        expenseCategories.take(4).forEachIndexed { idx, pair ->
                            val color = pieColors[idx % pieColors.size]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(12.dp).background(color, shape = MaterialTheme.shapes.small))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(pair.first, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    text = "Rp ${String.format("%,.0f", pair.second)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                } else if (chartTypeTab == 1) {
                    // Line chart legend
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(12.dp).background(PrimaryPurple, shape = MaterialTheme.shapes.small))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Trend Belanja", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
