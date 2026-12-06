package com.aureiq.vemotrix.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.aureiq.vemotrix.engine.VmxProject
import com.aureiq.vemotrix.registry.ProceduralAssetRegistry
import com.aureiq.vemotrix.ui.theme.*
import java.io.File
import java.io.FileOutputStream

@Composable
fun ThumbnailStudioScreen(
    project: VmxProject,
    currentTimestampMs: Long,
    onBackToEditor: () -> Unit
) {
    val context = LocalContext.current

    var isWide16x9 by remember { mutableStateOf(project.aspectRatio == "16:9") }
    var headlineText by remember { mutableStateOf("INSANE EDIT 🔥") }
    var subText by remember { mutableStateOf("100% OFFLINE • VEMOTRIX") }
    var selectedColorHex by remember { mutableLongStateOf(0xFFFEE440) }
    var strokeColorHex by remember { mutableLongStateOf(0xFFFF2A85) }
    var selectedFontIdx by remember { mutableIntStateOf(0) }
    var selectedBadge by remember { mutableStateOf("VIRAL DROP") }
    var showArrowPointer by remember { mutableStateOf(true) }
    var selectedBackdropIdx by remember { mutableIntStateOf(0) }
    var savedThumbnailFile by remember { mutableStateOf<File?>(null) }

    // Extract video/image frame if user has a clip in the project
    val extractedFrame: Bitmap? = remember(project.mainTrackClips, currentTimestampMs) {
        val firstUri = project.mainTrackClips.firstOrNull()?.mediaUri
        if (!firstUri.isNullOrBlank()) {
            extractFrameFromUri(context, Uri.parse(firstUri), currentTimestampMs)
        } else null
    }

    val backdrop = ProceduralAssetRegistry.stockBackdrops[
        selectedBackdropIdx.coerceIn(0, ProceduralAssetRegistry.stockBackdrops.lastIndex)
    ]
    val activeFont = ProceduralAssetRegistry.allFonts500[
        selectedFontIdx.coerceIn(0, ProceduralAssetRegistry.allFonts500.lastIndex)
    ]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundPitch)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Top Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToEditor) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PrimaryText)
            }
            Text("THUMBNAIL DESIGNER", color = GlowHighlight, fontWeight = FontWeight.Black, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = isWide16x9,
                    onClick = { isWide16x9 = true },
                    label = { Text("16:9 YT", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = !isWide16x9,
                    onClick = { isWide16x9 = false },
                    label = { Text("9:16 Cover", fontSize = 11.sp) }
                )
            }
        }

        // 2. Live Thumbnail Preview Poster
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isWide16x9) 200.dp else 280.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(backdrop.primaryColorHex), Color(backdrop.secondaryColorHex))
                    )
                )
                .border(2.dp, AccentNeonMagenta, RoundedCornerShape(16.dp))
        ) {
            if (extractedFrame != null) {
                Image(
                    bitmap = extractedFrame.asImageBitmap(),
                    contentDescription = "Video Frame",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Subtle cinematic dark vignette for text pop
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.65f))
                            )
                        )
                )
            }

            // Viral Badge Pill
            if (selectedBadge != "NONE") {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AccentNeonMagenta)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(selectedBadge, color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp)
                }
            }

            // Neon Pointer Arrow Graphic
            if (showArrowPointer) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val start = Offset(size.width * 0.72f, size.height * 0.28f)
                    val end = Offset(size.width * 0.56f, size.height * 0.48f)
                    drawLine(Color(0xFF00F5D4), start, end, strokeWidth = 10f)
                    drawCircle(Color(0xFF00F5D4), radius = 14f, center = end)
                }
            }

            // Main Bold Thumbnail Headline & Subtitle
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            ) {
                Text(
                    text = headlineText.ifBlank { "YOUR TITLE" },
                    color = Color(selectedColorHex),
                    fontFamily = activeFont.family,
                    fontWeight = FontWeight.Black,
                    fontSize = 26.sp,
                    letterSpacing = activeFont.letterSpacingSp.sp
                )
                if (subText.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(strokeColorHex))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(subText, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
        // 3. Headline & Badge Controls
        OutlinedTextField(
            value = headlineText,
            onValueChange = { headlineText = it },
            label = { Text("Main Thumbnail Headline") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = subText,
            onValueChange = { subText = it },
            label = { Text("Subtitle Tagline") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // 4. Viral Badges & Pointer Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(listOf("VIRAL DROP", "NEW!", "100% REAL", "WATCH THIS", "PRO EDIT", "NONE")) { badge ->
                    FilterChip(
                        selected = selectedBadge == badge,
                        onClick = { selectedBadge = badge },
                        label = { Text(badge, fontSize = 11.sp) }
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = showArrowPointer,
                onClick = { showArrowPointer = !showArrowPointer },
                label = { Text("Arrow", fontSize = 11.sp) }
            )
        }

        // 5. Font Picker (500 Studio Fonts)
        Text("Font Style (${ProceduralAssetRegistry.allFonts500.size} Available)", color = MutedText, fontSize = 12.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ProceduralAssetRegistry.allFonts500.take(30).withIndex().toList()) { (idx, font) ->
                FilterChip(
                    selected = selectedFontIdx == idx,
                    onClick = { selectedFontIdx = idx },
                    label = { Text(font.name, fontSize = 11.sp) }
                )
            }
        }

        // 6. Headline Color Swatches (220 Curated Colors)
        Text("Headline Neon Color", color = MutedText, fontSize = 12.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ProceduralAssetRegistry.curatedColors220.take(30)) { hex ->
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (selectedColorHex == hex) 2.5.dp else 1.dp,
                            color = if (selectedColorHex == hex) Color.White else Color.DarkGray,
                            shape = CircleShape
                        )
                        .clickable { selectedColorHex = hex }
                )
            }
        }

        // 7. Stock Backdrop Picker (if no video frame or switching themes)
        Text("Neon Studio Backdrop", color = MutedText, fontSize = 12.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ProceduralAssetRegistry.stockBackdrops.withIndex().toList()) { (idx, item) ->
                FilterChip(
                    selected = selectedBackdropIdx == idx,
                    onClick = { selectedBackdropIdx = idx },
                    label = { Text(item.name, fontSize = 11.sp) }
                )
            }
        }

        // 8. Save High-Res PNG & Share Buttons
        Button(
            onClick = {
                val outFile = renderThumbnailPng(
                    isWide16x9 = isWide16x9,
                    frameBitmap = extractedFrame,
                    primaryHex = backdrop.primaryColorHex,
                    secondaryHex = backdrop.secondaryColorHex,
                    headline = headlineText,
                    subline = subText,
                    badge = selectedBadge,
                    headlineColorHex = selectedColorHex,
                    accentColorHex = strokeColorHex,
                    showArrow = showArrowPointer
                )
                savedThumbnailFile = outFile
                Toast.makeText(context, "Saved: ${outFile.name}", Toast.LENGTH_LONG).show()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentNeonMagenta),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Image, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Save 1080p PNG Thumbnail (Zero Watermark)", fontWeight = FontWeight.Bold)
        }

        savedThumbnailFile?.let { pngFile ->
            OutlinedButton(
                onClick = {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pngFile)
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Thumbnail"))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = GlowHighlight)
                Spacer(Modifier.width(8.dp))
                Text("Share Thumbnail to YouTube / Social", color = PrimaryText)
            }
        }
    }
}

