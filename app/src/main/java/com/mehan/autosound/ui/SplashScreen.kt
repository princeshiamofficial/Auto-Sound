package com.mehan.autosound.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mehan.autosound.ui.theme.ClockAccent
import com.mehan.autosound.ui.theme.ClockPrimary
import com.mehan.autosound.ui.theme.ClockSecondary
import com.mehan.autosound.ui.theme.ClockText

@Composable
fun SplashScreen() {
    val scale = remember { Animatable(0.6f) }
    val alpha = remember { Animatable(0f) }
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 1200,
                easing = FastOutSlowInEasing
            )
        )
    }

    LaunchedEffect(Unit) {
        alpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 1000
            )
        )
    }

    LaunchedEffect(Unit) {
        rotation.animateTo(
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(ClockPrimary, ClockSecondary)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(160.dp)
                    .scale(scale.value)
                    .alpha(alpha.value)
            ) {
                // Background glow
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(ClockAccent.copy(alpha = 0.2f), MaterialTheme.shapes.extraLarge)
                        .scale(1.5f)
                )

                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    modifier = Modifier
                        .size(120.dp)
                        .rotate(rotation.value),
                    tint = ClockAccent
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Text(
                text = "CHRONOS",
                color = ClockText,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 12.sp,
                    fontSize = 36.sp
                ),
                modifier = Modifier
                    .alpha(alpha.value)
                    .scale(scale.value)
            )
            
            Text(
                text = "PRECISION IN EVERY SECOND",
                color = ClockAccent.copy(alpha = 0.6f),
                style = MaterialTheme.typography.labelLarge.copy(
                    letterSpacing = 2.sp
                ),
                modifier = Modifier
                    .padding(top = 12.dp)
                    .alpha(alpha.value)
            )
        }
    }
}
