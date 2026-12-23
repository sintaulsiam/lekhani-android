package com.lekhani.android.ui.theme

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lekhani.android.theme.CustomThemeManager
import com.lekhani.android.theme.KeyboardTheme
import com.lekhani.android.theme.ThemeSchema

/**
 * Dialog for sharing a single theme as a `.lekhani-theme.json` file or compact `lekhani://` link.
 */
@Composable
fun ThemeShareDialog(
    theme: KeyboardTheme,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val manager = remember { CustomThemeManager.get(context) }
    val packageJson = remember(theme) { ThemeSchema.encodeSinglePackage(theme, pretty = true) }
    val shareLink = remember(theme) { ThemeSchema.encodeShareCode(theme) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isEnglish) "Share Theme" else "থিম শেয়ার করুন",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                ThemeSwatchRow(theme = theme, isEnglish = isEnglish)

                FilledTonalButton(
                    onClick = {
                        val intent = manager.createThemeFileShareIntent(
                            payloadJson = packageJson,
                            baseName = theme.nameEnglish,
                            isPack = false,
                            chooserTitle = if (isEnglish) "Share Theme File" else "থিম ফাইল শেয়ার করুন",
                        )
                        context.startActivity(intent)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isEnglish) "Share File" else "ফাইল শেয়ার করুন")
                }

                FilledTonalButton(
                    onClick = {
                        val intent = manager.createShareCodeIntent(
                            shareCode = shareLink,
                            title = theme.nameEnglish,
                            chooserTitle = if (isEnglish) "Share Theme Link" else "থিম লিংক শেয়ার করুন",
                        )
                        context.startActivity(intent)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isEnglish) "Share Link" else "লিংক শেয়ার করুন")
                }

                val qrBitmap = remember(shareLink) { renderThemeQrBitmap(shareLink, 384) }
                if (qrBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        androidx.compose.foundation.Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = if (isEnglish) "Offline theme QR code" else "অফলাইন থিম কিউআর কোড",
                            modifier = Modifier
                                .size(156.dp)
                                .padding(8.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            copyToClipboard(context, "Lekhani Theme Link", shareLink)
                            Toast.makeText(
                                context,
                                if (isEnglish) "Share link copied" else "শেয়ার লিংক কপি হয়েছে",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isEnglish) "Copy Link" else "লিংক কপি", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            copyToClipboard(context, "Lekhani Theme JSON", packageJson)
                            Toast.makeText(
                                context,
                                if (isEnglish) "JSON copied" else "JSON কপি হয়েছে",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isEnglish) "Copy JSON" else "JSON কপি", fontSize = 12.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(onClick = onDismiss, shape = CircleShape) {
                        Text(if (isEnglish) "Close" else "বন্ধ করুন")
                    }
                }
            }
        }
    }
}

/**
 * Dialog for exporting/sharing a collection (theme pack) of selected themes.
 */
