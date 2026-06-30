package com.rork.scribblescan.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.rork.scribblescan.data.Language
import com.rork.scribblescan.data.ScanResult
import com.rork.scribblescan.ui.ScanStage
import com.rork.scribblescan.ui.ScanViewModel
import com.rork.scribblescan.ui.components.InkBackground
import com.rork.scribblescan.ui.components.ScanShimmer
import com.rork.scribblescan.ui.theme.Amber
import com.rork.scribblescan.ui.theme.AmberBright
import com.rork.scribblescan.ui.theme.InkBorder
import com.rork.scribblescan.ui.theme.InkRed
import com.rork.scribblescan.ui.theme.InkSurface
import com.rork.scribblescan.ui.theme.InkSurfaceElevated
import com.rork.scribblescan.ui.theme.Parchment
import com.rork.scribblescan.ui.theme.ParchmentFaint
import com.rork.scribblescan.ui.theme.ParchmentMuted
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: ScanViewModel,
    onOpenResult: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val pickMedia = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) viewModel.scanFromUri(uri) }

    val isBusy = state.stage is ScanStage.Preparing || state.stage is ScanStage.Scanning

    InkBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 64.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item { Header() }

            item {
                ScanStageCard(
                    stage = state.stage,
                    isBusy = isBusy,
                    onPick = {
                        pickMedia.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRetry = { viewModel.dismissError() },
                )
            }

            item {
                LanguageSelector(
                    selected = state.selectedLanguage,
                    enabled = !isBusy,
                    onSelect = viewModel::selectLanguage,
                )
            }

            if (state.history.isNotEmpty()) {
                item { SectionLabel("Recent scans", state.history.size) }
                items(state.history, key = { it.id }) { scan ->
                    HistoryRow(scan = scan, onClick = { onOpenResult(scan.id) })
                }
            } else if (!isBusy) {
                item { EmptyHistory() }
            }
        }
    }
}

@Composable
private fun Header() {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(listOf(Amber, AmberBright))
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.HistoryEdu,
                    contentDescription = null,
                    tint = Color(0xFF1A1408),
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                "ScribbleScan",
                style = MaterialTheme.typography.headlineMedium,
                color = Parchment,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Turn messy, scribbled, or barely-lit handwriting into clean text — in English, Vietnamese & Chinese.",
            style = MaterialTheme.typography.bodyMedium,
            color = ParchmentMuted,
        )
    }
}

@Composable
private fun ScanStageCard(
    stage: ScanStage,
    isBusy: Boolean,
    onPick: () -> Unit,
    onRetry: () -> Unit,
) {
    Surface(
        color = InkSurface,
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, InkBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (stage) {
                is ScanStage.Preparing, is ScanStage.Scanning -> {
                    val bmp = when (stage) {
                        is ScanStage.Preparing -> stage.bitmap
                        is ScanStage.Scanning -> stage.bitmap
                        else -> null
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.3f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(InkSurfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        bmp?.let {
                            Image(
                                bitmap = it.asImageBitmap(),
                                contentDescription = "Scanning page",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x99000000)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = AmberBright,
                                    modifier = Modifier.size(30.dp),
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    if (stage is ScanStage.Preparing) "Preparing image…" else "Deciphering handwriting…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Parchment,
                                )
                                Spacer(Modifier.height(14.dp))
                                ScanShimmer(modifier = Modifier.width(160.dp))
                            }
                        }
                    }
                }

                is ScanStage.Error -> {
                    Icon(
                        Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = InkRed,
                        modifier = Modifier.size(36.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stage.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentMuted,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton(text = "Try another photo", onClick = onRetry)
                }

                is ScanStage.Idle -> {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(InkSurfaceElevated)
                            .border(1.dp, InkBorder, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            tint = Amber,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Scan a page",
                        style = MaterialTheme.typography.titleLarge,
                        color = Parchment,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Pick a photo of handwritten notes. Works even when it's a mess.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentFaint,
                    )
                    Spacer(Modifier.height(18.dp))
                    PrimaryButton(text = "Choose photo", onClick = onPick)
                }
            }
        }
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(Brush.linearGradient(listOf(Amber, AmberBright)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFF1A1408),
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun LanguageSelector(
    selected: Language,
    enabled: Boolean,
    onSelect: (Language) -> Unit,
) {
    Column {
        SectionLabel("Language", null)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Language.entries.forEach { lang ->
                val isSel = lang == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSel) InkSurfaceElevated else InkSurface)
                        .border(
                            1.dp,
                            if (isSel) Amber else InkBorder,
                            RoundedCornerShape(14.dp),
                        )
                        .clickable(enabled = enabled) { onSelect(lang) },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(lang.flag, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            lang.nativeName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSel) AmberBright else ParchmentMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, count: Int?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            color = ParchmentFaint,
        )
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(InkSurfaceElevated)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber,
                )
            }
        }
    }
}

@Composable
private fun HistoryRow(scan: ScanResult, onClick: () -> Unit) {
    Surface(
        color = InkSurface,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, InkBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = File(scan.imagePath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(InkSurfaceElevated),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    scan.text.replace("\n", " ").trim(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Parchment,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        scan.detectedLanguage,
                        style = MaterialTheme.typography.labelSmall,
                        color = Amber,
                    )
                    Text(
                        "  ·  ${formatTime(scan.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentFaint,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHistory() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Outlined.HistoryEdu,
            contentDescription = null,
            tint = ParchmentFaint,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "No scans yet",
            style = MaterialTheme.typography.titleMedium,
            color = ParchmentMuted,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Your transcribed pages will appear here.",
            style = MaterialTheme.typography.bodyMedium,
            color = ParchmentFaint,
        )
    }
}

private fun formatTime(time: Long): String =
    SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(time))
