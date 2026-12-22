package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.QuestionEntity
import com.example.data.model.AppLanguage
import com.example.data.model.QuestionDisplay
import com.example.ui.LastTestResult
import com.example.ui.components.AccuracyRingChart
import com.example.ui.components.AreaAnalysis
import com.example.ui.components.AreaAnalysisCard
import com.example.ui.components.JumpQuestionItem
import com.example.ui.components.QuestionCard
import com.example.ui.components.QuestionNumberJumpGrid
import com.example.ui.components.QuestionReviewStatus
import com.example.ui.components.StrengthWeaknessSummaryCard
import com.example.ui.components.swipeLeftToGoBack
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess

private enum class AnswerReviewFilter {
    ALL,
    WRONG,
    CORRECT,
    SKIPPED
}

private data class IndexedQuestionReview(
    val originalIndex: Int,
    val entity: QuestionEntity,
    val selectedOption: String?,
    val status: QuestionReviewStatus
)

@Composable
fun TestResultScreen(
    result: LastTestResult,
    starredIds: Set<String>,
    speakingId: String?,
    translatingIds: Set<String>,
    targetLanguage: AppLanguage,
    imageBitmaps: Map<String, Bitmap>,
    strings: AppStrings,
    buildDisplay: (QuestionEntity) -> QuestionDisplay,
    onToggleStar: (QuestionEntity) -> Unit,
    onReadAloud: (QuestionDisplay) -> Unit,
    onTranslate: (QuestionEntity, Boolean) -> Unit,
    onDone: () -> Unit
) {
    BackHandler { onDone() }

    val att = result.attempt
    val total = att.totalQuestions.coerceAtLeast(1)
    val skipped = (att.totalQuestions - att.attemptedCount).coerceAtLeast(0)
    val scorePct = (att.correctCount * 100) / total

    var reportTab by remember { mutableIntStateOf(0) } // 0 = Answer Review, 1 = Strength & Weakness
    var selectedFilter by remember { mutableStateOf(AnswerReviewFilter.ALL) }
    var focusedQuestionIndex by remember { mutableStateOf<Int?>(null) } // null = show All

    val indexedReviews = remember(result) {
        result.questions.mapIndexed { idx, entity ->
            val selected = result.progress[entity.id]?.selectedOption
            val status = when {
                selected == null -> QuestionReviewStatus.SKIPPED
                selected.equals(entity.correctAnswer, ignoreCase = true) -> QuestionReviewStatus.CORRECT
                else -> QuestionReviewStatus.WRONG
            }
            IndexedQuestionReview(
                originalIndex = idx,
                entity = entity,
                selectedOption = selected,
                status = status
            )
        }
    }

    val jumpItems = remember(indexedReviews) {
        indexedReviews.map {
            JumpQuestionItem(
                index = it.originalIndex,
                number = it.originalIndex + 1,
                status = it.status
            )
        }
    }

    val correctCount = remember(indexedReviews) { indexedReviews.count { it.status == QuestionReviewStatus.CORRECT } }
    val wrongCount = remember(indexedReviews) { indexedReviews.count { it.status == QuestionReviewStatus.WRONG } }
    val skippedCount = remember(indexedReviews) { indexedReviews.count { it.status == QuestionReviewStatus.SKIPPED } }

    // If a specific question number is clicked, show ONLY that question; otherwise show filtered list
    val displayedReviews = remember(indexedReviews, selectedFilter, focusedQuestionIndex) {
        val focused = focusedQuestionIndex
        if (focused != null) {
            indexedReviews.filter { it.originalIndex == focused }
        } else {
            when (selectedFilter) {
                AnswerReviewFilter.ALL -> indexedReviews
                AnswerReviewFilter.WRONG -> indexedReviews.filter { it.status == QuestionReviewStatus.WRONG }
                AnswerReviewFilter.CORRECT -> indexedReviews.filter { it.status == QuestionReviewStatus.CORRECT }
                AnswerReviewFilter.SKIPPED -> indexedReviews.filter { it.status == QuestionReviewStatus.SKIPPED }
            }
        }
    }

    val topicAnalyses = remember(indexedReviews) {
        indexedReviews
            .groupBy { it.entity.topicId }
            .map { (topicId, rows) ->
                val sample = rows.first().entity
                AreaAnalysis(
                    id = topicId,
                    name = sample.topic.ifBlank { topicId },
                    subtitle = sample.subject,
                    correct = rows.count { it.status == QuestionReviewStatus.CORRECT },
                    wrong = rows.count { it.status == QuestionReviewStatus.WRONG },
                    skipped = rows.count { it.status == QuestionReviewStatus.SKIPPED },
                    total = rows.size
                )
            }
            .sortedWith(compareBy({ it.accuracyPct }, { it.name }))
    }

    val subjectAnalyses = remember(indexedReviews, strings.topicsLabel) {
        indexedReviews
            .groupBy { it.entity.subjectId.ifBlank { it.entity.topicId } }
            .map { (subjectId, rows) ->
                val sample = rows.first().entity
                val topicCount = rows.map { it.entity.topicId }.distinct().size
                AreaAnalysis(
                    id = subjectId,
                    name = sample.subject.ifBlank { sample.topic },
                    subtitle = "$topicCount ${strings.topicsLabel}",
                    correct = rows.count { it.status == QuestionReviewStatus.CORRECT },
                    wrong = rows.count { it.status == QuestionReviewStatus.WRONG },
                    skipped = rows.count { it.status == QuestionReviewStatus.SKIPPED },
                    total = rows.size
                )
            }
            .sortedWith(compareBy({ it.accuracyPct }, { it.name }))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .swipeLeftToGoBack { onDone() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDone, modifier = Modifier.testTag("result_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
            }
            Text(text = strings.evaluationReport, style = MaterialTheme.typography.titleLarge)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Summary Graph + All + Question Numbers directly at bottom of graph
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(att.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(14.dp))
                        AccuracyRingChart(
                            correctFraction = att.correctCount.toFloat() / total,
                            wrongFraction = att.wrongCount.toFloat() / total,
                            skippedFraction = skipped.toFloat() / total,
                            centerLabel = "$scorePct%",
                            centerSubtitle = "${att.correctCount}/$total"
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ResultStat(strings.correctLabel, "${att.correctCount}", EmeraldSuccess)
                            ResultStat(strings.wrongLabel, "${att.wrongCount}", CrimsonError)
                            ResultStat(strings.skippedLabel, "$skipped", AmberAccent)
                            ResultStat(strings.timeLabel, "${att.durationSeconds}s", MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(12.dp))
                        QuestionNumberJumpGrid(
                            items = jumpItems,
                            selectedIndex = focusedQuestionIndex,
                            allLabel = strings.allLabel,
                            hintText = strings.tapQuestionToView,
                            onSelectAll = {
                                reportTab = 0
                                focusedQuestionIndex = null
                            },
                            onSelectQuestion = { originalIdx ->
                                reportTab = 0
                                focusedQuestionIndex = originalIdx
                            }
                        )
                    }
                }
            }

            // Section Tabs (Answer Review vs Strength & Weakness Analysis)
            item {
                TabRow(selectedTabIndex = reportTab) {
                    Tab(
                        selected = reportTab == 0,
                        onClick = { reportTab = 0 },
                        text = { Text(strings.answerReview, maxLines = 1) },
                        modifier = Modifier.testTag("result_tab_review")
                    )
                    Tab(
                        selected = reportTab == 1,
                        onClick = { reportTab = 1 },
                        text = { Text(strings.strengthWeaknessTab, maxLines = 1) },
                        modifier = Modifier.testTag("result_tab_analysis")
                    )
                }
            }

            if (reportTab == 0) {
                // Filter chips for All / Wrong / Correct / Skipped
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnswerReviewFilter.entries.forEach { filter ->
                            val (label, count) = when (filter) {
                                AnswerReviewFilter.ALL -> strings.allLabel to indexedReviews.size
                                AnswerReviewFilter.WRONG -> strings.wrongLabel to wrongCount
                                AnswerReviewFilter.CORRECT -> strings.correctLabel to correctCount
                                AnswerReviewFilter.SKIPPED -> strings.skippedLabel to skippedCount
                            }
                            FilterChip(
                                selected = focusedQuestionIndex == null && selectedFilter == filter,
                                onClick = {
                                    focusedQuestionIndex = null
                                    selectedFilter = filter
                                },
                                label = { Text("$label ($count)") },
                                modifier = Modifier.testTag("result_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                // Helpful indicator when only one question is focused
                if (focusedQuestionIndex != null) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.showingSingleQuestion,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { focusedQuestionIndex = null },
                                modifier = Modifier.testTag("result_show_all_inline")
                            ) {
                                Text(strings.allLabel)
                            }
                        }
                    }
                }

                if (displayedReviews.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.noFilteredAnswers,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(displayedReviews, key = { it.entity.id }) { item ->
                        val display = buildDisplay(item.entity)
                        val key = "${item.entity.id}_${targetLanguage.code}"
                        LaunchedEffect(item.entity.id, targetLanguage.code) {
                            if (!item.entity.languageType.equals(targetLanguage.code, ignoreCase = true) && !display.isTranslated) {
                                onTranslate(item.entity, false)
                            }
                        }
                        QuestionCard(
                            indexLabel = "Q${item.originalIndex + 1}",
                            display = display,
                            selectedOption = item.selectedOption,
                            showAnswerReveal = true,
                            isStarred = item.entity.id in starredIds,
                            isSpeaking = speakingId == item.entity.id,
                            isTranslating = translatingIds.contains(key),
                            targetLanguage = targetLanguage,
                            imageBitmap = imageBitmaps[item.entity.imageId],
                            strings = strings,
                            onSelectOption = {},
                            onToggleStar = { onToggleStar(item.entity) },
                            onReadAloud = { onReadAloud(display) },
                            onTranslateClick = { onTranslate(item.entity, display.isTranslated) }
                        )
                    }
                }
            } else {
                // Strength & Weakness tab for this test
                item {
                    StrengthWeaknessSummaryCard(
                        analyses = topicAnalyses,
                        title = strings.thisTestAnalysisTitle,
                        strings = strings
                    )
                }

                item {
                    Text(
                        text = strings.subjectBreakdown,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                items(subjectAnalyses, key = { "sub_${it.id}" }) { area ->
                    AreaAnalysisCard(area = area, strings = strings)
                }

                item {
                    Text(
                        text = strings.topicBreakdown,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                items(topicAnalyses, key = { "top_${it.id}" }) { area ->
                    AreaAnalysisCard(area = area, strings = strings)
                }
            }
        }

        Button(
            onClick = onDone,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .height(52.dp)
                .testTag("result_done_button")
        ) {
            Text(strings.back)
        }
    }
}

@Composable
private fun ResultStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
