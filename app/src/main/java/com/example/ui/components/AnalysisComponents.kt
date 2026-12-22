package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess

enum class PerformanceBand {
    STRONG,
    MODERATE,
    WEAK,
    UNATTEMPTED
}

fun PerformanceBand.localizedLabel(strings: AppStrings): String = when (this) {
    PerformanceBand.STRONG -> strings.strengthLabel
    PerformanceBand.MODERATE -> strings.moderate
    PerformanceBand.WEAK -> strings.weakAreaLabel
    PerformanceBand.UNATTEMPTED -> strings.unattemptedLabel
}

data class AreaAnalysis(
    val id: String,
    val name: String,
    val subtitle: String = "",
    val correct: Int,
    val wrong: Int,
    val skipped: Int,
    val total: Int
) {
    val attempted: Int get() = correct + wrong
    val accuracyPct: Int get() = if (attempted > 0) (correct * 100) / attempted else 0
    val accuracyFraction: Float get() = if (attempted > 0) correct.toFloat() / attempted else 0f
    val band: PerformanceBand
        get() = when {
            attempted == 0 -> PerformanceBand.UNATTEMPTED
            accuracyPct >= 70 -> PerformanceBand.STRONG
            accuracyPct >= 40 -> PerformanceBand.MODERATE
            else -> PerformanceBand.WEAK
        }
}

enum class QuestionReviewStatus {
    CORRECT,
    WRONG,
    SKIPPED
}

data class JumpQuestionItem(
    val index: Int,
    val number: Int,
    val status: QuestionReviewStatus
)

@Composable
fun bandColors(band: PerformanceBand): Pair<Color, Color> = when (band) {
    PerformanceBand.STRONG -> EmeraldSuccess.copy(alpha = 0.14f) to EmeraldSuccess
    PerformanceBand.MODERATE -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f) to MaterialTheme.colorScheme.onTertiaryContainer
    PerformanceBand.WEAK -> CrimsonError.copy(alpha = 0.14f) to MaterialTheme.colorScheme.error
    PerformanceBand.UNATTEMPTED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun bandBarColor(band: PerformanceBand): Color = when (band) {
    PerformanceBand.STRONG -> EmeraldSuccess
    PerformanceBand.MODERATE -> AmberAccent
    PerformanceBand.WEAK -> CrimsonError
    PerformanceBand.UNATTEMPTED -> MaterialTheme.colorScheme.outlineVariant
}

@Composable
fun PerformanceBadge(
    band: PerformanceBand,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = bandColors(band)
    val label = band.localizedLabel(strings)
    val icon = when (band) {
        PerformanceBand.STRONG -> Icons.Rounded.TrendingUp
        PerformanceBand.MODERATE -> Icons.Rounded.TrendingFlat
        PerformanceBand.WEAK -> Icons.Rounded.TrendingDown
        PerformanceBand.UNATTEMPTED -> Icons.Rounded.RemoveCircleOutline
    }
    Surface(modifier = modifier, shape = RoundedCornerShape(8.dp), color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg
            )
        }
    }
}

@Composable
fun AreaAnalysisCard(
    area: AreaAnalysis,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val barColor = bandBarColor(area.band)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (area.subtitle.isNotBlank()) {
                        Text(
                            text = area.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = area.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                PerformanceBadge(band = area.band, strings = strings)
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { area.accuracyFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${strings.correctLabel}: ${area.correct}  •  ${strings.wrongLabel}: ${area.wrong}  •  ${strings.skippedLabel}: ${area.skipped}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (area.attempted > 0) "${area.accuracyPct}%" else "—",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = barColor
                )
            }
        }
    }
}

@Composable
fun StrengthWeaknessSummaryCard(
    analyses: List<AreaAnalysis>,
    title: String,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val strong = analyses.filter { it.band == PerformanceBand.STRONG }
    val moderate = analyses.filter { it.band == PerformanceBand.MODERATE }
    val weak = analyses.filter { it.band == PerformanceBand.WEAK }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryBucket(
                    label = strings.strengthsPlural,
                    count = strong.size,
                    bg = EmeraldSuccess.copy(alpha = 0.12f),
                    fg = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
                SummaryBucket(
                    label = strings.moderate,
                    count = moderate.size,
                    bg = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                    fg = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.weight(1f)
                )
                SummaryBucket(
                    label = strings.weakAreasPlural,
                    count = weak.size,
                    bg = CrimsonError.copy(alpha = 0.12f),
                    fg = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
            }
            if (strong.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                    Text(
                        text = "${strings.strongShort}: ${strong.joinToString(", ") { "${it.name} (${it.accuracyPct}%)" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (weak.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.TrendingDown, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Text(
                        text = "${strings.focusOnLabel}: ${weak.joinToString(", ") { "${it.name} (${it.accuracyPct}%)" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (strong.isEmpty() && weak.isEmpty() && moderate.isEmpty()) {
                Text(
                    text = strings.attemptToUnlock,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SummaryBucket(
    label: String,
    count: Int,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestionNumberJumpGrid(
    items: List<JumpQuestionItem>,
    selectedIndex: Int?,
    allLabel: String,
    hintText: String,
    onSelectAll: () -> Unit,
    onSelectQuestion: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = hintText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val allSelected = selectedIndex == null
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (allSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                        width = if (allSelected) 2.dp else 1.dp,
                        color = if (allSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelectAll() }
                    .padding(horizontal = 14.dp)
                    .testTag("result_jump_all"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = allLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (allSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }

            items.forEach { item ->
                val (bg, fg, border) = when (item.status) {
                    QuestionReviewStatus.CORRECT -> Triple(
                        EmeraldSuccess.copy(alpha = 0.16f),
                        EmeraldSuccess,
                        EmeraldSuccess
                    )
                    QuestionReviewStatus.WRONG -> Triple(
                        CrimsonError.copy(alpha = 0.16f),
                        MaterialTheme.colorScheme.error,
                        CrimsonError
                    )
                    QuestionReviewStatus.SKIPPED -> Triple(
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        MaterialTheme.colorScheme.onTertiaryContainer,
                        AmberAccent.copy(alpha = 0.7f)
                    )
                }
                val isSelected = selectedIndex == item.index
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else bg)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else border,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectQuestion(item.index) }
                        .testTag("result_jump_q_${item.number}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${item.number}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else fg
                    )
                }
            }
        }
    }
}
