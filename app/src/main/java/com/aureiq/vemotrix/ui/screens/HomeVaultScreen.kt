package com.aureiq.vemotrix.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aureiq.vemotrix.engine.VmxProject
import com.aureiq.vemotrix.legal.LegalAndAdminDocs
import com.aureiq.vemotrix.ui.theme.*

@Composable
fun HomeVaultScreen(
    drafts: List<VmxProject>,
    templates: List<VmxProject>,
    isAdminUnlocked: Boolean,
    onAdminUnlockSuccess: () -> Unit,
    onCreateNewProject: (String, String) -> Unit,
    onOpenProject: (VmxProject) -> Unit,
    onDuplicateProject: (VmxProject) -> Unit,
    onDeleteProject: (VmxProject) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Projects, 1 = Templates, 2 = Legal/About
    var showNewDialog by remember { mutableStateOf(false) }
    var logoTapCount by remember { mutableIntStateOf(0) }
    var showPinDialog by remember { mutableStateOf(false) }
    var legalSheetText by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundPitch)
            .padding(16.dp)
    ) {
        // Top Brand Header (Tap logo 7x to unlock Admin Creator Mode)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.clickable {
                    logoTapCount++
                    if (logoTapCount >= 7 && !isAdminUnlocked) {
                        logoTapCount = 0
                        showPinDialog = true
                    }
                }
            ) {
                Text(
                    text = "VEMOTRIX",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    color = GlowHighlight
                )
                Text(
                    text = if (isAdminUnlocked) "ADMIN CREATOR MODE ACTIVE" else "100% Offline • Zero Watermark",
                    fontSize = 12.sp,
                    color = if (isAdminUnlocked) AccentNeonMagenta else MutedText,
                    fontWeight = if (isAdminUnlocked) FontWeight.Bold else FontWeight.Normal
                )
            }

            Button(
                onClick = { showNewDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryElectricViolet),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("New Edit", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(16.dp))

        // Navigation Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SurfaceDark,
            contentColor = GlowHighlight
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("My Projects (${drafts.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Templates (${templates.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Legal & Info") })
        }

        Spacer(Modifier.height(14.dp))

        when (selectedTab) {
            0 -> ProjectListSection(
                items = drafts,
                emptyMessage = "No saved drafts yet. Tap '+ New Edit' to start creating offline!",
                onOpen = onOpenProject,
                onDuplicate = onDuplicateProject,
                onDelete = onDeleteProject
            )
            1 -> ProjectListSection(
                items = templates,
                emptyMessage = "No .vmx templates cached yet. Unlock Admin Mode or import a .vmx file!",
                onOpen = { template -> onDuplicateProject(template) },
                onDuplicate = onDuplicateProject,
                onDelete = onDeleteProject
            )
            2 -> LegalAndAboutSection(
                isAdminUnlocked = isAdminUnlocked,
                onOpenTerms = { legalSheetText = "Terms of Use" to LegalAndAdminDocs.TERMS_OF_USE },
                onOpenPrivacy = { legalSheetText = "Privacy Policy" to LegalAndAdminDocs.PRIVACY_POLICY }
            )
        }
    }
    // New Project Dialog
    if (showNewDialog) {
        var titleInput by remember { mutableStateOf("Viral Edit #${drafts.size + 1}") }
        var ratio by remember { mutableStateOf("9:16") }

        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            containerColor = ElevatedCard,
            title = { Text("Create Offline Project", color = PrimaryText, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Project Name") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("9:16", "16:9", "1:1").forEach { option ->
                            FilterChip(
                                selected = ratio == option,
                                onClick = { ratio = option },
                                label = { Text(option) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNewDialog = false
                        onCreateNewProject(titleInput.ifBlank { "Untitled Edit" }, ratio)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentNeonMagenta)
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false }) { Text("Cancel", color = MutedText) }
            }
        )
    }

    // Secret Admin PIN Dialog
    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = ElevatedCard,
            title = { Text("Creator Admin Unlock", color = AccentNeonMagenta, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter secret developer PIN to unlock .vmx template exporting:", color = MutedText, fontSize = 13.sp)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it; pinError = false },
                        label = { Text("Secret PIN") },
                        singleLine = true
                    )
                    if (pinError) {
                        Text("Incorrect PIN.", color = AccentNeonMagenta, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pinInput == LegalAndAdminDocs.ADMIN_CREATOR_PIN) {
                            showPinDialog = false
                            onAdminUnlockSuccess()
                        } else {
                            pinError = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryElectricViolet)
                ) {
                    Text("Unlock")
                }
            }
        )
    }

    // Offline Legal Document Viewer
    legalSheetText?.let { (docTitle, docBody) ->
        AlertDialog(
            onDismissRequest = { legalSheetText = null },
            containerColor = ElevatedCard,
            title = { Text(docTitle, color = GlowHighlight, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    item { Text(docBody.trim(), color = PrimaryText, fontSize = 13.sp) }
                }
            },
            confirmButton = {
                Button(onClick = { legalSheetText = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ProjectListSection(
    items: List<VmxProject>,
    emptyMessage: String,
    onOpen: (VmxProject) -> Unit,
    onDuplicate: (VmxProject) -> Unit,
    onDelete: (VmxProject) -> Unit
) {
    if (items.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceDark)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(emptyMessage, color = MutedText, fontSize = 14.sp)
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items, key = { it.projectId }) { project ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ElevatedCard)
                        .border(1.dp, PrimaryElectricViolet.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .clickable { onOpen(project) }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.MovieCreation, contentDescription = null, tint = GlowHighlight)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(project.title, color = PrimaryText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Aspect ${project.aspectRatio} • ${project.mainTrackClips.size} Clips", color = MutedText, fontSize = 12.sp)
                        }
                    }
                    Row {
                        IconButton(onClick = { onDuplicate(project) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate", tint = GlowHighlight)
                        }
                        IconButton(onClick = { onDelete(project) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AccentNeonMagenta)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegalAndAboutSection(
    isAdminUnlocked: Boolean,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceDark)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = GlowHighlight)
            Spacer(Modifier.width(8.dp))
            Text("VEMOTRIX Offline Studio", color = PrimaryText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Text(
            "100% offline video & motion engine. Zero watermarks, zero cloud uploads, and zero tracking.",
            color = MutedText,
            fontSize = 13.sp
        )
        Button(
            onClick = onOpenTerms,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = ElevatedCard)
        ) {
            Icon(Icons.Default.Gavel, contentDescription = null, tint = GlowHighlight)
            Spacer(Modifier.width(8.dp))
            Text("Read Terms of Use", color = PrimaryText)
        }
        Button(
            onClick = onOpenPrivacy,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = ElevatedCard)
        ) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = AccentNeonMagenta)
            Spacer(Modifier.width(8.dp))
            Text("Read Privacy Policy", color = PrimaryText)
        }
        if (isAdminUnlocked) {
            Text(
                "Creator Admin Mode is active. Open any project to export .vmx templates.",
                color = AccentNeonMagenta,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
