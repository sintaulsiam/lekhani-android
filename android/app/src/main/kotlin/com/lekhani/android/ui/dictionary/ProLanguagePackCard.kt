package com.lekhani.android.ui.dictionary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lekhani.android.data.dictionary.ProPackManager
import com.lekhani.android.data.dictionary.ProPackState
import kotlinx.coroutines.launch

/**
 * Calm Material 3 Expressive card for the optional, zero-telemetry downloadable
 * Pro Bengali Language Pack (`transformer_int8`).
 */
@Composable
fun ProLanguagePackCard(
    isEnglish: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by ProPackManager.state.collectAsState()

    LaunchedEffect(Unit) {
        ProPackManager.refreshState(context)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = if (state is ProPackState.Installed) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.AutoAwesome
                    },
                    contentDescription = null,
                    tint = if (state is ProPackState.Installed) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEnglish) "Pro Bengali Language Pack" else "প্রো বাংলা ল্যাঙ্গুয়েজ প্যাক",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = when (val s = state) {
                            ProPackState.NotInstalled -> if (isEnglish) {
                                "Optional Transformer model (~10–15 MB) for rare words and loanwords."
                            } else {
                                "বিরল ও বিদেশি শব্দের জন্য ঐচ্ছিক ট্রান্সফরমার মডেল (~১০–১৫ MB)।"
                            }
                            ProPackState.LowRamUnsupported -> if (isEnglish) {
                                "Unavailable on compact-RAM devices to keep typing fast."
                            } else {
                                "কম RAM ডিভাইসে দ্রুত টাইপিং নিশ্চিত করতে বন্ধ রাখা হয়েছে।"
                            }
                            ProPackState.Checking -> if (isEnglish) "Checking pack..." else "প্যাক যাচাই হচ্ছে..."
                            is ProPackState.Downloading -> {
                                val pct = (s.progress * 100).toInt()
                                val readMb = s.bytesRead / (1024f * 1024f)
                                val totalMb = s.totalBytes / (1024f * 1024f)
                                if (isEnglish) {
                                    "Downloading $pct% (%.1f / %.1f MB)".format(readMb, totalMb)
                                } else {
                                    "ডাউনলোড হচ্ছে $pct% (%.1f / %.1f MB)".format(readMb, totalMb)
                                }
                            }
                            is ProPackState.Installed -> {
                                val mb = s.sizeBytes / (1024f * 1024f)
                                if (isEnglish) {
                                    "Installed v${s.version} (%.1f MB) — runs 100% offline".format(mb)
                                } else {
                                    "ইনস্টল আছে v${s.version} (%.1f MB) — ১০০% অফলাইন".format(mb)
                                }
                            }
                            is ProPackState.Error -> s.message
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state is ProPackState.Error) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            if (state is ProPackState.Downloading) {
                val p = (state as ProPackState.Downloading).progress
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { p },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (state != ProPackState.LowRamUnsupported) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when (state) {
                        ProPackState.Checking -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                        is ProPackState.Downloading -> Unit
                        is ProPackState.Installed -> {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        ProPackManager.remove(context)
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isEnglish) "Remove" else "মুছুন")
                            }
                        }
                        ProPackState.NotInstalled, is ProPackState.Error -> {
                            Button(
                                onClick = {
                                    scope.launch {
                                        ProPackManager.downloadAndInstall(context)
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isEnglish) "Download" else "ডাউনলোড")
                            }
                        }
                        ProPackState.LowRamUnsupported -> Unit
                    }
                }
            }
        }
    }
}
