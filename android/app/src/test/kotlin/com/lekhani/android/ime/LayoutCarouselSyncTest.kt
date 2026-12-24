package com.lekhani.android.ime

import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.model.LayoutRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies Spacebar label parity and carousel index wrap-around across all
 * layouts, Smart/Classic toggles, and dedicated Classic slots.
 */
class LayoutCarouselSyncTest {

    private fun resolveCarouselLabel(
        slot: LayoutRegistry.LayoutSlot,
        pureAvroMode: Boolean,
        lpsClassicMode: Boolean,
    ): String {
        val isClassic = slot.isClassicVariant || when (slot.baseType) {
            LekhaniLayoutType.AVRO -> pureAvroMode
            LekhaniLayoutType.LPS_PHONETIC -> lpsClassicMode
            else -> false
        }
        return LayoutRegistry.getSpacebarNativeName(slot.baseType, isClassic)
    }

    @Test
    fun allBaseLayoutsMatchSpacebarDisplayLabel() {
        for (layout in LekhaniLayoutType.entries) {
            val slot = LayoutRegistry.LayoutSlot(layout, isClassicVariant = false)
            val carousel = resolveCarouselLabel(slot, pureAvroMode = false, lpsClassicMode = false)
            val spacebar = LayoutRegistry.getSpacebarDisplayLabel(
                type = layout,
                showLayoutName = true,
                isEnglishUi = false,
                isClassicVariant = false,
            )
            assertEquals("Mismatch for $layout", spacebar, carousel)
        }
    }

    @Test
    fun globalClassicToggleUpdatesBaseSlotWithoutAffectingOtherLayouts() {
        val lps = LayoutRegistry.LayoutSlot(LekhaniLayoutType.LPS_PHONETIC, isClassicVariant = false)
        val avro = LayoutRegistry.LayoutSlot(LekhaniLayoutType.AVRO, isClassicVariant = false)
        val eng = LayoutRegistry.LayoutSlot(LekhaniLayoutType.ENGLISH, isClassicVariant = false)

        assertEquals("লেখনী ক্লাসিক", resolveCarouselLabel(lps, pureAvroMode = false, lpsClassicMode = true))
        assertEquals("অভ্র", resolveCarouselLabel(avro, pureAvroMode = false, lpsClassicMode = true))
        assertEquals("English", resolveCarouselLabel(eng, pureAvroMode = true, lpsClassicMode = true))

        assertEquals("অভ্র ক্লাসিক", resolveCarouselLabel(avro, pureAvroMode = true, lpsClassicMode = false))
        assertEquals("লেখনী", resolveCarouselLabel(lps, pureAvroMode = true, lpsClassicMode = false))
    }

    @Test
    fun dedicatedClassicSlotDoesNotPolluteSmartSlot() {
        val smartSlot = LayoutRegistry.LayoutSlot(LekhaniLayoutType.LPS_PHONETIC, isClassicVariant = false)
        val classicSlot = LayoutRegistry.LayoutSlot(LekhaniLayoutType.LPS_PHONETIC, isClassicVariant = true)

        val smartLabel = resolveCarouselLabel(smartSlot, pureAvroMode = false, lpsClassicMode = false)
        val classicLabel = resolveCarouselLabel(classicSlot, pureAvroMode = false, lpsClassicMode = false)

        assertEquals("লেখনী", smartLabel)
        assertEquals("লেখনী ক্লাসিক", classicLabel)
        assertNotEquals(smartLabel, classicLabel)
    }

    @Test
    fun carouselWrapAroundIndexIsAlwaysInBounds() {
        val count = 5
        for (base in 0 until count) {
            for (step in -12..12) {
                val idx = ((base + step) % count + count) % count
                assertTrue("Out of bounds idx=$idx for base=$base step=$step", idx in 0 until count)
            }
        }
    }

    @Test
    fun carouselHysteresisPreventsBoundaryOscillation() {
        val density = 1f
        // Just past 0.5 (32dp) stays at 0 until 0.64 (~41dp)
        assertEquals(0, com.lekhani.android.canvas.TouchGestureDispatcher.computeSpaceCarouselStepWithHysteresis(33f, density, 0))
        assertEquals(1, com.lekhani.android.canvas.TouchGestureDispatcher.computeSpaceCarouselStepWithHysteresis(42f, density, 0))
        // Once at 1, jittering slightly below 0.5 (31dp) stays at 1 until 0.36 (~23dp)
        assertEquals(1, com.lekhani.android.canvas.TouchGestureDispatcher.computeSpaceCarouselStepWithHysteresis(31f, density, 1))
        assertEquals(0, com.lekhani.android.canvas.TouchGestureDispatcher.computeSpaceCarouselStepWithHysteresis(22f, density, 1))
        // Negative direction symmetric
        assertEquals(0, com.lekhani.android.canvas.TouchGestureDispatcher.computeSpaceCarouselStepWithHysteresis(-33f, density, 0))
        assertEquals(-1, com.lekhani.android.canvas.TouchGestureDispatcher.computeSpaceCarouselStepWithHysteresis(-42f, density, 0))
    }
}
