package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.QuestionEntity
import com.example.data.model.AppLanguage
import com.example.data.model.DifficultyLevel
import com.example.data.model.QuestionDisplay
import com.example.data.model.SubjectSummary
import com.example.data.model.TopicSummary
import com.example.ui.components.DbTierBadge
import com.example.ui.components.QuestionCard
import com.example.ui.i18n.AppStrings

@Composable
fun PracticeScreen(
    isPro: Boolean,
    subjects: List<SubjectSummary>,
    topics: List<TopicSummary>,
    questions: List<QuestionEntity>,
    selectedSubjectId: String,
    selectedTopicId: String,
    selectedDifficulty: DifficultyLevel,
    revealedIds: Set<String>,
    selectedOptions: Map<String, String>,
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
    onToggleStar: (QuestionEntity) -> Unit,
    onReadAloud: (QuestionDisplay) -> Unit,
    onTranslate: (QuestionEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val topicsForSubject = if (selectedSubjectId == "ALL") {
        topics
    } else {
        topics.filter { it.subjectId == selectedSubjectId }
    }
    val selectedSubjectCount = if (selectedSubjectId == "ALL") {
        questions.size
    } else {
        subjects.firstOrNull { it.subjectId == selectedSubjectId }?.totalCount
            ?: questions.count { it.subjectId == selectedSubjectId }
    }

    val filtered = questions.filter { q ->
        (selectedSubjectId == "ALL" || q.subjectId == selectedSubjectId) &&
            (selectedTopicId == "ALL" || selectedTopicId.isBlank() || q.topicId == selectedTopicId) &&
            (selectedDifficulty == DifficultyLevel.ALL || q.difficulty.equals(selectedDifficulty.value, ignoreCase = true))
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = strings.chapterwisePractice, style = MaterialTheme.typography.headlineMedium)
                DbTierBadge(isPro = isPro, strings = strings)
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Subject Selector
            Text(
                text = strings.chooseSubject,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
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

            Spacer(modifier = Modifier.height(8.dp))

            // Topic Selector (filtered to chosen subject)
            Text(
                text = strings.chooseTopic,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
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

            Spacer(modifier = Modifier.height(6.dp))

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
        }

        if (filtered.isEmpty()) {
            item {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(36.dp))
                    Text(
                        text = "No questions found for this subject, topic & difficulty.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            item {
                Text(
                    text = "${filtered.size} matching questions",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            itemsIndexed(filtered, key = { _, q -> q.id }) { idx, entity ->
                val display = buildDisplay(entity)
                val cacheKey = "${entity.id}_${targetLanguage.code}"
                val isTranslating = translatingIds.contains(cacheKey)

                LaunchedEffect(entity.id, targetLanguage.code) {
                    if (!entity.languageType.equals(targetLanguage.code, ignoreCase = true) && !display.isTranslated) {
                        onTranslate(entity, false)
                    }
                }

                QuestionCard(
                    indexLabel = "Q${idx + 1}",
                    display = display,
                    selectedOption = selectedOptions[entity.id],
                    showAnswerReveal = entity.id in revealedIds,
                    isStarred = entity.id in starredIds,
                    isSpeaking = speakingId == entity.id,
                    isTranslating = isTranslating,
                    targetLanguage = targetLanguage,
                    imageBitmap = imageBitmaps[entity.imageId],
                    strings = strings,
                    onSelectOption = { opt -> onSelectOption(entity.id, opt) },
                    onToggleStar = { onToggleStar(entity) },
                    onReadAloud = { onReadAloud(display) },
                    onTranslateClick = { onTranslate(entity, display.isTranslated) }
                )
            }
        }
    }
}
