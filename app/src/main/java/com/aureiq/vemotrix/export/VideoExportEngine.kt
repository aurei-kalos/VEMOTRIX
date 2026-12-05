package com.aureiq.vemotrix.export

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File

enum class ExportResolution(val label: String, val heightPx: Int) {
    SD_480P("480p Fast", 480),
    HD_720P("720p WhatsApp/Social", 720),
    FHD_1080P("1080p TikTok/Reels Ultra", 1080),
    UHD_4K("4K YouTube Master", 2160)
}

class VideoExportEngine(private val context: Context) {

    private var activeTransformer: Transformer? = null

    /**
     * Exports a 100% watermark-free MP4 video directly to the user's Movies/VEMOTRIX folder.
     */
    @OptIn(UnstableApi::class)
    fun exportVideoMp4(
        clipUris: List<Uri>,
        resolution: ExportResolution = ExportResolution.FHD_1080P,
        audioOnly: Boolean = false,
        outputFileName: String = "VEMOTRIX_${System.currentTimeMillis()}.mp4",
        onSuccess: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        if (clipUris.isEmpty()) {
            onError("Add at least one video or photo clip before exporting.")
            return
        }

        val moviesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
        val vemotrixDir = File(moviesDir, "VEMOTRIX").apply { mkdirs() }
        val outputFile = File(vemotrixDir, outputFileName)

        val editedItems = clipUris.map { uri ->
            val mediaItem = MediaItem.fromUri(uri)
            val videoEffects = if (audioOnly) {
                emptyList()
            } else {
                listOf(Presentation.createForHeight(resolution.heightPx))
            }

            EditedMediaItem.Builder(mediaItem)
                .setRemoveVideo(audioOnly)
                .setEffects(Effects(emptyList(), videoEffects))
                .build()
        }

        val sequence = EditedMediaItemSequence(editedItems)
        val composition = Composition.Builder(listOf(sequence)).build()

        val transformerBuilder = Transformer.Builder(context)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    onSuccess(outputFile)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    onError(exportException.localizedMessage ?: "Export failed")
                }
            })

        if (!audioOnly) {
            transformerBuilder.setVideoMimeType(MimeTypes.VIDEO_H264)
        }
        transformerBuilder.setAudioMimeType(MimeTypes.AUDIO_AAC)

        val transformer = transformerBuilder.build()
        activeTransformer = transformer
        transformer.start(composition, outputFile.absolutePath)
    }

    fun cancelExport() {
        activeTransformer?.cancel()
        activeTransformer = null
    }
}
