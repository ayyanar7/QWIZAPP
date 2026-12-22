package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.VioletMarked

data class DashboardQuestionItem(
    val index: Int,
    val number: Int,
    val isAttempted: Boolean,
    val isMarked: Boolean
)

/**
 * Collapsible question dashboard displaying all question numbers in a
 * color-coded grid showing Attempted, Not Attempted, and Marked for Review states.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestionStatusDashboard(
    items: List<DashboardQuestionItem>,
    currentIndex: Int,
    isExpanded: Boolean,
    strings: AppStrings,
    onToggleExpanded: () -> Unit,
    onSelectQuestion: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = "dashboard_q"
) {
    val attemptedCount = items.count { it.isAttempted }
    val notAttemptedCount = items.count { !it.isAttempted }
    val markedCount = items.count { it.isMarked }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${strings.questionPalette} (${currentIndex + 1}/${items.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                TextButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier.testTag("${tagPrefix}_toggle_button")
                ) {
                    Text(
                        text = if (isExpanded) strings.hideDashboard else strings.showDashboard,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (isExpanded) strings.hideDashboard else strings.showDashboard,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Legend counts stay visible even when dashboard grid is hidden
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DashboardLegendPill("${strings.answered}: $attemptedCount", EmeraldSuccess)
                DashboardLegendPill("${strings.notAnswered}: $notAttemptedCount", MaterialTheme.colorScheme.outline)
                DashboardLegendPill("${strings.marked}: $markedCount", AmberAccent)
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items.forEach { item ->
                            val isCurrent = item.index == currentIndex
                            val bg = when {
                                item.isAttempted && item.isMarked -> VioletMarked
                                item.isAttempted -> EmeraldSuccess
                                item.isMarked -> AmberAccent
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val fg = if (item.isAttempted || item.isMarked) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }

                            Box(modifier = Modifier.size(48.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectQuestion(item.index) }
                                        .testTag("${tagPrefix}_${item.number}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = bg,
                                    border = if (isCurrent) {
                                        BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
                                    } else if (!item.isAttempted && !item.isMarked) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    } else {
                                        null
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${item.number}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = fg
                                        )
                                    }
                                }
                                if (item.isMarked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bookmark,
                                        contentDescription = strings.marked,
                                        tint = if (item.isAttempted) AmberAccent else Color.White,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(3.dp)
                                            .size(12.dp)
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

@Composable
private fun DashboardLegendPill(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
