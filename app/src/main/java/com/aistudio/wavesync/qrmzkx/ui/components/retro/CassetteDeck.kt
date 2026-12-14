package com.aistudio.wavesync.qrmzkx.ui.components.retro

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aistudio.wavesync.qrmzkx.model.DefaultRetroTracks
import com.aistudio.wavesync.qrmzkx.model.TrackItem
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CassetteDeck(
    track: TrackItem = DefaultRetroTracks.first(),
    isPlaying: Boolean = false,
    progress: Float = 0f,
    title: String? = null,
    artist: String? = null,
    artworkUrl: String? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    val displayTitle = title ?: track.title
    val displayArtist = artist ?: track.artist
    val displayArt = artworkUrl ?: track.artworkUrl

    val infiniteTransition = rememberInfiniteTransition(label = "cassette_reels")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reel_rotation"
    )
    val activeAngle = if (isPlaying) spinAngle else 18f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(194.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(RecessWell)
            .border(2.dp, AluminumBorder, RoundedCornerShape(12.dp))
            .padding(10.dp)
            .semantics {
                contentDescription = "Cassette tape deck playing $displayTitle by $displayArtist"
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF282522), Color(0xFF1A1816))
                    )
                )
                .border(1.dp, Color(0xFF47423C), RoundedCornerShape(8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(CreamDialFace)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (displayArt.isNotBlank()) {
                    AsyncImage(
                        model = displayArt,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .border(1.dp, EngravedDark.copy(alpha = 0.4f), RoundedCornerShape(3.dp))
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = errorMessage ?: track.tapeSide,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = VuNeedleRed
                        )
                        Text(
                            text = if (isLoading) "BUFFERING..." else "C-90 HI-BIAS",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = EngravedDark.copy(alpha = 0.75f)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(Color(track.accentHex))
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$displayTitle — $displayArtist",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = EngravedDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0B0A09))
                    .border(1.dp, Color(0xFF3A3530), RoundedCornerShape(6.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftCenter = Offset(size.width * 0.28f, size.height * 0.5f)
                    val rightCenter = Offset(size.width * 0.72f, size.height * 0.5f)

                    val p = progress.coerceIn(0f, 1f)
                    val leftTapeR = size.height * (0.43f - p * 0.14f)
                    val rightTapeR = size.height * (0.29f + p * 0.14f)
                    val hubR = size.height * 0.23f

                    drawCircle(color = Color(0xFF3B2416), radius = leftTapeR, center = leftCenter)
                    drawCircle(color = Color(0xFF3B2416), radius = rightTapeR, center = rightCenter)

                    drawRoundRect(
                        color = Color(0xFF171513),
                        topLeft = Offset(size.width * 0.41f, size.height * 0.26f),
                        size = Size(size.width * 0.18f, size.height * 0.48f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )

                    listOf(leftCenter to activeAngle, rightCenter to activeAngle * 1.12f).forEach { (center, angle) ->
                        rotate(degrees = angle, pivot = center) {
                            drawCircle(color = SilkscreenWhite, radius = hubR, center = center)
                            drawCircle(color = Color(0xFF121110), radius = hubR * 0.62f, center = center)
                            for (tooth in 0 until 6) {
                                val rad = (tooth * 60.0 * PI / 180.0).toFloat()
                                drawLine(
                                    color = SilkscreenWhite,
                                    start = Offset(center.x + hubR * 0.55f * cos(rad), center.y + hubR * 0.55f * sin(rad)),
                                    end = Offset(center.x + hubR * 0.88f * cos(rad), center.y + hubR * 0.88f * sin(rad)),
                                    strokeWidth = 4f
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("● CAPSTAN", fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = SilkscreenMuted)
                Text(
                    text = if (isPlaying) "TAPE RUNNING" else "HEAD ENGAGED",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    color = if (isPlaying) AmberPhosphor else SilkscreenMuted
                )
                Text("PINCH ●", fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = SilkscreenMuted)
            }
        }
    }
}
