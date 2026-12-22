package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AccessStatus
import com.example.data.model.AppLanguage
import com.example.data.model.SubjectSummary
import com.example.ui.components.CustomizableHomeSectionCard
import com.example.ui.components.DbTierBadge
import com.example.ui.components.LanguagePillBar
import com.example.ui.components.ScrollingNewsTickerCard
import com.example.ui.components.SubjectSelectorPanel
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalHeroGradient
import com.example.ui.theme.SapphireSecondary
import com.example.ui.theme.VioletMarked

@Composable
fun HomeScreen(
    userName: String,
    isPro: Boolean,
    hasPaidPro: Boolean,
    proEnabled: Boolean,
    contributeEnabled: Boolean,
    showNewsTicker: Boolean,
    newsTitle: String,
    newsItems: List<String>,
    customSectionEnabled: Boolean,
    customSectionBadge: String,
    customSectionTitle: String,
    customSectionBody: String,
    customSectionCtaLabel: String,
    customSectionUrl: String,
    accessStatus: AccessStatus,
    trialDaysRemaining: Int,
    selectedLanguage: AppLanguage,
    strings: AppStrings,
    subjects: List<SubjectSummary>,
    selectedSubjectId: String,
    questionCount: Int,
    topicCount: Int,
    attemptCount: Int,
    avgAccuracyPct: Int,
    starredCount: Int,
    remarkCount: Int,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectSubject: (String) -> Unit,
    onOpenTestSeries: () -> Unit,
    onQuickMockTest: () -> Unit,
    onOpenPractice: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenEvaluation: () -> Unit,
    onOpenRemarks: () -> Unit,
    onOpenStarred: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenContribute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedSubject = subjects.firstOrNull { it.subjectId == selectedSubjectId }
    val selectedSubjectName = selectedSubject?.name ?: strings.allSubjects
    val selectedSubjectCount = selectedSubject?.totalCount ?: questionCount
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header with Language Switcher & Settings
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.greeting},",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = userName.ifBlank { "Scholar" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LanguagePillBar(selectedLanguage, onSelectLanguage)
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = strings.settings,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Scrolling News Ticker (controlled by Firebase appConfig/settings.showNewsTicker)
        if (showNewsTicker) {
            item {
                ScrollingNewsTickerCard(
                    badgeLabel = newsTitle,
                    items = newsItems,
                    strings = strings
                )
            }
        }

        // Hero Banner Card with refreshed botanical emerald-teal gradient & geometric accents
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.28f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                val heroGradientColors = LocalHeroGradient.current
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(colors = heroGradientColors)
                        )
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = size.height * 0.85f,
                            center = Offset(size.width * 0.92f, size.height * 0.12f)
                        )
                        drawCircle(
                            color = Color(0xFF5EEAD4).copy(alpha = 0.12f),
                            radius = size.height * 0.55f,
                            center = Offset(size.width * 0.85f, size.height * 0.88f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.1f),
                            radius = size.height * 0.65f,
                            center = Offset(size.width * 0.92f, size.height * 0.12f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(
                            color = Color(0xFFFBBF24).copy(alpha = 0.18f),
                            radius = 22.dp.toPx(),
                            center = Offset(size.width * 0.14f, size.height * 0.92f)
                        )
                    }
                    Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (proEnabled || hasPaidPro) {
                            DbTierBadge(isPro = isPro, strings = strings)
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = strings.freeDbOnlyNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "$questionCount ${strings.questionsShort} • ${subjects.size} ${strings.subjectsLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.bannerHighlights,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onQuickMockTest,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberAccent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_quick_test_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (selectedSubjectId == "ALL") strings.startTest else "${strings.startTest} • $selectedSubjectName ($selectedSubjectCount)",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
                }
            }
        }

        // Refined Subject Selector Card
        item {
            SubjectSelectorPanel(
                subjects = subjects,
                selectedSubjectId = selectedSubjectId,
                totalQuestionCount = questionCount,
                strings = strings,
                onSelectSubject = onSelectSubject,
                tagPrefix = "home_subject"
            )
        }

        // Quick Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricPillCard(strings.testsLabel, "$attemptCount", SapphireSecondary, Modifier.weight(1f))
                MetricPillCard(strings.accuracyLabel, "$avgAccuracyPct%", EmeraldSuccess, Modifier.weight(1f))
                MetricPillCard(strings.starredShort, "$starredCount", AmberAccent, Modifier.weight(1f))
            }
        }

        // Feature Grid (2 columns covering every requested section!)
        item {
            Text(
                text = strings.studyHub,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HubTile(
                        title = strings.testSeries,
                        subtitle = "$questionCount ${strings.questionsReady}",
                        icon = Icons.Rounded.Quiz,
                        accent = SapphireSecondary,
                        onClick = onOpenTestSeries,
                        tag = "hub_test_series",
                        modifier = Modifier.weight(1f)
                    )
                    HubTile(
                        title = strings.chapterwisePractice,
                        subtitle = "$topicCount ${strings.chaptersByLevel}",
                        icon = Icons.Rounded.MenuBook,
                        accent = EmeraldSuccess,
                        onClick = onOpenPractice,
                        tag = "hub_practice",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HubTile(
                        title = strings.starredQuestions,
                        subtitle = "$starredCount ${strings.savedBookmarks}",
                        icon = Icons.Rounded.Star,
                        accent = AmberAccent,
                        onClick = onOpenStarred,
                        tag = "hub_starred",
                        modifier = Modifier.weight(1f)
                    )
                    HubTile(
                        title = strings.statistics,
                        subtitle = strings.accuracyAndMastery,
                        icon = Icons.Rounded.BarChart,
                        accent = VioletMarked,
                        onClick = onOpenStatistics,
                        tag = "hub_statistics",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HubTile(
                        title = strings.evaluationReport,
                        subtitle = "$attemptCount ${strings.pastAttempts}",
                        icon = Icons.Rounded.Assessment,
                        accent = Color(0xFF0284C7),
                        onClick = onOpenEvaluation,
                        tag = "hub_evaluation",
                        modifier = Modifier.weight(1f)
                    )
                    HubTile(
                        title = strings.remarks,
                        subtitle = "$remarkCount ${strings.studyNotes}",
                        icon = Icons.Rounded.EditNote,
                        accent = Color(0xFF0F766E),
                        onClick = onOpenRemarks,
                        tag = "hub_remarks",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Customizable front-screen section for future use (controlled by Firebase appConfig/settings.customSectionEnabled)
        if (customSectionEnabled) {
            item {
                CustomizableHomeSectionCard(
                    badge = customSectionBadge,
                    title = customSectionTitle,
                    body = customSectionBody,
                    ctaLabel = customSectionCtaLabel,
                    url = customSectionUrl,
                    strings = strings
                )
            }
        }

        // Contribute card (controlled by remote contributeEnabled flag)
        if (contributeEnabled) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenContribute() }
                        .testTag("home_contribute_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldSuccess.copy(alpha = 0.14f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.VolunteerActivism,
                                    contentDescription = null,
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.contributeTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.contributeSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Full-Access Trial / Pro Upgrade card anchored at the bottom
        if (!hasPaidPro && proEnabled && accessStatus == AccessStatus.TRIAL_FULL_ACCESS) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSubscription() }
                        .testTag("home_trial_banner"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.trialActiveBanner} • ${String.format(strings.trialDaysLeftFormat, trialDaysRemaining)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = strings.proPromoDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        if (!hasPaidPro && proEnabled && accessStatus == AccessStatus.FREE_TRIAL_EXPIRED) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSubscription() }
                        .testTag("home_upgrade_pro_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.9f)),
                    border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = AmberAccent,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.trialExpiredTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = strings.trialExpiredSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPillCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HubTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag(tag),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
