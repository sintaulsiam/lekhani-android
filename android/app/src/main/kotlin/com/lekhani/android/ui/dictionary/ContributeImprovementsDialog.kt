package com.lekhani.android.ui.dictionary

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lekhani.android.data.dictionary.ContributionHelper
import com.lekhani.android.data.settings.KeyboardPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Clean, native-style opt-in dialog for reviewing and sending dictionary suggestions.
 * Keeps copy brief, layout flat (no nested card boxes), and checkboxes unchecked by default.
 */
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
    val contribPrefs = remember(context) { KeyboardPreferences.get(context) }
    var sentHashes by remember { mutableStateOf(contribPrefs.contributedItemHashes) }
    var includeWordBigrams by remember { mutableStateOf(false) }
    var showJsonPreview by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val candidates = remember(learnerSnapshot, shortcuts, includeWordBigrams, sentHashes) {
        ContributionHelper.buildContributionCandidates(
            snapshot = learnerSnapshot,
            shortcuts = shortcuts,
            includeWordBigrams = includeWordBigrams,
            alreadySentHashes = sentHashes,
        )
    }
    var selectedIds by remember(learnerSnapshot, shortcuts) { mutableStateOf(emptySet<String>()) }
    val selectedItems = remember(candidates, selectedIds) {
        candidates.filter { it.id in selectedIds }
    }
    val payloadJson = remember(selectedItems) {
        ContributionHelper.buildContributionJson(selectedItems)
    }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp, start = 20.dp, end = 20.dp, bottom = 14.dp),
            ) {
                Text(
                    text = if (isEnglish) "Share improvements" else "উন্নতি শেয়ার করুন",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                Text(
                    text = if (isEnglish)
                        "Pick what to send. No IDs, IPs, or sentences are included."
                    else
                        "শুধু পছন্দের আইটেমগুলো বাছুন। কোনো আইডি, আইপি বা বাক্য পাঠানো হয় না।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
                )

                if (candidates.isEmpty() && learnerSnapshot.userBigrams.isEmpty()) {
                    Text(
                        text = if (isEnglish)
                            "Nothing to share yet. Add a custom word, shortcut, or pick a suggestion while typing."
                        else
                            "এখনও শেয়ার করার মতো কিছু নেই। নতুন শব্দ বা শর্টকাট যোগ করলে এখানে দেখাবে।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(if (isEnglish) "Close" else "বন্ধ")
                        }
                    }
                } else {
                    if (learnerSnapshot.userBigrams.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { includeWordBigrams = !includeWordBigrams }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = includeWordBigrams,
                                onCheckedChange = { includeWordBigrams = it },
                            )
                            Text(
                                text = if (isEnglish) "Include word pairs (${learnerSnapshot.userBigrams.size})"
                                else "শব্দ-জোড়া দেখান (${learnerSnapshot.userBigrams.size})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (candidates.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isEnglish) "${selectedItems.size} selected"
                                else "${selectedItems.size} টি নির্বাচিত",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row {
                                TextButton(onClick = { selectedIds = candidates.map { it.id }.toSet() }) {
                                    Text(if (isEnglish) "All" else "সব")
                                }
                                if (selectedItems.isNotEmpty()) {
                                    TextButton(onClick = { selectedIds = emptySet() }) {
                                        Text(if (isEnglish) "Clear" else "মুছুন")
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            candidates.forEach { item ->
                                val checked = item.id in selectedIds
                                val typeLabel = when (item.kind) {
                                    ContributionHelper.ContributionKind.OVERRIDE -> if (isEnglish) "override" else "ওভাররাইড"
                                    ContributionHelper.ContributionKind.TYPO_FIX -> if (isEnglish) "fix" else "সংশোধন"
                                    ContributionHelper.ContributionKind.MISSING_WORD -> if (isEnglish) "word" else "শব্দ"
                                    ContributionHelper.ContributionKind.SHORTHAND -> if (isEnglish) "shortcut" else "শর্টকাট"
                                    ContributionHelper.ContributionKind.WORD_BIGRAM -> if (isEnglish) "pair" else "জোড়া"
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedIds = if (checked) selectedIds - item.id else selectedIds + item.id
                                        }
                                        .padding(vertical = 2.dp),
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
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = typeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 6.dp),
                                    )
                                }
                            }

                            if (selectedItems.isNotEmpty()) {
                                TextButton(
                                    onClick = { showJsonPreview = !showJsonPreview },
                                    modifier = Modifier.padding(top = 4.dp),
                                ) {
                                    Text(
                                        if (showJsonPreview) {
                                            if (isEnglish) "Hide data preview" else "ডেটা লুকান"
                                        } else {
                                            if (isEnglish) "Preview exact data" else "ডেটা দেখুন"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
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
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    } else {
                        Text(
                            text = if (isEnglish) "No new items." else "নতুন কোনো আইটেম নেই।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row {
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
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                                Text(if (isEnglish) "Cancel" else "বাতিল")
                            }
                            Button(
                                enabled = selectedItems.isNotEmpty() && !isSubmitting,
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
                                    if (isSubmitting) "..." else if (isEnglish) "Send" else "পাঠান",
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
