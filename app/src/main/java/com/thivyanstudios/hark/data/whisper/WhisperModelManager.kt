package com.thivyanstudios.hark.data.whisper

import android.content.Context
import com.thivyanstudios.hark.R
import com.thivyanstudios.hark.core.AppDispatchers
import com.thivyanstudios.hark.core.log.HarkLog
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/**
 * Whisper model catalogue, download and delete.
 *
 * Downloads use java.net.HttpURLConnection: one GET of a public file is all the app does on the
 * network, which does not justify an HTTP client library (OkHttp was removed for size; see
 * docs/adr/0002-no-http-client-library.md). A download writes to `<model>.part`, checks the byte
 * count against Content-Length and only then renames it into place, so a crash, a dropped
 * connection or a full disk never leaves a truncated file that looks like a model.
 */
class WhisperModelManager(
    private val context: Context,
    private val dispatchers: AppDispatchers,
) {
    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _modelStoreUpdateTrigger = MutableStateFlow(System.currentTimeMillis())
    val modelStoreUpdateTrigger: StateFlow<Long> = _modelStoreUpdateTrigger.asStateFlow()

    private fun notifyModelStoreChanged() {
        _modelStoreUpdateTrigger.value = System.currentTimeMillis()
    }

    val availableModels = listOf(
        WhisperModel(
            id = "ggml-base-q8_0",
            name = "Base (Standard)",
            descriptionRes = R.string.model_desc_base,
            url = "$MODEL_REPO/ggml-base-q8_0.bin",
            sizeBytes = 81_768_585L,
            sha256 = "c577b9a86e7e048a0b7eada054f4dd79a56bbfa911fbdacf900ac5b567cbb7d9",
        ),
        WhisperModel(
            id = "ggml-tiny.en-q8_0",
            name = "Tiny (Fastest)",
            descriptionRes = R.string.model_desc_tiny_en,
            url = "$MODEL_REPO/ggml-tiny.en-q8_0.bin",
            sizeBytes = 43_550_795L,
            sha256 = "5bc2b3860aa151a4c6e7bb095e1fcce7cf12c7b020ca08dcec0c6d018bb7dd94",
        ),
        WhisperModel(
            id = "ggml-base.en-q8_0",
            name = "Base English (Improved)",
            descriptionRes = R.string.model_desc_base_en,
            url = "$MODEL_REPO/ggml-base.en-q8_0.bin",
            sizeBytes = 81_781_811L,
            sha256 = "a4d4a0768075e13cfd7e19df3ae2dbc4a68d37d36a7dad45e8410c9a34f8c87e",
        ),
        WhisperModel(
            id = "ggml-large-v3-turbo-q5_0",
            name = "Turbo (Flagship Only)",
            descriptionRes = R.string.model_desc_turbo,
            url = "$MODEL_REPO/ggml-large-v3-turbo-q5_0.bin",
            sizeBytes = 574_041_195L,
            sha256 = "394221709cd5ad1f40c46e6031ca61bce88931e6e088c188294c6d5a55ffa7e2",
        )
    )

    fun modelFile(model: WhisperModel): File = File(context.filesDir, model.fileName)

    fun isModelDownloaded(model: WhisperModel): Boolean {
        if (model.isAsset) return true
        val file = modelFile(model)
        // Only verified downloads are renamed into place. The exact size also rejects a file
        // left by versions before the .part scheme. (Hashing a 550 MB file on every check would
        // cost seconds; the hash is checked once, when the file arrives.)
        return file.exists() && file.length() == model.sizeBytes
    }

    fun anyModelDownloaded(): Boolean = availableModels.any { isModelDownloaded(it) }

    suspend fun downloadModel(model: WhisperModel): Boolean = withContext(dispatchers.io) {
        if (model.isAsset || isModelDownloaded(model)) return@withContext true
        if (_downloadProgress.value.containsKey(model.id)) return@withContext false // already running

        val target = modelFile(model)
        val part = File(target.path + ".part")
        _downloadProgress.update { it + (model.id to 0f) }
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(model.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true // Hugging Face redirects to its CDN (same scheme)
            }
            if (connection.responseCode !in 200..299) {
                throw IOException("HTTP ${connection.responseCode}")
            }
            var lastReported = 0f
            val ctx = coroutineContext   // the progress lambda is not suspending; capture it here
            val read = connection.inputStream.use { input ->
                part.outputStream().buffered(64 * 1024).use { output ->
                    copyVerified(input, output, model.sizeBytes, model.sha256) { p ->
                        ctx.ensureActive() // leaving the screen cancels cleanly
                        // ~100 updates per download instead of one per block.
                        if (p - lastReported >= 0.01f) {
                            lastReported = p
                            _downloadProgress.update { it + (model.id to p) }
                        }
                    }
                }
            }
            if (!part.renameTo(target)) throw IOException("Could not move ${part.name} into place")
            HarkLog.i(TAG, "Downloaded model: ${model.name} ($read bytes)")
            notifyModelStoreChanged()
            true
        } catch (e: Exception) {
            HarkLog.e(TAG, "Failed to download model: ${model.name}", e)
            part.delete()
            if (e is kotlinx.coroutines.CancellationException) throw e
            false
        } finally {
            connection?.disconnect()
            _downloadProgress.update { it - model.id }
        }
    }

    fun deleteModel(modelId: String): Boolean {
        val model = availableModels.find { it.id == modelId } ?: return false
        if (model.isAsset) return false
        val file = modelFile(model)
        File(file.path + ".part").delete()
        val deleted = file.exists() && file.delete()
        if (deleted) notifyModelStoreChanged()
        return deleted
    }

    private companion object {
        const val TAG = "WhisperModelManager"
        // Pinned to one commit of the model repo, so a file can never change under its hash.
        const val MODEL_REPO =
            "https://huggingface.co/ggerganov/whisper.cpp/resolve/5359861c739e955e79d9a303bcbc70fb988958b1"
    }
}
