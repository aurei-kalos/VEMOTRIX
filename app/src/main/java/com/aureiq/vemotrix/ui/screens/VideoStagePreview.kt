package com.aureiq.vemotrix.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.aureiq.vemotrix.engine.*
import com.aureiq.vemotrix.registry.ProceduralAssetRegistry
import com.aureiq.vemotrix.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(UnstableApi::class)
@Composable
fun VideoStagePreview(
    project: VmxProject,
    playbackMs: Long,
    isPlaying: Boolean,
    isMuted: Boolean,
    showSafeZone: Boolean,
    xrayMode: Boolean,
    isDoodleDrawActive: Boolean,
    activeDoodleColorHex: Long,
    activeDoodleBrush: String,
    activeDoodleWidth: Float,
    beatPulseIntensity: Float,
    onAddDoodleStroke: (List<VmxDoodlePoint>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeClip = project.mainTrackClips.firstOrNull { playbackMs in it.startMs..it.endMs }
        ?: project.mainTrackClips.firstOrNull()

    val isImageUri = remember(activeClip?.mediaUri) {
        val raw = activeClip?.mediaUri.orEmpty()
        if (raw.isBlank()) false
        else {
            val mime = runCatching { context.contentResolver.getType(Uri.parse(raw)) }.getOrNull().orEmpty()
            mime.startsWith("image/") || raw.endsWith(".jpg", true) || raw.endsWith(".png", true) || raw.endsWith(".webp", true)
        }
    }

    val loadedPhotoBitmap: Bitmap? = remember(activeClip?.mediaUri, isImageUri) {
        if (isImageUri && !activeClip?.mediaUri.isNullOrBlank()) {
            loadScaledBitmap(context, Uri.parse(activeClip!!.mediaUri))
        } else null
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    LaunchedEffect(activeClip?.mediaUri, isImageUri) {
        val raw = activeClip?.mediaUri.orEmpty()
        if (raw.isNotBlank() && !isImageUri) {
            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(raw)))
            exoPlayer.prepare()
        } else {
            exoPlayer.stop()
        }
    }

    LaunchedEffect(isPlaying, isMuted, activeClip?.playbackSpeed) {
        exoPlayer.volume = if (isMuted) 0f else (activeClip?.volume ?: 1f)
        exoPlayer.setPlaybackSpeed(activeClip?.playbackSpeed ?: 1f)
        if (isPlaying && !isImageUri && !activeClip?.mediaUri.isNullOrBlank()) {
            if (!exoPlayer.isPlaying) exoPlayer.play()
        } else {
            if (exoPlayer.isPlaying) exoPlayer.pause()
        }
    }

    LaunchedEffect(playbackMs, isPlaying) {
        if (!isPlaying && !isImageUri && !activeClip?.mediaUri.isNullOrBlank() && activeClip != null) {
            val localPos = (playbackMs - activeClip.startMs).coerceAtLeast(0L)
            exoPlayer.seekTo(localPos)
        }
    }

    val transform = remember(activeClip, playbackMs, beatPulseIntensity) {
        if (activeClip != null) {
            BeatDnaSyncEngine.evaluateClipTransform(activeClip, playbackMs, beatPulseIntensity)
        } else {
            EvaluatedTransform()
        }
    }

    val colorFilter = remember(activeClip?.colorAdjust, activeClip?.filterStack) {
        val adj = activeClip?.colorAdjust ?: VmxColorAdjust()
        val matrix = ColorMatrix()
        matrix.setToSaturation(adj.saturation)
        val c = adj.contrast
        val b = adj.brightness * 255f
        val rWarm = if (adj.warmth > 0f) adj.warmth * 45f else 0f
        val bCool = if (adj.warmth < 0f) -adj.warmth * 45f else 0f
        val adjustMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, b + rWarm,
                0f, c, 0f, 0f, b,
                0f, 0f, c, 0f, b + bCool,
                0f, 0f, 0f, 1f, 0f
            )
        )
        matrix.timesAssign(adjustMatrix)
        ColorFilter.colorMatrix(matrix)
    }

    var currentStroke by remember { mutableStateOf<List<VmxDoodlePoint>>(emptyList()) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(255.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(BackgroundPitch)
            .border(
                width = (1.5f + beatPulseIntensity * 3f).dp,
                color = if (isMuted) AccentNeonMagenta else PrimaryElectricViolet.copy(alpha = 0.75f),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        // 1. Base Media Layer (Video, Photo, or Procedural Stock Backdrop)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = transform.offsetX
                    translationY = transform.offsetY
                    scaleX = transform.scaleX
                    scaleY = transform.scaleY
                    rotationX = transform.rotationX
                    rotationY = transform.rotationY
                    rotationZ = transform.rotationZ
                    alpha = transform.alpha
                    cameraDistance = 14f * density
                }
        ) {
            if (activeClip != null && activeClip.mediaUri.isNotBlank()) {
                if (isImageUri && loadedPhotoBitmap != null) {
                    Image(
                        bitmap = loadedPhotoBitmap.asImageBitmap(),
                        contentDescription = "Photo Clip",
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                val stock = ProceduralAssetRegistry.stockBackdrops.find { it.id == activeClip?.stockBackdropId }
                    ?: ProceduralAssetRegistry.stockBackdrops.first()
                StockBackdropCanvas(
                    primaryColor = Color(stock.primaryColorHex),
                    secondaryColor = Color(stock.secondaryColorHex),
                    patternType = stock.patternType,
                    playbackMs = playbackMs
                )
            }

            val topFilter = activeClip?.filterStack?.lastOrNull()
            if (topFilter != null) {
                val tintColor = when {
                    topFilter.presetId.contains("vhs") -> Color(0x33FF2A85)
                    topFilter.presetId.contains("chromatic") -> Color(0x3300F5D4)
                    topFilter.presetId.contains("neon") -> Color(0x339D4EDD)
                    topFilter.presetId.contains("combo") -> Color(0x2EFF6D00)
                    else -> Color(0x22E0AAFF)
                }
                Box(modifier = Modifier.fillMaxSize().background(tintColor))
            }

            if ((activeClip?.borderWidth ?: 0f) > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = activeClip!!.borderWidth.dp,
                            color = Color(activeClip.borderColorHex),
                            shape = RoundedCornerShape(12.dp)
                        )
                )
            }
        }
        // 2. Picture-in-Picture (PiP) Overlay Layers
        project.pipLayers.filter { playbackMs in it.startMs..it.endMs }.forEachIndexed { idx, pip ->
            val pipBmp = remember(pip.mediaUri) {
                if (pip.mediaUri.isNotBlank()) loadScaledBitmap(context, Uri.parse(pip.mediaUri)) else null
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = (14 + idx * 12).dp, bottom = 14.dp)
                    .size(76.dp, 108.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ElevatedCard)
                    .border(1.5.dp, GlowHighlight, RoundedCornerShape(10.dp))
            ) {
                if (pipBmp != null) {
                    Image(
                        bitmap = pipBmp.asImageBitmap(),
                        contentDescription = "PiP Layer",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = "PiP #${idx + 1}",
                        color = GlowHighlight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }

        // 3. 2D Skeletal Bone Rigging & Body Animator Overlay
        project.boneRigs.filter { playbackMs in it.startMs..it.endMs }.forEach { rig ->
            BoneRigCanvas(rig = rig, playbackMs = playbackMs)
        }

        // 4. 2D Doodle Strokes + Live Finger Drawing Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isDoodleDrawActive) {
                        Modifier.pointerInput(activeDoodleColorHex, activeDoodleBrush, activeDoodleWidth) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentStroke = listOf(VmxDoodlePoint(offset.x / size.width, offset.y / size.height))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val pt = VmxDoodlePoint(
                                        (change.position.x / size.width).coerceIn(0f, 1f),
                                        (change.position.y / size.height).coerceIn(0f, 1f)
                                    )
                                    currentStroke = currentStroke + pt
                                },
                                onDragEnd = {
                                    if (currentStroke.size >= 2) {
                                        onAddDoodleStroke(currentStroke)
                                    }
                                    currentStroke = emptyList()
                                }
                            )
                        }
                    } else Modifier
                )
        ) {
            project.doodleLayers.filter { playbackMs in it.startMs..it.endMs }.forEach { layer ->
                val pts = layer.points
                if (pts.size >= 2) {
                    val visibleCount = if (layer.drawOnAnimate) {
                        val span = maxOf(1L, layer.endMs - layer.startMs)
                        val p = ((playbackMs - layer.startMs).toFloat() / span).coerceIn(0.15f, 1f)
                        maxOf(2, (pts.size * p).toInt())
                    } else pts.size

                    for (i in 0 until visibleCount - 1) {
                        val p1 = Offset(pts[i].x * size.width, pts[i].y * size.height)
                        val p2 = Offset(pts[i + 1].x * size.width, pts[i + 1].y * size.height)
                        if (layer.brushStyle == "NEON_PLASMA") {
                            drawLine(Color(layer.colorHex).copy(alpha = 0.35f), p1, p2, strokeWidth = layer.strokeWidth * 2.4f, cap = StrokeCap.Round)
                        }
                        drawLine(Color(layer.colorHex), p1, p2, strokeWidth = layer.strokeWidth, cap = StrokeCap.Round)
                    }
                }
            }
            if (currentStroke.size >= 2) {
                for (i in 0 until currentStroke.size - 1) {
                    val p1 = Offset(currentStroke[i].x * size.width, currentStroke[i].y * size.height)
                    val p2 = Offset(currentStroke[i + 1].x * size.width, currentStroke[i + 1].y * size.height)
                    drawLine(Color(activeDoodleColorHex), p1, p2, strokeWidth = activeDoodleWidth, cap = StrokeCap.Round)
                }
            }
        }

        // 5. Styled Text Overlays (500 Fonts, 220+ Colors, Borders, Neon Glow & Live Text Motion)
        project.textLayers.filter { playbackMs in it.startMs..it.endMs }.forEach { txt ->
            val fontPreset = ProceduralAssetRegistry.allFonts500.find { it.id == txt.fontId }
                ?: ProceduralAssetRegistry.allFonts500.first()
            val textLocalMs = (playbackMs - txt.startMs).coerceAtLeast(0L)
            val popScale = if (textLocalMs < 350L) 0.5f + 0.5f * (textLocalMs / 350f) else 1f

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(
                        x = ((txt.posX - 0.5f) * 180f).dp,
                        y = ((txt.posY - 0.5f) * 180f).dp
                    )
                    .graphicsLayer {
                        scaleX = txt.scale * popScale
                        scaleY = txt.scale * popScale
                        rotationZ = txt.rotation
                    }
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(txt.bgBoxColorHex))
                    .then(
                        if (txt.strokeWidth > 0f) {
                            Modifier.border(txt.strokeWidth.dp, Color(txt.strokeColorHex), RoundedCornerShape(8.dp))
                        } else Modifier
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = txt.content,
                    color = Color(txt.colorHex),
                    fontFamily = fontPreset.family,
                    fontWeight = fontPreset.weight,
                    fontStyle = fontPreset.style,
                    letterSpacing = fontPreset.letterSpacingSp.sp,
                    fontSize = txt.fontSizeSp.sp
                )
            }
        }

        // 6. Dual-Layer "X-Ray" Split Divider Overlay
        if (xrayMode) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(2.5.dp)
                    .align(Alignment.Center)
                    .background(AccentNeonMagenta)
            )
            Text(
                text = "RAW",
                color = PrimaryText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .background(BackgroundPitch.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            Text(
                text = "EDITED 60FPS",
                color = AccentNeonMagenta,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .background(BackgroundPitch.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        // 7. TikTok / Reels UI Safe-Zone Guide
        if (showSafeZone) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .background(ElevatedCard.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                    .padding(6.dp)
            ) {
                Text("TikTok/Reels\nSafe Zone", color = AccentNeonMagenta, fontSize = 10.sp)
            }
        }

        // 8. Reverse-Beat Ghost Mode Badge
        if (isMuted) {
            Text(
                text = "GHOST BEAT SYNC",
                color = AccentNeonMagenta,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .background(BackgroundPitch.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun StockBackdropCanvas(
    primaryColor: Color,
    secondaryColor: Color,
    patternType: String,
    playbackMs: Long
) {
    val phase = (playbackMs % 4000L) / 4000f
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(primaryColor.copy(alpha = 0.45f), secondaryColor)))
    ) {
        when (patternType) {
            "GRID" -> {
                val step = 42f
                val shift = phase * step
                var x = shift
                while (x < size.width) {
                    drawLine(primaryColor.copy(alpha = 0.35f), Offset(x, 0f), Offset(x, size.height), 1.5f)
                    x += step
                }
                var y = shift
                while (y < size.height) {
                    drawLine(primaryColor.copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), 1.5f)
                    y += step
                }
            }
            "STARFIELD" -> {
                for (i in 0 until 32) {
                    val sx = ((i * 73 + phase * size.width) % size.width)
                    val sy = ((i * 137) % size.height.toInt()).toFloat()
                    drawCircle(primaryColor.copy(alpha = 0.8f), radius = (i % 3 + 2).toFloat(), center = Offset(sx, sy))
                }
            }
            else -> {
                val radius = (size.minDimension * 0.35f) * (0.85f + 0.15f * sin(phase * 2f * PI.toFloat()))
                drawCircle(primaryColor.copy(alpha = 0.35f), radius = radius, center = center, style = Stroke(width = 6f))
            }
        }
    }
}

@Composable
private fun BoneRigCanvas(rig: VmxBoneRigLayer, playbackMs: Long) {
    val phase = (playbackMs % 1200L) / 1200f * (2f * PI.toFloat())
    val wave = sin(phase)
    val cosWave = cos(phase)

    var hipBounceY = 0f
    var leftArm = rig.leftArmAngle
    var rightArm = rig.rightArmAngle
    var leftForearm = rig.leftForearmAngle
    var rightForearm = rig.rightForearmAngle
    var leftLeg = rig.leftLegAngle
    var rightLeg = rig.rightLegAngle
    var headTilt = rig.headAngle

    when (rig.presetCycle) {
        "WAVE_HELLO" -> {
            rightArm = -135f + wave * 25f
            rightForearm = -30f + cosWave * 35f
        }
        "WALK_CYCLE" -> {
            hipBounceY = kotlin.math.abs(wave) * 10f
            leftLeg = wave * 32f
            rightLeg = -wave * 32f
            leftArm = -wave * 24f
            rightArm = wave * 24f
        }
        "DANCE_BOUNCE" -> {
            hipBounceY = wave * 16f
            leftArm = -45f + wave * 35f
            rightArm = 45f - wave * 35f
            leftForearm = -40f * cosWave
            rightForearm = 40f * cosWave
            headTilt = wave * 12f
        }
        "HEAD_NOD" -> {
            headTilt = wave * 22f
        }
        "KICK_FLIP" -> {
            rightLeg = 75f + wave * 30f
            leftArm = -60f
            rightArm = 60f
        }
        else -> {
            hipBounceY = wave * 5f
            leftArm = rig.leftArmAngle + wave * 6f
            rightArm = rig.rightArmAngle - wave * 6f
        }
    }

    val boneColor = Color(rig.neonColorHex)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val hip = Offset(size.width * rig.rootX, size.height * rig.rootY + hipBounceY)
        val torsoLen = 78f * rig.scale
        val neck = Offset(hip.x, hip.y - torsoLen)
        val headRad = Math.toRadians((headTilt - 90f).toDouble())
        val headCenter = Offset(
            neck.x + (cos(headRad) * 28f * rig.scale).toFloat(),
            neck.y + (sin(headRad) * 28f * rig.scale).toFloat()
        )

        drawLine(boneColor, hip, neck, strokeWidth = 7f, cap = StrokeCap.Round)
        drawCircle(boneColor, radius = 20f * rig.scale, center = headCenter, style = Stroke(width = 5f))

        fun drawLimb(origin: Offset, upperDeg: Float, lowerDeg: Float, len: Float) {
            val r1 = Math.toRadians((upperDeg + 90f).toDouble())
            val joint = Offset(origin.x + (cos(r1) * len).toFloat(), origin.y + (sin(r1) * len).toFloat())
            val r2 = Math.toRadians((upperDeg + lowerDeg + 90f).toDouble())
            val tip = Offset(joint.x + (cos(r2) * len * 0.9f).toFloat(), joint.y + (sin(r2) * len * 0.9f).toFloat())
            drawLine(boneColor, origin, joint, strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(boneColor.copy(alpha = 0.85f), joint, tip, strokeWidth = 5f, cap = StrokeCap.Round)
            drawCircle(Color.White, radius = 5f, center = joint)
            drawCircle(AccentNeonMagenta, radius = 5f, center = tip)
        }

        drawLimb(neck, leftArm, leftForearm, 46f * rig.scale)
        drawLimb(neck, rightArm, rightForearm, 46f * rig.scale)
        drawLimb(hip, leftLeg, 12f, 54f * rig.scale)
        drawLimb(hip, rightLeg, -12f, 54f * rig.scale)
        drawCircle(AccentNeonMagenta, radius = 7f, center = hip)
    }
}

private fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeStream(stream, null, opts)
        }
    }.getOrNull()
}
