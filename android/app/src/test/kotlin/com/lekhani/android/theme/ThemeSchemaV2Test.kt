package com.lekhani.android.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeSchemaV2Test {

    @Test
    fun starterRecipesMeetWcagAaContrast() {
        val base = ThemeRegistry.PRESET_THEMES.first()
        for (recipe in ThemeHarmonyGenerator.STARTER_RECIPES) {
            val theme = recipe.apply(base)
            val ratio = ThemeContrastUtils.contrastRatio(theme.labelColor, theme.keyNormalColor)
            assertTrue(
                "Starter '${recipe.labelEn}' contrast too low: $ratio",
                ratio >= 4.5,
            )
        }
    }
}
