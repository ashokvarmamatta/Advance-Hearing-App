package com.thivyanstudios.hark.presentation.common

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

/**
 * Returns a setter for a slider: every value is accepted at once, but only the newest pending one
 * is written. A drag produces ~60 values a second; writing each to DataStore queued 60 disk
 * writes a second and made the engine settings lag behind the finger. With this, at most one write
 * is in flight and the one after it is always the latest value.
 */
fun <T> CoroutineScope.latestWriter(write: suspend (T) -> Unit): (T) -> Unit {
    val pending = MutableSharedFlow<T>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    launch { pending.collect { write(it) } }
    return { pending.tryEmit(it) }
}
