package com.aureiq.vemotrix.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aureiq.vemotrix.audio.OfflineTtsEngine
import com.aureiq.vemotrix.engine.*
import com.aureiq.vemotrix.export.ExportResolution
import com.aureiq.vemotrix.export.VideoExportEngine
import com.aureiq.vemotrix.hardware.SensorAndHapticManager
import com.aureiq.vemotrix.registry.ProceduralAssetRegistry
import com.aureiq.vemotrix.ui.theme.*
import kotlinx.coroutines.delay
import java.util.UUID

@Composable
fun EditorStudioScreen(
    initialProject: VmxProject,
    isAdminUnlocked: Boolean,
    onAutoSaveProject: (VmxProject) -> Unit,
    onExportOfficialVmx: (VmxProject) -> Unit,
    onBackToHome: () -> Unit
) {
    val context = LocalContext.current
    var project by remember { mutableStateOf(initialProject) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackMs by remember { mutableLongStateOf(0L) }
    var isMuted by remember { mutableStateOf(false) }
    var showSafeZone by remember { mutableStateOf(false) }
    var xraySplitX by remember { mutableFloatStateOf(0f) }
    var activeToolTab by remember { mutableIntStateOf(0) } // 0=Clips/PiP, 1=Motions, 2=Filters, 3=Text/TTS
    var selectedClipId by remember { mutableStateOf<String?>(project.mainTrackClips.firstOrNull()?.clipId) }
    var showExportDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val ttsEngine = remember { OfflineTtsEngine(context) }
    val exportEngine = remember { VideoExportEngine(context) }
    val hapticManager = remember { SensorAndHapticManager(context) }

    DisposableEffect(Unit) {
        onDispose { ttsEngine.shutdown() }
    }

    // Main Media Picker (Videos & Photos)
    val mainMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            var cursorMs = project.mainTrackClips.maxOfOrNull { it.endMs } ?: 0L
            val addedClips = uris.mapIndexed { idx, uri ->
                val clipStart = cursorMs
                val clipEnd = cursorMs + 3000L
                cursorMs = clipEnd
                VmxMediaClip(
                    clipId = "clip_${UUID.randomUUID().toString().take(6)}",
                    mediaUri = uri.toString(),
                    startMs = clipStart,
                    endMs = clipEnd
                )
            }
            val updated = project.copy(
                durationMs = maxOf(project.durationMs, cursorMs),
                mainTrackClips = project.mainTrackClips + addedClips
            )
            project = updated
            selectedClipId = addedClips.first().clipId
            onAutoSaveProject(updated)
            statusBanner = "Added ${addedClips.size} clip(s) to timeline!"
        }
    }

    // PiP Overlay Picker
    val pipMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val newPip = VmxMediaClip(
                clipId = "pip_${UUID.randomUUID().toString().take(6)}",
                mediaUri = uri.toString(),
                startMs = playbackMs,
                endMs = minOf(project.durationMs, playbackMs + 3000L),
                scale = 0.45f
            )
            val updated = project.copy(pipLayers = project.pipLayers + newPip)
            project = updated
            selectedClipId = newPip.clipId
            onAutoSaveProject(updated)
            statusBanner = "PiP Overlay Layer added!"
        }
    }

    // 60fps Playback & Tactile Haptic Beat Loop
    LaunchedEffect(isPlaying, project.durationMs) {
        var lastTickBeat = -1L
        while (isPlaying) {
            delay(16L)
            playbackMs = (playbackMs + 16L) % maxOf(project.durationMs, 1000L)
            val state = GhostBeatEngine.evaluateAtTimestamp(project, playbackMs, isMuted)
            if (state.isExactBeatFrame && (playbackMs / 100L) != lastTickBeat) {
                lastTickBeat = playbackMs / 100L
                hapticManager.triggerBeatTick()
            }
        }
    }

    val frameState = GhostBeatEngine.evaluateAtTimestamp(project, playbackMs, isMuted)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundPitch)
            .padding(12.dp)
    ) {
        // 1. Top Studio Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                onAutoSaveProject(project)
                onBackToHome()
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PrimaryText)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(project.title, color = PrimaryText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("${project.aspectRatio} • ${project.fps}fps", color = MutedText, fontSize = 11.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isAdminUnlocked) {
                    OutlinedButton(
                        onClick = {
                            onExportOfficialVmx(project.copy(isOfficialTemplate = true))
                            statusBanner = "Saved as Official .vmx Template!"
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(".VMX", color = AccentNeonMagenta, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = { showExportDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentNeonMagenta),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Export", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        statusBanner?.let { msg ->
            Text(
                text = msg,
                color = SuccessNeon,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        // 2. Live Preview Stage (with Ghost Beat Pulse & Safe-Zone X-Ray)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceDark)
                .border(
                    width = (1 + frameState.beatPulseIntensity * 3).dp,
                    color = AccentNeonMagenta.copy(alpha = 0.35f + frameState.beatPulseIntensity * 0.65f),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isMuted) "REVERSE-BEAT GHOST MODE" else "VEMOTRIX 60FPS STAGE",
                    color = if (isMuted) AccentNeonMagenta else GlowHighlight,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = frameState.activeMainClip?.let { "Active Clip: ${it.clipId}" } ?: "Tap '+ Add Clips' below to begin",
                    color = PrimaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "PiPs Active: ${frameState.activePipLayers.size} • Texts: ${frameState.activeTextLayers.size}",
                    color = MutedText,
                    fontSize = 12.sp
                )
                frameState.activeTextLayers.firstOrNull()?.let { activeTxt ->
                    Spacer(Modifier.height(6.dp))
                    Text(activeTxt.content, color = SuccessNeon, fontWeight = FontWeight.Black, fontSize = 16.sp)
                }
            }

            // TikTok / Reels Safe-Zone Overlay Guide
            if (showSafeZone) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .background(ElevatedCard.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .padding(6.dp)
                ) {
