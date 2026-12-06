package com.aureiq.vemotrix.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.aureiq.vemotrix.engine.VmxProject
import com.aureiq.vemotrix.export.ExportResolution
import com.aureiq.vemotrix.export.VideoExportEngine
import com.aureiq.vemotrix.ui.theme.*
import java.io.File

@Composable
fun ExportScreen(
    project: VmxProject,
    onBackToEditor: () -> Unit
) {
    val context = LocalContext.current
    val exportEngine = remember { VideoExportEngine(context) }

    var selectedResolution by remember { mutableStateOf(ExportResolution.FHD_1080P) }
    var selectedFps by remember { mutableIntStateOf(60) }
    var audioOnly by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var exportedFile by remember { mutableStateOf<File?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundPitch)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Top Navigation Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (isExporting) exportEngine.cancelExport()
                onBackToEditor()
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PrimaryText)
            }
            Text(
                text = "EXPORT & SHARE STUDIO",
                color = GlowHighlight,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp
            )
            Spacer(Modifier.width(48.dp))
        }

        // 2. Project Summary Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceDark)
                .border(1.dp, PrimaryElectricViolet.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(project.title, color = PrimaryText, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(
                text = "Format: ${project.aspectRatio} • ${project.mainTrackClips.size} Video/Photo Clips • ${project.textLayers.size} Text Layers",
                color = MutedText,
                fontSize = 12.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Verified, contentDescription = null, tint = SuccessNeon, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "100% Watermark-Free • Saved to Movies/VEMOTRIX",
                    color = SuccessNeon,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 3. Resolution Selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ElevatedCard)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Video Resolution", color = PrimaryText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            ExportResolution.entries.forEach { res ->
                FilterChip(
                    selected = selectedResolution == res && !audioOnly,
                    onClick = {
                        audioOnly = false
                        selectedResolution = res
                    },
                    label = { Text(res.label) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 4. Frame Rate & Audio-Only Options
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ElevatedCard)
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Frame Rate", color = PrimaryText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60).forEach { fps ->
                        FilterChip(
                            selected = selectedFps == fps && !audioOnly,
                            onClick = {
                                audioOnly = false
                                selectedFps = fps
                            },
                            label = { Text("${fps} FPS") }
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Audio Only", color = PrimaryText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Switch(
                    checked = audioOnly,
                    onCheckedChange = { audioOnly = it }
                )
            }
        }

        // 5. Render Progress / Error / Success Card
        if (isExporting) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceDark)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = AccentNeonMagenta
                )
                Text(
                    text = "Hardware Encoding ${if (audioOnly) "Audio" else selectedResolution.label}...",
                    color = GlowHighlight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        errorMessage?.let { err ->
            Text(
                text = err,
                color = AccentNeonMagenta,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // 6. Primary Render Button
        Button(
            enabled = !isExporting,
            onClick = {
                val uris = project.mainTrackClips.mapNotNull {
                    it.mediaUri.takeIf { u -> u.isNotBlank() }?.let { raw -> Uri.parse(raw) }
                }
                errorMessage = null
                exportedFile = null
                isExporting = true
                val ext = if (audioOnly) "m4a" else "mp4"
                exportEngine.exportVideoMp4(
                    clipUris = uris,
                    resolution = selectedResolution,
                    audioOnly = audioOnly,
                    outputFileName = "VEMOTRIX_${System.currentTimeMillis()}.$ext",
                    onSuccess = { file ->
                        isExporting = false
                        exportedFile = file
                    },
                    onError = { err ->
                        isExporting = false
                        errorMessage = err
                    }
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AccentNeonMagenta),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.MovieFilter, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isExporting) "Rendering Offline..." else "Start Watermark-Free Export",
                fontWeight = FontWeight.Black,
                fontSize = 15.sp
            )
        }

        // 7. Social Media Direct Share Hub (TikTok, YouTube Shorts, Instagram Reels, WhatsApp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceDark)
                .border(1.dp, GlowHighlight.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (exportedFile != null) "Ready! Share Directly To:" else "Direct Social Share (Export First)",
                color = if (exportedFile != null) SuccessNeon else MutedText,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            exportedFile?.let { file ->
                Text("Saved: ${file.absolutePath}", color = PrimaryText, fontSize = 11.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SocialShareButton(
                    label = "TikTok",
                    color = Color(0xFFFF0050),
                    enabled = exportedFile != null,
                    modifier = Modifier.weight(1f)
                ) {
                    exportedFile?.let { shareFileToApp(context, it, "com.zhiliaoapp.musically", "TikTok") }
                }
                SocialShareButton(
                    label = "YouTube",
                    color = Color(0xFFFF0000),
                    enabled = exportedFile != null,
                    modifier = Modifier.weight(1f)
                ) {
                    exportedFile?.let { shareFileToApp(context, it, "com.google.android.youtube", "YouTube") }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SocialShareButton(
                    label = "Instagram",
                    color = Color(0xFFE1306C),
                    enabled = exportedFile != null,
                    modifier = Modifier.weight(1f)
                ) {
                    exportedFile?.let { shareFileToApp(context, it, "com.instagram.android", "Instagram") }
                }
                SocialShareButton(
                    label = "WhatsApp",
                    color = Color(0xFF25D366),
                    enabled = exportedFile != null,
                    modifier = Modifier.weight(1f)
                ) {
                    exportedFile?.let { shareFileToApp(context, it, "com.whatsapp", "WhatsApp") }
                }
            }

            OutlinedButton(
                enabled = exportedFile != null,
                onClick = {
                    exportedFile?.let { shareFileToApp(context, it, null, "Share Video") }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = GlowHighlight)
                Spacer(Modifier.width(8.dp))
                Text("More Share Options / Save", color = PrimaryText)
            }
        }
    }
}

@Composable
private fun SocialShareButton(
    label: String,
    color: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        enabled = enabled,
        onClick = onClick,
        modifier = modifier.height(44.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

private fun shareFileToApp(context: Context, file: File, targetPackage: String?, appLabel: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val mime = if (file.extension.equals("m4a", ignoreCase = true)) "audio/*" else "video/mp4"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (targetPackage != null) setPackage(targetPackage)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Share via $appLabel"))
    } catch (_: Exception) {
        Toast.makeText(context, "$appLabel not installed — opening system share", Toast.LENGTH_SHORT).show()
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(fallback, "Share Video"))
    }
}
