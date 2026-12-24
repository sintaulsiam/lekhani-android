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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.data.dictionary.ContributionHelper
import com.lekhani.android.data.settings.KeyboardPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Reusable opt-in review dialog for sharing sanitized dictionary improvements
 * to the zero-telemetry Cloudflare Worker endpoint (plus Copy JSON / GitHub fallback).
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
    var isSubmitting by remember { mutableStateOf(false) }

    val candidates = remember(learnerSnapshot, shortcuts, includeWordBigrams, sentHashes) {
        ContributionHelper.buildContributionCandidates(
            snapshot = learnerSnapshot,
            shortcuts = shortcuts,
            includeWordBigrams = includeWordBigrams,
            alreadySentHashes = sentHashes,
        )
    }
    // Strictest opt-in: every checkbox starts UNCHECKED until the user explicitly selects it.
    var selectedIds by remember(learnerSnapshot, shortcuts) { mutableStateOf(emptySet<String>()) }
    val selectedItems = remember(candidates, selectedIds) {
        candidates.filter { it.id in selectedIds }
    }
    val payloadJson = remember(selectedItems) {
        ContributionHelper.buildContributionJson(selectedItems)
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = if (isEnglish) "Review & Share Improvements" else "উন্নতি পর্যালোচনা ও শেয়ার",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (isEnglish)
                        "Select only items you want to share. No device IDs, IPs, timestamps, or raw sentences are ever sent."
                    else
                        "শুধুমাত্র যে আইটেমগুলো শেয়ার করতে চান তা নির্বাচন করুন। কোনো ডিভাইস আইডি, আইপি, টাইমস্ট্যাম্প বা পুরো বাক্য পাঠানো হয় না।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (learnerSnapshot.userBigrams.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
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
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        )
                    }
                }
                if (candidates.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (isEnglish) "Nothing new to share right now."
                            else "এই মুহূর্তে শেয়ার করার মতো নতুন কিছু নেই।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { selectedIds = candidates.map { it.id }.toSet() }) {
                            Text(if (isEnglish) "Select All" else "সব নির্বাচন")
                        }
                        TextButton(onClick = { selectedIds = emptySet() }) {
                            Text(if (isEnglish) "Clear" else "মুছুন")
                        }
                    }
                    candidates.forEach { item ->
                        val checked = item.id in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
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
                            )
                        }
                    }
                    if (selectedItems.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = payloadJson,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                ),
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    enabled = selectedItems.isNotEmpty() && !isSubmitting,
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Lekhani Suggestions", payloadJson))
                        Toast.makeText(
                            context,
                            if (isEnglish) "JSON copied" else "JSON কপি হয়েছে",
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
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
                    Text(if (isEnglish) "GitHub" else "GitHub")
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
                                val newHashes = selectedItems.map { it.shortHash() }
                                contribPrefs.recordContributedItemHashes(newHashes)
                                sentHashes = contribPrefs.contributedItemHashes
                                Toast.makeText(
                                    context,
                                    if (isEnglish) "Sent $count items. Thank you!" else "$count টি আইটেম পাঠানো হয়েছে। ধন্যবাদ!",
                                    Toast.LENGTH_SHORT,
                                ).show()
                                onSubmitted()
                                onDismiss()
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    if (isEnglish) "Send failed: ${err.message}" else "পাঠানো যায়নি: ${err.message}",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    },
                ) {
                    Text(if (isSubmitting) "..." else if (isEnglish) "Submit" else "পাঠান")
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text(if (isEnglish) "Close" else "বন্ধ")
            }
        },
    )
}
