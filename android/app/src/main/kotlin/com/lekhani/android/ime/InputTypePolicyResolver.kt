package com.lekhani.android.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo

/**
 * Pure, testable resolver mapping Android [EditorInfo] flags to Lekhani's
 * privacy, learning, and numeric keypad policies.
 */
object InputTypePolicyResolver {

    enum class NumpadTarget {
        NONE,
        PHONE,
        PIN_ONLY,
        DATE_TIME,
        NUMBER,
    }

    data class Policy(
        val isTextPassword: Boolean,
        val isNumericPassword: Boolean,
        val isPrivate: Boolean,
        val isLearningFrozen: Boolean,
        val numpadTarget: NumpadTarget,
    )

    fun resolve(info: EditorInfo, autoSwitchNumpad: Boolean): Policy =
        resolve(
            inputType = info.inputType,
            imeOptions = info.imeOptions,
            autoSwitchNumpad = autoSwitchNumpad,
        )

    fun resolve(inputType: Int, imeOptions: Int, autoSwitchNumpad: Boolean): Policy {
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val inputVariation = inputType and InputType.TYPE_MASK_VARIATION
        val noSuggestions = (inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0
        val noPersonalizedLearning = (imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0

        val isTextPassword = inputClass == InputType.TYPE_CLASS_TEXT && (
            inputVariation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                inputVariation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                inputVariation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            )
        val isNumericPassword = inputClass == InputType.TYPE_CLASS_NUMBER &&
            inputVariation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        val isPassword = isTextPassword || isNumericPassword
        val isSensitiveTextVariation = inputClass == InputType.TYPE_CLASS_TEXT && (
            inputVariation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                inputVariation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                inputVariation == InputType.TYPE_TEXT_VARIATION_URI
            )
        val isLearningFrozen = isPassword || noSuggestions || noPersonalizedLearning || isSensitiveTextVariation

        val numpadTarget = if (!autoSwitchNumpad) {
            NumpadTarget.NONE
        } else when (inputClass) {
            InputType.TYPE_CLASS_PHONE -> NumpadTarget.PHONE
            InputType.TYPE_CLASS_DATETIME -> NumpadTarget.DATE_TIME
            InputType.TYPE_CLASS_NUMBER -> if (isNumericPassword) NumpadTarget.PIN_ONLY else NumpadTarget.NUMBER
            else -> NumpadTarget.NONE
        }

        return Policy(
            isTextPassword = isTextPassword,
            isNumericPassword = isNumericPassword,
            isPrivate = isPassword,
            isLearningFrozen = isLearningFrozen,
            numpadTarget = numpadTarget,
        )
    }

    fun isUrlOrEmailOrNumericInputType(inputType: Int): Boolean {
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        if (inputClass == InputType.TYPE_CLASS_NUMBER ||
            inputClass == InputType.TYPE_CLASS_PHONE ||
            inputClass == InputType.TYPE_CLASS_DATETIME
        ) {
            return true
        }
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return variation == InputType.TYPE_TEXT_VARIATION_URI ||
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_FILTER
    }
}
