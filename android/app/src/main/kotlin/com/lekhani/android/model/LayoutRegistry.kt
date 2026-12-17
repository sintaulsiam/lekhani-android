package com.lekhani.android.model

import com.lekhani.android.ffi.LekhaniLayoutType

/**
 * LayoutRegistry — single source of truth for layout → KeyboardLayout mapping
 * All layout objects are singletons (Kotlin objects), so this registry holds
 * only references — zero heap allocation at call time.
 */
object LayoutRegistry {
    fun get(type: LekhaniLayoutType): KeyboardLayout = when (type) {
        LekhaniLayoutType.PROBAHO      -> ProbahLayout.layout
        LekhaniLayoutType.AVRO         -> AvroPhoneticLayout.layout
        LekhaniLayoutType.LPS_PHONETIC -> LpsPhoneticLayout.layout
        LekhaniLayoutType.NATIONAL     -> NationalLayout.layout
        LekhaniLayoutType.PROBHAT      -> ProbhatLayout.layout
        LekhaniLayoutType.GBOARD       -> GboardBengaliLayout.layout
        LekhaniLayoutType.ENGLISH      -> EnglishQwertyLayout.layout
    }

    /** All layouts that a user can enable, in default priority order */
    val all: List<LekhaniLayoutType> = listOf(
        LekhaniLayoutType.PROBAHO,
        LekhaniLayoutType.AVRO,
        LekhaniLayoutType.LPS_PHONETIC,
        LekhaniLayoutType.NATIONAL,
        LekhaniLayoutType.PROBHAT,
        LekhaniLayoutType.GBOARD,
        LekhaniLayoutType.ENGLISH,
    )

    fun getBengaliName(type: LekhaniLayoutType): String = when (type) {
        LekhaniLayoutType.PROBAHO      -> "লেখনী প্রবাহ"
        LekhaniLayoutType.AVRO         -> "অভ্র ফোনেটিক"
        LekhaniLayoutType.LPS_PHONETIC -> "লেখনী ফোনেটিক"
        LekhaniLayoutType.NATIONAL     -> "জাতীয় (BBS)"
        LekhaniLayoutType.PROBHAT      -> "প্রভাত"
        LekhaniLayoutType.GBOARD       -> "জি-বোর্ড স্টাইল"
        LekhaniLayoutType.ENGLISH      -> "ইংরেজি (QWERTY)"
    }

    fun getEnglishName(type: LekhaniLayoutType): String = when (type) {
        LekhaniLayoutType.PROBAHO      -> "Lekhani Probaho"
        LekhaniLayoutType.AVRO         -> "Avro Phonetic"
        LekhaniLayoutType.LPS_PHONETIC -> "Lekhani Phonetic"
        LekhaniLayoutType.NATIONAL     -> "National (BBS)"
        LekhaniLayoutType.PROBHAT      -> "Probhat"
        LekhaniLayoutType.GBOARD       -> "Gboard Style"
        LekhaniLayoutType.ENGLISH      -> "English (QWERTY)"
    }

    fun getDescription(type: LekhaniLayoutType, isEnglish: Boolean = false): String = if (isEnglish) {
        when (type) {
            LekhaniLayoutType.PROBAHO      -> "Ergonomic two-thumb layout"
            LekhaniLayoutType.AVRO         -> "Phonetic transliteration (ami → আমি)"
            LekhaniLayoutType.LPS_PHONETIC -> "Zero-case phonetic with letter chips"
            LekhaniLayoutType.NATIONAL     -> "Official BBS National standard"
            LekhaniLayoutType.PROBHAT      -> "Popular fixed phonetic layout"
            LekhaniLayoutType.GBOARD       -> "Familiar Android Bengali layout"
            LekhaniLayoutType.ENGLISH      -> "Alphanumeric & password entry"
        }
    } else {
        when (type) {
            LekhaniLayoutType.PROBAHO      -> "এরগনোমিক টু-থাম্ব লেআউট"
            LekhaniLayoutType.AVRO         -> "ইংরেজি অক্ষরে বাংলা (ami → আমি)"
            LekhaniLayoutType.LPS_PHONETIC -> "এলপিএস ২.০ আধুনিক ফোনেটিক লেআউট"
            LekhaniLayoutType.NATIONAL     -> "সরকারি মানসম্মত ফিক্সড লেআউট"
            LekhaniLayoutType.PROBHAT      -> "জনপ্রিয় ফোনেটিক লেআউট"
            LekhaniLayoutType.GBOARD       -> "অ্যান্ড্রয়েড পরিচিত লেআউট"
            LekhaniLayoutType.ENGLISH      -> "ইংরেজি টাইপিং ও পাসওয়ার্ড"
        }
    }

    /**
     * Native script name of layout for display on spacebar
     * (Bengali layouts show in Bengali, English shows in English).
     */
    fun getSpacebarNativeName(type: LekhaniLayoutType, isClassicVariant: Boolean = false): String = when (type) {
        LekhaniLayoutType.PROBAHO      -> "প্রবাহ"
        LekhaniLayoutType.AVRO         -> if (isClassicVariant) "অভ্র ক্লাসিক" else "অভ্র"
        LekhaniLayoutType.LPS_PHONETIC -> if (isClassicVariant) "লেখনী ক্লাসিক" else "লেখনী"
        LekhaniLayoutType.NATIONAL     -> "জাতীয়"
        LekhaniLayoutType.PROBHAT      -> "প্রভাত"
        LekhaniLayoutType.GBOARD       -> "বাংলা"
        LekhaniLayoutType.ENGLISH      -> "English"
    }

