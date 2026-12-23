package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.CaminataUiState
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.MintLuminous
import com.example.ui.theme.SunriseAmber
import com.example.ui.theme.SunriseGold
import com.example.util.AchievementBadge
import com.example.util.DayStepPoint
import com.example.util.WalkMotivator

@Composable
fun ChartsScreen(
    uiState: CaminataUiState,
    onSelectChartDays: (Int) -> Unit,
    onStartWalking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val series = uiState.dailySeries
    val totalPeriodSteps = series.sumOf { it.steps }
    val totalPeriodSessions = series.sumOf { it.sessionsCount }
    val goalsMetDays = series.count { it.goalMet }
    val avgDailySteps = if (series.isNotEmpty()) totalPeriodSteps / series.size else 0
    var selectedDayIndex by remember(series.size) { mutableStateOf<Int?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Resultados y gráficas",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Sigue tu constancia y celebra logros",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (uiState.streakDays > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = SunriseAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${uiState.streakDays} d",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Period Selector Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(7 to "7 días", 14 to "14 días", 30 to "30 días").forEach { (days, label) ->
                    FilterChip(
                        selected = uiState.chartDays == days,
                        onClick = {
                            selectedDayIndex = null
                            onSelectChartDays(days)
                        },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("chart_days_$days")
                    )
                }
            }

            // KPI Summary 2x2
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiCard(
                        title = "Pasos totales",
                        value = WalkMotivator.formatInt(totalPeriodSteps),
                        subtitle = "últimos ${uiState.chartDays} días",
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        title = "Promedio diario",
                        value = WalkMotivator.formatInt(avgDailySteps),
                        subtitle = "meta ${WalkMotivator.formatInt(uiState.settings.dailyGoalSteps)}",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiCard(
                        title = "Caminatas",
                        value = totalPeriodSessions.toString(),
                        subtitle = "sesiones guardadas",
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        title = "Días con meta",
                        value = "$goalsMetDays / ${uiState.chartDays}",
                        subtitle = if (goalsMetDays > 0) "¡Excelente racha!" else "Empieza hoy",
                        highlight = goalsMetDays > 0,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (uiState.sessions.isEmpty()) {
                // Friendly Empty State with hero artwork
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_walk_hero_1797993365843),
                            contentDescription = stringResource(R.string.cd_hero_banner),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        )
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Tus gráficas cobrarán vida aquí",
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Inicia tu primera caminata y verás tus barras de progreso diario, tendencias y medallas de logro.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onStartWalking,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("charts_empty_start_button")
                            ) {
                                Text("Empezar a caminar")
                            }
                        }
                    }
                }
            } else {
                // Daily Bar Chart Card
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BarChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Pasos por día",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "Toca una barra",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = selectedDayIndex != null) {
                            val point = selectedDayIndex?.let { series.getOrNull(it) }
                            point?.let { p ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (p.goalMet) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = p.fullDateLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${p.sessionsCount} caminatas · ${WalkMotivator.formatKm(p.distanceMeters)} km",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        Text(
                                            text = "${WalkMotivator.formatInt(p.steps)} pasos",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        DailyStepsBarChart(
                            points = series,
                            goalSteps = uiState.settings.dailyGoalSteps,
                            selectedIndex = selectedDayIndex,
                            onSelectIndex = { idx ->
                                selectedDayIndex = if (selectedDayIndex == idx) null else idx
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                        )

                        // Legend
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LegendDot(color = SunriseAmber, label = "Meta cumplida")
                            LegendDot(color = EmeraldAccent, label = "En progreso")
                            LegendDot(color = MaterialTheme.colorScheme.outline, label = "Línea de meta")
                        }
                    }
                }

                // Trend Area Chart
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = EmeraldAccent
                            )
                            Text(
                                text = "Tendencia acumulada",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        CumulativeTrendChart(
                            points = series,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        )
                    }
                }
            }

            // Badges / Achievements Section
            Text(
                text = "Logros personales",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 4.dp)
            )

            val badgePairs = uiState.badges.chunked(2)
            badgePairs.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { badge ->
                        BadgeCard(
                            badge = badge,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatKpiCard(
    title: String,
    value: String,
    subtitle: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlight) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlight) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlight) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) {
                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DailyStepsBarChart(
    points: List<DayStepPoint>,
    goalSteps: Int,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val goalLineColor = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(points) {
                        detectTapGestures { tap ->
                            if (points.isNotEmpty()) {
                                val slotW = size.width / points.size.toFloat()
                                val idx = (tap.x / slotW).toInt().coerceIn(0, points.lastIndex)
                                onSelectIndex(idx)
                            }
                        }
                    }
            ) {
                if (points.isEmpty()) return@Canvas
                val maxVal = maxOf(goalSteps.toFloat(), points.maxOfOrNull { it.steps.toFloat() } ?: 1f, 100f) * 1.12f
                val chartH = size.height - 6.dp.toPx()
                val slotW = size.width / points.size.toFloat()
                val barW = (slotW * 0.56f).coerceIn(5.dp.toPx(), 26.dp.toPx())

                // Dashed goal line
                val goalY = chartH * (1f - (goalSteps / maxVal).coerceIn(0f, 1f))
                drawLine(
                    color = goalLineColor.copy(alpha = 0.7f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )

                points.forEachIndexed { i, point ->
                    val centerX = slotW * i + slotW / 2f
                    val left = centerX - barW / 2f
                    val isSelected = selectedIndex == i

                    // Background bar slot
                    drawRoundRect(
                        color = trackColor.copy(alpha = if (isSelected) 0.9f else 0.45f),
                        topLeft = Offset(left, 0f),
                        size = Size(barW, chartH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )

                    if (point.steps > 0) {
                        val barH = ((point.steps / maxVal) * chartH).coerceAtLeast(6.dp.toPx())
                        val top = chartH - barH
                        val brush = if (point.goalMet) {
                            Brush.verticalGradient(listOf(SunriseGold, SunriseAmber))
                        } else {
                            Brush.verticalGradient(listOf(MintLuminous, EmeraldAccent))
                        }
                        drawRoundRect(
                            brush = brush,
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }

                    if (isSelected) {
                        drawRoundRect(
                            color = ForestPrimary,
                            topLeft = Offset(left - 1.5.dp.toPx(), 0f),
                            size = Size(barW + 3.dp.toPx(), chartH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { point ->
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CumulativeTrendChart(
    points: List<DayStepPoint>,
    modifier: Modifier = Modifier
) {
    val lineColor = ForestPrimary
    val fillTop = EmeraldAccent.copy(alpha = 0.35f)
    val fillBottom = EmeraldAccent.copy(alpha = 0.02f)
    val gridColor = MaterialTheme.colorScheme.surfaceVariant

    val cumulative = remember(points) {
        var running = 0
        points.map {
            running += it.steps
            running
        }
    }
    val total = cumulative.lastOrNull() ?: 0

    Column(modifier = modifier) {
        Text(
            text = "Total acumulado: ${WalkMotivator.formatInt(total)} pasos",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (cumulative.size < 2) return@Canvas
            val maxVal = (cumulative.maxOrNull()?.toFloat() ?: 1f).coerceAtLeast(100f) * 1.1f
            val stepX = size.width / (cumulative.size - 1).toFloat()
            val h = size.height - 8.dp.toPx()

            // Horizontal subtle guide lines
            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                val y = h * frac
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val linePath = Path()
            val fillPath = Path()
            cumulative.forEachIndexed { i, value ->
                val x = i * stepX
                val y = h * (1f - value / maxVal)
                if (i == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    val prevX = (i - 1) * stepX
                    val prevY = h * (1f - cumulative[i - 1] / maxVal)
                    val cx = (prevX + x) / 2f
                    linePath.cubicTo(cx, prevY, cx, y, x, y)
                    fillPath.cubicTo(cx, prevY, cx, y, x, y)
                }
            }
            fillPath.lineTo(size.width, h)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(listOf(fillTop, fillBottom))
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Final dot highlight
            val lastY = h * (1f - cumulative.last() / maxVal)
            drawCircle(
                color = SunriseAmber,
                radius = 5.5.dp.toPx(),
                center = Offset(size.width, lastY)
            )
            drawCircle(
                color = lineColor,
                radius = 3.dp.toPx(),
                center = Offset(size.width, lastY)
            )
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BadgeCard(
    badge: AchievementBadge,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (badge.unlocked) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (badge.unlocked) 2.dp else 0.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = if (badge.unlocked) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        badge.unlocked && badge.id == "first_goal" -> Icons.Rounded.EmojiEvents
                        badge.unlocked -> Icons.Rounded.AutoAwesome
                        else -> Icons.Rounded.Lock
                    },
                    contentDescription = null,
                    tint = if (badge.unlocked) SunriseAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = badge.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (badge.unlocked) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(
                    text = if (badge.unlocked) "¡Logrado!" else badge.progressLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (badge.unlocked) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (badge.unlocked) FontWeight.Bold else FontWeight.Normal
                )
            }
            if (badge.unlocked) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Desbloqueado",
                    tint = EmeraldAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
