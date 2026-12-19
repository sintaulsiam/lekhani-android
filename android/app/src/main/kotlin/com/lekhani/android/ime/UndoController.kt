package com.lekhani.android.ime

import android.util.Log
import com.lekhani.android.ffi.AndroidLekhaniSession
import com.lekhani.android.ui.candidate.CandidateStripState
import com.lekhani.android.ui.candidate.UndoInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Manages post-commit / post-delete undo state, auto-expiry, and rollback commits.
 */
internal class UndoController(
    private val scope: CoroutineScope,
    private val icDispatcher: InputConnectionDispatcher,
    private val session: AndroidLekhaniSession,
    private val candidateState: MutableStateFlow<CandidateStripState>,
    private val onRollbackBuffers: () -> Unit,
    private val onRefreshContext: () -> Unit,
    private val tag: String = "LekhaniIME",
) {
    var activeUndoInfo: UndoInfo? = null
        private set
    private var dismissJob: Job? = null

    fun setUndo(undo: UndoInfo) {
        activeUndoInfo = undo
        scheduleExpiry()
    }

    fun clear() {
        dismissJob?.cancel()
        dismissJob = null
        activeUndoInfo = null
        val cur = candidateState.value
        if (cur is CandidateStripState.Undo) {
            candidateState.value = CandidateStripState.Empty
        } else if (cur is CandidateStripState.Candidates && cur.undoInfo != null) {
            candidateState.value = CandidateStripState.Candidates(cur.items, undoInfo = null)
        }
    }

    fun scheduleExpiry() {
        dismissJob?.cancel()
        dismissJob = scope.launch {
            delay(3500)
            withContext(Dispatchers.Main) {
                clear()
            }
        }
    }

    fun onUndoCommit(undoInfo: UndoInfo) {
        icDispatcher.withBatchEdit { ic ->
            ic.finishComposingText()
            ic.deleteSurroundingText(undoInfo.committedText.length, 0)
            ic.commitText(undoInfo.originalText, 1)
            onRollbackBuffers()
        } ?: return
        try {
            session.penalizeCommit(undoInfo.committedText.trim())
        } catch (e: Exception) {
            Log.w(tag, "penalizeCommit error: $e")
        }
        clear()
        onRefreshContext()
    }
}
