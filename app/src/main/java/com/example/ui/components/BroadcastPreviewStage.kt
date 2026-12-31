package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CropAspect
import com.example.data.model.OverlayConfig
import com.example.data.model.OverlayPosition
import com.example.data.model.SourceType
import com.example.data.model.TickerPosition
import com.example.data.model.TimerMode
import com.example.data.model.VideoFilterPreset
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldConnected
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonMagenta
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun BroadcastPreviewStage(
    mediaUri: String?,
    sourceType: SourceType,
    thumbnailUrl: String?,
    overlay: OverlayConfig,
    cropAspect: CropAspect = CropAspect.RATIO_16_9,
    filterPreset: VideoFilterPreset = VideoFilterPreset.NONE,
    isPlaying: Boolean = true,
    isMuted: Boolean = false,
    isLive: Boolean = false,
    elapsedSeconds: Long = 0L,
    countdownRemainingSeconds: Long? = null,
    showFireworks: Boolean = false,
    showConfetti: Boolean = false,
    celebrationBanner: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val canExoPlay = !mediaUri.isNullOrBlank() &&
        (sourceType == SourceType.MP4 || sourceType == SourceType.M3U8 || sourceType == SourceType.LOCAL_VIDEO)

    var clockText by remember { mutableStateOf("") }
    LaunchedEffect(overlay.timerMode, overlay.timerEnabled) {
        val fmt = SimpleDateFormat("MMM dd • HH:mm:ss", Locale.US)
        while (true) {
            clockText = fmt.format(Date())
            delay(1000L)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF09070F))
            .border(1.dp, if (isLive) NeonCrimson.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(cropAspect.ratio.coerceIn(0.75f, 16f / 9f))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (canExoPlay) {
                ExoLoopPlayerSurface(
                    uriString = mediaUri!!,
                    isPlaying = isPlaying,
                    isMuted = isMuted,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = "Stream preview thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (sourceType.isYouTube) "Linked YouTube Preview" else "Preview Stage",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            } else {
                // Branded studio stage canvas background
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    ElectricViolet.copy(alpha = 0.28f),
                                    NeonCrimson.copy(alpha = 0.14f),
                                    Color(0xFF06040A)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.app_logo_247),
                        contentDescription = null,
                        modifier = Modifier
                            .size(88.dp)
                            .alpha(0.55f)
                    )
                }
            }

            // Color filter preset tint overlay
            val filterTint = when (filterPreset) {
                VideoFilterPreset.NONE -> Color.Transparent
                VideoFilterPreset.CINEMA -> Color(0x280E1B3A)
                VideoFilterPreset.VIVID -> Color(0x18FF2A4D)
                VideoFilterPreset.WARM -> Color(0x28FF9D2E)
                VideoFilterPreset.NOIR -> Color(0x66000000)
                VideoFilterPreset.COOL -> Color(0x2800B8FF)
            }
            if (filterTint != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(filterTint)
                )
            }

            // Fireworks / Confetti Celebration Canvas
            if (showFireworks || showConfetti) {
                CelebrationParticlesCanvas(
                    showFireworks = showFireworks,
                    showConfetti = showConfetti,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Celebration banner at 00:00
            if (!celebrationBanner.isNullOrBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp)
                        .border(2.dp, neonBrandBrush(), RoundedCornerShape(16.dp))
                ) {
                    Text(
                        text = celebrationBanner,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            }

            // Top Ticker if selected
            if (overlay.tickerEnabled && overlay.tickerPosition == TickerPosition.TOP) {
                TickerStrip(
                    text = overlay.tickerText,
                    textColor = Color(overlay.tickerColorHex),
                    bgColor = Color(overlay.tickerBgHex),
                    speed = overlay.tickerSpeed,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                )
            }

            // Logo Overlay
            val logoAlign = when (overlay.logoPosition) {
                OverlayPosition.TOP_LEFT -> Alignment.TopStart
                OverlayPosition.TOP_RIGHT -> Alignment.TopEnd
                OverlayPosition.BOTTOM -> Alignment.BottomCenter
            }
            val topPad = if (overlay.tickerEnabled && overlay.tickerPosition == TickerPosition.TOP) 34.dp else 10.dp
            val botPad = if (overlay.tickerEnabled && overlay.tickerPosition == TickerPosition.BOTTOM) 34.dp else 10.dp
            if (!overlay.logoUri.isNullOrBlank()) {
                AsyncImage(
                    model = overlay.logoUri,
                    contentDescription = "Overlay logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(logoAlign)
                        .padding(start = 10.dp, end = 10.dp, top = topPad, bottom = botPad)
                        .size(40.dp)
                        .alpha(overlay.logoOpacity)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else if (overlay.showAppLogoFallback) {
                Image(
                    painter = painterResource(R.drawable.app_logo_247),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(logoAlign)
                        .padding(start = 10.dp, end = 10.dp, top = topPad, bottom = botPad)
                        .size(34.dp)
                        .alpha(overlay.logoOpacity)
                        .clip(CircleShape)
                )
            }

            // LIVE Badge
            if (overlay.showLiveBadge) {
                Surface(
                    color = if (isLive) NeonCrimson else Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(
                            top = topPad,
                            end = if (overlay.logoPosition == OverlayPosition.TOP_RIGHT) 54.dp else 10.dp
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LivePulseDot(isLive = isLive, modifier = Modifier.size(6.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isLive) "LIVE" else "PREVIEW",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            // Timer Clock Overlay
            if (overlay.timerEnabled) {
                val timerText = when (overlay.timerMode) {
                    TimerMode.COUNTDOWN -> formatElapsed(countdownRemainingSeconds ?: 60L)
                    TimerMode.ELAPSED -> formatElapsed(elapsedSeconds)
                    TimerMode.CLOCK -> clockText
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(
                            top = if (overlay.logoPosition == OverlayPosition.TOP_LEFT) topPad + 44.dp else topPad,
                            start = 10.dp
                        )
                ) {
                    Text(
                        text = timerText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Stickers / Emojis strip
            if (overlay.stickers.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    overlay.stickers.take(4).forEach { sticker ->
                        Text(text = sticker, fontSize = 22.sp)
                    }
                }
            }

            // Lower-Third Banner
            if (overlay.lowerThirdEnabled) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, end = 10.dp, bottom = botPad + 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .border(1.dp, neonBrandBrush(), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = overlay.lowerThirdTitle,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = overlay.lowerThirdSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD5CCE8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Bottom Ticker
            if (overlay.tickerEnabled && overlay.tickerPosition == TickerPosition.BOTTOM) {
                TickerStrip(
                    text = overlay.tickerText,
                    textColor = Color(overlay.tickerColorHex),
                    bgColor = Color(overlay.tickerBgHex),
                    speed = overlay.tickerSpeed,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TickerStrip(
    text: String,
    textColor: Color,
    bgColor: Color,
    speed: Float,
    modifier: Modifier = Modifier
) {
    val velocityDp = (40f * speed.coerceIn(0.4f, 3.0f)).dp
    Box(
        modifier = modifier
            .height(26.dp)
            .background(bgColor)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = "${text.ifBlank { "LIVE 24/7" }}    •    ${text.ifBlank { "LIVE 24/7" }}",
            color = textColor,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .basicMarquee(
                    iterations = Int.MAX_VALUE,
                    velocity = velocityDp
                )
        )
    }
}

@Composable
private fun ExoLoopPlayerSurface(
    uriString: String,
    isPlaying: Boolean,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val player = remember(uriString) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            setMediaItem(MediaItem.fromUri(Uri.parse(uriString)))
            prepare()
            playWhenReady = isPlaying
            volume = if (isMuted) 0f else 1f
        }
    }

    LaunchedEffect(isPlaying) { player.playWhenReady = isPlaying }
    LaunchedEffect(isMuted) { player.volume = if (isMuted) 0f else 1f }

    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                this.player = player
            }
        },
        update = { it.player = player },
        modifier = modifier
    )
}

@Composable
fun CelebrationParticlesCanvas(
    showFireworks: Boolean,
    showConfetti: Boolean,
    modifier: Modifier = Modifier
) {
    var time by remember { mutableFloatStateOf(0f) }
    val confettiSeeds = remember {
        List(36) {
            Triple(
                Random.nextFloat(),
                Random.nextFloat(),
                listOf(NeonCrimson, ElectricViolet, NeonMagenta, AmberWarning, EmeraldConnected, Color.White)[it % 6]
            )
        }
    }
    LaunchedEffect(showFireworks, showConfetti) {
        while (true) {
            time = (time + 0.025f) % 100f
            delay(32L)
        }
    }
    Canvas(modifier = modifier) {
        if (showFireworks) {
            val centers = listOf(
                Offset(size.width * 0.25f, size.height * 0.32f),
                Offset(size.width * 0.72f, size.height * 0.28f),
                Offset(size.width * 0.50f, size.height * 0.44f)
            )
            val colors = listOf(NeonCrimson, AmberWarning, ElectricViolet)
            centers.forEachIndexed { idx, center ->
                val phase = (time + idx * 0.35f) % 1.0f
                val maxRadius = size.minDimension * 0.28f * phase
                val alpha = (1f - phase).coerceIn(0f, 1f)
                for (ray in 0 until 14) {
                    val angle = (ray / 14.0) * 2.0 * PI
                    val pt = Offset(
                        x = center.x + (cos(angle) * maxRadius).toFloat(),
                        y = center.y + (sin(angle) * maxRadius).toFloat()
                    )
                    drawCircle(
                        color = colors[idx].copy(alpha = alpha),
                        radius = 4.dp.toPx() * (1f - phase * 0.5f),
                        center = pt
                    )
                }
            }
        }
        if (showConfetti) {
            confettiSeeds.forEachIndexed { idx, (seedX, seedY, color) ->
                val y = ((seedY + time * (0.28f + (idx % 4) * 0.05f)) % 1.0f) * size.height
                val x = (seedX * size.width) + sin((time * 4f + idx).toDouble()).toFloat() * 14f
                drawCircle(
                    color = color.copy(alpha = 0.85f),
                    radius = (3 + idx % 3).dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }
    }
}
