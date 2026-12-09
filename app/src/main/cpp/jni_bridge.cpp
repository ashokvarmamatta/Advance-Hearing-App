#include <jni.h>
#include "hark_audio_engine.h"
#include <vector>

extern "C"
JNIEXPORT jlong JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeCreate(JNIEnv *env, jobject thiz) {
    return reinterpret_cast<jlong>(new HarkAudioEngine());
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeDelete(JNIEnv *env, jobject thiz, jlong handle) {
    delete reinterpret_cast<HarkAudioEngine *>(handle);
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeStart(JNIEnv *env, jobject thiz, jlong handle, jint sample_rate, jint frames_per_burst) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        return (jboolean) engine->start(sample_rate, frames_per_burst);
    }
    return JNI_FALSE;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeStop(JNIEnv *env, jobject thiz, jlong handle) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->stop();
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetMicrophoneGain(JNIEnv *env, jobject thiz, jlong handle, jfloat gain) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setMicrophoneGain(gain);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetInputGain(JNIEnv *env, jobject thiz, jlong handle, jfloat gain) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setInputGain(gain);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetInputDeviceId(JNIEnv *env, jobject thiz, jlong handle, jint deviceId) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setInputDeviceId(deviceId);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetOutputDeviceId(JNIEnv *env, jobject thiz, jlong handle, jint deviceId) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setOutputDeviceId(deviceId);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetAmbientGain(JNIEnv *env, jobject thiz, jlong handle, jfloat gain) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setAmbientGain(gain);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetNoiseSuppressionEnabled(JNIEnv *env, jobject thiz, jlong handle, jboolean enabled) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setNoiseSuppressionEnabled(enabled);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetDynamicsProcessingEnabled(JNIEnv *env, jobject thiz, jlong handle, jboolean enabled) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setDynamicsProcessingEnabled(enabled);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetTranscriptModeEnabled(JNIEnv *env, jobject thiz, jlong handle, jboolean enabled) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setTranscriptModeEnabled(enabled);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetEarBalance(JNIEnv *env, jobject thiz, jlong handle, jfloat balance) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setEarBalance(balance);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetNoiseGate(JNIEnv *env, jobject thiz, jlong handle, jfloat threshold) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setNoiseGateThreshold(threshold);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetNoiseSuppressionLevel(JNIEnv *env, jobject thiz, jlong handle, jfloat amount) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setNoiseSuppressionLevel(amount);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetDynamicsLevel(JNIEnv *env, jobject thiz, jlong handle, jfloat amount) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setDynamicsLevel(amount);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetProximityFocus(JNIEnv *env, jobject thiz, jlong handle, jfloat focus) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setProximityFocus(focus);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetOutputMuted(JNIEnv *env, jobject thiz, jlong handle, jboolean muted) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setOutputMuted(muted);
    }
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeRoutedOutput(JNIEnv *, jobject, jlong handle) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    return engine ? engine->routedOutput() : RouteWatch::kRouteUnknown;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeApproveOutput(JNIEnv *, jobject, jlong handle, jint deviceId) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) engine->approveOutput(deviceId);
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetOwnVoiceReduction(JNIEnv *env, jobject thiz, jlong handle, jfloat amount) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setOwnVoiceReduction(amount);
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeSetUseSessionEffects(JNIEnv *env, jobject thiz, jlong handle, jboolean enabled) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->setUseSessionEffects(enabled);
    }
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeGetOutputSessionId(JNIEnv *env, jobject thiz, jlong handle) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        return (jint) engine->getOutputSessionId();
    }
    return -1;
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeStartRecording(JNIEnv *env, jobject thiz, jlong handle, jstring micPath, jstring outPath, jint rate) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (!engine) return JNI_FALSE;
    if (!micPath || !outPath) return JNI_FALSE;
    const char *mic = env->GetStringUTFChars(micPath, nullptr);
    const char *out = env->GetStringUTFChars(outPath, nullptr);
    bool ok = mic && out && engine->startRecording(mic, out, rate);
    if (mic) env->ReleaseStringUTFChars(micPath, mic);
    if (out) env->ReleaseStringUTFChars(outPath, out);
    return (jboolean) ok;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeStopRecording(JNIEnv *env, jobject thiz, jlong handle) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        engine->stopRecording();
    }
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeReadTranscriptionData(JNIEnv *env, jobject thiz, jlong handle, jfloatArray target, jint offset, jint num_frames) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (!engine || !target) return 0;
    const jsize arrayLen = env->GetArrayLength(target);
    if (offset < 0 || offset >= arrayLen || num_frames <= 0) return 0;   // never write outside the array
    if (num_frames > arrayLen - offset) num_frames = arrayLen - offset;
    // Read into a scratch buffer and copy only the frames read. The old code pinned/copied
    // the WHOLE Java array in and out on every call (up to 30 s of audio, ~10 times a second).
    // Only Kotlin's single transcription reader calls this, so a thread_local buffer is safe.
    thread_local std::vector<float> scratch;
    if (static_cast<jint>(scratch.size()) < num_frames) scratch.resize(static_cast<size_t>(num_frames));
    const int32_t framesRead = engine->readTranscriptionData(scratch.data(), num_frames);
    if (framesRead > 0) env->SetFloatArrayRegion(target, offset, framesRead, scratch.data());
    return (jint) framesRead;
}

extern "C"
JNIEXPORT jfloat JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeGetTranscriptionLevel(JNIEnv *env, jobject thiz, jlong handle) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        return engine->getTranscriptionLevel();
    }
    return 0.0f;
}

extern "C"
JNIEXPORT jfloat JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeGetSoundHue(JNIEnv *env, jobject thiz, jlong handle) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (engine) {
        return engine->getSoundHue();
    }
    return 0.0f;
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_thivyanstudios_hark_audio_AudioEngine_nativeGetDiagnostics(JNIEnv *env, jobject thiz, jlong handle, jfloatArray out) {
    auto *engine = reinterpret_cast<HarkAudioEngine *>(handle);
    if (!engine || !out) return 0;
    float d[HarkAudioEngine::kDiagCount];
    const jsize len = env->GetArrayLength(out);
    const int32_t n = engine->getDiagnostics(d, std::min<int32_t>(len, HarkAudioEngine::kDiagCount));
    if (n > 0) env->SetFloatArrayRegion(out, 0, n, d);
    return n;
}
