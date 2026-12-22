package com.lekhani.android.ime

import android.view.inputmethod.EditorInfo

/**
 * Single source of truth for resolving active input-field privacy, numpad switching,
 * and local zero-telemetry app-tone policy.
 */
object InputPolicyController {

    data class ResolvedFieldPolicy(
        val inputPolicy: InputTypePolicyResolver.Policy,
        val isFormalApp: Boolean,
    )

    fun resolve(info: EditorInfo, autoSwitchNumpad: Boolean): ResolvedFieldPolicy {
        return ResolvedFieldPolicy(
            inputPolicy = InputTypePolicyResolver.resolve(info, autoSwitchNumpad),
            isFormalApp = CandidateStripCoordinator.isFormalAppPackage(info.packageName),
        )
    }
}
