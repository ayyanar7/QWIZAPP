package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AttemptAnswerEntity
import com.example.data.local.RemarkEntity
import com.example.data.local.TestAttemptEntity
import com.example.data.model.TopicSummary
import com.example.ui.components.AccuracyRingChart
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InsightsScreen(
    attempts: List<TestAttemptEntity>,
    allAnswers: List<AttemptAnswerEntity>,
    topics: List<TopicSummary>,
    remarks: List<RemarkEntity>,
    initialSubTab: Int = 0,
    strings: AppStrings,
    onSaveRemark: (existingId: String?, title: String, note: String, topicId: String) -> Unit,
    onDeleteRemark: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var showRemarkDialog by remember { mutableStateOf(false) }
    var editingRemark by remember { mutableStateOf<RemarkEntity?>(null) }

    val totalQuestions = attempts.sumOf { it.totalQuestions }
    val totalCorrect = attempts.sumOf { it.correctCount }
    val totalWrong = attempts.sumOf { it.wrongCount }
    val totalSkipped = (totalQuestions - totalCorrect - totalWrong).coerceAtLeast(0)
    val accuracyPct = if (totalCorrect + totalWrong > 0) (totalCorrect * 100) / (totalCorrect + totalWrong) else 0

    if (showRemarkDialog) {
        var title by remember(editingRemark) { mutableStateOf(editingRemark?.title.orEmpty()) }
        var note by remember(editingRemark) { mutableStateOf(editingRemark?.note.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showRemarkDialog = false },
            title = { Text(if (editingRemark == null) strings.addRemark else "Edit Remark") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("remark_title_input")
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Study note / reflection") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("remark_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && note.isNotBlank()) {
                            onSaveRemark(editingRemark?.remarkId, title, note, editingRemark?.topicId.orEmpty())
                            showRemarkDialog = false
                            editingRemark = null
                        }
                    },
                    modifier = Modifier.testTag("remark_save_button")
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRemarkDialog = false
                    editingRemark = null
                }) { Text(strings.cancel) }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(text = strings.navInsights, style = MaterialTheme.typography.headlineMedium)
        }

        TabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text(strings.statistics, maxLines = 1) })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Reports", maxLines = 1) })
            Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text(strings.remarks, maxLines = 1) })
        }

        when (subTab) {
            0 -> LazyColumn(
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
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            val denom = totalQuestions.coerceAtLeast(1).toFloat()
                            AccuracyRingChart(
                                correctFraction = totalCorrect / denom,
                                wrongFraction = totalWrong / denom,
                                skippedFraction = totalSkipped / denom,
                                centerLabel = "$accuracyPct%",
                                centerSubtitle = "Accuracy"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatLegendRow("Correct", "$totalCorrect", EmeraldSuccess)
                                StatLegendRow("Wrong", "$totalWrong", CrimsonError)
                                StatLegendRow("Skipped", "$totalSkipped", AmberAccent)
                                StatLegendRow("Attempts", "${attempts.size}", MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                item {
                    Text(text = "Topic Mastery", style = MaterialTheme.typography.titleMedium)
                }

                items(topics, key = { it.topicId }) { topic ->
                    val topicAnswers = allAnswers.filter { it.topicId == topic.topicId && it.selectedOption != null }
                    val correct = topicAnswers.count { it.isCorrect }
                    val pct = if (topicAnswers.isNotEmpty()) correct.toFloat() / topicAnswers.size else 0f
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(topic.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${(pct * 100).toInt()}% ($correct/${topicAnswers.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { pct },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = EmeraldSuccess
                            )
                        }
                    }
                }
            }

            1 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (attempts.isEmpty()) {
                    item {
                        EmptyHintCard(Icons.Rounded.Assessment, strings.noAttemptsYet)
                    }
                } else {
                    items(attempts, key = { it.attemptId }) { att ->
                        val dateStr = remember(att.timestampMillis) {
                            SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(att.timestampMillis))
                        }
                        val pct = if (att.totalQuestions > 0) (att.correctCount * 100) / att.totalQuestions else 0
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
                                        Text(att.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "$dateStr • ${att.dbTier.uppercase()} DB • ${att.durationSeconds}s",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = if (pct >= 70) EmeraldSuccess else AmberAccent
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Attended: ${att.attemptedCount}/${att.totalQuestions}  •  Correct: ${att.correctCount}  •  Wrong: ${att.wrongCount}  •  Marked: ${att.markedCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Button(
                        onClick = {
                            editingRemark = null
                            showRemarkDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_remark_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.addRemark)
                    }
                }
                if (remarks.isEmpty()) {
                    item {
                        EmptyHintCard(Icons.Rounded.EditNote, strings.noRemarksYet)
                    }
                } else {
                    items(remarks, key = { it.remarkId }) { remark ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(remark.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(remark.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteRemark(remark.remarkId) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = CrimsonError)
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
private fun StatLegendRow(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyHintCard(icon: androidx.compose.ui.graphics.vector.ImageVector, message: String) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