@Composable
fun ThemePackExportDialog(
    availableThemes: List<KeyboardTheme>,
    initialSelectedIds: Set<String> = emptySet(),
    isEnglish: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val manager = remember { CustomThemeManager.get(context) }
    var packName by remember { mutableStateOf(if (isEnglish) "My Theme Pack" else "আমার থিম প্যাক") }
    var packAuthor by remember { mutableStateOf("") }
    var packDescription by remember { mutableStateOf("") }
    val selectedIds = remember {
        mutableStateListOf<String>().apply {
            if (initialSelectedIds.isNotEmpty()) addAll(initialSelectedIds)
            else addAll(availableThemes.take(3).map { it.id })
        }
    }

    val chosenThemes = remember(availableThemes, selectedIds.size, selectedIds.toList()) {
        availableThemes.filter { it.id in selectedIds }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CollectionsBookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isEnglish) "Share Theme Pack" else "থিম প্যাক শেয়ার করুন",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                OutlinedTextField(
                    value = packName,
                    onValueChange = { packName = it },
                    label = { Text(if (isEnglish) "Pack Name" else "প্যাকের নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = packAuthor,
                        onValueChange = { packAuthor = it },
                        label = { Text(if (isEnglish) "Author" else "নির্মাতা") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedTextField(
                        value = packDescription,
                        onValueChange = { packDescription = it },
                        label = { Text(if (isEnglish) "Note" else "বিবরণ") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(12.dp),
                    )
                }

                Text(
                    text = if (isEnglish) "Select themes (${chosenThemes.size} selected)" else "থিম নির্বাচন করুন (${chosenThemes.size}টি)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    availableThemes.forEach { t ->
                        val checked = t.id in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                                .clickable {
                                    if (checked) selectedIds.remove(t.id)
                                    else if (selectedIds.size < ThemeSchema.MAX_PACK_THEMES) selectedIds.add(t.id)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked && t.id !in selectedIds && selectedIds.size < ThemeSchema.MAX_PACK_THEMES) {
                                        selectedIds.add(t.id)
                                    } else if (!isChecked) {
                                        selectedIds.remove(t.id)
                                    }
                                },
                            )
                            MiniColorDots(theme = t)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isEnglish) t.nameEnglish else t.nameBengali,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        enabled = chosenThemes.isNotEmpty(),
                        onClick = {
                            val json = ThemeSchema.encodePackPackage(
                                themes = chosenThemes,
                                packName = packName,
                                author = packAuthor,
                                description = packDescription,
                            )
                            val intent = manager.createThemeFileShareIntent(
                                payloadJson = json,
                                baseName = packName,
                                isPack = true,
                                chooserTitle = if (isEnglish) "Share Theme Pack File" else "থিম প্যাক ফাইল শেয়ার করুন",
                            )
                            context.startActivity(intent)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isEnglish) "Share File" else "ফাইল শেয়ার", fontSize = 12.sp)
                    }
                    FilledTonalButton(
                        enabled = chosenThemes.isNotEmpty(),
                        onClick = {
                            val link = ThemeSchema.encodePackShareCode(
                                themes = chosenThemes,
                                packName = packName,
                                author = packAuthor,
                                description = packDescription,
                            )
                            val intent = manager.createShareCodeIntent(
                                shareCode = link,
                                title = packName,
                                chooserTitle = if (isEnglish) "Share Theme Pack Link" else "প্যাক লিংক শেয়ার করুন",
                            )
                            context.startActivity(intent)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isEnglish) "Share Link" else "লিংক শেয়ার", fontSize = 12.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(onClick = onDismiss, shape = CircleShape) {
                        Text(if (isEnglish) "Cancel" else "বাতিল")
                    }
                }
            }
        }
    }
}

/**
 * Dialog for importing a single theme or a whole theme pack from a file, share link, or raw JSON.
 */
