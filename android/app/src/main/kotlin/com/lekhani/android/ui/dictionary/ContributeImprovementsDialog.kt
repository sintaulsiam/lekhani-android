package com.lekhani.android.ui.dictionary

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.data.dictionary.ContributionHelper
import com.lekhani.android.data.dictionary.ContributionHelper.ContributionKind
import com.lekhani.android.data.settings.KeyboardPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Scalable Material 3 bottom sheet for opt-in dictionary suggestions.
 * - Category FilterChips (All excludes Pairs so bigrams stay strictly opt-in).
 * - LazyColumn for smooth scrolling with hundreds of items.
 * - Select all / Clear scoped strictly to the currently visible category.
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
    var sentHashes by remember { mutableStateOf(contribPrefs.contributedItemHashes) }
    var selectedCategory by remember { mutableStateOf<ContributionKind?>(null) } // null = All (no pairs)
    var showJsonPreview by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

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
    val visibleCandidates = remember(allCandidates, nonPairCandidates, selectedCategory) {
        when (selectedCategory) {
            null -> nonPairCandidates
            else -> allCandidates.filter { it.kind == selectedCategory }
        }
    }

    var selectedIds by remember(learnerSnapshot, shortcuts) { mutableStateOf(emptySet<String>()) }
    val selectedItems = remember(allCandidates, selectedIds) {
        allCandidates.filter { it.id in selectedIds }
    }
    val payloadJson = remember(selectedItems) {
        ContributionHelper.buildContributionJson(selectedItems)
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 20.dp),
        ) {
            Text(
                text = if (isEnglish) "Share improvements" else "উন্নতি শেয়ার করুন",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = if (isEnglish)
                    "Choose what to send. No IDs, IPs, or sentences leave your device."
                else
                    "শুধু পছন্দের আইটেমগুলো বাছুন। কোনো আইডি, আইপি বা বাক্য পাঠানো হয় না।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
            )

            if (allCandidates.isEmpty()) {
                Text(
                    text = if (isEnglish)
                        "Nothing to share yet. Add a custom word, shortcut, or pick a suggestion while typing."
                    else
                        "এখনও শেয়ার করার মতো কিছু নেই। নতুন শব্দ বা শর্টকাট যোগ করলে এখানে দেখাবে।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 20.dp),
                )
                FilledTonalButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isEnglish) "Done" else "ঠিক আছে")
                }
            } else {
                // Horizontally scrollable category filter chips (scales cleanly to future kinds)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = {
                            Text(
                                if (isEnglish) "All (${nonPairCandidates.size})"
                                else "সব (${nonPairCandidates.size})",
                            )
                        },
                    )
                    val orderedKinds = listOf(
                        ContributionKind.OVERRIDE to (if (isEnglish) "Overrides" else "ওভাররাইড"),
                        ContributionKind.TYPO_FIX to (if (isEnglish) "Fixes" else "সংশোধন"),
                        ContributionKind.MISSING_WORD to (if (isEnglish) "Words" else "শব্দ"),
                        ContributionKind.SHORTHAND to (if (isEnglish) "Shortcuts" else "শর্টকাট"),
                        ContributionKind.WORD_BIGRAM to (if (isEnglish) "Pairs" else "জোড়া"),
                    )
                    for ((kind, label) in orderedKinds) {
                        val cnt = countsByKind[kind] ?: 0
                        if (cnt > 0) {
                            FilterChip(
                                selected = selectedCategory == kind,
                                onClick = { selectedCategory = kind },
                                label = { Text("$label ($cnt)") },
                            )
                        }
                    }
                }

                // Scoped selection header
                val visibleIds = remember(visibleCandidates) { visibleCandidates.map { it.id }.toSet() }
                val visibleSelectedCount = remember(visibleIds, selectedIds) {
                    visibleIds.count { it in selectedIds }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isEnglish) "${selectedItems.size} selected"
                        else "${selectedItems.size} টি নির্বাচিত",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row {
                        if (visibleCandidates.isNotEmpty() && visibleSelectedCount < visibleCandidates.size) {
                            TextButton(onClick = { selectedIds = selectedIds + visibleIds }) {
                                Text(if (isEnglish) "Select all" else "সব নির্বাচন")
                            }
                        }
                        if (selectedItems.isNotEmpty()) {
                            TextButton(onClick = { selectedIds = emptySet() }) {
                                Text(if (isEnglish) "Clear" else "মুছুন")
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                if (visibleCandidates.isEmpty()) {
                    Text(
                        text = if (isEnglish) "No items in this category." else "এই বিভাগে কোনো আইটেম নেই।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 18.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                    ) {
                        items(visibleCandidates, key = { it.id }) { item ->
                            val checked = item.id in selectedIds
                            val typeLabel = when (item.kind) {
                                ContributionKind.OVERRIDE -> if (isEnglish) "override" else "ওভাররাইড"
                                ContributionKind.TYPO_FIX -> if (isEnglish) "fix" else "সংশোধন"
                                ContributionKind.MISSING_WORD -> if (isEnglish) "word" else "শব্দ"
                                ContributionKind.SHORTHAND -> if (isEnglish) "shortcut" else "শর্টকাট"
                                ContributionKind.WORD_BIGRAM -> if (isEnglish) "pair" else "জোড়া"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (checked) selectedIds - item.id else selectedIds + item.id
                                    }
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedIds = if (isChecked) selectedIds + item.id else selectedIds - item.id
                                    },
                                )
                                Text(
                                    text = item.displayLabel(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (selectedCategory == null) {
                                    Text(
                                        text = typeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedItems.isNotEmpty()) {
                    TextButton(onClick = { showJsonPreview = !showJsonPreview }) {
                        Text(
                            if (showJsonPreview) {
                                if (isEnglish) "Hide data preview" else "ডেটা লুকান"
                            } else {
                                if (isEnglish) "Preview exact data" else "ডেটা দেখুন"
                            },
                        )
                    }
                    if (showJsonPreview) {
                        Text(
                            text = payloadJson,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 120.dp)
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        enabled = selectedItems.isNotEmpty() && !isSubmitting,
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Lekhani Suggestions", payloadJson))
                            Toast.makeText(
                                context,
                                if (isEnglish) "Copied" else "কপি হয়েছে",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    ) {
                        Text(if (isEnglish) "Copy" else "কপি")
                    }
                    TextButton(
                        enabled = selectedItems.isNotEmpty() && !isSubmitting,
                        onClick = {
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
                        },
                    ) {
                        Text("GitHub")
                    }
                    Button(
                        enabled = selectedItems.isNotEmpty() && !isSubmitting,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            isSubmitting = true
                            coroutineScope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    ContributionHelper.submitContribution(payloadJson)
                                }
                                isSubmitting = false
                                res.onSuccess { count ->
                                    contribPrefs.recordContributedItemHashes(
                                        selectedItems.map { it.shortHash() },
                                    )
                                    sentHashes = contribPrefs.contributedItemHashes
                                    Toast.makeText(
                                        context,
                                        if (isEnglish) "Sent $count items" else "$count টি পাঠানো হয়েছে",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    onSubmitted()
                                    onDismiss()
                                }.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        if (isEnglish) "Failed: ${err.message}" else "ব্যর্থ: ${err.message}",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                            }
                        },
                    ) {
                        Text(
                            if (isSubmitting) "..." else if (isEnglish) "Send (${selectedItems.size})" else "পাঠান (${selectedItems.size})",
                        )
                    }
                }
            }
        }
    }
}
