package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.QuestionEntity
import com.example.data.model.AppLanguage
import com.example.data.model.QuestionDisplay
import com.example.ui.LastTestResult
import com.example.ui.components.AccuracyRingChart
import com.example.ui.components.QuestionCard
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDone) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
            }
            Text(text = strings.evaluationReport, style = MaterialTheme.typography.titleLarge)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                            ResultStat("Correct", "${att.correctCount}", EmeraldSuccess)
                            ResultStat("Wrong", "${att.wrongCount}", CrimsonError)
                            ResultStat("Skipped", "$skipped", AmberAccent)
                            ResultStat("Time", "${att.durationSeconds}s", MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item {
                Text("Answer Review", style = MaterialTheme.typography.titleMedium)
            }

            itemsIndexed(result.questions, key = { _, q -> q.id }) { idx, entity ->
                val display = buildDisplay(entity)
                val selected = result.progress[entity.id]?.selectedOption
                val key = "${entity.id}_${targetLanguage.code}"
                QuestionCard(
                    indexLabel = "Q${idx + 1}",
                    display = display,
                    selectedOption = selected,
                    showAnswerReveal = true,
                    isStarred = entity.id in starredIds,
                    isSpeaking = speakingId == entity.id,
                    isTranslating = translatingIds.contains(key),
                    targetLanguage = targetLanguage,
                    imageBitmap = imageBitmaps[entity.imageId],
                    strings = strings,
                    onSelectOption = {},
                    onToggleStar = { onToggleStar(entity) },
                    onReadAloud = { onReadAloud(display) },
                    onTranslateClick = { onTranslate(entity, display.isTranslated) }
                )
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
            Text("Back to Home")
        }
    }
}

@Composable
private fun ResultStat(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
