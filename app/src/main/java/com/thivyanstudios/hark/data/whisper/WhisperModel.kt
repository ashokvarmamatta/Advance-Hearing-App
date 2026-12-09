package com.thivyanstudios.hark.data.whisper

import androidx.annotation.StringRes

data class WhisperModel(
    val id: String,
    val name: String,
    @StringRes val descriptionRes: Int,
    val url: String,
    /** Exact size of the published file, in bytes. */
    val sizeBytes: Long,
    /** SHA-256 of the published file (Hugging Face LFS oid), lowercase hex. */
    val sha256: String = "",
    val isAsset: Boolean = false
) {
    val fileName: String get() = if (isAsset) id else "$id.bin"
}
