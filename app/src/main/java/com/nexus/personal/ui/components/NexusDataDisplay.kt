package com.nexus.personal.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.personal.ui.theme.NexusBorder
import com.nexus.personal.ui.theme.NexusRadius
import com.nexus.personal.ui.theme.NexusSpacing
import com.nexus.personal.ui.theme.NexusTextStyles
import com.nexus.personal.ui.theme.NexusTheme

@Composable
fun NexusMetricDisplay(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    valueColor: Color? = null,
    large: Boolean = false
) {
    val colors = NexusTheme.colors
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {}
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(NexusSpacing.xxs))
        Text(
            text = value,
            style = if (large) NexusTextStyles.metricLarge else NexusTextStyles.metricMedium,
            color = valueColor ?: colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!caption.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(NexusSpacing.xxs))
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NexusLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    description: String? = null,
    barColor: Color? = null
) {
    val colors = NexusTheme.colors
    val clamped = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 280),
        label = "nexus_progress"
    )
    val resolvedColor = barColor ?: colors.accent

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(NexusRadius.pill))
            .background(colors.surfaceSubtle)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
                if (description != null) {
                    contentDescription = description
                }
            }
    ) {
        if (animated > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animated)
                    .clip(RoundedCornerShape(NexusRadius.pill))
                    .background(resolvedColor)
            )
        }
    }
}

@Immutable
data class NexusBreakdownSegment(
    val label: String,
    val formattedValue: String,
    val ratio: Float,
    val color: Color
)

/**
 * Editorial chart container for deterministic labeled breakdowns (no decorative charts).
 */
@Composable
fun NexusChartContainer(
    title: String,
    subtitle: String,
    segments: List<NexusBreakdownSegment>,
    modifier: Modifier = Modifier,
    footnote: String? = null
) {
    val colors = NexusTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NexusRadius.md))
            .background(colors.surface)
            .border(NexusBorder.hairline, colors.hairline, RoundedCornerShape(NexusRadius.md))
            .padding(NexusSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.height(NexusSpacing.md))

        segments.forEachIndexed { index, segment ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        NexusCategoryMarker(color = segment.color)
                        Text(
                            text = segment.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = NexusSpacing.xs)
                        )
                    }
                    Text(
                        text = segment.formattedValue,
                        style = NexusTextStyles.amountSmall,
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                NexusLinearProgress(
                    progress = segment.ratio,
                    barColor = segment.color,
                    description = "${segment.label}: ${segment.formattedValue}"
                )
            }
            if (index != segments.lastIndex) {
                Spacer(modifier = Modifier.height(NexusSpacing.sm))
            }
        }

        if (!footnote.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(NexusSpacing.md))
            NexusHairlineDivider()
            Spacer(modifier = Modifier.height(NexusSpacing.xs))
            Text(
                text = footnote,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary
            )
        }
    }
}
