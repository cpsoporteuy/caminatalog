package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.WalkRepository
import com.example.service.SavedWalkSummary
import com.example.service.SensorSource
import com.example.ui.CaminataUiState
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.components.MilestoneCheerBanner
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.MintLuminous
import com.example.ui.theme.SunriseAmber
import com.example.ui.theme.SunriseCoral
import com.example.ui.theme.SunriseGold
import com.example.util.WalkMotivator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WalkScreen(
    uiState: CaminataUiState,
    onStartWalk: () -> Unit,
    onStopWalk: () -> Unit,
    onOpenGoals: () -> Unit,
    onDismissCelebration: () -> Unit,
    onDismissSavedSummary: () -> Unit,
    onDismissError: () -> Unit,
    onGoToCharts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTracking = uiState.liveWalk.isTracking
    val currentSteps = if (isTracking) uiState.liveWalk.steps else 0
    val goalSteps = uiState.activeGoalSteps
    val rawProgress = if (goalSteps > 0) currentSteps.toFloat() / goalSteps.toFloat() else 0f
    val clampedProgress = rawProgress.coerceIn(0f, 1f)
    val percentInt = (rawProgress * 100f).toInt()
    val distanceMeters = WalkRepository.calculateDistanceMeters(currentSteps, uiState.settings.strideMeters)
    val calories = WalkRepository.calculateCalories(currentSteps, uiState.settings.userWeightKg)
    val cadence = if (isTracking && uiState.elapsedMillis >= 15_000L) {
        ((currentSteps * 60_000.0) / uiState.elapsedMillis).toInt()
    } else {
        0
    }

    val celebrationKey = uiState.liveWalk.celebration?.id
        ?: uiState.liveWalk.lastSavedWalk?.takeIf { it.goalAchieved }?.id

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isTracking) "Caminata en curso" else "Tu compañero de pasos",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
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
                                        contentDescription = "Racha de días",
                                        tint = SunriseCoral,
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
                        IconButton(
                            onClick = onOpenGoals,
                            modifier = Modifier.testTag("open_goals_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.cd_goal_settings),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                // Error alert banner if permission/sensor failed
                AnimatedVisibility(visible = uiState.liveWalk.errorMessage != null) {
                    uiState.liveWalk.errorMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onDismissError) {
                                    Text("OK")
                                }
                            }
                        }
                    }
                }

                // Hero Animated Progress Ring
                StepProgressRingCard(
                    steps = currentSteps,
                    goalSteps = goalSteps,
                    progress = clampedProgress,
                    percentInt = percentInt,
                    isTracking = isTracking,
                    sensorSource = uiState.liveWalk.sensorSource,
                    onEditGoal = onOpenGoals
                )

                // Motivational Coach Message
                val coachText = WalkMotivator.liveCoachMessage(
                    isTracking = isTracking,
                    steps = currentSteps,
                    goal = goalSteps
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (percentInt >= 100 && isTracking) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (percentInt >= 100 && isTracking) {
                                Icons.Rounded.EmojiEvents
                            } else {
                                Icons.AutoMirrored.Rounded.DirectionsWalk
                            },
                            contentDescription = null,
                            tint = if (percentInt >= 100 && isTracking) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(22.dp)
                        )
                        AnimatedContent(
                            targetState = coachText,
                            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                            label = "coach_message"
                        ) { text ->
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (percentInt >= 100 && isTracking) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                    }
                }

                // Big Start / Stop Walk Button
                Button(
                    onClick = { if (isTracking) onStopWalk() else onStartWalk() },
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTracking) SunriseCoral else ForestPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 4.dp,
                        pressedElevation = 1.dp
                    ),
                    contentPadding = PaddingValues(vertical = 18.dp, horizontal = 24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("walk_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isTracking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isTracking) {
                            stringResource(R.string.walk_stop)
                        } else {
                            stringResource(R.string.walk_start)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Background screen-off reassurance pill
                AnimatedVisibility(visible = isTracking) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.walk_active_screen_off),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Live Metrics Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        icon = Icons.Rounded.Schedule,
                        label = "Tiempo",
                        value = WalkMotivator.formatDurationClock(uiState.elapsedMillis),
                        subLabel = if (cadence > 0) "$cadence p/min" else "activo",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        icon = Icons.Rounded.Route,
                        label = "Distancia",
                        value = WalkMotivator.formatKm(distanceMeters),
                        subLabel = "km",
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        icon = Icons.Rounded.LocalFireDepartment,
                        label = "Calorías",
                        value = WalkMotivator.formatCalories(calories),
                        subLabel = "kcal",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Today's Daily Progress Card
                val dailyGoal = uiState.settings.dailyGoalSteps
                val todayTotal = uiState.todayTotalSteps
                val dailyProgress = if (dailyGoal > 0) (todayTotal.toFloat() / dailyGoal).coerceIn(0f, 1f) else 0f
                val dailyPercent = if (dailyGoal > 0) (todayTotal * 100) / dailyGoal else 0

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.walk_daily_progress),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "$dailyPercent%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (dailyPercent >= 100) EmeraldAccent else MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { dailyProgress },
                            color = if (dailyPercent >= 100) SunriseAmber else EmeraldAccent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${WalkMotivator.formatInt(todayTotal)} pasos hoy",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Meta: ${WalkMotivator.formatInt(dailyGoal)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Confetti burst overlay
        ConfettiBurstOverlay(
            triggerKey = celebrationKey,
            modifier = Modifier.fillMaxSize()
        )

        // Floating Milestone Banner
        MilestoneCheerBanner(
            celebration = uiState.liveWalk.celebration,
            onDismiss = onDismissCelebration,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
        )
    }

    // Completed Walk Summary Dialog
    uiState.liveWalk.lastSavedWalk?.let { summary ->
        SavedWalkDialog(
            summary = summary,
            onDismiss = onDismissSavedSummary,
            onViewCharts = {
                onDismissSavedSummary()
                onGoToCharts()
            }
        )
    }
}

