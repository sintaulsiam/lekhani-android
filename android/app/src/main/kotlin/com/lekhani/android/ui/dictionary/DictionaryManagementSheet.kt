package com.lekhani.android.ui.dictionary

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lekhani.android.data.dictionary.ContributionHelper
import com.lekhani.android.data.dictionary.LekhaniDictionaryManager
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ContentCopy
import kotlinx.coroutines.launch
import java.io.File

/**
 * DictionaryManagementSheet
 * Material 3 Expressive UI for User Vocabulary & Shortcuts:
 *  - Tab 0: Personal Dictionary (custom words, search, import, export)
 *  - Tab 1: Text Replacements & Custom Auto-Correct Rules (triggers ➔ replacements)
 *  - Tab 2: Learned Typing Memory (frequency stats & history reset)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DictionaryManagementSheet(
    dictManager: LekhaniDictionaryManager,
    isEnglish: Boolean = false,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val acFile = remember { LekhaniDictionaryManager.getUserAutocorrectFile(context) }
    val learnedFile = remember { LekhaniDictionaryManager.getUserLearnedFile(context) }

    var selectedSubTab by remember { mutableIntStateOf(0) }

    // Tab 0: Words
    var searchQuery by remember { mutableStateOf("") }
    var newWordInput by remember { mutableStateOf("") }
    var userWords by remember { mutableStateOf(dictManager.getUserWords()) }
    var showAddWordDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var rawImportText by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }

    // Tab 1: Autocorrect / Shortcuts
    var autocorrectRules by remember { mutableStateOf(dictManager.getAutocorrectRules()) }
    val systemRules = remember { dictManager.getSystemAutocorrectRules(context) }
    var shortcutSubTab by remember { mutableIntStateOf(0) } // 0 = My Shortcuts, 1 = Built-in Typo Rules
    var showAddRuleDialog by remember { mutableStateOf(false) }
    var editingTrigger by remember { mutableStateOf<String?>(null) }
    var newTriggerInput by remember { mutableStateOf("") }
    var newReplacementInput by remember { mutableStateOf("") }

    // Tab 2: Learned Memory & Opt-in Contributions
    var learnedWordsCount by remember { mutableIntStateOf(dictManager.getLearnedWordsCount()) }
    var learnerSnapshot by remember { mutableStateOf(ContributionHelper.LearnerSnapshot()) }
    var showClearLearnedConfirm by remember { mutableStateOf(false) }
    var showContributeDialog by remember { mutableStateOf(false) }

    // Always reload fresh learned data & shortcuts from Device Protected Storage on open AND on resume
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var reloadNonce by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                reloadNonce++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(dictManager, reloadNonce) {
        val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (acFile.exists()) dictManager.loadAutocorrect(acFile.absolutePath)
            if (learnedFile.exists()) dictManager.loadLearned(learnedFile.absolutePath)
            val snap = ContributionHelper.parseLearnerSnapshot(dictManager.exportJson())
            listOf(
                dictManager.getUserWords(),
                dictManager.getAutocorrectRules(),
                dictManager.getLearnedWordsCount(),
                snap,
            )
        }
        @Suppress("UNCHECKED_CAST")
        userWords = result[0] as List<String>
        @Suppress("UNCHECKED_CAST")
        autocorrectRules = result[1] as Map<String, String>
        learnedWordsCount = result[2] as Int
        learnerSnapshot = result[3] as ContributionHelper.LearnerSnapshot
    }

    // File picker launcher for JSON/Text import
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val (count, message) = dictManager.importFromUri(context, uri)
            dictManager.saveLearned(learnedFile.absolutePath)
            userWords = dictManager.getUserWords()
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val filteredWords = remember(searchQuery, userWords) {
        if (searchQuery.isBlank()) {
            userWords
        } else {
            userWords.filter { it.contains(searchQuery.trim(), ignoreCase = true) }
        }
    }

    val filteredRules = remember(searchQuery, autocorrectRules) {
        if (searchQuery.isBlank()) {
            autocorrectRules.toList()
        } else {
            val q = searchQuery.trim().lowercase()
            autocorrectRules.filter { (k, v) ->
                k.lowercase().contains(q) || v.lowercase().contains(q)
            }.toList()
        }
    }

    val filteredSystemRules = remember(searchQuery, systemRules) {
        if (searchQuery.isBlank()) {
            systemRules.toList()
        } else {
            val q = searchQuery.trim().lowercase()
            systemRules.filter { (k, v) ->
                k.lowercase().contains(q) || v.lowercase().contains(q)
            }.toList()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isEnglish) "Vocabulary & Shortcuts" else "শব্দকোষ ও শর্টকাট",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (isEnglish) "${userWords.size} custom words • ${autocorrectRules.size} rules" else "${userWords.size} টি কাস্টম শব্দ • ${autocorrectRules.size} টি নিয়ম",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isEnglish) "Back" else "ফিরে যান")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    if (selectedSubTab == 0) {
                        IconButton(
                            onClick = {
                                try {
                                    filePickerLauncher.launch(arrayOf("*/*", "text/plain", "application/json"))
                                } catch (e: Exception) {
                                    showImportDialog = true
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FileDownload,
                                contentDescription = if (isEnglish) "Import words" else "শব্দ আমদানি করুন",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                val json = dictManager.exportJson()
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "Lekhani_Dictionary_Backup.json")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, if (isEnglish) "Export Backup" else "ব্যাকআপ এক্সপোর্ট করুন"))
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FileUpload,
                                contentDescription = if (isEnglish) "Export backup" else "ব্যাকআপ এক্সপোর্ট করুন",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (userWords.isNotEmpty()) {
                            IconButton(onClick = { showClearConfirm = true }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = if (isEnglish) "Clear all words" else "সব মুছুন",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                                )
                            }
                        }
                    } else if (selectedSubTab == 1) {
                        IconButton(
                            onClick = {
                                val json = dictManager.exportJson()
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "Lekhani_Dictionary_Backup.json")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, if (isEnglish) "Export Backup" else "ব্যাকআপ এক্সপোর্ট করুন"))
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FileUpload,
                                contentDescription = if (isEnglish) "Export rules" else "নিয়ম এক্সপোর্ট করুন",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (selectedSubTab == 2) {
                        if (learnedWordsCount > 0) {
                            IconButton(onClick = { showClearLearnedConfirm = true }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = if (isEnglish) "Reset learned memory" else "টাইপিং মেমোরি মুছুন",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (selectedSubTab == 0 && userWords.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { showAddWordDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(if (isEnglish) "Add Word" else "শব্দ যোগ করুন") }
                )
            } else if (selectedSubTab == 1 && shortcutSubTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { showAddRuleDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(if (isEnglish) "Add Shortcut" else "শর্টকাট যোগ করুন") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            // ── Primary Segmented Pill Tabs (matching ClipboardManagerSheet) ───
            val primaryTabs = listOf(
                Pair(if (isEnglish) "Words" else "শব্দ", userWords.size),
                Pair(if (isEnglish) "Shortcuts" else "শর্টকাট", autocorrectRules.size),
                Pair(if (isEnglish) "Learned" else "মেমোরি", learnedWordsCount)
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    primaryTabs.forEachIndexed { index, (label, count) ->
                        val isSelected = selectedSubTab == index
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (index == 2) {
                                        learnedWordsCount = dictManager.getLearnedWordsCount()
                                    }
                                    selectedSubTab = index
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    }
                                ) {
                                    Text(
                                        text = count.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (selectedSubTab) {
                // ── TAB 0: Custom Personal Words ────────────────────────────────
                0 -> {
                    DictionarySearchPill(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = if (isEnglish) "Search custom words..." else "কাস্টম শব্দ খুঁজুন...",
                        clearDescription = if (isEnglish) "Clear search" else "অনুসন্ধান মুছুন"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Word List
                    if (filteredWords.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        if (isEnglish) "No Custom Words" else "ব্যক্তিগত শব্দভাণ্ডার খালি"
                                    } else {
                                        if (isEnglish) "No Words Found" else "শব্দ পাওয়া যায়নি"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        if (isEnglish) "Words you add or import will appear here and won't be autocorrected."
                                        else "আপনার যুক্ত করা বা ইমপোর্ট করা শব্দগুলো এখানে থাকবে এবং স্বয়ংক্রিয় সংশোধন হবে না।"
                                    } else {
                                        if (isEnglish) "No words matching \"$searchQuery\"."
                                        else "\"$searchQuery\" এর সাথে কোনো শব্দ মেলেনি।"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    textAlign = TextAlign.Center
                                )

                                if (searchQuery.isBlank()) {
                                    FilledTonalButton(
                                        onClick = { showAddWordDialog = true },
                                        modifier = Modifier.padding(top = 4.dp),
                                        shape = CircleShape
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isEnglish) "Add Word" else "শব্দ যোগ করুন")
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredWords, key = { it }) { word ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = word,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                                        )
                                        IconButton(
                                            onClick = {
                                                dictManager.deleteUserWord(word)
                                                dictManager.saveLearned(learnedFile.absolutePath)
                                                userWords = dictManager.getUserWords()
                                                Toast.makeText(context, if (isEnglish) "'$word' deleted" else "'$word' মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = if (isEnglish) "Delete" else "মুছুন",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ── TAB 1: Text Replacements & Auto-Correct Rules ───────────────
                1 -> {
                    // Segmented Pill Row: My Shortcuts vs Built-in Typo Rules
                    val subTabs = listOf(
                        Pair(0, if (isEnglish) "My Shortcuts (${autocorrectRules.size})" else "আমার শর্টকাট (${autocorrectRules.size})"),
                        Pair(1, if (isEnglish) "Built-in Rules (${systemRules.size})" else "বিল্ট-ইন সংশোধন (${systemRules.size})")
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            subTabs.forEach { (index, label) ->
                                val isSel = shortcutSubTab == index
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable { shortcutSubTab = index },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                                            fontSize = 12.sp
                                        ),
                                        color = if (isSel) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    DictionarySearchPill(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = if (shortcutSubTab == 0) {
                            if (isEnglish) "Search shortcuts..." else "শর্টকাট খুঁজুন..."
                        } else {
                            if (isEnglish) "Search built-in rules..." else "সংশোধন খুঁজুন..."
                        },
                        clearDescription = if (isEnglish) "Clear search" else "অনুসন্ধান মুছুন"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (shortcutSubTab == 0) {
                        // User's custom shortcuts
                        if (filteredRules.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Transform,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (searchQuery.isBlank()) {
                                            if (isEnglish) "No Custom Shortcuts" else "কোনো শর্টকাট নেই"
                                        } else {
                                            if (isEnglish) "No Shortcuts Found" else "শর্টকাট পাওয়া যায়নি"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (searchQuery.isBlank()) {
                                            if (isEnglish)
                                                "Create shortcuts like 'omw' → 'On my way!' or 'dh' → 'ধন্যবাদ'."
                                            else
                                                "স্বয়ংক্রিয় প্রতিস্থাপনের জন্য শর্টকাট তৈরি করুন (যেমন: 'dh' → 'ধন্যবাদ')।"
                                        } else {
                                            if (isEnglish) "No shortcuts matching \"$searchQuery\"."
                                            else "\"$searchQuery\" এর সাথে কোনো শর্টকাট মেলেনি।"
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                        textAlign = TextAlign.Center
                                    )
                                    if (searchQuery.isBlank()) {
                                        FilledTonalButton(
                                            onClick = { showAddRuleDialog = true },
                                            modifier = Modifier.padding(top = 4.dp),
                                            shape = CircleShape
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (isEnglish) "Add Shortcut" else "শর্টকাট যোগ করুন")
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filteredRules, key = { it.first }) { (trigger, replacement) ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                editingTrigger = trigger
                                                newTriggerInput = trigger
                                                newReplacementInput = replacement
                                                showAddRuleDialog = true
                                            },
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = trigger,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = replacement,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                                )
                                            }

                                            IconButton(
                                                onClick = {
                                                    dictManager.deleteAutocorrectRule(trigger)
                                                    dictManager.saveAutocorrect(acFile.absolutePath)
                                                    autocorrectRules = dictManager.getAutocorrectRules()
                                                    Toast.makeText(context, if (isEnglish) "Shortcut removed" else "শর্টকাটটি মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Built-in Typo Rules (read-only)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isEnglish)
                                        "${systemRules.size} built-in phonetic corrections run automatically in the background."
                                    else
                                        "${systemRules.size} টি বিল্ট-ইন ফোনেটিক বানান সংশোধন ব্যাকগ্রাউন্ডে সক্রিয় থাকে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (filteredSystemRules.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isEnglish) "No matching built-in rules" else "কোনো মিল পাওয়া যায়নি",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filteredSystemRules, key = { it.first }) { (typo, correction) ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = typo,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = correction,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ── TAB 2: Learned Typing Memory ────────────────────────────────
                2 -> {
                    val observingEntries = remember(learnerSnapshot) {
                        learnerSnapshot.observingCounts.entries
                            .sortedByDescending { it.value }
                            .take(24)
                    }
                    val overrideEntries = remember(learnerSnapshot) {
                        buildList {
                            learnerSnapshot.candidateMemory.forEach { (k, v) -> add(k to v) }
                            learnerSnapshot.inputErrorMap.forEach { (k, v) ->
                                if (k !in learnerSnapshot.candidateMemory) add(k to v)
                            }
                        }
                    }
                    val contributionCandidates = remember(learnerSnapshot, autocorrectRules) {
                        ContributionHelper.buildContributionCandidates(learnerSnapshot, autocorrectRules)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Speed,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = if (isEnglish) "Autonomous Typing Memory" else "অন-ডিভাইস টাইপিং মেমোরি",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            text = if (isEnglish) {
                                                "$learnedWordsCount learned • ${learnerSnapshot.observingCounts.size} observing • ${overrideEntries.size} overrides"
                                            } else {
                                                "$learnedWordsCount টি শেখা • ${learnerSnapshot.observingCounts.size} টি পর্যবেক্ষণে • ${overrideEntries.size} টি ওভাররাইড"
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )

                                Text(
                                    text = if (isEnglish)
                                        "Words typed ${learnerSnapshot.autoLearnThreshold} times promote from Observing to Learned automatically. Everything stays 100% offline."
                                    else
                                        "${learnerSnapshot.autoLearnThreshold} বার টাইপ করা শব্দগুলো স্বয়ংক্রিয়ভাবে পর্যবেক্ষণ থেকে শেখা তালিকায় যুক্ত হয়। সবকিছু ১০০% অফলাইনে থাকে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (contributionCandidates.isNotEmpty()) {
                                    FilledTonalButton(
                                        onClick = { showContributeDialog = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = CircleShape,
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            if (isEnglish) "Review & Share Improvements (${contributionCandidates.size})"
                                            else "উন্নতি পর্যালোচনা ও শেয়ার করুন (${contributionCandidates.size})"
                                        )
                                    }
                                }

                                FilledTonalButton(
                                    onClick = { showClearLearnedConfirm = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                ) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (isEnglish) "Reset Typing History" else "টাইপিং হিস্টোরি রিসেট করুন")
                                }
                            }
                        }

                        if (observingEntries.isNotEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isEnglish) "Observing (${learnerSnapshot.observingCounts.size})"
                                        else "পর্যবেক্ষণে (${learnerSnapshot.observingCounts.size})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        observingEntries.forEach { (word, count) ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            ) {
                                                Text(
                                                    text = "$word ($count/${learnerSnapshot.autoLearnThreshold})",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (overrideEntries.isNotEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isEnglish) "Pinned Overrides (${overrideEntries.size})"
                                        else "পিন করা ওভাররাইড (${overrideEntries.size})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                    overrideEntries.take(30).forEach { (src, bn) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = src,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = bn,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.primary,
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
    }

    // ── Opt-In Community Contribution Review Dialog (Cloudflare Worker + GitHub/Copy) ──
    if (showContributeDialog) {
        val coroutineScope = rememberCoroutineScope()
        val contribPrefs = remember(context) {
            com.lekhani.android.data.settings.KeyboardPreferences.get(context)
        }
        var sentHashes by remember { mutableStateOf(contribPrefs.contributedItemHashes) }
        var includeWordBigrams by remember { mutableStateOf(false) }
        var isSubmitting by remember { mutableStateOf(false) }
        val candidates = remember(learnerSnapshot, autocorrectRules, includeWordBigrams, sentHashes) {
            ContributionHelper.buildContributionCandidates(
                snapshot = learnerSnapshot,
                shortcuts = autocorrectRules,
                includeWordBigrams = includeWordBigrams,
                alreadySentHashes = sentHashes,
            )
        }
        // Strictest opt-in: every checkbox starts UNCHECKED until the user explicitly selects it.
        var selectedIds by remember(learnerSnapshot, autocorrectRules) { mutableStateOf(emptySet<String>()) }
        val selectedItems = remember(candidates, selectedIds) {
            candidates.filter { it.id in selectedIds }
        }
        val payloadJson = remember(selectedItems) {
            ContributionHelper.buildContributionJson(selectedItems)
        }
        AlertDialog(
            onDismissRequest = { if (!isSubmitting) showContributeDialog = false },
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
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    fontSize = 10.sp,
                                ),
                                modifier = Modifier.padding(10.dp),
                            )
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
                                val res = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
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
                                    showContributeDialog = false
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
                TextButton(enabled = !isSubmitting, onClick = { showContributeDialog = false }) {
                    Text(if (isEnglish) "Close" else "বন্ধ")
                }
            },
        )
    }

    // ── Add Custom Word Dialog ──────────────────────────────────────────
    if (showAddWordDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddWordDialog = false
                newWordInput = ""
            },
            title = {
                Text(
                    text = if (isEnglish) "Add Custom Word" else "নতুন শব্দ যোগ করুন",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isEnglish)
                            "Enter a word to save into your personal dictionary:"
                        else
                            "আপনার ব্যক্তিগত শব্দভাণ্ডারে নতুন শব্দ লিখুন:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newWordInput,
                        onValueChange = { newWordInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(if (isEnglish) "e.g. Lekhani" else "যেমন: লেখনী") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val word = newWordInput.trim()
                                if (word.length >= 2) {
                                    dictManager.addUserWord(word)
                                    dictManager.saveLearned(learnedFile.absolutePath)
                                    userWords = dictManager.getUserWords()
                                    newWordInput = ""
                                    showAddWordDialog = false
                                    Toast.makeText(context, if (isEnglish) "'$word' added" else "'$word' যোগ করা হয়েছে", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    )
                }
            },
            confirmButton = {
                val word = newWordInput.trim()
                Button(
                    onClick = {
                        if (word.length >= 2) {
                            dictManager.addUserWord(word)
                            dictManager.saveLearned(learnedFile.absolutePath)
                            userWords = dictManager.getUserWords()
                            newWordInput = ""
                            showAddWordDialog = false
                            Toast.makeText(context, if (isEnglish) "'$word' added" else "'$word' যোগ করা হয়েছে", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = word.length >= 2
                ) {
                    Text(if (isEnglish) "Add" else "যোগ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddWordDialog = false
                    newWordInput = ""
                }) {
                    Text(if (isEnglish) "Cancel" else "বাতিল")
                }
            }
        )
    }

    // ── Add / Edit Autocorrect Rule Dialog ──────────────────────────────
    if (showAddRuleDialog) {
        val trimmedTrig = newTriggerInput.trim()
        val isOverwriting = trimmedTrig.isNotEmpty() &&
            trimmedTrig != editingTrigger &&
            autocorrectRules.containsKey(trimmedTrig)
        val saveRuleAction = {
            val trig = newTriggerInput.trim()
            val repl = newReplacementInput.trim()
            if (trig.isNotEmpty() && repl.isNotEmpty()) {
                val oldTrig = editingTrigger
                if (oldTrig != null && oldTrig != trig) {
                    dictManager.deleteAutocorrectRule(oldTrig)
                }
                dictManager.addAutocorrectRule(trig, repl)
                dictManager.saveAutocorrect(acFile.absolutePath)
                autocorrectRules = dictManager.getAutocorrectRules()
                showAddRuleDialog = false
                editingTrigger = null
                newTriggerInput = ""
                newReplacementInput = ""
                val msg = if (oldTrig != null) {
                    if (isEnglish) "Shortcut updated: $trig → $repl" else "শর্টকাট আপডেট হয়েছে: $trig → $repl"
                } else {
                    if (isEnglish) "Shortcut added: $trig → $repl" else "শর্টকাট যোগ হয়েছে: $trig → $repl"
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
        AlertDialog(
            onDismissRequest = {
                showAddRuleDialog = false
                editingTrigger = null
                newTriggerInput = ""
                newReplacementInput = ""
            },
            title = {
                Text(
                    if (editingTrigger != null) {
                        if (isEnglish) "Edit Shortcut" else "শর্টকাট এডিট করুন"
                    } else {
                        if (isEnglish) "Add Shortcut" else "শর্টকাট যোগ করুন"
                    }
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isEnglish)
                            "Enter shortcut and replacement text:"
                        else
                            "শর্টকাট ও প্রতিস্থাপক শব্দ লিখুন:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newTriggerInput,
                        onValueChange = { newTriggerInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (isEnglish) "Shortcut (e.g. omw)" else "শর্টকাট (যেমন: omw, dh)") },
                        supportingText = if (isOverwriting) {
                            {
                                Text(
                                    text = if (isEnglish) "Overwrites existing rule" else "বিদ্যমান নিয়মটি পরিবর্তন করবে",
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )
                    OutlinedTextField(
                        value = newReplacementInput,
                        onValueChange = { newReplacementInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (isEnglish) "Replacement" else "প্রতিস্থাপক শব্দ/বাক্য") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { saveRuleAction() })
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = trimmedTrig.isNotEmpty() && newReplacementInput.trim().isNotEmpty(),
                    onClick = saveRuleAction
                ) {
                    Text(if (isEnglish) "Save" else "সংরক্ষণ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddRuleDialog = false
                    editingTrigger = null
                    newTriggerInput = ""
                    newReplacementInput = ""
                }) {
                    Text(if (isEnglish) "Cancel" else "বাতিল")
                }
            }
        )
    }

    // ── Import Dialog (Paste raw text or Ridmik/Avro format) ─────────────
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text(if (isEnglish) "Import Dictionary" else "শব্দ তালিকা ইমপোর্ট") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        if (isEnglish)
                            "Paste word list below (one word per line):"
                        else
                            "শব্দ তালিকা বা ব্যাকআপ পেস্ট করুন (প্রতি লাইনে একটি শব্দ):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = rawImportText,
                        onValueChange = { rawImportText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        placeholder = { Text(if (isEnglish) "word1\nword2..." else "শব্দ১\nশব্দ২...") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val count = dictManager.importRawWordList(rawImportText)
                        dictManager.saveLearned(learnedFile.absolutePath)
                        userWords = dictManager.getUserWords()
                        showImportDialog = false
                        rawImportText = ""
                        Toast.makeText(context, if (isEnglish) "$count words successfully imported" else "$count টি শব্দ সফলভাবে যুক্ত হয়েছে", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text(if (isEnglish) "Import" else "ইমপোর্ট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text(if (isEnglish) "Cancel" else "বাতিল")
                }
            }
        )
    }

    // ── Clear Confirmation Dialog ───────────────────────────────────────
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(if (isEnglish) "Clear All Personal Words?" else "সব ব্যক্তিগত শব্দ মুছবেন?") },
            text = {
                Text(
                    if (isEnglish)
                        "All custom words in your personal dictionary will be deleted. This cannot be undone."
                    else
                        "আপনার তৈরি সমস্ত কাস্টম শব্দভাণ্ডার মুছে ফেলা হবে। এটি ফেরানো সম্ভব নয়।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        dictManager.clearDictionary()
                        dictManager.saveLearned(learnedFile.absolutePath)
                        userWords = dictManager.getUserWords()
                        showClearConfirm = false
                        Toast.makeText(context, if (isEnglish) "Dictionary cleared" else "শব্দভাণ্ডার মুছে ফেলা হয়েছে", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isEnglish) "Yes, Delete All" else "হ্যাঁ, সব মুছুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(if (isEnglish) "Cancel" else "বাতিল")
                }
            }
        )
    }

    // ── Clear Learned Typing Memory Dialog ──────────────────────────────
    if (showClearLearnedConfirm) {
        AlertDialog(
            onDismissRequest = { showClearLearnedConfirm = false },
            title = { Text(if (isEnglish) "Reset Typing History?" else "টাইপিং হিস্টোরি রিসেট করবেন?") },
            text = {
                Text(
                    if (isEnglish)
                        "All automatically learned vocabulary and candidate frequencies will be reset. Your manually added custom words and shortcuts will NOT be deleted."
                    else
                        "টাইপিং থেকে নিজে থেকে শেখা শব্দ ও ফ্রিকোয়েন্সি হিস্টোরি রিসেট করা হবে। আপনার সরাসরি যুক্ত করা কাস্টম শব্দ বা শর্টকাট মুছবে না।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        dictManager.clearLearnedHistory()
                        dictManager.saveLearned(learnedFile.absolutePath)
                        learnedWordsCount = dictManager.getLearnedWordsCount()
                        showClearLearnedConfirm = false
                        Toast.makeText(context, if (isEnglish) "Typing history reset" else "টাইপিং হিস্টোরি রিসেট করা হয়েছে", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isEnglish) "Reset History" else "রিসেট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearLearnedConfirm = false }) {
                    Text(if (isEnglish) "Cancel" else "বাতিল")
                }
            }
        )
    }
}

@Composable
private fun DictionarySearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    clearDescription: String
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = clearDescription,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