private fun extractFrameFromUri(context: Context, uri: Uri, timestampMs: Long): Bitmap? {
    return runCatching {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(context, uri)
        val bmp = retriever.getFrameAtTime(timestampMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        retriever.release()
        bmp
    }.getOrNull()
}

private fun renderThumbnailPng(
    isWide16x9: Boolean,
    frameBitmap: Bitmap?,
    primaryHex: Long,
    secondaryHex: Long,
    headline: String,
    subline: String,
    badge: String,
    headlineColorHex: Long,
    accentColorHex: Long,
    showArrow: Boolean
): File {
    val width = if (isWide16x9) 1280 else 1080
    val height = if (isWide16x9) 720 else 1920
    val outBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(outBitmap)

    if (frameBitmap != null) {
        val scaled = Bitmap.createScaledBitmap(frameBitmap, width, height, true)
        canvas.drawBitmap(scaled, 0f, 0f, null)
        val shadePaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                0x33000000, 0xB0000000.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), shadePaint)
    } else {
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                primaryHex.toInt(), secondaryHex.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
    }

    if (badge != "NONE") {
        val badgeBg = Paint().apply { color = accentColorHex.toInt(); isAntiAlias = true }
        canvas.drawRoundRect(60f, 60f, 380f, 130f, 20f, 20f, badgeBg)
        val badgeTxt = Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(badge, 85f, 108f, badgeTxt)
    }

    if (showArrow) {
        val arrowPaint = Paint().apply {
            color = 0xFF00F5D4.toInt()
            strokeWidth = 18f
            isAntiAlias = true
        }
        canvas.drawLine(width * 0.75f, height * 0.25f, width * 0.56f, height * 0.48f, arrowPaint)
        canvas.drawCircle(width * 0.56f, height * 0.48f, 26f, arrowPaint)
    }

    val strokePaint = Paint().apply {
        color = android.graphics.Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 14f
        textSize = if (isWide16x9) 96f else 104f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
    }
    val fillPaint = Paint().apply {
        color = headlineColorHex.toInt()
        style = Paint.Style.FILL
        textSize = if (isWide16x9) 96f else 104f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
    }

    val textY = height - 150f
    val displayTitle = headline.ifBlank { "VEMOTRIX" }
    canvas.drawText(displayTitle, 60f, textY, strokePaint)
    canvas.drawText(displayTitle, 60f, textY, fillPaint)

    if (subline.isNotBlank()) {
        val subPaint = Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(subline, 64f, height - 75f, subPaint)
    }

    val picsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
    val outDir = File(picsDir, "VEMOTRIX").apply { mkdirs() }
    val outFile = File(outDir, "VEMOTRIX_THUMB_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { stream ->
        outBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
    return outFile
}
