package com.rork.scribblescan.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rork.scribblescan.data.ScanResult
import com.rork.scribblescan.ui.theme.Amber
import com.rork.scribblescan.ui.theme.AmberBright
import com.rork.scribblescan.ui.theme.InkBorder
import com.rork.scribblescan.ui.theme.InkGreen
import com.rork.scribblescan.ui.theme.InkRed
import com.rork.scribblescan.ui.theme.InkSurface
import com.rork.scribblescan.ui.theme.InkSurfaceElevated
import com.rork.scribblescan.ui.theme.Parchment
import com.rork.scribblescan.ui.theme.ParchmentFaint
import com.rork.scribblescan.ui.theme.ParchmentMuted
import com.rork.scribblescan.ui.components.InkBackground
import java.io.File

@Composable
fun ResultScreen(
    scan: ScanResult?,
    onBack: () -> Unit,
    onDelete: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    InkBackground {
        if (scan == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Scan not found.", color = ParchmentMuted)
            }
            return@InkBackground
        }

        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(
                onBack = onBack,
                onDelete = {
                    onDelete(scan.id)
                    onBack()
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.4f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(InkSurfaceElevated)
                        .border(1.dp, InkBorder, RoundedCornerShape(20.dp)),
                ) {
                    AsyncImage(
                        model = File(scan.imagePath),
                        contentDescription = "Scanned page",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                MetaRow(scan = scan)

                if (scan.notes.isNotBlank()) {
                    NoteCard(scan.notes)
                }

                TranscriptCard(scan.text)

                Spacer(Modifier.height(4.dp))
                ActionRow(
                    onCopy = {
                        clipboard.setText(AnnotatedString(scan.text))
                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    onShare = { shareText(context, scan.text) },
                )
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun TopBar(onBack: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 52.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIcon(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
        Spacer(Modifier.weight(1f))
        Text(
            "Transcription",
            style = MaterialTheme.typography.titleLarge,
            color = Parchment,
        )
        Spacer(Modifier.weight(1f))
        CircleIcon(Icons.Filled.DeleteOutline, "Delete", onDelete, tint = InkRed)
    }
}

@Composable
private fun CircleIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit,
    tint: Color = Parchment,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(InkSurface)
            .border(1.dp, InkBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun MetaRow(scan: ScanResult) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MetaChip(
            label = "Language",
            value = scan.detectedLanguage,
            modifier = Modifier.weight(1f),
        )
        ConfidenceChip(
            confidence = scan.confidence,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MetaChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = InkSurface,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, InkBorder),
        modifier = modifier,
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = ParchmentFaint)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = Parchment)
        }
    }
}

@Composable
private fun ConfidenceChip(confidence: Float, modifier: Modifier = Modifier) {
    val pct = (confidence.coerceIn(0f, 1f) * 100).toInt()
    val color = when {
        confidence >= 0.75f -> InkGreen
        confidence >= 0.45f -> Amber
        else -> InkRed
    }
    val animated by animateFloatAsState(
        targetValue = confidence.coerceIn(0f, 1f),
        animationSpec = tween(700),
        label = "confidence",
    )
    Surface(
        color = InkSurface,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, InkBorder),
        modifier = modifier,
    ) {
        Column(Modifier.padding(14.dp)) {
            Text("LEGIBILITY", style = MaterialTheme.typography.labelSmall, color = ParchmentFaint)
            Spacer(Modifier.height(4.dp))
            Text("$pct%", style = MaterialTheme.typography.titleMedium, color = color)
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(InkSurfaceElevated),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animated)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun NoteCard(note: String) {
    Surface(
        color = Color(0x14E8A33D),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            note,
            style = MaterialTheme.typography.bodyMedium,
            color = AmberBright,
            modifier = Modifier.padding(14.dp),
        )
    }
}

@Composable
private fun TranscriptCard(text: String) {
    Surface(
        color = InkSurface,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, InkBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                "TRANSCRIPT",
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentFaint,
            )
            Spacer(Modifier.height(12.dp))
            SelectionContainer {
                Text(
                    text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Parchment,
                )
            }
        }
    }
}

@Composable
private fun ActionRow(onCopy: () -> Unit, onShare: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ActionButton(
            icon = Icons.Filled.ContentCopy,
            label = "Copy",
            filled = true,
            modifier = Modifier.weight(1f),
            onClick = onCopy,
        )
        ActionButton(
            icon = Icons.Filled.Share,
            label = "Share",
            filled = false,
            modifier = Modifier.weight(1f),
            onClick = onShare,
        )
    }
}

@Composable
private fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (filled) Amber else InkSurface)
            .border(
                1.dp,
                if (filled) Color.Transparent else InkBorder,
                RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (filled) Color(0xFF1A1408) else Parchment,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (filled) Color(0xFF1A1408) else Parchment,
            fontWeight = FontWeight.Bold,
        )
    }
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share transcription"))
}
