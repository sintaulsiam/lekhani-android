package com.lekhani.android.ui.dictionary

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.data.dictionary.ContributionHelper
import com.lekhani.android.data.dictionary.ContributionHelper.ContributionItem
import com.lekhani.android.data.dictionary.ContributionHelper.ContributionKind
import com.lekhani.android.data.settings.KeyboardPreferences
import com.lekhani.android.data.settings.LekhaniPrefsProvider
import com.lekhani.android.model.LayoutRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Modern, flexible Material 3 Expressive bottom sheet for opt-in dictionary suggestions.
 *
 * Key UX & privacy guarantees:
 * - Zero telemetry: nothing is pre-selected and nothing sends automatically.
 * - `Pairs` (word bigrams) are strictly excluded from `All` and must be picked individually.
 * - Expandable search, live per-category selection counts, scoped bulk actions,
 *   collapsible exact-JSON preview, Copy/GitHub/Share actions, and inline sent confirmation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContributeImprovementsDialog(
    learnerSnapshot: ContributionHelper.LearnerSnapshot,
    shortcuts: Map<String, String>,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSubmitted: () -> Unit = {},
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val contribPrefs = remember(context) { KeyboardPreferences.get(context) }
    val activeLayoutHint = remember(context) {
        LekhaniPrefsProvider.getDevicePrefs(context)
            .getString(LayoutRegistry.PREF_ACTIVE_LAYOUT, "LPS_PHONETIC")
            ?.takeIf { it.isNotBlank() } ?: "LPS_PHONETIC"
    }

    var sentHashes by remember { mutableStateOf(contribPrefs.contributedItemHashes) }
    var selectedCategory by remember { mutableStateOf<ContributionKind?>(null) } // null = All (no pairs)
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showJsonPreview by remember { mutableStateOf(false) }
    var overflowMenuExpanded by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var lastSentCount by remember { mutableIntStateOf(0) }
    var showSuccessState by remember { mutableStateOf(false) }

    val allCandidates = remember(learnerSnapshot, shortcuts, sentHashes) {
        ContributionHelper.buildContributionCandidates(
            snapshot = learnerSnapshot,
            shortcuts = shortcuts,
            includeWordBigrams = true,
            alreadySentHashes = sentHashes,
        )
    }
    val nonPairCandidates = remember(allCandidates) {
        allCandidates.filter { it.kind != ContributionKind.WORD_BIGRAM }
    }
    val countsByKind = remember(allCandidates) {
        allCandidates.groupingBy { it.kind }.eachCount()
    }

    var selectedIds by remember(learnerSnapshot, shortcuts) { mutableStateOf(emptySet<String>()) }
    val selectedItems = remember(allCandidates, selectedIds) {
        allCandidates.filter { it.id in selectedIds }
    }
    val selectedCountsByKind = remember(selectedItems) {
        selectedItems.groupingBy { it.kind }.eachCount()
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    val categoryCandidates = remember(allCandidates, nonPairCandidates, selectedCategory) {
        when (selectedCategory) {
            null -> nonPairCandidates
            else -> allCandidates.filter { it.kind == selectedCategory }
        }
    }
    val visibleCandidates = remember(categoryCandidates, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            categoryCandidates
        } else {
            categoryCandidates.filter { item ->
                item.targetBn.lowercase().contains(normalizedQuery) ||
                    item.sourceKey.lowercase().contains(normalizedQuery)
            }
        }
    }
    val payloadJson = remember(selectedItems, activeLayoutHint) {
        ContributionHelper.buildContributionJson(selectedItems, layoutHint = activeLayoutHint)
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        AnimatedContent(
            targetState = showSuccessState,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "share_sheet_state",
        ) { isSuccess ->
            if (isSuccess) {
                SentConfirmationContent(
                    sentCount = lastSentCount,
                    remainingCount = allCandidates.size,
                    isEnglish = isEnglish,
                    onReviewRemaining = { showSuccessState = false },
                    onDone = onDismiss,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 20.dp),
                ) {
                    // Header row with optional Search & JSON preview icons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEnglish) "Share improvements" else "উন্নতি শেয়ার করুন",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                        if (allCandidates.size >= 5) {
                            IconButton(
                                onClick = {
                                    searchExpanded = !searchExpanded
                                    if (!searchExpanded) searchQuery = ""
                                },
                            ) {
                                Icon(
                                    imageVector = if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                                    contentDescription = if (isEnglish) "Search items" else "খুঁজুন",
                                    tint = if (searchExpanded) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (selectedItems.isNotEmpty()) {
                            IconButton(onClick = { showJsonPreview = !showJsonPreview }) {
                                Icon(
                                    imageVector = Icons.Outlined.DataObject,
                                    contentDescription = if (isEnglish) "Preview exact JSON" else "JSON দেখুন",
                                    tint = if (showJsonPreview) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isEnglish)
                            "Pick only what you want to share. No IDs, IPs, or sentences leave your device."
                        else
                            "শুধু পছন্দের আইটেমগুলো বাছুন। কোনো আইডি, আইপি বা বাক্য পাঠানো হয় না।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
                    )

                    if (allCandidates.isEmpty()) {
                        EmptyCandidatesContent(
                            isEnglish = isEnglish,
                            onDismiss = onDismiss,
                        )
                    } else {
                        // Expandable inline search field
                        AnimatedVisibility(
                            visible = searchExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                placeholder = {
                                    Text(
                                        if (isEnglish) "Filter words or keys..." else "শব্দ বা কি খুঁজুন...",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = if (isEnglish) "Clear search" else "খোঁজা মুছুন",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                },
                            )
                        }

                        // Horizontally scrollable category FilterChips with live selected counts
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val nonPairSelectedCount = selectedItems.count {
                                it.kind != ContributionKind.WORD_BIGRAM
                            }
                            val allLabel = if (nonPairSelectedCount > 0) {
                                if (isEnglish) "All $nonPairSelectedCount/${nonPairCandidates.size}"
                                else "সব $nonPairSelectedCount/${nonPairCandidates.size}"
                            } else {
                                if (isEnglish) "All ${nonPairCandidates.size}"
                                else "সব ${nonPairCandidates.size}"
                            }
                            val selectedChipColors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text(allLabel, fontWeight = if (selectedCategory == null) FontWeight.SemiBold else FontWeight.Medium) },
                                colors = selectedChipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selectedCategory == null,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                    borderWidth = 1.dp,
                                    selectedBorderWidth = 1.dp,
                                ),
                            )

                            val orderedKinds = listOf(
                                ContributionKind.OVERRIDE to (if (isEnglish) "Overrides" else "ওভাররাইড"),
                                ContributionKind.TYPO_FIX to (if (isEnglish) "Fixes" else "সংশোধন"),
                                ContributionKind.MISSING_WORD to (if (isEnglish) "Words" else "শব্দ"),
                                ContributionKind.SHORTHAND to (if (isEnglish) "Shortcuts" else "শর্টকাট"),
                                ContributionKind.WORD_BIGRAM to (if (isEnglish) "Pairs" else "জোড়া"),
                            )
                            for ((kind, label) in orderedKinds) {
                                val total = countsByKind[kind] ?: 0
                                if (total > 0) {
                                    val sel = selectedCountsByKind[kind] ?: 0
                                    val chipText = if (sel > 0) "$label $sel/$total" else "$label $total"
                                    val isSelected = selectedCategory == kind
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedCategory = kind },
                                        label = { Text(chipText, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium) },
                                        colors = selectedChipColors,
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = isSelected,
                                            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                            borderWidth = 1.dp,
                                            selectedBorderWidth = 1.dp,
                                        ),
                                    )
                                }
                            }
                        }

                        // Contextual opt-in note when viewing word pairs
                        AnimatedVisibility(
                            visible = selectedCategory == ContributionKind.WORD_BIGRAM,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (isEnglish)
                                        "Excluded from All — pick pairs individually."
                                    else
                                        "সব তালিকার বাইরে রাখা হয়েছে — আলাদা করে বাছুন।",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        // Smart scoped selection toolbar
                        val visibleIds = remember(visibleCandidates) { visibleCandidates.map { it.id }.toSet() }
                        val visibleSelectedCount = remember(visibleIds, selectedIds) {
                            visibleIds.count { it in selectedIds }
                        }
                        val hasOutsideSelection = selectedIds.size > visibleSelectedCount

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val summaryText = when {
                                selectedItems.isEmpty() -> if (isEnglish) "None selected" else "কোনোটি নির্বাচিত নয়"
                                isEnglish -> "${selectedItems.size} selected"
                                else -> "${selectedItems.size} টি নির্বাচিত"
                            }
                            Text(
                                text = summaryText,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedItems.isNotEmpty()) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (visibleCandidates.isNotEmpty() && visibleSelectedCount < visibleCandidates.size) {
                                    TextButton(onClick = { selectedIds = selectedIds + visibleIds }) {
                                        Text(if (isEnglish) "Select all" else "সব নির্বাচন")
                                    }
                                }
                                if (visibleSelectedCount > 0) {
                                    TextButton(onClick = { selectedIds = selectedIds - visibleIds }) {
                                        Text(if (isEnglish) "Deselect" else "বাদ দিন")
                                    }
                                } else if (hasOutsideSelection) {
                                    TextButton(onClick = { selectedIds = emptySet() }) {
                                        Text(if (isEnglish) "Clear all" else "সব মুছুন")
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        if (visibleCandidates.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (normalizedQuery.isNotEmpty()) {
                                        if (isEnglish) "No matches for \"$searchQuery\""
                                        else "\"$searchQuery\" পাওয়া যায়নি"
                                    } else {
                                        if (isEnglish) "No items in this category."
                                        else "এই বিভাগে কোনো আইটেম নেই।"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 280.dp)
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                items(visibleCandidates, key = { it.id }) { item ->
                                    ContributionItemRow(
                                        item = item,
                                        checked = item.id in selectedIds,
                                        showTypeTag = selectedCategory == null,
                                        isEnglish = isEnglish,
                                        onToggle = {
                                            selectedIds = if (item.id in selectedIds) {
                                                selectedIds - item.id
                                            } else {
                                                selectedIds + item.id
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        // Collapsible syntax-highlighted exact JSON preview
                        AnimatedVisibility(
                            visible = showJsonPreview && selectedItems.isNotEmpty(),
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            val keyColor = MaterialTheme.colorScheme.primary
                            val valueColor = MaterialTheme.colorScheme.tertiary
                            val numberColor = MaterialTheme.colorScheme.secondary
                            val punctColor = MaterialTheme.colorScheme.onSurfaceVariant
                            val highlightedJson = remember(payloadJson, keyColor, valueColor, numberColor, punctColor) {
                                highlightJson(
                                    json = payloadJson,
                                    keyColor = keyColor,
                                    valueColor = valueColor,
                                    numberColor = numberColor,
                                    punctColor = punctColor,
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 8.dp),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = if (isEnglish) "Exact JSON · ${payloadJson.toByteArray().size} B"
                                            else "JSON · ${payloadJson.toByteArray().size} বাইট",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        IconButton(
                                            onClick = { copyToClipboard(context, payloadJson, isEnglish) },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = if (isEnglish) "Copy JSON" else "JSON কপি করুন",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    Text(
                                        text = highlightedJson,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            lineHeight = 16.sp,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 220.dp)
                                            .verticalScroll(rememberScrollState())
                                            .horizontalScroll(rememberScrollState())
                                            .padding(12.dp),
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        // Clean modern action dock: Copy icon + Overflow (GitHub / Share) + Primary Send pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalIconButton(
                                enabled = selectedItems.isNotEmpty() && !isSubmitting,
                                onClick = {
                                    copyToClipboard(context, payloadJson, isEnglish)
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = if (isEnglish) "Copy JSON" else "JSON কপি করুন",
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            Box {
                                IconButton(
                                    enabled = selectedItems.isNotEmpty() && !isSubmitting,
                                    onClick = { overflowMenuExpanded = true },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MoreVert,
                                        contentDescription = if (isEnglish) "More options" else "আরও বিকল্প",
                                    )
                                }
                                DropdownMenu(
                                    expanded = overflowMenuExpanded,
                                    onDismissRequest = { overflowMenuExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isEnglish) "Open as GitHub issue" else "GitHub ইস্যু খুলুন") },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Code, contentDescription = null)
                                        },
                                        onClick = {
                                            overflowMenuExpanded = false
                                            openGitHubOrShare(context, payloadJson)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isEnglish) "Share JSON…" else "JSON শেয়ার করুন…") },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Share, contentDescription = null)
                                        },
                                        onClick = {
                                            overflowMenuExpanded = false
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/json"
                                                putExtra(Intent.EXTRA_TEXT, payloadJson)
                                            }
                                            context.startActivity(Intent.createChooser(share, "Share JSON"))
                                        },
                                    )
                                }
                            }

                            Button(
                                enabled = selectedItems.isNotEmpty() && !isSubmitting,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                onClick = {
                                    isSubmitting = true
                                    val itemsToSend = selectedItems
                                    coroutineScope.launch {
                                        val batchResult = withContext(Dispatchers.IO) {
                                            ContributionHelper.submitContributionsBatched(
                                                items = itemsToSend,
                                                layoutHint = activeLayoutHint,
                                            )
                                        }
                                        isSubmitting = false
                                        if (batchResult.succeededItems.isNotEmpty()) {
                                            val sentIds = batchResult.succeededItems.map { it.id }.toSet()
                                            contribPrefs.recordContributedItemHashes(
                                                batchResult.succeededItems.map { it.shortHash() },
                                            )
                                            sentHashes = contribPrefs.contributedItemHashes
                                            selectedIds = selectedIds - sentIds
                                            onSubmitted()
                                            val stillHasCategory = selectedCategory == null ||
                                                allCandidates.any {
                                                    it.kind == selectedCategory && it.shortHash() !in sentHashes
                                                }
                                            if (!stillHasCategory) selectedCategory = null
                                        }
                                        if (batchResult.error == null) {
                                            selectedIds = emptySet()
                                            searchQuery = ""
                                            showJsonPreview = false
                                            lastSentCount = batchResult.acceptedCount
                                            showSuccessState = true
                                        } else {
                                            val partialPrefix = if (batchResult.succeededItems.isNotEmpty()) {
                                                if (isEnglish) "Sent ${batchResult.succeededItems.size}, remaining failed: "
                                                else "${batchResult.succeededItems.size} টি পাঠানো হয়েছে, বাকি ব্যর্থ: "
                                            } else {
                                                if (isEnglish) "Failed: " else "ব্যর্থ: "
                                            }
                                            Toast.makeText(
                                                context,
                                                "$partialPrefix${batchResult.error.message}",
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        }
                                    }
                                },
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (isEnglish) "Sending…" else "পাঠানো হচ্ছে…")
                                } else {
                                    Text(
                                        when {
                                            selectedItems.isEmpty() -> if (isEnglish) "Send" else "পাঠান"
                                            isEnglish -> "Send ${selectedItems.size}"
                                            else -> "পাঠান (${selectedItems.size})"
                                        },
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContributionItemRow(
    item: ContributionItem,
    checked: Boolean,
    showTypeTag: Boolean,
    isEnglish: Boolean,
    onToggle: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            Color.Transparent
        },
        label = "contrib_row_bg",
    )
    val dimColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryTextColor = MaterialTheme.colorScheme.onSurface
    val accentColor = MaterialTheme.colorScheme.primary

    val formattedLabel = remember(item, dimColor, primaryTextColor, accentColor) {
        buildAnnotatedString {
            when (item.kind) {
                ContributionKind.MISSING_WORD -> {
                    withStyle(SpanStyle(color = primaryTextColor, fontWeight = FontWeight.SemiBold)) {
                        append(item.targetBn)
                    }
                }
                ContributionKind.WORD_BIGRAM -> {
                    withStyle(SpanStyle(color = primaryTextColor, fontWeight = FontWeight.SemiBold)) {
                        append(item.sourceKey)
                    }
                    withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold)) {
                        append("  +  ")
                    }
                    withStyle(SpanStyle(color = primaryTextColor, fontWeight = FontWeight.SemiBold)) {
                        append(item.targetBn)
                    }
                }
                else -> {
                    withStyle(SpanStyle(color = dimColor, fontWeight = FontWeight.Medium)) {
                        append(item.sourceKey)
                    }
                    withStyle(SpanStyle(color = dimColor.copy(alpha = 0.65f))) {
                        append("  →  ")
                    }
                    withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.SemiBold)) {
                        append(item.targetBn)
                    }
                }
            }
        }
    }

    val typeLabel = when (item.kind) {
        ContributionKind.OVERRIDE -> if (isEnglish) "override" else "ওভাররাইড"
        ContributionKind.TYPO_FIX -> if (isEnglish) "fix" else "সংশোধন"
        ContributionKind.MISSING_WORD -> if (isEnglish) "word" else "শব্দ"
        ContributionKind.SHORTHAND -> if (isEnglish) "shortcut" else "শর্টকাট"
        ContributionKind.WORD_BIGRAM -> if (isEnglish) "pair" else "জোড়া"
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, end = 12.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggle() },
            )
            Text(
                text = formattedLabel,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showTypeTag) {
                Text(
                    text = typeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptyCandidatesContent(
    isEnglish: Boolean,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
    ) {
        Text(
            text = if (isEnglish)
                "Nothing to share yet. Add a custom word, shortcut, or pick a suggestion while typing."
            else
                "এখনও শেয়ার করার মতো কিছু নেই। নতুন শব্দ বা শর্টকাট যোগ করলে এখানে দেখাবে।",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 20.dp),
        )
        FilledTonalButton(
            onClick = onDismiss,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (isEnglish) "Done" else "ঠিক আছে")
        }
    }
}

