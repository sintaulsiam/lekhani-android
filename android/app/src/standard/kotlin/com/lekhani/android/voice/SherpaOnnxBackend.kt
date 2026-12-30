package com.lekhani.android.voice

import java.io.File

/**
 * Stub backend for the `standard` flavor (0 MB extra APK size).
 */
internal class SherpaOnnxBackend(
    private val onReady: () -> Unit,
    private val onRms: (Float) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onUtterance: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onError: (String) -> Unit,
) {
    fun isLinked(): Boolean = false

    fun prewarm(modelDir: File) = Unit

    fun start(modelDir: File, languageTag: String): Boolean = false

    fun stop(): String = ""

    fun cancel() = Unit

    fun release() = Unit
}
