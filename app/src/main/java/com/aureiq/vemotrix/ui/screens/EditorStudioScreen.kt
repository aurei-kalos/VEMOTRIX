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
            val addedClips = uris.map { uri ->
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

        // 2. Live Preview Stage (with Ghost Beat Pulse & Safe-Zone Overlay)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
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

            if (showSafeZone) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .background(ElevatedCard.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .padding(6.dp)
                ) {
                    Text("TikTok/Reels\nUI Safe Zone", color = AccentNeonMagenta, fontSize = 10.sp)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // 3. Transport & Ghost Mode Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { isPlaying = !isPlaying }) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = GlowHighlight
                )
            }
            Text(
                text = "${playbackMs / 1000.0}s / ${project.durationMs / 1000.0}s",
                color = PrimaryText,
                fontSize = 12.sp
            )
            Row {
                IconButton(onClick = { isMuted = !isMuted }) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Ghost Mute",
                        tint = if (isMuted) AccentNeonMagenta else PrimaryText
                    )
                }
                IconButton(onClick = { showSafeZone = !showSafeZone }) {
                    Icon(
                        imageVector = Icons.Default.GridOn,
                        contentDescription = "Safe Zone",
                        tint = if (showSafeZone) GlowHighlight else MutedText
                    )
                }
            }
        }
        // 4. Studio Tool Tabs
        TabRow(
            selectedTabIndex = activeToolTab,
            containerColor = SurfaceDark,
            contentColor = GlowHighlight
        ) {
            Tab(selected = activeToolTab == 0, onClick = { activeToolTab = 0 }, text = { Text("Clips", fontSize = 12.sp) })
            Tab(selected = activeToolTab == 1, onClick = { activeToolTab = 1 }, text = { Text("Motions", fontSize = 12.sp) })
            Tab(selected = activeToolTab == 2, onClick = { activeToolTab = 2 }, text = { Text("Filters", fontSize = 12.sp) })
            Tab(selected = activeToolTab == 3, onClick = { activeToolTab = 3 }, text = { Text("Text/TTS", fontSize = 12.sp) })
        }

        Spacer(Modifier.height(10.dp))

        // 5. Tool Panel Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceDark)
                .padding(12.dp)
        ) {
            when (activeToolTab) {
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { mainMediaPicker.launch(arrayOf("video/*", "image/*")) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryElectricViolet)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Add Clips")
                            }
                            OutlinedButton(
                                onClick = { pipMediaPicker.launch(arrayOf("video/*", "image/*")) }
                            ) {
                                Text("+ PiP Layer", color = GlowHighlight)
                            }
                        }

                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(project.mainTrackClips, key = { it.clipId }) { clip ->
                                val isSelected = clip.clipId == selectedClipId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) ElevatedCard else BackgroundPitch)
                                        .border(
                                            width = if (isSelected) 1.dp else 0.dp,
                                            color = AccentNeonMagenta,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedClipId = clip.clipId }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${clip.clipId} (${clip.startMs}ms - ${clip.endMs}ms)",
                                        color = PrimaryText,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "${clip.filterStack.size} FX",
                                        color = GlowHighlight,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("500+ Procedural Motions (Tap to apply to selected clip)", color = MutedText, fontSize = 12.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ProceduralAssetRegistry.allMotions.take(40)) { motion ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val updatedClips = project.mainTrackClips.map { clip ->
                                            if (clip.clipId == selectedClipId) {
                                                clip.copy(
                                                    motionIn = VmxMotionTrigger(
                                                        presetId = motion.id,
                                                        durationMs = motion.defaultDurationMs,
                                                        easing = "EASE_OUT"
                                                    )
                                                )
                                            } else clip
                                        }
                                        project = project.copy(mainTrackClips = updatedClips)
                                        onAutoSaveProject(project)
                                        statusBanner = "Applied ${motion.name}!"
                                    },
                                    label = { Text(motion.name, fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }

                2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("10,000+ Stackable LUTs & Shaders", color = MutedText, fontSize = 12.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items((0 until 40).toList()) { idx ->
                                val preset = ProceduralAssetRegistry.getFilterByIndex(idx * 200)
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val updatedClips = project.mainTrackClips.map { clip ->
                                            if (clip.clipId == selectedClipId) {
                                                clip.copy(
                                                    filterStack = clip.filterStack + VmxFilterItem(
                                                        type = preset.category,
                                                        presetId = preset.id,
                                                        intensity = 0.85f
                                                    )
                                                )
                                            } else clip
                                        }
                                        project = project.copy(mainTrackClips = updatedClips)
                                        onAutoSaveProject(project)
                                        statusBanner = "Stacked ${preset.name}!"
                                    },
                                    label = { Text(preset.name, fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }

                3 -> {
                    var textInput by remember { mutableStateOf("VEMOTRIX") }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            label = { Text("Overlay Text / Offline TTS Script") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (textInput.isNotBlank()) {
                                        val newLayer = VmxTextLayer(
                                            textId = "txt_${UUID.randomUUID().toString().take(6)}",
                                            content = textInput,
                                            startMs = playbackMs,
                                            endMs = minOf(project.durationMs, playbackMs + 3000L)
                                        )
                                        project = project.copy(textLayers = project.textLayers + newLayer)
                                        onAutoSaveProject(project)
                                        statusBanner = "Added Text Layer!"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryElectricViolet)
                            ) {
                                Text("Add Text")
                            }
                            OutlinedButton(
                                onClick = {
                                    ttsEngine.previewSpeech(textInput)
                                    statusBanner = "Speaking offline TTS..."
                                }
                            ) {
                                Text("Preview TTS", color = GlowHighlight)
                            }
                        }
                    }
                }
            }
        }
    }
    // 6. Watermark-Free MP4 Export Dialog
    if (showExportDialog) {
        var selectedRes by remember { mutableStateOf(ExportResolution.FHD_1080P) }
        var isExporting by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isExporting) showExportDialog = false },
            containerColor = ElevatedCard,
            title = { Text("Export Watermark-Free MP4", color = PrimaryText, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportResolution.entries.forEach { res ->
                        FilterChip(
                            selected = selectedRes == res,
                            onClick = { selectedRes = res },
                            label = { Text(res.label) }
                        )
                    }
                    if (isExporting) {
                        Text("Rendering 100% offline to Movies/VEMOTRIX...", color = GlowHighlight, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isExporting,
                    onClick = {
                        val uris = project.mainTrackClips.mapNotNull {
                            it.mediaUri.takeIf { u -> u.isNotBlank() }?.let { raw -> Uri.parse(raw) }
                        }
                        isExporting = true
                        exportEngine.exportVideoMp4(
                            clipUris = uris,
                            resolution = selectedRes,
                            onSuccess = { file ->
                                isExporting = false
                                showExportDialog = false
                                statusBanner = "Exported: ${file.name}"
                            },
                            onError = { err ->
                                isExporting = false
                                showExportDialog = false
                                statusBanner = err
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentNeonMagenta)
                ) {
                    Text(if (isExporting) "Rendering..." else "Render MP4")
                }
            },
            dismissButton = {
                if (!isExporting) {
                    TextButton(onClick = { showExportDialog = false }) {
                        Text("Cancel", color = MutedText)
                    }
                }
            }
        )
    }
}

