package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.QuestionDisplay
import com.example.ui.ActiveTestState
import com.example.ui.components.DashboardQuestionItem
import com.example.ui.components.LanguagePillBar
import com.example.ui.components.QuestionCard
import com.example.ui.components.QuestionStatusDashboard
import com.example.ui.components.swipeLeftToGoBack
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.VioletMarked

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveTestScreen(
    testState: ActiveTestState,
    currentDisplay: QuestionDisplay,
    currentEntity: QuestionEntity,
    isStarred: Boolean,
    isSpeaking: Boolean,
    isTranslating: Boolean,
    targetLanguage: AppLanguage,
    imageBitmap: Bitmap?,
    strings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onAnswer: (String) -> Unit,
    onClearAnswer: () -> Unit,
    onToggleMark: () -> Unit,
    onToggleStar: () -> Unit,
    onReadAloud: () -> Unit,
    onTranslateClick: () -> Unit,
    onNavigateQuestion: (Int) -> Unit,
    onTogglePalette: (Boolean) -> Unit,
    onSubmitTest: () -> Unit,
    onExitTest: () -> Unit
) {
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showInlineDashboard by remember { mutableStateOf(true) }

    BackHandler { showExitDialog = true }

    val dashboardItems = remember(testState.questions, testState.progress) {
        testState.questions.mapIndexed { idx, q ->
            val p = testState.progress[q.id]
            DashboardQuestionItem(
                index = idx,
                number = idx + 1,
                isAttempted = p?.selectedOption != null,
                isMarked = p?.isMarkedForReview == true
            )
        }
    }

    val progressEntry = testState.progress[currentEntity.id]
    val selectedOption = progressEntry?.selectedOption
    val isMarked = progressEntry?.isMarkedForReview == true
    val minutes = testState.remainingSeconds / 60
    val seconds = testState.remainingSeconds % 60
    val timerText = "%02d:%02d".format(minutes, seconds)
    val urgent = testState.remainingSeconds < 60

    if (showSubmitDialog) {
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text(strings.submitTest) },
            text = {
                Text(
                    "${strings.attendedLabel}: ${testState.answeredCount}  •  ${strings.notAnswered}: ${testState.notAnsweredCount}  •  ${strings.marked}: ${testState.markedCount}"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitDialog = false
                        onSubmitTest()
                    },
                    modifier = Modifier.testTag("confirm_submit_test_button")
                ) { Text(strings.submitTest) }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(strings.leaveTestTitle) },
            text = { Text(strings.leaveTestDesc) },
            confirmButton = {
                Button(onClick = {
                    showExitDialog = false
                    onExitTest()
                }) { Text(strings.leaveLabel) }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (testState.isPaletteOpen) {
        ModalBottomSheet(onDismissRequest = { onTogglePalette(false) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(strings.questionPalette, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PaletteLegendChip("${strings.answered} (${testState.answeredCount})", EmeraldSuccess)
                    PaletteLegendChip("${strings.marked} (${testState.markedCount})", AmberAccent)
                    PaletteLegendChip("${strings.skippedLabel} (${testState.notAnsweredCount})", MaterialTheme.colorScheme.outline)
                }
                Spacer(modifier = Modifier.height(16.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(52.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(260.dp)
                ) {
                    itemsIndexed(testState.questions) { idx, q ->
                        val p = testState.progress[q.id]
                        val answered = p?.selectedOption != null
                        val marked = p?.isMarkedForReview == true
                        val isCurrent = idx == testState.currentIndex
                        val bg = when {
                            answered && marked -> VioletMarked
                            answered -> EmeraldSuccess
                            marked -> AmberAccent
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val fg = if (answered || marked) Color.White else MaterialTheme.colorScheme.onSurface
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onNavigateQuestion(idx) }
                                .testTag("palette_q_${idx + 1}"),
                            shape = RoundedCornerShape(12.dp),
                            color = bg,
                            border = if (isCurrent) BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = fg
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .swipeLeftToGoBack { showExitDialog = true }
    ) {
        // Test Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { showExitDialog = true }) {
                Icon(Icons.Rounded.Close, contentDescription = "Exit test")
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (urgent) CrimsonError.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (urgent) CrimsonError else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = timerText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (urgent) CrimsonError else MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(
                onClick = { onTogglePalette(true) },
                modifier = Modifier.testTag("open_palette_button")
            ) {
                Icon(Icons.Rounded.GridView, contentDescription = strings.questionPalette)
            }
        }

        // Attended / Not Attended / Marked live status strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${strings.attendedLabel}: ${testState.answeredCount}  •  ${strings.leftLabel}: ${testState.notAnsweredCount}  •  ${strings.marked}: ${testState.markedCount}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LanguagePillBar(targetLanguage, onSelectLanguage)
        }

        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (testState.currentIndex + 1f) / testState.questions.size.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            QuestionCard(
                indexLabel = "Q${testState.currentIndex + 1} / ${testState.questions.size}",
                display = currentDisplay,
                selectedOption = selectedOption,
                showAnswerReveal = false,
                isStarred = isStarred,
                isSpeaking = isSpeaking,
                isTranslating = isTranslating,
                targetLanguage = targetLanguage,
                imageBitmap = imageBitmap,
                strings = strings,
                onSelectOption = onAnswer,
                onToggleStar = onToggleStar,
                onReadAloud = onReadAloud,
                onTranslateClick = onTranslateClick
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleMark,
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
                        .testTag("mark_review_button")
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
                        onClick = onClearAnswer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) { Text(strings.clearLabel) }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Collapsible inline question dashboard with Attempted / Not Attempted / Marked indicators
            QuestionStatusDashboard(
                items = dashboardItems,
                currentIndex = testState.currentIndex,
                isExpanded = showInlineDashboard,
                strings = strings,
                onToggleExpanded = { showInlineDashboard = !showInlineDashboard },
                onSelectQuestion = onNavigateQuestion,
                tagPrefix = "test_dashboard_q"
            )
        }

        // Bottom Navigation Bar for test
        Surface(
            tonalElevation = 3.dp,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onNavigateQuestion(testState.currentIndex - 1) },
                    enabled = testState.currentIndex > 0,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("test_prev_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.previous)
                }

                if (testState.currentIndex < testState.questions.lastIndex) {
                    Button(
                        onClick = { onNavigateQuestion(testState.currentIndex + 1) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("test_next_button")
                    ) {
                        Text(strings.next)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Button(
                        onClick = { showSubmitDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("test_submit_button")
                    ) {
                        Text(strings.submitTest)
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteLegendChip(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
