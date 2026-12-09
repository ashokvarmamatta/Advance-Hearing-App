package com.thivyanstudios.hark.domain.usecase

import com.thivyanstudios.hark.domain.StreamingController

class ToggleStreamingUseCase {
    sealed interface Result {
        data object Started : Result
        data object Stopped : Result
        /** Live mode needs an output device; transcript mode does not (it plays nothing). */
        data object NoOutput : Result
        data object ServiceUnavailable : Result
    }

    operator fun invoke(controller: StreamingController?, transcriptMode: Boolean): Result {
        controller ?: return Result.ServiceUnavailable
        if (controller.isStreaming.value) {
            controller.stopStreaming()
            return Result.Stopped
        }
        if (!transcriptMode && !controller.currentOutput.value.isConnected) return Result.NoOutput
        controller.startStreaming()
        return Result.Started
    }
}
