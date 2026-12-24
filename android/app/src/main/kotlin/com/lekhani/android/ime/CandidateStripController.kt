package com.lekhani.android.ime

import android.os.SystemClock
import android.os.Trace
import android.view.Choreographer
import com.lekhani.android.ffi.CandidateTopicAnnotation
import com.lekhani.android.ffi.LpsLetterChipItem
import com.lekhani.android.ui.candidate.CandidateStripState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

/**
 * Owns async generation-counter candidate enrichment, VSync coalescing,
 * and memoized verb-paradigm / topic-annotation caches outside [LekhaniInputMethodService].
 */
class CandidateStripController(
    private val scope: CoroutineScope,
    private val currentState: () -> CandidateStripState,
    private val onEmit: (CandidateStripState) -> Unit,
) {
    private val generation = AtomicLong(0L)
    private var pendingJob: Job? = null
    private var pendingState: CandidateStripState? = null
    private var lastEmitMs: Long = 0L
    private var frameScheduled: Boolean = false

    @Volatile
    private var lastTopicCache: Pair<String, List<CandidateTopicAnnotation>>? = null

    private val verbParadigmCache = object : LinkedHashMap<String, Boolean>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean =
            size > 256
    }

    private val frameCallback = Choreographer.FrameCallback {
        frameScheduled = false
        val pending = pendingState ?: return@FrameCallback
        pendingState = null
        lastEmitMs = SystemClock.uptimeMillis()
        onEmit(pending)
    }

    fun cancelPending() {
        generation.incrementAndGet()
        pendingJob?.cancel()
        pendingJob = null
        if (frameScheduled) {
            Choreographer.getInstance().removeFrameCallback(frameCallback)
            frameScheduled = false
        }
        pendingState = null
    }

    fun enqueueRefinement(
        buildParams: (
            verbChecker: (String) -> Boolean,
            topicAnnotator: (List<String>) -> List<CandidateTopicAnnotation>,
            lpsChips: List<LpsLetterChipItem>,
        ) -> CandidateStripCoordinator.Params,
        isClassic: Boolean,
        contextSnapshot: String,
        fetchVerbParadigmCount: (String) -> Int,
        fetchTopicAnnotations: (List<String>) -> List<CandidateTopicAnnotation>,
        fetchLpsChips: () -> List<LpsLetterChipItem> = { emptyList() },
    ) {
        val gen = generation.incrementAndGet()
        pendingJob?.cancel()
        pendingJob = scope.launch(Dispatchers.Default) {
            // Brief coalesce window so rapid keystroke bursts cancel stale jobs
            // before contending on AndroidLekhaniSession's Rust mutex.
            delay(8L)
            if (gen != generation.get()) return@launch

            val verbChecker: (String) -> Boolean = { word ->
                if (isClassic) {
                    false
                } else {
                    synchronized(verbParadigmCache) { verbParadigmCache[word] } ?: run {
                        val hasParadigm = try {
                            fetchVerbParadigmCount(word) > 1
                        } catch (_: Exception) {
                            false
                        }
                        synchronized(verbParadigmCache) { verbParadigmCache[word] = hasParadigm }
                        hasParadigm
                    }
                }
            }

            val topicAnnotator: (List<String>) -> List<CandidateTopicAnnotation> = { candidates ->
                if (isClassic || contextSnapshot.isBlank()) {
                    emptyList()
                } else {
                    val topBn = candidates
                        .filter { it.isNotEmpty() && !it.all { c -> c.code < 128 } }
                        .take(5)
                    if (topBn.isEmpty()) {
                        emptyList()
                    } else {
                        val cacheKey = "${contextSnapshot.hashCode()}:${topBn.joinToString("\u0000")}"
                        val cached = lastTopicCache
                        if (cached != null && cached.first == cacheKey) {
                            cached.second
                        } else {
                            val result = try {
                                fetchTopicAnnotations(topBn)
                            } catch (_: Exception) {
                                emptyList()
                            }
                            lastTopicCache = cacheKey to result
                            result
                        }
                    }
                }
            }

            val lpsChips = try {
                fetchLpsChips()
            } catch (_: Exception) {
                emptyList()
            }
            if (gen != generation.get()) return@launch
            val params = buildParams(verbChecker, topicAnnotator, lpsChips)
            Trace.beginSection("lekhani.candidate_strip")
            val newState = try {
                CandidateStripCoordinator.resolveStripState(params)
            } finally {
                Trace.endSection()
            }
            if (gen != generation.get()) return@launch

            withContext(Dispatchers.Main.immediate) {
                if (gen != generation.get()) return@withContext
                val currentOrPending = pendingState ?: currentState()
                if (CandidateStripCoordinator.shouldSkipEmission(currentOrPending, newState)) {
                    return@withContext
                }
                val now = SystemClock.uptimeMillis()
                if (now - lastEmitMs < 6L) {
                    pendingState = newState
                    if (!frameScheduled) {
                        frameScheduled = true
                        Choreographer.getInstance().postFrameCallback(frameCallback)
                    }
                    return@withContext
                }
                if (frameScheduled) {
                    Choreographer.getInstance().removeFrameCallback(frameCallback)
                    frameScheduled = false
                }
                pendingState = null
                lastEmitMs = now
                onEmit(newState)
            }
        }
    }
}
