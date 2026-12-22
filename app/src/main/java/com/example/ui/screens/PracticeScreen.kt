package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.QuestionEntity
import com.example.data.model.AppLanguage
import com.example.data.model.DifficultyLevel
import com.example.data.model.QuestionDisplay
import com.example.data.model.SubjectSummary
import com.example.data.model.TopicSummary
import com.example.ui.components.DashboardQuestionItem
import com.example.ui.components.DbTierBadge
import com.example.ui.components.QuestionCard
import com.example.ui.components.QuestionStatusDashboard
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AmberAccent

@Composable
fun PracticeScreen(
    isPro: Boolean,
    proEnabled: Boolean,
    hasPaidPro: Boolean,
    subjects: List<SubjectSummary>,
    topics: List<TopicSummary>,
    questions: List<QuestionEntity>,
    selectedSubjectId: String,
    selectedTopicId: String,
    selectedDifficulty: DifficultyLevel,
    revealedIds: Set<String>,
    selectedOptions: Map<String, String>,
    markedIds: Set<String>,
    starredIds: Set<String>,
    speakingId: String?,
    translatingIds: Set<String>,
    targetLanguage: AppLanguage,
    imageBitmaps: Map<String, Bitmap>,
    strings: AppStrings,
    buildDisplay: (QuestionEntity) -> QuestionDisplay,
    onSelectSubject: (String) -> Unit,
    onSelectTopic: (String) -> Unit,
    onSelectDifficulty: (DifficultyLevel) -> Unit,
    onSelectOption: (questionId: String, option: String) -> Unit,
    onClearAnswer: (questionId: String) -> Unit,
    onToggleMark: (questionId: String) -> Unit,
    onToggleStar: (QuestionEntity) -> Unit,
    onReadAloud: (QuestionDisplay) -> Unit,
    onTranslate: (QuestionEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val topicsForSubject = remember(selectedSubjectId, topics) {
        if (selectedSubjectId == "ALL") topics else topics.filter { it.subjectId == selectedSubjectId }
    }
    val selectedSubjectCount = if (selectedSubjectId == "ALL") {
        questions.size
    } else {
        subjects.firstOrNull { it.subjectId == selectedSubjectId }?.totalCount
            ?: questions.count { it.subjectId == selectedSubjectId }
    }

    val filtered = remember(questions, selectedSubjectId, selectedTopicId, selectedDifficulty) {
        questions.filter { q ->
            (selectedSubjectId == "ALL" || q.subjectId == selectedSubjectId) &&
                (selectedTopicId == "ALL" || selectedTopicId.isBlank() || q.topicId == selectedTopicId) &&
                (selectedDifficulty == DifficultyLevel.ALL || q.difficulty.equals(selectedDifficulty.value, ignoreCase = true))
        }
    }

    var currentIndex by remember(selectedSubjectId, selectedTopicId, selectedDifficulty, filtered.size) {
        mutableIntStateOf(0)
    }
    var showDashboard by remember { mutableStateOf(true) }
    val scrollState = rememberScrollState()

    val safeIndex = currentIndex.coerceIn(0, (filtered.size - 1).coerceAtLeast(0))
    val currentEntity = filtered.getOrNull(safeIndex)

    val dashboardItems = remember(filtered, selectedOptions, markedIds) {
        filtered.mapIndexed { idx, q ->
            DashboardQuestionItem(
                index = idx,
                number = idx + 1,
                isAttempted = selectedOptions.containsKey(q.id),
                isMarked = q.id in markedIds
            )
        }
    }

    LaunchedEffect(safeIndex) {
        scrollState.animateScrollTo(0)
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = strings.chapterwisePractice, style = MaterialTheme.typography.headlineMedium)
                if (proEnabled || hasPaidPro) {
                    DbTierBadge(isPro = isPro, strings = strings)
                }
            }

            // Subject Selector
            Text(
                text = strings.chooseSubject,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedSubjectId == "ALL",
                    onClick = { onSelectSubject("ALL") },
                    label = { Text("${strings.allSubjects} (${questions.size})") },
                    modifier = Modifier.testTag("practice_subject_ALL")
                )
                subjects.forEach { subject ->
                    FilterChip(
                        selected = selectedSubjectId == subject.subjectId,
                        onClick = { onSelectSubject(subject.subjectId) },
                        label = { Text("${subject.name} (${subject.totalCount})") },
                        modifier = Modifier.testTag("practice_subject_${subject.subjectId}")
                    )
                }
            }

            // Topic Selector (filtered to chosen subject)
            Text(
                text = strings.chooseTopic,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTopicId == "ALL" || selectedTopicId.isBlank(),
                    onClick = { onSelectTopic("ALL") },
                    label = { Text("${strings.allTopics} ($selectedSubjectCount)") },
                    modifier = Modifier.testTag("practice_topic_ALL")
                )
                topicsForSubject.forEach { topic ->
                    FilterChip(
                        selected = selectedTopicId == topic.topicId,
                        onClick = { onSelectTopic(topic.topicId) },
                        label = { Text("${topic.name} (${topic.totalCount})") },
                        modifier = Modifier.testTag("practice_topic_${topic.topicId}")
                    )
                }
            }

            // Difficulty Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DifficultyLevel.entries.forEach { level ->
                    val label = when (level) {
                        DifficultyLevel.ALL -> strings.allLevels
                        DifficultyLevel.EASY -> strings.easy
                        DifficultyLevel.MODERATE -> strings.moderate
                        DifficultyLevel.DIFFICULT -> strings.difficult
                    }
                    FilterChip(
                        selected = selectedDifficulty == level,
                        onClick = { onSelectDifficulty(level) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("practice_diff_${level.value}")
                    )
                }
            }

            if (currentEntity == null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(36.dp))
                    Text(
                        text = strings.noQuestionsMatch,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Progress indicator for one-question-at-a-time navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Q${safeIndex + 1} / ${filtered.size}  •  ${filtered.size} ${strings.matchingQuestions}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { (safeIndex + 1f) / filtered.size.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                val display = buildDisplay(currentEntity)
                val cacheKey = "${currentEntity.id}_${targetLanguage.code}"
                val isTranslating = translatingIds.contains(cacheKey)
                val selectedOption = selectedOptions[currentEntity.id]
                val isMarked = currentEntity.id in markedIds

                LaunchedEffect(currentEntity.id, targetLanguage.code) {
                    if (!currentEntity.languageType.equals(targetLanguage.code, ignoreCase = true) && !display.isTranslated) {
                        onTranslate(currentEntity, false)
                    }
                }

                QuestionCard(
                    indexLabel = "Q${safeIndex + 1} / ${filtered.size}",
                    display = display,
                    selectedOption = selectedOption,
                    showAnswerReveal = currentEntity.id in revealedIds,
                    isStarred = currentEntity.id in starredIds,
                    isSpeaking = speakingId == currentEntity.id,
                    isTranslating = isTranslating,
                    targetLanguage = targetLanguage,
                    imageBitmap = imageBitmaps[currentEntity.imageId],
                    strings = strings,
                    onSelectOption = { opt -> onSelectOption(currentEntity.id, opt) },
                    onToggleStar = { onToggleStar(currentEntity) },
                    onReadAloud = { onReadAloud(display) },
                    onTranslateClick = { onTranslate(currentEntity, display.isTranslated) }
                )

                // Mark for Review & Clear Answer actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onToggleMark(currentEntity.id) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isMarked) AmberAccent else MaterialTheme.colorScheme.outline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isMarked) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f) else Color.Transparent,
                            contentColor = if (isMarked) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("practice_mark_review_button")
                    ) {
                        Icon(
                            imageVector = if (isMarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isMarked) strings.marked else strings.markForReview, maxLines = 1)
                    }

                    if (selectedOption != null) {
                        OutlinedButton(
                            onClick = { onClearAnswer(currentEntity.id) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("practice_clear_button")
                        ) {
                            Text(strings.clearLabel)
                        }
                    }
                }

                // Collapsible Dashboard with all question numbers + Attempted / Not Attempted / Marked
                QuestionStatusDashboard(
                    items = dashboardItems,
                    currentIndex = safeIndex,
                    isExpanded = showDashboard,
                    strings = strings,
                    onToggleExpanded = { showDashboard = !showDashboard },
                    onSelectQuestion = { idx -> currentIndex = idx },
                    tagPrefix = "practice_dashboard_q"
                )
            }
        }

        // Bottom Previous / Next bar for one-question-at-a-time navigation
        if (filtered.isNotEmpty()) {
            Surface(
                tonalElevation = 3.dp,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (safeIndex > 0) currentIndex = safeIndex - 1 },
                        enabled = safeIndex > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("practice_prev_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.previous)
                    }

                    Button(
                        onClick = { if (safeIndex < filtered.lastIndex) currentIndex = safeIndex + 1 },
                        enabled = safeIndex < filtered.lastIndex,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("practice_next_button")
                    ) {
                        Text(strings.next)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
