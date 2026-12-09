package com.thivyanstudios.hark.presentation.common

import android.content.Context
import android.content.Intent
import com.thivyanstudios.hark.R

/** Opens the system share sheet for a piece of text. */
fun Context.shareText(text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_TEXT, text)
        type = "text/plain"
    }
    startActivity(Intent.createChooser(send, getString(R.string.share_transcription_title)))
}
