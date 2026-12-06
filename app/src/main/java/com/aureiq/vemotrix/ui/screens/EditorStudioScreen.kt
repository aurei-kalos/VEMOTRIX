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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aureiq.vemotrix.audio.OfflineTtsEngine
import com.aureiq.vemotrix.engine.*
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
    onOpenExportStudio: (VmxProject) -> Unit,
    onOpenThumbnailStudio: (VmxProject, Long) -> Unit,
    onBackToHome: () -> Unit
) {
    val context = LocalContext.current
    var project by remember { mutableStateOf(initialProject) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackMs by remember { mutableLongStateOf(0L) }
    var isMuted by remember { mutableStateOf(false) }
    var showSafeZone by remember { mutableStateOf(false) }
    var xrayMode by remember { mutableStateOf(false) }

    // 0=Clips, 1=PiP, 2=Motions(1000+), 3=BoneRig, 4=3DKeyframes, 5=TextPro, 6=Filters/Adjust, 7=Doodle/Stock, 8=Audio/BeatDNA
    var activeToolTab by remember { mutableIntStateOf(0) }
    var selectedClipId by remember { mutableStateOf<String?>(project.mainTrackClips.firstOrNull()?.clipId) }
    var selectedTextId by remember { mutableStateOf<String?>(project.textLayers.firstOrNull()?.textId) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // Doodle Brush State
    var doodleColorHex by remember { mutableLongStateOf(0xFFFF2A85) }
    var doodleBrush by remember { mutableStateOf("NEON_PLASMA") }

    val ttsEngine = remember { OfflineTtsEngine(context) }
    val hapticManager = remember { SensorAndHapticManager(context) }

    DisposableEffect(Unit) {
        onDispose { ttsEngine.shutdown() }
    }

    fun updateProject(updated: VmxProject) {
        project = updated
        onAutoSaveProject(updated)
    }

    // 1. Main Media Picker (Videos & Photos)
    val mainMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            var cursorMs = project.mainTrackClips.maxOfOrNull { it.endMs } ?: 0L
            val addedClips = uris.map { uri ->
                val clipStart = cursorMs
                val clipEnd = cursorMs + 4000L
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
            updateProject(updated)
            selectedClipId = addedClips.first().clipId
            statusBanner = "Added ${addedClips.size} clip(s) to timeline!"
        }
    }

    // 2. PiP Overlay Picker
    val pipMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val newPip = VmxMediaClip(
                clipId = "pip_${UUID.randomUUID().toString().take(6)}",
                mediaUri = uri.toString(),
                startMs = playbackMs,
                endMs = minOf(project.durationMs, playbackMs + 4000L),
                scale = 0.45f
            )
            updateProject(project.copy(pipLayers = project.pipLayers + newPip))
            statusBanner = "PiP Overlay Layer added!"
        }
    }

    // 3. Custom Song Picker + Beat-DNA Auto-Sync
    val customAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val synced = BeatDnaSyncEngine.syncProjectToCustomSong(
                context = context,
                project = project,
                songUri = uri,
                songName = uri.lastPathSegment ?: "Imported Song"
            )
            updateProject(synced)
            statusBanner = "Beat-DNA Synced to your song (${synced.audio.bpm} BPM)!"
        }
    }

    // 60fps Playback & Haptic Beat Loop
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
    val selectedClip = project.mainTrackClips.find { it.clipId == selectedClipId }
        ?: project.mainTrackClips.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundPitch)
            .padding(10.dp)
    ) {
        // 1. Top Studio Header Bar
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

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(project.title, color = PrimaryText, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                Text("${project.aspectRatio} • ${project.fps}fps", color = MutedText, fontSize = 10.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onOpenThumbnailStudio(project, playbackMs) }) {
                    Icon(Icons.Default.Image, contentDescription = "Thumbnail Studio", tint = GlowHighlight)
                }
                IconButton(onClick = { xrayMode = !xrayMode }) {
                    Icon(
                        Icons.Default.Compare,
                        contentDescription = "X-Ray Split",
                        tint = if (xrayMode) AccentNeonMagenta else MutedText
                    )
                }
                if (isAdminUnlocked) {
                    OutlinedButton(
                        onClick = {
                            onExportOfficialVmx(project.copy(isOfficialTemplate = true))
                            statusBanner = "Official .vmx Template Saved!"
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(".VMX", color = AccentNeonMagenta, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
                Button(
                    onClick = {
                        isPlaying = false
                        onAutoSaveProject(project)
                        onOpenExportStudio(project)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentNeonMagenta),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Export", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        statusBanner?.let { msg ->
            Text(text = msg, color = SuccessNeon, fontSize = 11.sp, modifier = Modifier.padding(vertical = 2.dp))
        }
                    
   // 2. Real Live Video, Photo, 3D/2D Motion, Bone Rig & Doodle Stage
        VideoStagePreview(
            project = project,
            playbackMs = playbackMs,
            isPlaying = isPlaying,
            isMuted = isMuted,
            showSafeZone = showSafeZone,
            xrayMode = xrayMode,
            isDoodleDrawActive = (activeToolTab == 7),
            activeDoodleColorHex = doodleColorHex,
            activeDoodleBrush = doodleBrush,
            activeDoodleWidth = 8f,
            beatPulseIntensity = frameState.beatPulseIntensity,
                    onAddDoodleStroke = { points ->
                val newStroke = VmxDoodleLayer(
                    doodleId = "ddl_${UUID.randomUUID().toString().take(6)}",
                    brushStyle = doodleBrush,
                    colorHex = doodleColorHex,
                    startMs = 0L,
                    endMs = project.durationMs,
                    points = points
                )
                updateProject(project.copy(doodleLayers = project.doodleLayers + newStroke))
                statusBanner = "2D Doodle Stroke Saved!"
            }
        )

        // 3. Playhead Scrubber & Transport Controls
        Slider(
            value = playbackMs.toFloat(),
            onValueChange = { playbackMs = it.toLong() },
            valueRange = 0f..maxOf(1000f, project.durationMs.toFloat()),
            colors = SliderDefaults.colors(thumbColor = AccentNeonMagenta, activeTrackColor = PrimaryElectricViolet),
            modifier = Modifier.height(26.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { isPlaying = !isPlaying }) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = GlowHighlight
                    )
                }
                Text(
                    text = "${String.format("%.1f", playbackMs / 1000.0)}s / ${String.format("%.1f", project.durationMs / 1000.0)}s",
                    color = PrimaryText,
                    fontSize = 11.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    val target = selectedClip ?: return@IconButton
                    if (playbackMs > target.startMs + 250L && playbackMs < target.endMs - 250L) {
                        val leftHalf = target.copy(endMs = playbackMs)
                        val rightHalf = target.copy(
                            clipId = "clip_${UUID.randomUUID().toString().take(6)}",
                            startMs = playbackMs
                        )
                        val newList = project.mainTrackClips.flatMap {
                            if (it.clipId == target.clipId) listOf(leftHalf, rightHalf) else listOf(it)
                        }
                        updateProject(project.copy(mainTrackClips = newList))
                        statusBanner = "Split clip at ${playbackMs}ms!"
                    } else {
                        statusBanner = "Move playhead inside clip to split"
                    }
                }) {
                    Icon(Icons.Default.ContentCut, contentDescription = "Split", tint = PrimaryText)
                }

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

            // 4. Scrollable 9-Tool Studio Bar
        val toolTabs = listOf(
            "Clips",
            "PiP",
            "Motions (1000+)",
            "Bone Rig",
            "3D Keyframes",
            "Text Pro",
            "Filters & Adjust",
            "Doodle & Stock",
            "Audio & Sync"
        )
        ScrollableTabRow(
            selectedTabIndex = activeToolTab,
            containerColor = SurfaceDark,
            contentColor = GlowHighlight,
            edgePadding = 4.dp
        ) {
            toolTabs.forEachIndexed { idx, label ->
                Tab(
                    selected = activeToolTab == idx,
                    onClick = { activeToolTab = idx },
                    text = { Text(label, fontSize = 11.sp, fontWeight = if (activeToolTab == idx) FontWeight.Bold else FontWeight.Normal) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // 5. Active Tool Panel
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceDark)
                .padding(10.dp)
        ) {
            when (activeToolTab) {
                // TAB 0: CLIPS (Add, Duplicate, Speed, Delete)
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { mainMediaPicker.launch(arrayOf("video/*", "image/*")) },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryElectricViolet),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Clips", fontSize = 12.sp)
                            }
                            if (selectedClip != null) {
                                OutlinedButton(
                                    onClick = {
                                        val start = project.mainTrackClips.maxOfOrNull { it.endMs } ?: 0L
                                        val dur = maxOf(1000L, selectedClip.endMs - selectedClip.startMs)
                                        val clone = selectedClip.copy(
                                            clipId = "clip_${UUID.randomUUID().toString().take(6)}",
                                            startMs = start,
                                            endMs = start + dur
                                        )
                                        updateProject(
                                            project.copy(
                                                durationMs = maxOf(project.durationMs, start + dur),
                                                mainTrackClips = project.mainTrackClips + clone
                                            )
                                        )
                                        statusBanner = "Duplicated clip!"
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Duplicate", color = GlowHighlight, fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val filtered = project.mainTrackClips.filterNot { it.clipId == selectedClip.clipId }
                                        updateProject(project.copy(mainTrackClips = filtered))
                                        selectedClipId = filtered.firstOrNull()?.clipId
                                        statusBanner = "Clip deleted"
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Delete", color = AccentNeonMagenta, fontSize = 11.sp)
                                }
                            }
                        }

                        if (selectedClip != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Speed:", color = MutedText, fontSize = 11.sp)
                                listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { spd ->
                                    FilterChip(
                                        selected = selectedClip.playbackSpeed == spd,
                                        onClick = {
                                            val updated = project.mainTrackClips.map {
                                                if (it.clipId == selectedClip.clipId) it.copy(playbackSpeed = spd) else it
                                            }
                                            updateProject(project.copy(mainTrackClips = updated))
                                            statusBanner = "Speed set to ${spd}x"
                                        },
                                        label = { Text("${spd}x", fontSize = 10.sp) }
                                    )
                                }
                            }
                        }

                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(project.mainTrackClips, key = { it.clipId }) { clip ->
                                val isSel = clip.clipId == selectedClip?.clipId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) ElevatedCard else BackgroundPitch)
                                        .border(if (isSel) 1.dp else 0.dp, AccentNeonMagenta, RoundedCornerShape(10.dp))
                                        .clickable { selectedClipId = clip.clipId }
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${clip.clipId} • ${(clip.endMs - clip.startMs) / 1000.0}s",
                                        color = PrimaryText,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "${clip.motionIn?.presetId ?: "No Motion"} • ${clip.filterStack.size} FX",
                                        color = GlowHighlight,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // TAB 1: PICTURE-IN-PICTURE (PiP)
                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { pipMediaPicker.launch(arrayOf("video/*", "image/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryElectricViolet)
                        ) {
                            Icon(Icons.Default.PictureInPictureAlt, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add Overlay Photo / Video (PiP)")
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(project.pipLayers, key = { it.clipId }) { pip ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ElevatedCard)
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("PiP Layer: ${pip.clipId}", color = PrimaryText, fontSize = 12.sp)
                                    IconButton(onClick = {
                                        updateProject(project.copy(pipLayers = project.pipLayers.filterNot { it.clipId == pip.clipId }))
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove PiP", tint = AccentNeonMagenta)
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 2: 3,000+ LIVE MOTIONS (1,000 In + 1,000 Out + 500 Loop + 500 Transitions)
                2 -> {
                    var motionCat by remember { mutableStateOf("IN") }
                                        val filteredMotions = remember(motionCat) {
                        ProceduralAssetRegistry.allMotions.filter { it.category == motionCat }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("IN" to "In (1000)", "OUT" to "Out (1000)", "LOOP" to "Loop (500)", "TRANSITION" to "Trans (500)").forEach { (cat, label) ->
                                FilterChip(
                                    selected = motionCat == cat,
                                    onClick = { motionCat = cat },
                                    label = { Text(label, fontSize = 10.sp) }
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(filteredMotions.take(120), key = { it.id }) { motion ->
                                FilterChip(
                                    selected = selectedClip?.motionIn?.presetId == motion.id || selectedClip?.motionLoop?.presetId == motion.id,
                                    onClick = {
                                        val target = selectedClip ?: return@FilterChip
                                        val updatedClips = project.mainTrackClips.map { clip ->
                                            if (clip.clipId == target.clipId) {
                                                when (motion.category) {
                                                    "IN" -> clip.copy(motionIn = VmxMotionTrigger(motion.id, motion.defaultDurationMs, "cubic_out"))
                                                    "OUT" -> clip.copy(motionOut = VmxMotionTrigger(motion.id, motion.defaultDurationMs, "cubic_in"))
                                                    "LOOP" -> clip.copy(motionLoop = VmxMotionLoop(motion.id, motion.intensity, true))
                                                    else -> clip.copy(transitionNext = VmxTransition(motion.id, motion.defaultDurationMs))
                                                }
                                            } else clip
                                        }
                                        updateProject(project.copy(mainTrackClips = updatedClips))
                                        playbackMs = target.startMs
                                        isPlaying = true
                                        statusBanner = "Live Previewing: ${motion.name}!"
                                    },
                                    label = { Text(motion.name, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }

                // TAB 3: 2D SKELETAL BONE RIGGING & BODY ANIMATOR
                3 -> {
                    val activeRig = project.boneRigs.firstOrNull()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val newRig = VmxBoneRigLayer(
                                        rigId = "rig_${UUID.randomUUID().toString().take(5)}",
                                        presetCycle = "DANCE_BOUNCE",
                                        startMs = 0L,
                                        endMs = project.durationMs
                                    )
                                    updateProject(project.copy(boneRigs = project.boneRigs + newRig))
                                    isPlaying = true
                                    statusBanner = "Added 2D Skeletal Body Rig!"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryElectricViolet)
                            ) {
                                Text("+ Add Character Rig", fontSize = 12.sp)
                            }
                            if (activeRig != null) {
                                OutlinedButton(onClick = {
                                    updateProject(project.copy(boneRigs = emptyList()))
                                    statusBanner = "Removed Bone Rig"
                                }) {
                                    Text("Clear Rigs", color = AccentNeonMagenta, fontSize = 11.sp)
                                }
                            }
                        }

                        if (activeRig != null) {
                            Text("Body Motion Cycle:", color = MutedText, fontSize = 11.sp)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("DANCE_BOUNCE", "WALK_CYCLE", "WAVE_HELLO", "IDLE_BREATHE", "HEAD_NOD", "KICK_FLIP")) { cycle ->
                                    FilterChip(
                                        selected = activeRig.presetCycle == cycle,
                                        onClick = {
                                            val updatedRigs = project.boneRigs.map { it.copy(presetCycle = cycle) }
                                            updateProject(project.copy(boneRigs = updatedRigs))
                                            isPlaying = true
                                            statusBanner = "Rig Action: $cycle"
                                        },
                                        label = { Text(cycle.replace("_", " "), fontSize = 10.sp) }
                                    )
                                }
                            }
                        }
                    }
                }

                // TAB 4: 3D PERSPECTIVE CAMERA & KEYFRAME GRAPH
                4 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("3D Perspective & Keyframes at ${playbackMs}ms", color = MutedText, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = {
                                    val target = selectedClip ?: return@Button
                                    val localT = (playbackMs - target.startMs).coerceAtLeast(0L)
                                    val kf = VmxKeyframe(
                                        timeMs = localT,
                                        scale = 1.25f,
                                        rotationY = 22f,
                                        rotationX = 10f,
                                        easing = "BOUNCE"
                                    )
                                    val updated = project.mainTrackClips.map {
                                        if (it.clipId == target.clipId) it.copy(keyframes = it.keyframes + kf) else it
                                    }
                                    updateProject(project.copy(mainTrackClips = updated))
                                    statusBanner = "Added 3D Keyframe at ${localT}ms!"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AccentNeonMagenta)
                            ) {
                                Text("+ Add 3D Keyframe", fontSize = 11.sp)
                            }
                            if (selectedClip != null) {
                                OutlinedButton(onClick = {
                                    val updated = project.mainTrackClips.map {
                                        if (it.clipId == selectedClip.clipId) {
                                            it.copy(rotationY = (it.rotationY + 25f) % 360f, rotationX = 12f)
                                        } else it
                                    }
                                    updateProject(project.copy(mainTrackClips = updated))
                                    statusBanner = "Tilted 3D Plane!"
                                }) {
                                    Text("3D Tilt Plane", color = GlowHighlight, fontSize = 11.sp)
                                }
                            }
                        }
                        Text(
                            text = "Keyframes on Clip: ${selectedClip?.keyframes?.size ?: 0}",
                            color = PrimaryText,
                            fontSize = 12.sp
                        )
                    }
                }
                     // TAB 5: TEXT PRO STUDIO (Edit Text, 500 Fonts, 220 Colors, Borders, 1000+ Animations & Offline TTS)
                5 -> {
                    val activeText = project.textLayers.find { it.textId == selectedTextId }
                        ?: project.textLayers.firstOrNull()
                    var textInput by remember(activeText?.textId) {
                        mutableStateOf(activeText?.content ?: "VEMOTRIX")
                    }

                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = textInput,
                                onValueChange = { newVal ->
                                    textInput = newVal
                                    if (activeText != null) {
                                        val updated = project.textLayers.map {
                                            if (it.textId == activeText.textId) it.copy(content = newVal) else it
                                        }
                                        updateProject(project.copy(textLayers = updated))
                                    }
                                },
                                label = { Text("Edit Text / TTS Script", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            Button(
                                onClick = {
                                    val newLayer = VmxTextLayer(
                                        textId = "txt_${UUID.randomUUID().toString().take(6)}",
                                        content = textInput.ifBlank { "VEMOTRIX" },
                                        startMs = playbackMs,
                                        endMs = minOf(project.durationMs, playbackMs + 4000L)
                                    )
                                    updateProject(project.copy(textLayers = project.textLayers + newLayer))
                                    selectedTextId = newLayer.textId
                                    statusBanner = "Added Styled Text!"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryElectricViolet)
                            ) {
                                Text("+ Add", fontSize = 11.sp)
                            }
                        }

                        // 500 Fonts Selector
                        Text("Fonts (500 Studio Styles)", color = MutedText, fontSize = 10.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ProceduralAssetRegistry.allFonts500.take(40)) { font ->
                                FilterChip(
                                    selected = activeText?.fontId == font.id,
                                    onClick = {
                                        val target = activeText ?: return@FilterChip
                                        val updated = project.textLayers.map {
                                            if (it.textId == target.textId) it.copy(fontId = font.id, fontName = font.name) else it
                                        }
                                        updateProject(project.copy(textLayers = updated))
                                        statusBanner = "Font: ${font.name}"
                                    },
                                    label = { Text(font.name, fontSize = 10.sp) }
                                )
                            }
                        }

                        // 220 Curated Colors Selector
                        Text("Text Color (220+ Neon & Solid)", color = MutedText, fontSize = 10.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ProceduralAssetRegistry.curatedColors220.take(36)) { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(1.dp, Color.White, CircleShape)
                                        .clickable {
                                            val target = activeText ?: return@clickable
                                            val updated = project.textLayers.map {
                                                if (it.textId == target.textId) it.copy(colorHex = hex) else it
                                            }
                                            updateProject(project.copy(textLayers = updated))
                                        }
                                )
                            }
                        }

                        // Text Border, Box & Offline TTS Row
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = {
                                val target = activeText ?: return@OutlinedButton
                                val nextStroke = if (target.strokeWidth > 0f) 0f else 2.5f
                                val updated = project.textLayers.map {
                                    if (it.textId == target.textId) it.copy(strokeWidth = nextStroke) else it
                                }
                                updateProject(project.copy(textLayers = updated))
                                statusBanner = "Toggled Text Border"
                            }) {
                                Text("Border", color = GlowHighlight, fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = {
                                ttsEngine.previewSpeech(textInput)
                                statusBanner = "Speaking Offline TTS..."
                            }) {
                                Text("Speak TTS", color = AccentNeonMagenta, fontSize = 11.sp)
                            }
                            if (activeText != null) {
                                OutlinedButton(onClick = {
                                    updateProject(project.copy(textLayers = project.textLayers.filterNot { it.textId == activeText.textId }))
                                    selectedTextId = null
                                }) {
                                    Text("Delete", color = MutedText, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // TAB 6: 10,000+ FILTERS, MANUAL ADJUST SLIDERS & BORDERS
                6 -> {
                    val adj = selectedClip?.colorAdjust ?: VmxColorAdjust()
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("10,000+ Stackable LUTs & Shaders", color = MutedText, fontSize = 10.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items((0 until 40).toList()) { idx ->
                                val preset = ProceduralAssetRegistry.getFilterByIndex(idx * 250)
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val target = selectedClip ?: return@FilterChip
                                        val updated = project.mainTrackClips.map {
                                            if (it.clipId == target.clipId) {
                                                it.copy(filterStack = it.filterStack + VmxFilterItem(preset.category, preset.id, 0.85f))
                                            } else it
                                        }
                                        updateProject(project.copy(mainTrackClips = updated))
                                        statusBanner = "Applied ${preset.name}"
                                    },
                                    label = { Text(preset.name, fontSize = 10.sp) }
                                )
                            }
                        }

                        if (selectedClip != null) {
                            Text("Brightness: ${String.format("%.2f", adj.brightness)}", color = PrimaryText, fontSize = 10.sp)
                            Slider(
                                value = adj.brightness,
                                onValueChange = { v ->
                                    val updated = project.mainTrackClips.map {
                                        if (it.clipId == selectedClip.clipId) it.copy(colorAdjust = adj.copy(brightness = v)) else it
                                    }
                                    updateProject(project.copy(mainTrackClips = updated))
                                },
                                valueRange = -0.4f..0.4f,
                                modifier = Modifier.height(22.dp)
                            )

                            Text("Contrast: ${String.format("%.2f", adj.contrast)}", color = PrimaryText, fontSize = 10.sp)
                            Slider(
                                value = adj.contrast,
                                onValueChange = { v ->
                                                           val updated = project.mainTrackClips.map {
                                        if (it.clipId == selectedClip.clipId) it.copy(colorAdjust = adj.copy(contrast = v)) else it
                                    }
                                    updateProject(project.copy(mainTrackClips = updated))
                                },
                                valueRange = 0.6f..1.6f,
                                modifier = Modifier.height(22.dp)
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    val nextBorder = if (selectedClip.borderWidth > 0f) 0f else 4f
                                    val updated = project.mainTrackClips.map {
                                        if (it.clipId == selectedClip.clipId) it.copy(borderWidth = nextBorder) else it
                                    }
                                    updateProject(project.copy(mainTrackClips = updated))
                                    statusBanner = "Toggled Neon Clip Border"
                                }) {
                                    Text("Toggle Clip Border", color = GlowHighlight, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // TAB 7: 2D DOODLE BRUSHES & OFFLINE STOCK BACKDROPS
                7 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Drag finger on stage above to draw 2D Neon Doodle!", color = AccentNeonMagenta, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("NEON_PLASMA", "SOLID").forEach { br ->
                                FilterChip(
                                    selected = doodleBrush == br,
                                    onClick = { doodleBrush = br },
                                    label = { Text(br.replace("_", " "), fontSize = 10.sp) }
                                )
                            }
                            OutlinedButton(onClick = {
                                updateProject(project.copy(doodleLayers = emptyList()))
                                statusBanner = "Cleared Doodles"
                            }) {
                                Text("Clear", color = MutedText, fontSize = 10.sp)
                            }
                        }

                        Text("Add Built-in Offline Stock Backdrop:", color = MutedText, fontSize = 11.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ProceduralAssetRegistry.stockBackdrops) { stock ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val start = project.mainTrackClips.maxOfOrNull { it.endMs } ?: 0L
                                        val stockClip = VmxMediaClip(
                                            clipId = "stock_${UUID.randomUUID().toString().take(5)}",
                                            stockBackdropId = stock.id,
                                            startMs = start,
                                            endMs = start + 4000L
                                        )
                                        updateProject(
                                            project.copy(
                                                durationMs = maxOf(project.durationMs, start + 4000L),
                                                mainTrackClips = project.mainTrackClips + stockClip
                                            )
                                        )
                                        selectedClipId = stockClip.clipId
                                        statusBanner = "Added Stock: ${stock.name}"
                                    },
                                    label = { Text(stock.name, fontSize = 10.sp) }
                                )
                            }
                        }
                    }
                }

                // TAB 8: AUDIO & BEAT-DNA CUSTOM SONG AUTO-SYNC
                8 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Current Audio: ${project.audio.customAudioName ?: "Official Template Beat (${project.audio.bpm} BPM)"}",
                            color = PrimaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = { customAudioPicker.launch(arrayOf("audio/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentNeonMagenta)
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Import My Song & Sync Template Motions", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Beat-DNA scans your imported song and locks all template cuts & motions to your song's rhythm while keeping the exact template style!",
                            color = MutedText,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

                            
