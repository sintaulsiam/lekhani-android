package com.lekhani.voice

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SettingsVoice
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import java.util.Locale

private val LekhaniVoiceColors = darkColorScheme(
    primary = Color(0xFF00D4A0),
    onPrimary = Color(0xFF062119),
    primaryContainer = Color(0xFF0D3B2E),
    onPrimaryContainer = Color(0xFF9EF5DC),
    secondary = Color(0xFF00D4A0),
    onSecondary = Color(0xFF062119),
    secondaryContainer = Color(0xFF0D3B2E),
    onSecondaryContainer = Color(0xFF9EF5DC),
    background = Color(0xFF0E1116),
    onBackground = Color(0xFFF0F6FC),
    surface = Color(0xFF161B22),
    onSurface = Color(0xFFF0F6FC),
    surfaceContainerHigh = Color(0xFF1E242D),
    onSurfaceVariant = Color(0xFF8B949E),
    outline = Color(0xFF303946),
    outlineVariant = Color(0xFF28303B),
    error = Color(0xFFFF6B6B),
)

class VoiceSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = LekhaniVoiceColors) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    VoiceSettingsScreen()
                }
            }
        }
    }
}

@Composable
private fun VoiceSettingsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
    }

    var installedPackIds by remember {
        mutableStateOf(
            VoicePackManager.ALL_PACKS
                .filter { VoicePackManager.isPackInstalled(context, it.languageTag) }
                .map { it.packId }
                .toSet()
        )
    }

    var isTesting by remember { mutableStateOf(false) }
    var testText by remember { mutableStateOf("") }
    var selectedTestLang by remember { mutableStateOf("bn-BD") }
    var pendingRemoveSpec by remember { mutableStateOf<VoicePackSpec?>(null) }
    val testRms = remember { mutableFloatStateOf(0f) }

    val testEngine = remember {
        VoiceStreamingEngine(
            onReady = { testText = "Listening..." },
            onRms = { rms -> testRms.floatValue = rms },
            onPartial = { text -> testText = normalizePreviewText(text, selectedTestLang) },
            onUtterance = { text -> testText = normalizePreviewText(text, selectedTestLang) },
            onFinal = { text ->
                if (text.isNotBlank()) testText = normalizePreviewText(text, selectedTestLang)
                testRms.floatValue = 0f
                isTesting = false
            },
            onError = { msg ->
                testRms.floatValue = 0f
                isTesting = false
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            },
        )
    }

    DisposableEffect(Unit) {
        onDispose { testEngine.release() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column {
                Text(
                    text = "Lekhani Voice",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Offline speech engine for Android",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        VoiceSectionCard(
            title = "Offline Packs",
            icon = Icons.Filled.Download,
        ) {
            VoicePackManager.ALL_PACKS.forEachIndexed { idx, spec ->
                val installed = spec.packId in installedPackIds
                var downloading by remember(spec.packId) { mutableStateOf(false) }
                var progress by remember(spec.packId) { mutableFloatStateOf(0f) }

                if (idx > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = spec.displayName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when {
                                    downloading -> "${(progress * 100).toInt()}%"
                                    installed -> "Installed · ${spec.approxSizeMb} MB"
                                    else -> "${spec.approxSizeMb} MB"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (installed) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (installed) {
                            TextButton(
                                onClick = { pendingRemoveSpec = spec },
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                            ) {
                                Text("Remove")
                            }
                        } else {
                            FilledTonalButton(
                                enabled = !downloading,
                                shape = RoundedCornerShape(10.dp),
                                onClick = {
                                    downloading = true
                                    progress = 0f
                                    scope.launch {
                                        val res = VoicePackManager.downloadAndInstallPack(context, spec.languageTag) { p ->
                                            progress = p
                                        }
                                        downloading = false
                                        if (res.isSuccess) {
                                            installedPackIds = installedPackIds + spec.packId
                                        } else {
                                            Toast.makeText(
                                                context,
                                                res.exceptionOrNull()?.message ?: "Download failed",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    }
                                },
                            ) {
                                Text(if (downloading) "Downloading" else "Download", maxLines = 1)
                            }
                        }
                    }
                    if (downloading) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        VoiceSectionCard(
            title = "Microphone",
            icon = Icons.Filled.Mic,
        ) {
            if (!hasMicPermission) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Microphone access is required for voice typing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                    )
                    FilledTonalButton(
                        shape = RoundedCornerShape(10.dp),
                        onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    ) {
                        Text("Allow")
                    }
                }
            } else {
                val installedSpecs = VoicePackManager.ALL_PACKS.filter {
                    it.packId in installedPackIds
                }
                val activeSpec = installedSpecs.firstOrNull { it.languageTag == selectedTestLang }
                    ?: installedSpecs.firstOrNull()
                if (activeSpec != null && selectedTestLang != activeSpec.languageTag) {
                    selectedTestLang = activeSpec.languageTag
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (isTesting) "Speak now" else "Test voice input",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            )
                            if (installedSpecs.size > 1) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    onClick = {
                                        if (isTesting) {
                                            testEngine.cancel()
                                            isTesting = false
                                            testRms.floatValue = 0f
                                        }
                                        selectedTestLang = if (selectedTestLang.startsWith("en")) "bn-BD" else "en-US"
                                        testText = ""
                                    },
                                ) {
                                    Text(
                                        text = if (selectedTestLang.startsWith("en")) "EN" else "BN",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        if (testText.isNotBlank()) {
                            Text(
                                text = testText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    OutlinedButton(
                        enabled = activeSpec != null,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        onClick = {
                            if (isTesting) {
                                testEngine.stop()
                                isTesting = false
                            } else if (activeSpec != null) {
                                testText = ""
                                isTesting = true
                                testEngine.start(VoicePackManager.getPackDir(context, activeSpec.languageTag))
                            }
                        },
                    ) {
                        Text(if (isTesting) "Stop" else "Test")
                    }
                }
                if (isTesting) {
                    LiveLevelBar(
                        rmsProvider = { testRms.floatValue },
                        accent = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        VoiceSectionCard(
            title = "System Integration",
            icon = Icons.Filled.SettingsVoice,
        ) {
            Text(
                text = "Lekhani Keyboard detects this app automatically. You can also choose it as Android's default speech recognizer to use it in other apps.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                onClick = {
                    val launched = runCatching {
                        context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
                    }.isSuccess
                    if (!launched) {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_SETTINGS))
                        }
                    }
                },
            ) {
                Icon(
                    imageVector = Icons.Filled.SettingsVoice,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Open System Voice Settings")
            }
        }

        Text(
            text = "All speech processing runs locally on your device. No audio is sent off-device.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }

    pendingRemoveSpec?.let { spec ->
        AlertDialog(
            onDismissRequest = { pendingRemoveSpec = null },
            title = { Text("Remove ${spec.displayName} pack?") },
            text = { Text("This deletes the ${spec.approxSizeMb} MB offline voice model from your device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        VoicePackManager.deletePack(context, spec.languageTag)
                        installedPackIds = installedPackIds - spec.packId
                        pendingRemoveSpec = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveSpec = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

private val ENGLISH_PRONOUN_I = Regex("""\bi(?=('m|'ve|'ll|'d)\b|\b)""")

private fun normalizePreviewText(raw: String, langTag: String): String {
    val cleaned = raw.trim()
    if (cleaned.isEmpty() || !langTag.startsWith("en")) return cleaned
    if (cleaned.none { it.isLetter() } || cleaned.any { it in 'a'..'z' }) return cleaned
    return ENGLISH_PRONOUN_I.replace(cleaned.lowercase(Locale.ROOT), "I")
}

@Composable
private fun VoiceSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            content()
        }
    }
}

@Composable
private fun LiveLevelBar(rmsProvider: () -> Float, accent: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.16f)),
    ) {
        val level = rmsProvider().coerceIn(0f, 1f)
        if (level > 0.01f) {
            drawRoundRect(
                color = accent,
                topLeft = Offset.Zero,
                size = Size(size.width * level, size.height),
                cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f),
            )
        }
    }
}
