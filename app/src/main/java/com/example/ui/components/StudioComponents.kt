package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.VideoFilterOption
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberSoft
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioEmeraldSoft
import com.example.ui.theme.StudioPrimaryGradient
import com.example.ui.theme.StudioRose
import com.example.ui.theme.StudioRoseSoft
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudioBrandMark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StudioPrimaryGradient),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(20.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.42f
                drawCircle(color = Color.White, radius = r, center = c, style = Stroke(width = 2.5f))
                drawLine(Color.White, Offset(c.x, 1f), Offset(c.x, size.height - 1f), strokeWidth = 1.6f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(1f, c.y), Offset(size.width - 1f, c.y), strokeWidth = 1.6f, cap = StrokeCap.Round)
                drawCircle(color = Color(0xFF38BDF8), radius = r * 0.36f, center = c)
            }
        }
        Column {
            Text(
                text = "CINEMATIC AI",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = StudioTextPrimary,
                maxLines = 1
            )
            Text(
                text = "STUDIO",
                style = MaterialTheme.typography.labelSmall,
                color = StudioCyan,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StudioAsyncImage(
    model: Any?,
    fallbackRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(fallbackRes)
    } else null

    AsyncImage(
        model = model ?: fallbackRes,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = painterResource(fallbackRes),
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun GradientActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: @Composable (() -> Unit)? = null
) {
    val bgBrush = if (enabled) StudioPrimaryGradient else Brush.linearGradient(listOf(StudioSurface, StudioSurface))
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        ),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.height(50.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush, RoundedCornerShape(14.dp))
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                icon?.invoke()
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (enabled) StudioTextPrimary else StudioTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AiFirebaseNoticeBanner(
    message: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StudioAmberSoft,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "AI status notice",
                tint = StudioAmber,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    isPositive: Boolean = false,
    isError: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = when {
        isPositive -> StudioEmeraldSoft
        isError -> StudioRoseSoft
        else -> StudioAmberSoft
    }
    val fg = when {
        isPositive -> StudioEmerald
        isError -> StudioRose
        else -> StudioAmber
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = StudioTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = StudioCyan,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
fun InfoNoteCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StudioSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = StudioViolet,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                Text(text = body, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
            }
        }
    }
}

fun formatTimecode(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val mins = totalSec / 60
    val secs = totalSec % 60
    val tenths = (ms.coerceAtLeast(0L) % 1000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)
}

fun formatDateShort(timestampMs: Long): String {
    return SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(timestampMs))
}

fun buildComposeColorMatrix(
    filter: VideoFilterOption,
    brightness: Float,
    contrast: Float,
    saturation: Float
): ColorMatrix {
    val result = ColorMatrix()
    result.setToSaturation(saturation.coerceIn(0f, 2f))

    val filterValues = when (filter) {
        VideoFilterOption.NONE -> floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        VideoFilterOption.CINEMATIC -> floatArrayOf(
            1.1f, 0.05f, -0.05f, 0f, 6f,
            0f, 1.02f, 0.04f, 0f, 2f,
            -0.06f, 0.08f, 1.15f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        )
        VideoFilterOption.NOIR -> floatArrayOf(
            0.33f, 0.59f, 0.11f, 0f, -10f,
            0.33f, 0.59f, 0.11f, 0f, -10f,
            0.33f, 0.59f, 0.11f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f
        )
        VideoFilterOption.VIBRANT -> floatArrayOf(
            1.22f, 0f, 0f, 0f, 4f,
            0f, 1.18f, 0f, 0f, 4f,
            0f, 0f, 1.25f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f
        )
        VideoFilterOption.WARM -> floatArrayOf(
            1.16f, 0.06f, 0f, 0f, 14f,
            0f, 1.04f, 0f, 0f, 4f,
            0f, 0f, 0.88f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f
        )
        VideoFilterOption.CYBERPUNK -> floatArrayOf(
            1.15f, 0f, 0.18f, 0f, 6f,
            0f, 0.92f, 0.12f, 0f, -4f,
            0.14f, 0.05f, 1.28f, 0f, 18f,
            0f, 0f, 0f, 1f, 0f
        )
        VideoFilterOption.VINTAGE -> floatArrayOf(
            0.9f, 0.25f, 0.1f, 0f, 8f,
            0.1f, 0.85f, 0.1f, 0f, 4f,
            0.05f, 0.15f, 0.65f, 0f, -4f,
            0f, 0f, 0f, 1f, 0f
        )
    }

    result.timesAssign(ColorMatrix(filterValues))

    val c = contrast.coerceIn(0.4f, 2f)
    val b = brightness * 80f
    val translate = (-0.5f * c + 0.5f) * 255f + b
    val bcMatrix = ColorMatrix(
        floatArrayOf(
            c, 0f, 0f, 0f, translate,
            0f, c, 0f, 0f, translate,
            0f, 0f, c, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
    result.timesAssign(bcMatrix)
    return result
}

fun buildFilterAndroidColorMatrix(
    filter: VideoFilterOption,
    brightness: Float,
    contrast: Float,
    saturation: Float
): android.graphics.ColorMatrix {
    val cm = android.graphics.ColorMatrix()
    cm.setSaturation(saturation.coerceIn(0f, 2f))
    val base = android.graphics.ColorMatrix(
        buildComposeColorMatrix(filter, brightness, contrast, 1f).values
    )
    cm.postConcat(base)
    return cm
}
