package com.thivyanstudios.hark.core.log

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.util.Log
import java.io.BufferedWriter
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Logcat + a session log file the user can share from Settings.
 *
 * The file is written on one background thread through a writer that stays open, so a log call
 * costs the caller a queue insert. The previous version opened, wrote and closed the file on the
 * calling thread for every line, which put disk I/O on the main thread and the audio-control paths.
 */
object HarkLog {
    private const val TAG = "HarkLog"
    private const val LOG_FILE_NAME = "hark_session_log.txt"

    private val io = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "HarkLog").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }
    }
    // Only touched on the io thread.
    private var writer: BufferedWriter? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    @Volatile private var logFile: File? = null

    fun init(context: Context) {
        val file = File(context.filesDir, LOG_FILE_NAME)
        logFile = file
        val airplane = Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        io.execute {
            runCatching {
                writer?.close()
                writer = BufferedWriter(FileWriter(file, false))
            }.onFailure { Log.e(TAG, "Cannot open log file", it) }
        }
        // Flush a few times a second instead of after every line.
        io.scheduleWithFixedDelay({ runCatching { writer?.flush() } }, 500, 500, TimeUnit.MILLISECONDS)
        i(TAG, "Logger initialized. New session started.")
        i(
            TAG,
            "--- System Info ---\nDevice: ${Build.MANUFACTURER} ${Build.MODEL}\n" +
                "Android Version: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n" +
                "Airplane Mode: ${if (airplane) "On" else "Off"}\n-------------------"
        )
    }

    fun d(tag: String, message: String) { Log.d(tag, message); write("DEBUG", tag, message) }
    fun i(tag: String, message: String) { Log.i(tag, message); write("INFO", tag, message) }
    fun w(tag: String, message: String) { Log.w(tag, message); write("WARN", tag, message) }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        Log.e(tag, message, throwable)
        write("ERROR", tag, if (throwable != null) "$message\n${Log.getStackTraceString(throwable)}" else message)
    }

    private fun write(level: String, tag: String, message: String) {
        if (logFile == null) return
        val time = System.currentTimeMillis()
        io.execute {
            val w = writer ?: return@execute
            runCatching {
                w.append('[').append(dateFormat.format(Date(time))).append("] ")
                    .append(level).append('/').append(tag).append(": ").append(message).append('\n')
            }
        }
    }

    /** The log file with everything logged so far flushed to it; null if logging never started. */
    fun getLogFile(): File? {
        val file = logFile ?: return null
        runCatching { io.submit { writer?.flush() }.get(2, TimeUnit.SECONDS) }
        return file.takeIf { it.exists() }
    }
}
