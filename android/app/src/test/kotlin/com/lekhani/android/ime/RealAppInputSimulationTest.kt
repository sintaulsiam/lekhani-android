package com.lekhani.android.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.ui.candidate.CandidateStripState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Headless simulation of real-world Android app input types, double-space
 * empty-state transitions, and recomposition safety rules.
 */
class RealAppInputSimulationTest {

    @Test
    fun googleSearchAllowsSuggestionsWithoutTreatingFieldAsPassword() {
        val policy = InputTypePolicyResolver.resolve(
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS,
            imeOptions = EditorInfo.IME_ACTION_SEARCH,
            autoSwitchNumpad = true,
        )
        assertFalse("Search bar must not be treated as a password field", policy.isPrivate)
        assertFalse(policy.isTextPassword)
        assertFalse(policy.isNumericPassword)
    }

    @Test
    fun passwordAndOtpFieldsForcePrivacyAndFreezeLearning() {
        val textPwd = InputTypePolicyResolver.resolve(
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
            imeOptions = 0,
            autoSwitchNumpad = true,
        )
        assertTrue(textPwd.isPrivate)
        assertTrue(textPwd.isLearningFrozen)

        val webPwd = InputTypePolicyResolver.resolve(
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            imeOptions = 0,
            autoSwitchNumpad = true,
        )
        assertTrue(webPwd.isPrivate)
        assertTrue(webPwd.isLearningFrozen)

        val pin = InputTypePolicyResolver.resolve(
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD,
            imeOptions = 0,
            autoSwitchNumpad = true,
        )
        assertTrue(pin.isPrivate)
        assertTrue(pin.isLearningFrozen)
        assertEquals(InputTypePolicyResolver.NumpadTarget.PIN_ONLY, pin.numpadTarget)
    }

    @Test
    fun fixedLayoutDoubleSpaceWithNoNextWordsReturnsEmptyNotStaleSlot0() {
        val state = CandidateStripCoordinator.resolveStripState(
            CandidateStripCoordinator.Params(
                rawCandidates = emptyList(),
                rawInput = "",
                layout = LekhaniLayoutType.PROBHAT,
                undo = null,
                englishPredictiveSuggestions = true,
                avroShowEnglishPreview = false,
                codeShieldEnabled = false,
                avroStripOrder = KeyboardPreferences.STRIP_ORDER_BENGALI_FIRST,
                isBlacklisted = { false },
                verbParadigmChecker = { false },
            )
        )
        assertTrue("Expected Empty strip after double-space with no predictions, got $state", state is CandidateStripState.Empty)
    }

    @Test
    fun avroPostSpaceNextWordsStayVisibleWhenProvided() {
        val state = CandidateStripCoordinator.resolveStripState(
            CandidateStripCoordinator.Params(
                rawCandidates = listOf("নাম", "বাড়ি", "সাথে"),
                rawInput = "",
                layout = LekhaniLayoutType.LPS_PHONETIC,
                undo = null,
                englishPredictiveSuggestions = true,
                avroShowEnglishPreview = false,
                codeShieldEnabled = false,
                avroStripOrder = KeyboardPreferences.STRIP_ORDER_BENGALI_FIRST,
                isBlacklisted = { false },
                verbParadigmChecker = { false },
            )
        )
        assertTrue(state is CandidateStripState.Candidates)
        val items = (state as CandidateStripState.Candidates).items
        assertEquals(listOf("নাম", "বাড়ি", "সাথে"), items.map { it.text })
    }

    @Test
    fun webViewRecompositionIgnoresPunctuationAndDigits() {
        for (tok in listOf(" ", "\n", ".", ",", "।", "?", "!", "0", "9", ":", "^")) {
            assertFalse("Token '$tok' must not recompose committed word", AvroInspectionCoordinator.isAvroRecompositionKey(tok))
        }
        for (tok in listOf("a", "k", "T", "'", "`")) {
            assertTrue("Token '$tok' should allow recomposition", AvroInspectionCoordinator.isAvroRecompositionKey(tok))
        }
    }

    @Test
    fun bengaliConjunctAndSurrogateWordBoundaryChecks() {
        assertTrue(AvroInspectionCoordinator.isWordChar('ক'))
        assertTrue(AvroInspectionCoordinator.isWordChar('্'))
        assertTrue(AvroInspectionCoordinator.isWordChar('ষ'))
        assertTrue(AvroInspectionCoordinator.isWordChar('া'))
        assertFalse(AvroInspectionCoordinator.isWordChar('।'))
        assertFalse(AvroInspectionCoordinator.isWordChar(' '))
    }
}
