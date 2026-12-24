package com.lekhani.android.ui.dictionary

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextAlign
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
 * Polished Material 3 Expressive opt-in dialog for reviewing and sharing
 * sanitized dictionary improvements to the zero-telemetry Cloudflare Worker.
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

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // ── Header ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = if (isEnglish) "Share Improvements" else "উন্নতি শেয়ার করুন",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        enabled = !isSubmitting,
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isEnglish) "Close" else "বন্ধ",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // ── Privacy assurance pill ──
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (isEnglish)
                                "Zero telemetry — no IPs, IDs, timestamps, or sentences."
                            else
                                "কোনো আইপি, আইডি, টাইমস্ট্যাম্প বা পুরো বাক্য পাঠানো হয় না।",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                if (learnerSnapshot.userBigrams.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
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

                // ── Body: Empty State OR Reviewable List ──
                if (candidates.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Text(
                                text = if (isEnglish) "All Caught Up" else "সব আপ-টু-ডেট",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(
                                text = if (isEnglish)
                                    "Add custom words, shortcuts, or tap alternate suggestions while typing to review items here."
                                else
                                    "নতুন শব্দ বা শর্টকাট যোগ করুন, অথবা টাইপ করার সময় বিকল্প সাজেশন নির্বাচন করলে সেগুলো এখানে দেখাবে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape,
                    ) {
                        Text(if (isEnglish) "Done" else "ঠিক আছে")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isEnglish) "${selectedItems.size} of ${candidates.size} selected"
                            else "${candidates.size} টির মধ্যে ${selectedItems.size} টি নির্বাচিত",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(onClick = { selectedIds = candidates.map { it.id }.toSet() }) {
                                Text(if (isEnglish) "All" else "সব", style = MaterialTheme.typography.labelMedium)
                            }
                            TextButton(onClick = { selectedIds = emptySet() }) {
                                Text(if (isEnglish) "Clear" else "মুছুন", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        candidates.forEach { item ->
                            val checked = item.id in selectedIds
                            val kindLabel = when (item.kind) {
                                ContributionHelper.ContributionKind.OVERRIDE -> if (isEnglish) "Override" else "ওভাররাইড"
                                ContributionHelper.ContributionKind.TYPO_FIX -> if (isEnglish) "Fix" else "সংশোধন"
                                ContributionHelper.ContributionKind.MISSING_WORD -> if (isEnglish) "Word" else "শব্দ"
                                ContributionHelper.ContributionKind.SHORTHAND -> if (isEnglish) "Shortcut" else "শর্টকাট"
                                ContributionHelper.ContributionKind.WORD_BIGRAM -> if (isEnglish) "Pair" else "জোড়া"
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedIds = if (checked) selectedIds - item.id else selectedIds + item.id
                                    },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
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
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier.padding(end = 8.dp),
                                    ) {
                                        Text(
                                            text = kindLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedItems.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    // ── Single-line Action Footer ──
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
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
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = if (isEnglish) "Copy JSON" else "JSON কপি",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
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
                                Icon(
                                    imageVector = Icons.Filled.OpenInNew,
                                    contentDescription = "GitHub",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Button(
                            enabled = selectedItems.isNotEmpty() && !isSubmitting,
                            shape = CircleShape,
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
                            Text(
                                text = when {
                                    isSubmitting -> if (isEnglish) "Sending..." else "পাঠানো হচ্ছে..."
                                    selectedItems.isNotEmpty() -> if (isEnglish) "Submit (${selectedItems.size})" else "পাঠান (${selectedItems.size})"
                                    else -> if (isEnglish) "Submit" else "পাঠান"
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
