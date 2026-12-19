package com.lekhani.android.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputTypePolicyResolverTest {

    @Test
    fun testTextPasswordPolicy() {
        val policy = InputTypePolicyResolver.resolve(
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
            imeOptions = 0,
            autoSwitchNumpad = true,
        )
        assertTrue(policy.isTextPassword)
        assertFalse(policy.isNumericPassword)
        assertTrue(policy.isPrivate)
        assertTrue(policy.isLearningFrozen)
        assertEquals(InputTypePolicyResolver.NumpadTarget.NONE, policy.numpadTarget)
    }

    @Test
    fun testNumericPasswordRoutesToPinOnly() {
        val policy = InputTypePolicyResolver.resolve(
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD,
            imeOptions = 0,
            autoSwitchNumpad = true,
        )
        assertTrue(policy.isNumericPassword)
        assertTrue(policy.isPrivate)
        assertTrue(policy.isLearningFrozen)
        assertEquals(InputTypePolicyResolver.NumpadTarget.PIN_ONLY, policy.numpadTarget)
    }

    @Test
    fun testPhoneAndDateTimeAndNumberRouting() {
        assertEquals(
            InputTypePolicyResolver.NumpadTarget.PHONE,
            InputTypePolicyResolver.resolve(InputType.TYPE_CLASS_PHONE, 0, true).numpadTarget,
        )
        assertEquals(
            InputTypePolicyResolver.NumpadTarget.DATE_TIME,
            InputTypePolicyResolver.resolve(InputType.TYPE_CLASS_DATETIME, 0, true).numpadTarget,
        )
        assertEquals(
            InputTypePolicyResolver.NumpadTarget.NUMBER,
            InputTypePolicyResolver.resolve(InputType.TYPE_CLASS_NUMBER, 0, true).numpadTarget,
        )
        assertEquals(
            InputTypePolicyResolver.NumpadTarget.NONE,
            InputTypePolicyResolver.resolve(InputType.TYPE_CLASS_PHONE, 0, false).numpadTarget,
        )
    }

    @Test
    fun testIncognitoFlagFreezesLearningWithoutHidingPassword() {
        val policy = InputTypePolicyResolver.resolve(
            inputType = InputType.TYPE_CLASS_TEXT,
            imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING,
            autoSwitchNumpad = true,
        )
        assertFalse(policy.isPrivate)
        assertTrue(policy.isLearningFrozen)
    }

    @Test
    fun testUrlEmailAndNumericDetection() {
        assertTrue(InputTypePolicyResolver.isUrlOrEmailOrNumericInputType(InputType.TYPE_CLASS_NUMBER))
        assertTrue(InputTypePolicyResolver.isUrlOrEmailOrNumericInputType(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS))
        assertTrue(InputTypePolicyResolver.isUrlOrEmailOrNumericInputType(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI))
        assertFalse(InputTypePolicyResolver.isUrlOrEmailOrNumericInputType(InputType.TYPE_CLASS_TEXT))
    }
}
