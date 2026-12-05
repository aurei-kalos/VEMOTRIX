package com.aureiq.vemotrix

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import com.aureiq.vemotrix.engine.VmxAudioConfig
import com.aureiq.vemotrix.engine.VmxMediaClip
import com.aureiq.vemotrix.engine.VmxMotionLoop
import com.aureiq.vemotrix.engine.VmxMotionTrigger
import com.aureiq.vemotrix.engine.VmxProject
import com.aureiq.vemotrix.storage.ProjectStorageVault
import com.aureiq.vemotrix.ui.screens.EditorStudioScreen
import com.aureiq.vemotrix.ui.screens.HomeVaultScreen
import com.aureiq.vemotrix.ui.theme.VemotrixTheme

class MainActivity : ComponentActivity() {

    private lateinit var vault: ProjectStorageVault

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vault = ProjectStorageVault(this)

        // Seed 1 starter official .vmx template on first launch so users can test right away
        if (vault.listTemplates().isEmpty()) {
            vault.saveProject(createStarterTemplate())
        }

        // Check if the user opened VEMOTRIX by tapping a .vmx or .vmxproj file
        val incomingProject = readIncomingProjectFromIntent(intent)

        setContent {
            VemotrixTheme {
                var activeProject by remember { mutableStateOf(incomingProject) }
                var drafts by remember { mutableStateOf(vault.listDraftProjects()) }
                var templates by remember { mutableStateOf(vault.listTemplates()) }
                var isAdminUnlocked by remember { mutableStateOf(false) }

                fun refreshLists() {
                    drafts = vault.listDraftProjects()
                    templates = vault.listTemplates()
                }

                val currentEdit = activeProject
                if (currentEdit == null) {
                    HomeVaultScreen(
                        drafts = drafts,
                        templates = templates,
                        isAdminUnlocked = isAdminUnlocked,
                        onAdminUnlockSuccess = { isAdminUnlocked = true },
                        onCreateNewProject = { title, ratio ->
                            val created = vault.createNewBlankProject(title, ratio)
                            refreshLists()
                            activeProject = created
                        },
                        onOpenProject = { proj ->
                            activeProject = proj
                        },
                        onDuplicateProject = { source ->
                            val cloned = vault.duplicateAsDraft(source)
                            refreshLists()
                            activeProject = cloned
                        },
                        onDeleteProject = { target ->
                            vault.deleteProject(target)
                            refreshLists()
                        }
                    )
                } else {
                    EditorStudioScreen(
                        initialProject = currentEdit,
                        isAdminUnlocked = isAdminUnlocked,
                        onAutoSaveProject = { updated ->
                            vault.saveProject(updated)
                            refreshLists()
                        },
                        onExportOfficialVmx = { officialTemplate ->
                            vault.saveProject(officialTemplate)
                            refreshLists()
                        },
                        onBackToHome = {
                            refreshLists()
                            activeProject = null
                        }
                    )
                }
            }
        }
    }

    private fun readIncomingProjectFromIntent(intent: Intent?): VmxProject? {
        val uri = intent?.data ?: return null
        return runCatching {
            val rawText = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!rawText.isNullOrBlank()) vault.importFromJson(rawText) else null
        }.getOrNull()
    }

    private fun createStarterTemplate(): VmxProject {
        return VmxProject(
            projectId = "vmx_neon_velocity_001",
            title = "Neon Velocity Drop (Official)",
            isOfficialTemplate = true,
            aspectRatio = "9:16",
            fps = 60,
            durationMs = 4000L,
            audio = VmxAudioConfig(
                bpm = 140,
                beatMarkersMs = listOf(0L, 428L, 857L, 1285L, 1714L, 2142L, 2571L, 3000L, 3428L, 3857L)
            ),
            mainTrackClips = listOf(
                VmxMediaClip(
                    clipId = "slot_1_drop",
                    startMs = 0L,
                    endMs = 2000L,
                    motionIn = VmxMotionTrigger("in_spin_360", 450L, "cubic_out"),
                    motionLoop = VmxMotionLoop("loop_heartbeat_8", 0.75f, true)
                ),
                VmxMediaClip(
                    clipId = "slot_2_whip",
                    startMs = 2000L,
                    endMs = 4000L,
                    motionIn = VmxMotionTrigger("in_whip_left", 300L, "expo_out")
                )
            )
        )
    }
}
