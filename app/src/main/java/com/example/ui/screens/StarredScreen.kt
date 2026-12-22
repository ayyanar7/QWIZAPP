package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.QuestionEntity
import com.example.data.local.StarredQuestionEntity
import com.example.data.model.AppLanguage
import com.example.data.model.QuestionDisplay
import com.example.ui.components.QuestionCard
import com.example.ui.components.swipeLeftToGoBack
import com.example.ui.i18n.AppStrings

@Composable
fun StarredScreen(
    starredRecords: List<StarredQuestionEntity>,
    speakingId: String?,
    translatingIds: Set<String>,
    targetLanguage: AppLanguage,
    imageBitmaps: Map<String, Bitmap>,
    strings: AppStrings,
    resolveQuestion: suspend (id: String, dbTier: String) -> QuestionEntity?,
    buildDisplay: (QuestionEntity, String) -> QuestionDisplay,
    onToggleStar: (QuestionEntity) -> Unit,
    onReadAloud: (QuestionDisplay) -> Unit,
    onTranslate: (QuestionEntity, Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var resolvedList by remember { mutableStateOf<List<Pair<StarredQuestionEntity, QuestionEntity>>>(emptyList()) }

    LaunchedEffect(starredRecords) {
        resolvedList = starredRecords.mapNotNull { rec ->
            resolveQuestion(rec.questionId, rec.dbTier)?.let { rec to it }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .swipeLeftToGoBack { onBack() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
            }
            Text(text = "${strings.starredQuestions} (${starredRecords.size})", style = MaterialTheme.typography.titleLarge)
        }

        if (resolvedList.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Rounded.StarOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.noStarredYet,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(resolvedList, key = { _, pair -> pair.first.questionId }) { idx, (rec, entity) ->
                    val display = buildDisplay(entity, rec.dbTier)
                    val key = "${entity.id}_${targetLanguage.code}"
                    LaunchedEffect(entity.id, targetLanguage.code) {
                        if (!entity.languageType.equals(targetLanguage.code, ignoreCase = true) && !display.isTranslated) {
                            onTranslate(entity, false)
                        }
                    }
                    QuestionCard(
                        indexLabel = "${strings.savedPrefix} #${idx + 1}",
                        display = display,
                        selectedOption = null,
                        showAnswerReveal = true,
                        isStarred = true,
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
        }
    }
}
