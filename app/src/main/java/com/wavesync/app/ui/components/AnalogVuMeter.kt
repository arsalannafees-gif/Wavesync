package com.wavesync.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wavesync.app.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StereoVuMeterBank(
    leftLevel: Float,
    rightLevel: Float,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(RecessWell, RoundedCornerShape(8.dp))
            .border(1.dp, AluminumBorder, RoundedCornerShape(8.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnalogVuMeter(
            channelLabel = "CH-L",
            level = leftLevel,
            modifier = Modifier.weight(1f)
        )
        AnalogVuMeter(
            channelLabel = "CH-R",
            level = rightLevel,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun AnalogVuMeter(
    channelLabel: String,
    level: Float,
    modifier: Modifier = Modifier
) {
    val dampedLevel by animateFloatAsState(
        targetValue = level.coerceIn(0f, 1.05f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "vu_needle"
    )
    val isPeaking = dampedLevel > 0.82f

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(CreamDialShadow, CreamDialFace, CreamDialShadow)
                )
            )
            .border(1.5.dp, Color(0xFF0A0908), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .semantics {
                contentDescription = "$channelLabel Analog VU Meter at ${(dampedLevel * 100).toInt()} percent"
            }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "VU  $channelLabel",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = EngravedDark
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "PEAK",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    color = if (isPeaking) VuNeedleRed else EngravedDark.copy(alpha = 0.45f)
                )
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(
                            if (isPeaking) PeakLedRed else Color(0xFF5A2520),
                            CircleShape
                        )
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            val pivot = Offset(size.width * 0.5f, size.height * 1.18f)
            val radius = size.height * 0.96f

            // Scale ticks (-20dB to +3dB)
            val tickCount = 14
            for (i in 0..tickCount) {
                val frac = i / tickCount.toFloat()
                val angleDeg = -132f + frac * 84f
                val angleRad = (angleDeg * PI / 180.0).toFloat()
                val isRedZone = frac >= 0.72f
                val tickColor = if (isRedZone) VuNeedleRed else EngravedDark
                val innerR = if (i % 2 == 0) radius * 0.80f else radius * 0.86f
                val outerR = radius * 0.94f

                drawLine(
                    color = tickColor,
                    start = Offset(
                        pivot.x + innerR * cos(angleRad),
                        pivot.y + innerR * sin(angleRad)
                    ),
                    end = Offset(
                        pivot.x + outerR * cos(angleRad),
                        pivot.y + outerR * sin(angleRad)
                    ),
                    strokeWidth = if (i % 2 == 0) 2.2f else 1.3f,
                    cap = StrokeCap.Round
                )
            }

            // Red overload arc
            drawArc(
                color = VuNeedleRed,
                startAngle = -72f,
                sweepAngle = 24f,
                useCenter = false,
                topLeft = Offset(pivot.x - radius * 0.76f, pivot.y - radius * 0.76f),
                size = androidx.compose.ui.geometry.Size(radius * 1.52f, radius * 1.52f),
                style = Stroke(width = 3.5f)
            )

            // Needle shadow & needle
            val needleAngleDeg = -132f + dampedLevel * 84f
            val needleRad = (needleAngleDeg * PI / 180.0).toFloat()
            val tip = Offset(
                pivot.x + radius * 0.92f * cos(needleRad),
                pivot.y + radius * 0.92f * sin(needleRad)
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.22f),
                start = pivot.copy(x = pivot.x + 2f),
                end = tip.copy(x = tip.x + 2f, y = tip.y + 2f),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = VuNeedleRed,
                start = pivot,
                end = tip,
                strokeWidth = 2.4f,
                cap = StrokeCap.Round
            )
        }
    }
}