    data class LayoutSlot(
        val baseType: LekhaniLayoutType,
        val isClassicVariant: Boolean = false
    )

    fun getBengaliName(slot: LayoutSlot): String = if (slot.isClassicVariant) {
        when (slot.baseType) {
            LekhaniLayoutType.AVRO -> "অভ্র ক্লাসিক"
            LekhaniLayoutType.LPS_PHONETIC -> "লেখনী ক্লাসিক"
            else -> getBengaliName(slot.baseType)
        }
    } else {
        getBengaliName(slot.baseType)
    }

    fun getEnglishName(slot: LayoutSlot): String = if (slot.isClassicVariant) {
        when (slot.baseType) {
            LekhaniLayoutType.AVRO -> "Avro Classic"
            LekhaniLayoutType.LPS_PHONETIC -> "Lekhani Classic"
            else -> getEnglishName(slot.baseType)
        }
    } else {
        getEnglishName(slot.baseType)
    }

    /**
     * Resolves spacebar display label based on layout name visibility preference.
     * When [showLayoutName] is true, displays the layout's native name (e.g. প্রবাহ, অভ্র, English).
     * When false, displays generic "Space" / "স্পেস".
     */
    fun getSpacebarDisplayLabel(
        type: LekhaniLayoutType,
        showLayoutName: Boolean = true,
        isEnglishUi: Boolean = false,
        isClassicVariant: Boolean = false,
    ): String {
        return if (showLayoutName) {
            getSpacebarNativeName(type, isClassicVariant)
        } else {
            if (type == LekhaniLayoutType.ENGLISH || isEnglishUi) "Space" else "স্পেস"
        }
    }

    fun getSpacebarLabel(type: LekhaniLayoutType, isEnglish: Boolean = false): String = if (isEnglish) {
        when (type) {
            LekhaniLayoutType.PROBAHO      -> "Space • Probaho"
            LekhaniLayoutType.AVRO         -> "Space • Avro"
            LekhaniLayoutType.LPS_PHONETIC -> "Space • Lekhani"
            LekhaniLayoutType.NATIONAL     -> "Space • National"
            LekhaniLayoutType.PROBHAT      -> "Space • Probhat"
            LekhaniLayoutType.GBOARD       -> "Space • Gboard"
            LekhaniLayoutType.ENGLISH      -> "Space • English"
        }
    } else {
        when (type) {
            LekhaniLayoutType.PROBAHO      -> "স্পেস • প্রবাহ"
            LekhaniLayoutType.AVRO         -> "স্পেস • অভ্র"
            LekhaniLayoutType.LPS_PHONETIC -> "স্পেস • লেখনী"
            LekhaniLayoutType.NATIONAL     -> "স্পেস • জাতীয়"
            LekhaniLayoutType.PROBHAT      -> "স্পেস • প্রভাত"
            LekhaniLayoutType.GBOARD       -> "স্পেস • জিবোর্ড"
            LekhaniLayoutType.ENGLISH      -> "স্পেস • ইংরেজি"
        }
    }


    /** Default enabled layouts for initial onboarding and clean reset */
    val DEFAULT_ENABLED_LAYOUTS: List<LekhaniLayoutType> = listOf(
        LekhaniLayoutType.LPS_PHONETIC,
        LekhaniLayoutType.PROBAHO,
        LekhaniLayoutType.ENGLISH,
        LekhaniLayoutType.AVRO,
        LekhaniLayoutType.PROBHAT,
    )

    val DEFAULT_ACTIVE_LAYOUT: LekhaniLayoutType = LekhaniLayoutType.ENGLISH

    /**
     * Android IME standard: match the device locale on first launch before the user
     * explicitly picks a layout in onboarding or switches via the keyboard.
     */
    fun defaultActiveLayoutForLocale(
        locale: java.util.Locale = java.util.Locale.getDefault(),
    ): LekhaniLayoutType {
        return if (locale.language.equals("bn", ignoreCase = true)) {
            LekhaniLayoutType.LPS_PHONETIC
        } else {
            LekhaniLayoutType.ENGLISH
        }
    }

    const val PREF_ENABLED_LAYOUTS = "pref_enabled_layouts_order"
    const val PREF_ACTIVE_LAYOUT = "active_layout"

    /**
     * Parses a comma-separated list of enabled layouts from SharedPreferences.
     * Ensures at least one valid layout remains returned.
     */
    fun parseEnabledLayouts(csv: String?): List<LekhaniLayoutType> {
        if (csv.isNullOrBlank()) {
            return DEFAULT_ENABLED_LAYOUTS
        }
        val parsed = csv.split(",")
            .mapNotNull { name ->
                runCatching { LekhaniLayoutType.valueOf(name.trim()) }.getOrNull()
            }
            .distinct()
        return if (parsed.isEmpty()) DEFAULT_ENABLED_LAYOUTS else parsed
    }

    /**
     * Serializes an ordered list of layouts to comma-separated string for DPS storage.
     */
    fun serializeEnabledLayouts(layouts: List<LekhaniLayoutType>): String {
        return layouts.joinToString(",") { it.name }
    }
}