@Composable
private fun SentConfirmationContent(
    sentCount: Int,
    remainingCount: Int,
    isEnglish: Boolean,
    onReviewRemaining: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (isEnglish) "Sent $sentCount items" else "$sentCount টি পাঠানো হয়েছে",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isEnglish)
                "Thank you — only your selected suggestions were shared."
            else
                "ধন্যবাদ — কেবল আপনার নির্বাচিত আইটেমগুলোই পাঠানো হয়েছে।",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (remainingCount > 0) {
                FilledTonalButton(
                    onClick = onReviewRemaining,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (isEnglish) "Review more" else "আরও দেখুন")
                }
            }
            Button(
                onClick = onDone,
                shape = CircleShape,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (isEnglish) "Done" else "ঠিক আছে")
            }
        }
    }
}

private fun highlightJson(
    json: String,
    keyColor: Color,
    valueColor: Color,
    numberColor: Color,
    punctColor: Color,
) = buildAnnotatedString {
    var i = 0
    val n = json.length
    while (i < n) {
        val ch = json[i]
        when {
            ch == '"' -> {
                val start = i
                i++
                while (i < n) {
                    if (json[i] == '\\' && i + 1 < n) {
                        i += 2
                        continue
                    }
                    if (json[i] == '"') {
                        i++
                        break
                    }
                    i++
                }
                var j = i
                while (j < n && json[j].isWhitespace()) j++
                val isKey = j < n && json[j] == ':'
                val token = json.substring(start, i)
                withStyle(
                    SpanStyle(
                        color = if (isKey) keyColor else valueColor,
                        fontWeight = if (isKey) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                ) {
                    append(token)
                }
            }
            ch.isDigit() || (ch == '-' && i + 1 < n && json[i + 1].isDigit()) -> {
                val start = i
                i++
                while (i < n && (json[i].isDigit() || json[i] == '.')) i++
                withStyle(SpanStyle(color = numberColor, fontWeight = FontWeight.Medium)) {
                    append(json.substring(start, i))
                }
            }
            else -> {
                withStyle(SpanStyle(color = punctColor)) {
                    append(ch)
                }
                i++
            }
        }
    }
}

private fun copyToClipboard(context: Context, json: String, isEnglish: Boolean) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Lekhani Suggestions", json))
    Toast.makeText(
        context,
        if (isEnglish) "Copied JSON" else "JSON কপি হয়েছে",
        Toast.LENGTH_SHORT,
    ).show()
}

private fun openGitHubOrShare(context: Context, payloadJson: String) {
    val url = ContributionHelper.buildGitHubIssueUrl(payloadJson)
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_TEXT, payloadJson)
        }
        context.startActivity(Intent.createChooser(share, "Share JSON"))
    }
}