@Composable
private fun StepProgressRingCard(
    steps: Int,
    goalSteps: Int,
    progress: Float,
    percentInt: Int,
    isTracking: Boolean,
    sensorSource: SensorSource,
    onEditGoal: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "ring_progress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val goalReached = percentInt >= 100
    val ringDescription = stringResource(R.string.cd_step_ring)

    Card(
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .widthIn(max = 264.dp)
                    .aspectRatio(1f)
                    .semantics { contentDescription = ringDescription }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 18.dp.toPx()
                    val diameter = size.minDimension - strokePx * 1.4f
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val arcSize = Size(diameter, diameter)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = diameter / 2f

                    // Subtle breathing halo while tracking
                    if (isTracking) {
                        drawCircle(
                            color = (if (goalReached) SunriseGold else EmeraldAccent).copy(alpha = pulseAlpha),
                            radius = radius + strokePx * 0.72f,
                            center = center
                        )
                    }

                    // Background track
                    drawArc(
                        color = trackColor,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Gradient Progress arc
                    if (animatedProgress > 0.002f) {
                        val arcBrush = Brush.sweepGradient(
                            colorStops = if (goalReached) {
                                arrayOf(
                                    0f to SunriseAmber,
                                    0.5f to SunriseGold,
                                    1f to EmeraldAccent
                                )
                            } else {
                                arrayOf(
                                    0f to ForestPrimary,
                                    0.55f to EmeraldAccent,
                                    1f to MintLuminous
                                )
                            },
                            center = center
                        )
                        drawArc(
                            brush = arcBrush,
                            startAngle = 135f,
                            sweepAngle = 270f * animatedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }

                    // Milestone tick dots at 25%, 50%, 75%, 100%
                    listOf(0.25f, 0.50f, 0.75f, 1.0f).forEach { fraction ->
                        val angleDeg = 135f + 270f * fraction
                        val angleRad = angleDeg * PI.toFloat() / 180f
                        val dotPos = Offset(
                            x = center.x + cos(angleRad) * radius,
                            y = center.y + sin(angleRad) * radius
                        )
                        val reached = progress >= fraction
                        drawCircle(
                            color = if (reached) SunriseGold else primaryColor.copy(alpha = 0.22f),
                            radius = if (reached) 5.5.dp.toPx() else 3.5.dp.toPx(),
                            center = dotPos
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (goalReached) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = if (goalReached) "¡$percentInt%!" else "$percentInt%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (goalReached) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = WalkMotivator.formatInt(steps),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("live_step_count")
                    )
                    Text(
                        text = stringResource(R.string.walk_goal_of, WalkMotivator.formatInt(goalSteps)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isTracking) {
                        EmeraldAccent.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    onClick = onEditGoal
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isTracking) Icons.Rounded.Sensors else Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = if (isTracking) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isTracking && sensorSource != SensorSource.NONE) {
                                sensorSource.labelEs
                            } else {
                                "Cambiar meta"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isTracking) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    subLabel: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = "$label · $subLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SavedWalkDialog(
    summary: SavedWalkSummary,
    onDismiss: () -> Unit,
    onViewCharts: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        color = if (summary.goalAchieved) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (summary.goalAchieved) {
                        Icons.Rounded.EmojiEvents
                    } else {
                        Icons.AutoMirrored.Rounded.DirectionsWalk
                    },
                    contentDescription = null,
                    tint = if (summary.goalAchieved) SunriseAmber else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
        },
        title = {
            Text(
                text = if (summary.goalAchieved) "¡Objetivo logrado!" else "Caminata guardada",
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (summary.goalAchieved) {
                        "¡Increíble trabajo! Cumpliste tu meta y quedó registrada en tu dispositivo."
                    } else {
                        "Buen esfuerzo, cada paso suma. Tu caminata ya está guardada localmente."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = WalkMotivator.formatInt(summary.steps),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text("pasos", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = WalkMotivator.formatKm(summary.distanceMeters),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text("km", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = WalkMotivator.formatDurationReadable(summary.durationMillis),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text("tiempo", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("saved_dialog_ok")
            ) {
                Text("Listo")
            }
        },
        dismissButton = {
            TextButton(onClick = onViewCharts) {
                Text("Ver gráficas")
            }
        }
    )
}
