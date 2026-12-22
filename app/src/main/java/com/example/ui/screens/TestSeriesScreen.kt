package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DifficultyLevel
import com.example.data.model.SubjectSummary
import com.example.data.model.TopicSummary
import com.example.ui.components.DbTierBadge
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SapphireSecondary

@Composable
fun TestSeriesScreen(
    isPro: Boolean,
    hasPaidPro: Boolean,
    proEnabled: Boolean,
    subjects: List<SubjectSummary>,
    topics: List<TopicSummary>,
    selectedSubjectId: String,
    totalQuestions: Int,
    proQuestionCount: Int,
    strings: AppStrings,
    onSelectSubject: (String) -> Unit,
    onStartTest: (title: String, subjectId: String, topicId: String, difficulty: DifficultyLevel) -> Unit,
    onOpenSubscription: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTopicId by remember(selectedSubjectId) { mutableStateOf("ALL") }
    var selectedDiff by remember { mutableStateOf(DifficultyLevel.ALL) }

    val selectedSubject = subjects.firstOrNull { it.subjectId == selectedSubjectId }
    val topicsForSubject = remember(selectedSubjectId, topics) {
        if (selectedSubjectId == "ALL") topics else topics.filter { it.subjectId == selectedSubjectId }
    }
    val selectedTopic = topicsForSubject.firstOrNull { it.topicId == selectedTopicId }

    fun countForTopic(topic: TopicSummary, diff: DifficultyLevel): Int = when (diff) {
        DifficultyLevel.ALL -> topic.totalCount
        DifficultyLevel.EASY -> topic.easyIds.size
        DifficultyLevel.MODERATE -> topic.moderateIds.size
        DifficultyLevel.DIFFICULT -> topic.difficultIds.size
    }

    fun countForSubject(subject: SubjectSummary, diff: DifficultyLevel): Int = when (diff) {
        DifficultyLevel.ALL -> subject.totalCount
        DifficultyLevel.EASY -> subject.easyCount
        DifficultyLevel.MODERATE -> subject.moderateCount
        DifficultyLevel.DIFFICULT -> subject.difficultCount
    }

    val activeScopeCount = when {
        selectedTopic != null -> countForTopic(selectedTopic, selectedDiff)
        selectedSubject != null -> countForSubject(selectedSubject, selectedDiff)
        selectedDiff == DifficultyLevel.ALL -> totalQuestions
        else -> subjects.sumOf { countForSubject(it, selectedDiff) }
    }

    val visibleSubjects = if (selectedSubject != null) listOf(selectedSubject) else subjects
    val visibleTopics = if (selectedTopic != null) listOf(selectedTopic) else topicsForSubject
    val activeScopeTitle = when {
        selectedTopic != null -> selectedTopic.name
        selectedSubject != null -> selectedSubject.name
        else -> strings.allSubjects
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = strings.testSeries, style = MaterialTheme.typography.headlineMedium)
                if (proEnabled || hasPaidPro) {
                    DbTierBadge(isPro = isPro, strings = strings)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Separate Room DB active: ${if (isPro) "pro_questions.db" else "free_questions.db"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Choose Subject Selector Bar
        item {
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
                    onClick = {
                        onSelectSubject("ALL")
                        selectedTopicId = "ALL"
                    },
                    label = { Text("${strings.allSubjects} ($totalQuestions)") },
                    modifier = Modifier.testTag("test_subject_ALL")
                )
                subjects.forEach { subject ->
                    FilterChip(
                        selected = selectedSubjectId == subject.subjectId,
                        onClick = {
                            onSelectSubject(subject.subjectId)
                            selectedTopicId = "ALL"
                        },
                        label = { Text("${subject.name} (${subject.totalCount})") },
                        modifier = Modifier.testTag("test_subject_${subject.subjectId}")
                    )
                }
            }
        }

        // Choose Topic Selector Bar (filtered to selected subject)
        item {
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
                val subjectTotal = selectedSubject?.totalCount ?: totalQuestions
                FilterChip(
                    selected = selectedTopic == null,
                    onClick = { selectedTopicId = "ALL" },
                    label = { Text("${strings.allTopics} ($subjectTotal)") },
                    modifier = Modifier.testTag("test_topic_ALL")
                )
                topicsForSubject.forEach { topic ->
                    FilterChip(
                        selected = selectedTopicId == topic.topicId,
                        onClick = { selectedTopicId = topic.topicId },
                        label = { Text("${topic.name} (${topic.totalCount})") },
                        modifier = Modifier.testTag("test_topic_${topic.topicId}")
                    )
                }
            }
        }

        // Difficulty Filter Bar
        item {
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
                        selected = selectedDiff == level,
                        onClick = { selectedDiff = level },
                        label = { Text(label) },
                        modifier = Modifier.testTag("test_diff_${level.value}")
                    )
                }
            }
        }

        // Full Mock / Selected Scope Hero Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = when {
                                    selectedTopic != null -> strings.topicMock
                                    selectedSubject != null -> strings.subjectMock
                                    else -> strings.fullMock
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${activeScopeCount.coerceAtLeast(3)} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val diffLabel = when (selectedDiff) {
                        DifficultyLevel.ALL -> strings.allLevels
                        DifficultyLevel.EASY -> strings.easy
                        DifficultyLevel.MODERATE -> strings.moderate
                        DifficultyLevel.DIFFICULT -> strings.difficult
                    }
                    Text(
                        text = "$activeScopeTitle ($diffLabel)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.mockCardDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val title = "$activeScopeTitle ($diffLabel)"
                            onStartTest(
                                title,
                                selectedSubject?.subjectId ?: "ALL",
                                selectedTopic?.topicId ?: "ALL",
                                selectedDiff
                            )
                        },
                        enabled = activeScopeCount > 0,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("start_full_mock_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${strings.startTest} • $activeScopeCount ${strings.questionsShort}")
                    }
                }
            }
        }

        // Subject-Wise Tests section (shown when viewing all topics inside subject(s))
        if (selectedTopic == null && visibleSubjects.isNotEmpty()) {
            item {
                Text(
                    text = strings.subjectWise,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(visibleSubjects, key = { "sub_${it.subjectId}" }) { subject ->
                val matchingCount = countForSubject(subject, selectedDiff)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = subject.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${subject.topics.size} ${strings.topicsLabel}  •  ${strings.easy}: ${subject.easyCount}  •  ${strings.moderate}: ${subject.moderateCount}  •  ${strings.difficult}: ${subject.difficultCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SapphireSecondary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "$matchingCount ${strings.questionsShort}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SapphireSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val diffName = when (selectedDiff) {
                                    DifficultyLevel.ALL -> strings.allLevels
                                    DifficultyLevel.EASY -> strings.easy
                                    DifficultyLevel.MODERATE -> strings.moderate
                                    DifficultyLevel.DIFFICULT -> strings.difficult
                                }
                                onStartTest(
                                    "${subject.name} ($diffName)",
                                    subject.subjectId,
                                    "ALL",
                                    selectedDiff
                                )
                            },
                            enabled = matchingCount > 0,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("start_subject_test_${subject.subjectId}")
                        ) {
                            Text("${strings.startTest} • $matchingCount ${strings.questionsShort}")
                        }
                    }
                }
            }
        }

        // Topic-Wise Tests section
        item {
            Text(
                text = strings.topicWise,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(visibleTopics, key = { it.topicId }) { topic ->
            val matchingCount = countForTopic(topic, selectedDiff)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (topic.subjectName.isNotBlank() && selectedSubject == null) {
                                Text(
                                    text = topic.subjectName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = topic.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${strings.easy}: ${topic.easyIds.size}  •  ${strings.moderate}: ${topic.moderateIds.size}  •  ${strings.difficult}: ${topic.difficultIds.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSuccess.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "$matchingCount ${strings.questionsShort}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val diffName = when (selectedDiff) {
                                DifficultyLevel.ALL -> strings.allLevels
                                DifficultyLevel.EASY -> strings.easy
                                DifficultyLevel.MODERATE -> strings.moderate
                                DifficultyLevel.DIFFICULT -> strings.difficult
                            }
                            onStartTest(
                                "${topic.name} ($diffName)",
                                topic.subjectId.ifBlank { "ALL" },
                                topic.topicId,
                                selectedDiff
                            )
                        },
                        enabled = matchingCount > 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("start_topic_test_${topic.topicId}")
                    ) {
                        Text("${strings.startTest} • $matchingCount ${strings.questionsShort}")
                    }
                }
            }
        }

        // Show locked Pro Bank preview only when Pro is enabled remotely and user is on Free DB
        if (!isPro && proEnabled && !hasPaidPro) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                    border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberAccent)
                            Text(
                                text = "${strings.proBankTitle} ($proQuestionCount ${strings.questionsShort})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.proBankDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onOpenSubscription,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AmberAccent),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("unlock_pro_bank_button")
                        ) {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.upgradeToPro)
                        }
                    }
                }
            }
        }
    }
}
