package com.aureiq.vemotrix.storage

import android.content.Context
import com.aureiq.vemotrix.engine.VmxProject
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class ProjectStorageVault(context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    // Private offline folders inside the user's device
    private val draftsDir = File(context.filesDir, "vemotrix_drafts").apply { mkdirs() }
    private val templatesDir = File(context.filesDir, "vemotrix_templates").apply { mkdirs() }

    /**
     * Auto-saves any project or draft to local offline storage (.vmxproj).
     */
    fun saveProject(project: VmxProject): VmxProject {
        val updated = project.copy(lastModifiedMs = System.currentTimeMillis())
        val targetDir = if (updated.isOfficialTemplate) templatesDir else draftsDir
        val extension = if (updated.isOfficialTemplate) ".vmx" else ".vmxproj"
        val file = File(targetDir, "${updated.projectId}$extension")
        file.writeText(json.encodeToString(updated))
        return updated
    }

    /**
     * Loads all saved offline user drafts sorted by newest first.
     */
    fun listDraftProjects(): List<VmxProject> {
        return draftsDir.listFiles { file -> file.extension == "vmxproj" }
            ?.mapNotNull { file ->
                runCatching { json.decodeFromString<VmxProject>(file.readText()) }.getOrNull()
            }
            ?.sortedByDescending { it.lastModifiedMs }
            ?: emptyList()
    }

    /**
     * Loads all saved or downloaded offline .vmx templates.
     */
    fun listTemplates(): List<VmxProject> {
        return templatesDir.listFiles { file -> file.extension == "vmx" }
            ?.mapNotNull { file ->
                runCatching { json.decodeFromString<VmxProject>(file.readText()) }.getOrNull()
            }
            ?.sortedByDescending { it.lastModifiedMs }
            ?: emptyList()
    }

    /**
     * Creates a brand-new blank offline project ready for editing.
     */
    fun createNewBlankProject(title: String = "Untitled Edit", aspectRatio: String = "9:16"): VmxProject {
        val newProj = VmxProject(
            projectId = "proj_${UUID.randomUUID().toString().take(8)}",
            title = title,
            aspectRatio = aspectRatio,
            lastModifiedMs = System.currentTimeMillis()
        )
        return saveProject(newProj)
    }

    /**
     * Duplicates an existing project or creates an editable draft from a .vmx template.
     */
    fun duplicateAsDraft(source: VmxProject, newTitle: String = "${source.title} (Copy)"): VmxProject {
        val copyProj = source.copy(
            projectId = "proj_${UUID.randomUUID().toString().take(8)}",
            title = newTitle,
            isOfficialTemplate = false,
            lastModifiedMs = System.currentTimeMillis()
        )
        return saveProject(copyProj)
    }

    /**
     * Deletes a draft or template permanently from local storage.
     */
    fun deleteProject(project: VmxProject): Boolean {
        val targetDir = if (project.isOfficialTemplate) templatesDir else draftsDir
        val extension = if (project.isOfficialTemplate) ".vmx" else ".vmxproj"
        val file = File(targetDir, "${project.projectId}$extension")
        return if (file.exists()) file.delete() else false
    }

    /**
     * Exports raw JSON string for sharing .vmxproj or .vmx files anywhere offline.
     */
    fun exportRawJson(project: VmxProject): String {
        return json.encodeToString(project)
    }

    /**
     * Imports a .vmx template or .vmxproj backup shared by another user.
     */
    fun importFromJson(rawJson: String): VmxProject? {
        return runCatching {
            val imported = json.decodeFromString<VmxProject>(rawJson)
            saveProject(imported)
        }.getOrNull()
    }
}