@Composable
fun ThemeImportDialog(
    initialPayload: String = "",
    isEnglish: Boolean,
    onPickFile: () -> Unit,
    onImportThemes: (List<KeyboardTheme>, applyFirst: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var payloadText by remember(initialPayload) { mutableStateOf(initialPayload) }
    val parsed = remember(payloadText) {
        if (payloadText.isBlank()) null else ThemeSchema.parseAny(payloadText)
    }
    val selectedIndices = remember(parsed) {
        mutableStateListOf<Int>().apply {
            if (parsed != null) addAll(parsed.entries.indices)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.FileDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEnglish) "Import Theme / Pack" else "থিম / প্যাক ইমপোর্ট করুন",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    FilledTonalButton(
                        onClick = onPickFile,
                        shape = CircleShape,
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isEnglish) "File" else "ফাইল", fontSize = 12.sp)
                    }
                }

                OutlinedTextField(
                    value = payloadText,
                    onValueChange = { payloadText = it },
                    label = {
                        Text(if (isEnglish) "Link or JSON" else "লিংক বা JSON")
                    },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )

                if (parsed != null) {
                    if (parsed.errors.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                parsed.errors.forEach { err ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = err,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (parsed.hasThemes) {
                        val headerTitle = if (parsed.isPack) {
                            val name = parsed.packName.ifBlank { if (isEnglish) "Theme Pack" else "থিম প্যাক" }
                            "$name (${parsed.entries.size})"
                        } else {
                            if (isEnglish) parsed.entries.first().theme.nameEnglish else parsed.entries.first().theme.nameBengali
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = headerTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                if (parsed.packAuthor.isNotBlank() || parsed.packDescription.isNotBlank()) {
                                    Text(
                                        text = listOfNotNull(
                                            parsed.packAuthor.takeIf { it.isNotBlank() }?.let { "by $it" },
                                            parsed.packDescription.takeIf { it.isNotBlank() },
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                parsed.entries.forEachIndexed { idx, entry ->
                                    val checked = idx in selectedIndices
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .clickable {
                                                if (parsed.isPack) {
                                                    if (checked) selectedIndices.remove(idx) else selectedIndices.add(idx)
                                                }
                                            }
                                            .padding(8.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (parsed.isPack) {
                                                Checkbox(
                                                    checked = checked,
                                                    onCheckedChange = { c ->
                                                        if (c && idx !in selectedIndices) selectedIndices.add(idx)
                                                        else if (!c) selectedIndices.remove(idx)
                                                    },
                                                )
                                            }
                                            MiniColorDots(theme = entry.theme)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isEnglish) entry.theme.nameEnglish else entry.theme.nameBengali,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = buildString {
                                                        append(if (entry.theme.isDark) "Dark" else "Light")
                                                        if (entry.theme.isRgbChroma) append(" • ${entry.theme.chromaMode.titleEnglish}")
                                                        if (entry.theme.author.isNotBlank()) append(" • ${entry.theme.author}")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (checked) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        if (entry.warnings.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            entry.warnings.forEach { w ->
                                                Text(
                                                    text = w,
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.tertiary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val selectedThemes = remember(parsed, selectedIndices.size, selectedIndices.toList()) {
                    parsed?.entries
                        ?.filterIndexed { idx, _ -> idx in selectedIndices }
                        ?.map { it.theme }
                        .orEmpty()
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    OutlinedButton(onClick = onDismiss, shape = CircleShape) {
                        Text(if (isEnglish) "Cancel" else "বাতিল")
                    }
                    if (selectedThemes.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = { onImportThemes(selectedThemes, false) },
                            shape = CircleShape,
                        ) {
                            Text(if (isEnglish) "Import" else "ইমপোর্ট")
                        }
                        Button(
                            onClick = { onImportThemes(selectedThemes, true) },
                            shape = CircleShape,
                        ) {
                            Text(if (isEnglish) "Import & Apply" else "ইমপোর্ট ও সেট")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatchRow(theme: KeyboardTheme, isEnglish: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MiniColorDots(theme = theme)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isEnglish) theme.nameEnglish else theme.nameBengali,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append(if (theme.isDark) "Dark" else "Light")
                    if (theme.author.isNotBlank()) append(" • by ${theme.author}")
                    if (theme.isRgbChroma) append(" • ${theme.chromaMode.titleEnglish}")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MiniColorDots(theme: KeyboardTheme) {
    val colors = listOf(theme.backgroundColor, theme.keyNormalColor, theme.accentColor, theme.labelColor)
    Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
        colors.forEach { argb ->
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape),
            )
        }
    }
}

private fun renderThemeQrBitmap(content: String, sizePx: Int): android.graphics.Bitmap? {
    if (content.isBlank()) return null
    return runCatching {
        val hints = mapOf(
            com.google.zxing.EncodeHintType.MARGIN to 1,
            com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val matrix = com.google.zxing.qrcode.QRCodeWriter().encode(
            content,
            com.google.zxing.BarcodeFormat.QR_CODE,
            sizePx,
            sizePx,
            hints,
        )
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            }
        }
        android.graphics.Bitmap.createBitmap(pixels, sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888)
    }.getOrNull()
}

private fun copyToClipboard(context: Context, label: String, text: String) {

    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
