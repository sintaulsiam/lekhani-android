package com.lekhani.android.ui.clipboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lekhani.android.data.clipboard.ClipItem
import com.lekhani.android.data.clipboard.ClipboardSnapshot
import com.lekhani.android.data.clipboard.ExtractedLink
import com.lekhani.android.data.clipboard.LekhaniClipboardStore
import com.lekhani.android.data.clipboard.RetentionPeriod
import com.lekhani.android.data.settings.KeyboardPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ClipboardManagerSheet
 * Material 3 Expressive UI for Lekhani's full in-app Clipboard Suite:
 *  - Configurable auto-clearing retention (default 1 hour, customizable to 6h, 24h, 7d, Never)
 *  - Pin items to top & Save items permanently to long-term vault
 *  - Take, preview, restore, or delete clipboard snapshots
 *  - Combine all items into consolidated text block with 1-click copy/share
 *  - Automatic URL parsing & extraction with domain badges and 1-click vault saving
 *  - Real-time search across all items
 */
@Composable
fun ClipboardManagerSheet(
    clipboardStore: LekhaniClipboardStore,
    prefs: KeyboardPreferences,
    isEnglish: Boolean = false,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) {
        clipboardStore.syncFromSystemClipboard(context)
    }
    val clips by clipboardStore.clips.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }

    // Dialog visibility states
    var showRetentionDialog by remember { mutableStateOf(false) }
    var showCombinedTextDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var clipToEdit by remember { mutableStateOf<ClipItem?>(null) }

    val currentRetention = RetentionPeriod.fromMinutes(prefs.clipboardRetentionMinutes)

    // Filtered lists
    val filteredClips = remember(clips, searchQuery) {
        if (searchQuery.isBlank()) {
            clips
        } else {
            clips.filter { it.text.contains(searchQuery, ignoreCase = true) }
        }
    }

    val pinnedClips = remember(filteredClips) { filteredClips.filter { it.isPinned || it.isSaved } }
    val extractedLinks = remember(clips) { clipboardStore.extractLinks(clips) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── Top App Bar ───────────────────────────────────────────────────────
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEnglish) "Clipboard" else "ক্লিপবোর্ড",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isEnglish) {
                                    if (clips.size == 1) "1 item stored locally" else "${clips.size} items stored locally"
                                } else {
                                    "${clips.size}টি আইটেম সংরক্ষিত"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))

                    // Compact Header Actions: Retention + Combine + Clean Up
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showRetentionDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = if (isEnglish) currentRetention.labelEnglish else currentRetention.labelBengali,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                        if (clips.size >= 2) {
                            IconButton(
                                onClick = { showCombinedTextDialog = true },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Assignment,
                                    contentDescription = if (isEnglish) "Combine All" else "একত্রিত টেক্সট",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (clips.any { !it.isPinned && !it.isSaved }) {
                            IconButton(
                                onClick = { showClearConfirmDialog = true },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = if (isEnglish) "Clean Up" else "মুছুন",
                                    modifier = Modifier.size(19.dp),
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }

            // ── Search Field ──────────────────────────────────────────────────────
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = {
                    Text(
                        if (isEnglish) "Search copied texts..." else "ক্লিপবোর্ডের লেখা খুঁজুন...",
                        fontSize = 13.sp,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = "Clear search",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )

            // ── Filter Tabs (3 clean tabs: All · Pinned · Links) ──────────────────
            val tabs = listOf(
                Pair(if (isEnglish) "All" else "সব", filteredClips.size),
                Pair(if (isEnglish) "Pinned" else "পিন করা", pinnedClips.size),
                Pair(if (isEnglish) "Links" else "লিংক", extractedLinks.size),
            )

            androidx.compose.material3.TabRow(
                selectedTabIndex = selectedTab.coerceIn(0, tabs.lastIndex),
                divider = { HorizontalDivider() }
            ) {
                tabs.forEachIndexed { index, pair ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = pair.first,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                )
                                Spacer(Modifier.width(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selectedTab == index)
                                        MaterialTheme.colorScheme.primaryContainer
                                    else
                                        MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        text = "${pair.second}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        color = if (selectedTab == index)
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        else
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    )
                }
            }

            // ── Tab Contents ──────────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (selectedTab) {
                    0 -> ClipsListView(
                        clips = filteredClips,
                        isEnglish = isEnglish,
                        emptyMessage = if (isEnglish) "No clipboard items yet" else "ক্লিপবোর্ডে কোনো লেখা নেই",
                        clipboardStore = clipboardStore,
                        onEdit = { clipToEdit = it },
                    )
                    1 -> ClipsListView(
                        clips = pinnedClips,
                        isEnglish = isEnglish,
                        emptyMessage = if (isEnglish) "No pinned items. Tap the pin icon on any item to keep it."
                        else "কোনো পিন করা আইটেম নেই। আইটেম রাখতে পিন আইকনে চাপুন।",
                        clipboardStore = clipboardStore,
                        onEdit = { clipToEdit = it },
                    )
                    else -> LinksListView(
                        links = extractedLinks,
                        isEnglish = isEnglish,
                        clipboardStore = clipboardStore,
                    )
                }
            }
        }
    }

    // ── Retention Period Configuration Dialog ─────────────────────────────────
    if (showRetentionDialog) {
        RetentionPeriodDialog(
            currentPeriod = currentRetention,
            isEnglish = isEnglish,
            onSelectPeriod = { period ->
                prefs.clipboardRetentionMinutes = period.minutes
                clipboardStore.retentionMinutes = period.minutes
                showRetentionDialog = false
                Toast.makeText(
                    context,
                    if (isEnglish) "Auto-clear updated: ${period.labelEnglish}"
                    else "স্বয়ংক্রিয়ভাবে মোছার সময় হালনাগাদ: ${period.labelBengali}",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDismiss = { showRetentionDialog = false },
        )
    }

    // ── Edit Clip Dialog ──────────────────────────────────────────────────────
    clipToEdit?.let { clip ->
        var editFieldText by remember(clip) { mutableStateOf(clip.text) }
        AlertDialog(
            onDismissRequest = { clipToEdit = null },
            title = { Text(if (isEnglish) "Edit Clipboard Item" else "ক্লিপবোর্ড লেখা এডিট করুন") },
            text = {
                OutlinedTextField(
                    value = editFieldText,
                    onValueChange = { editFieldText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    label = { Text(if (isEnglish) "Content" else "লেখা") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (editFieldText.isNotBlank()) {
                        clipboardStore.editClip(clip.id, editFieldText)
                        Toast.makeText(
                            context,
                            if (isEnglish) "Clip updated" else "ক্লিপ হালনাগাদ করা হয়েছে",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    clipToEdit = null
                }) {
                    Text(if (isEnglish) "Save" else "সংরক্ষণ")
                }
            },
            dismissButton = {
                TextButton(onClick = { clipToEdit = null }) {
                    Text(if (isEnglish) "Cancel" else "বাতিল")
                }
            }
        )
    }

    // ── Combined Text Dialog ──────────────────────────────────────────────────
    if (showCombinedTextDialog) {
        val (combined, count) = remember(selectedTab, filteredClips, pinnedClips, extractedLinks) {
            when (selectedTab) {
                2 -> Pair(
                    extractedLinks.joinToString("\n") { it.url },
                    extractedLinks.size,
                )
                1 -> Pair(
                    clipboardStore.getCombinedText(pinnedClips),
                    pinnedClips.size,
                )
                else -> Pair(
                    clipboardStore.getCombinedText(filteredClips),
                    filteredClips.size,
                )
            }
        }

        CombinedTextDialog(
            text = combined,
            itemCount = count,
            isEnglish = isEnglish,
            onDismiss = { showCombinedTextDialog = false },
        )
    }

    // ── Clean Up Confirmation Dialog ──────────────────────────────────────────
    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = {
                Text(if (isEnglish) "Clear Clipboard?" else "ক্লিপবোর্ড পরিষ্কার করবেন?")
            },
            text = {
                Text(
                    if (isEnglish) "This will remove all unpinned clips. Pinned items will be kept safe."
                    else "পিন ছাড়া সব ক্লিপ মুছে যাবে। পিন করা লেখা সম্পূর্ণ নিরাপদ থাকবে।"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        clipboardStore.clearUnpinned()
                        showClearConfirmDialog = false
                        Toast.makeText(
                            context,
                            if (isEnglish) "Unpinned items cleared" else "অপ্রয়োজনীয় ক্লিপ মুছে ফেলা হয়েছে",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Text(if (isEnglish) "Clear" else "মুছুন", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text(if (isEnglish) "Cancel" else "বাতিল")
                }
            }
        )
    }
}

// Tab Content: Clips List

