package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.service.MilestoneCelebration
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.MintLuminous
import com.example.ui.theme.SunriseAmber
import com.example.ui.theme.SunriseCoral
import com.example.ui.theme.SunriseGold
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val angleRad: Float,
    val speed: Float,
    val color: Color,
    val sizePx: Float,
    val spinSpeed: Float,
    val isCircle: Boolean
)

@Composable
fun ConfettiBurstOverlay(
    triggerKey: Long?,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    val particles = remember(triggerKey) {
        if (triggerKey == null) {
            emptyList()
        } else {
            val palette = listOf(
                EmeraldAccent,
                MintLuminous,
                SunriseGold,
                SunriseAmber,
                SunriseCoral,
                Color(0xFF38BDF8),
                Color(0xFFA7F3D0)
            )
            val rnd = Random(triggerKey)
            List(56) {
                val angle = (-PI.toFloat() * 0.92f) + rnd.nextFloat() * (PI.toFloat() * 0.84f)
                ConfettiParticle(
                    angleRad = angle,
                    speed = 0.55f + rnd.nextFloat() * 0.75f,
                    color = palette[rnd.nextInt(palette.size)],
                    sizePx = 10f + rnd.nextFloat() * 14f,
                    spinSpeed = (rnd.nextFloat() - 0.5f) * 540f,
                    isCircle = rnd.nextBoolean()
                )
            }
        }
    }

    LaunchedEffect(triggerKey) {
        if (triggerKey != null) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1900, easing = FastOutSlowInEasing)
            )
        }
    }

    if (triggerKey != null && progress.value > 0f && progress.value < 1f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val t = progress.value
            val origin = Offset(size.width / 2f, size.height * 0.34f)
            val maxRadius = size.minDimension * 0.58f
            val gravity = size.height * 0.36f
            val alpha = (1f - t * t).coerceIn(0f, 1f)

            particles.forEach { p ->
                val dist = maxRadius * p.speed * t
                val x = origin.x + cos(p.angleRad) * dist
                val y = origin.y + sin(p.angleRad) * dist + gravity * t * t
                val drawColor = p.color.copy(alpha = alpha)

                if (p.isCircle) {
                    drawCircle(
                        color = drawColor,
                        radius = p.sizePx * 0.5f,
                        center = Offset(x, y)
                    )
                } else {
                    rotate(degrees = p.spinSpeed * t, pivot = Offset(x, y)) {
                        drawRect(
                            color = drawColor,
                            topLeft = Offset(x - p.sizePx / 2f, y - p.sizePx * 0.3f),
                            size = Size(p.sizePx, p.sizePx * 0.6f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MilestoneCheerBanner(
    celebration: MilestoneCelebration?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(celebration?.id) {
        if (celebration != null) {
            delay(5500L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = celebration != null,
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
        ) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        celebration?.let { item ->
            val isGoal = item.milestonePercent >= 100
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isGoal) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("milestone_banner")
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isGoal) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isGoal) Icons.Rounded.EmojiEvents else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (isGoal) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isGoal) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = item.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isGoal) {
                                MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            }
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dismiss_milestone_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar aviso",
                            tint = if (isGoal) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}
