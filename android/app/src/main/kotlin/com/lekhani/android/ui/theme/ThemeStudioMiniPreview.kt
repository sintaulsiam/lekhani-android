package com.lekhani.android.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lekhani.android.canvas.KeyboardCanvasView
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.ffi.LekhaniLayoutType
import com.lekhani.android.model.AvroPhoneticLayout
import com.lekhani.android.model.EnglishQwertyLayout
import com.lekhani.android.model.Key
import com.lekhani.android.model.KeyAction
import com.lekhani.android.theme.KeyboardTheme

/**
 * Pixel-accurate Theme Studio preview powered by the real hardware-accelerated
 * [KeyboardCanvasView] / `KeycapPaintPipeline`.
 *
 * Every gradient, glass/artwork backdrop, wallpaper dim, RGB chroma sweep,
 * neon glow, key bevel, shadow, border, and reactive tap ripple renders
 * identically to the live IME.
 */
@Composable
internal fun LiveKeyboardMiniPreview(
    theme: KeyboardTheme,
    isEnglish: Boolean = false,
    prefs: KeyboardPreferences,
    showKeyBordersOverride: Boolean = prefs.showKeyBorders,
    wallpaperVersion: Int = 0,
    demoTrigger: Int = 0,
) {
    var testInput by remember { mutableStateOf("") }
    var previewEnglish by remember(isEnglish) { mutableStateOf(isEnglish) }
    var previewShifted by remember { mutableStateOf(false) }
    var previewViewRef by remember { mutableStateOf<KeyboardCanvasView?>(null) }
    var userInteracted by remember(theme.id) { mutableStateOf(false) }

    // Satisfying ambient demo sweep whenever a theme is selected in Theme Studio.
    // Cycles gently across a natural typing arc with smooth hue stepping, and stops
    // permanently as soon as the user taps any key in the preview.
    LaunchedEffect(theme.id, previewViewRef, userInteracted) {
        if (userInteracted) return@LaunchedEffect
        val v = previewViewRef ?: return@LaunchedEffect
        val path = listOf("s", "d", "f", "g", "h", "j", "k")
        kotlinx.coroutines.delay(180L)
        repeat(3) {
            for (label in path) {
                if (userInteracted) return@LaunchedEffect
                v.triggerPreviewDemoPulse(label)
                kotlinx.coroutines.delay(105L)
            }
            kotlinx.coroutines.delay(1_800L)
        }
    }

    // Immediate one-shot demo burst when an effect toggle or preset is changed
    LaunchedEffect(demoTrigger) {
        if (demoTrigger <= 0) return@LaunchedEffect
        val v = previewViewRef ?: return@LaunchedEffect
        prefs?.let { v.setLiquidMotionMode(it.liquidMotionMode) }
        val burst = listOf("d", "f", "g", "h")
        kotlinx.coroutines.delay(60L)
        for (label in burst) {
            v.triggerPreviewDemoPulse(label)
            kotlinx.coroutines.delay(115L)
        }
    }

    val previewLayoutType = if (previewEnglish) {
        LekhaniLayoutType.ENGLISH
    } else {
        LekhaniLayoutType.AVRO
    }
    val previewLayout = remember(previewEnglish) {
        if (previewEnglish) EnglishQwertyLayout.layout else AvroPhoneticLayout.layout
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(theme.backgroundColor)),
        border = BorderStroke(
            0.5.dp,
            Color(theme.keyBorderColor).copy(alpha = if (theme.isDark) 0.25f else 0.14f),
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact live test input bar above the real Canvas keyboard
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(theme.backgroundColor))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (testInput.isNotEmpty()) {
                        testInput
                    } else if (isEnglish) {
                        "Tap keys to test..."
                    } else {
                        "টাইপিং টেস্ট করুন..."
                    },
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (testInput.isNotEmpty()) {
                        Color(theme.labelColor)
                    } else {
                        Color(theme.labelDimColor)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(theme.keyShiftColor))
                        .clickable { previewEnglish = !previewEnglish }
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = if (previewEnglish) "EN" else "বাং",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(theme.accentColor),
                    )
                }
            }

            // Real hardware-accelerated KeyboardCanvasView preview (pixel-identical to IME)
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)),
                factory = { ctx ->
                    KeyboardCanvasView(ctx).apply {
                        previewViewRef = this
                        setNavBarBottomInsetPx(0)
                        setLiveBottomChin(0f)
                        setLiveHeightScale(0.86f)
                        applyPreferences(prefs)
                        applyTheme(theme)
                        setMotionDemoPreview(true)
                        setLayout(previewLayout, previewLayoutType, previewShifted)
                        keyListener = object : KeyboardCanvasView.KeyListener {
                            override fun onKey(key: Key, action: KeyAction) {
                                userInteracted = true
                                when (action) {
                                    is KeyAction.Character -> {
                                        val ch = if (previewShifted) action.token.uppercase() else action.token
                                        testInput = (testInput + ch).takeLast(32)
                                        if (previewShifted) previewShifted = false
                                    }
                                    KeyAction.Space -> testInput = "$testInput ".takeLast(32)
                                    KeyAction.Backspace -> if (testInput.isNotEmpty()) testInput = testInput.dropLast(1)
                                    KeyAction.Enter -> testInput = ""
                                    KeyAction.Shift -> previewShifted = !previewShifted
                                    else -> Unit
                                }
                            }
                            override fun onSpaceSwipe(direction: Int) { previewEnglish = !previewEnglish }
                            override fun onSpaceLongPress() {}
                            override fun onGlideGesture(keys: List<String>) {}
                            override fun onCursorMove(deltaChars: Int) {}
                            override fun onSwipeDelete(wordCount: Int) { testInput = "" }
                            override fun onSwipeDeletePreview(wordCount: Int) {}
                            override fun onFormFactorChange(newFormFactor: KeyboardPreferences.FormFactor) {}
                        }
                    }
                },
                update = { view ->
                    // Touch wallpaperVersion so Compose re-applies preferences live during slider drags.
                    val _unused = wallpaperVersion
                    view.setNavBarBottomInsetPx(0)
                    view.setLiveBottomChin(0f)
                    view.applyPreferences(prefs)
                    view.applyTheme(theme)
                    view.setLayout(previewLayout, previewLayoutType, previewShifted)
                },
            )
        }
    }
}
