package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.firebase.configureAppCheck
import com.example.data.model.AppLanguage
import com.example.data.model.AppScreen
import com.example.data.model.DifficultyLevel
import com.example.data.model.MainTab
import com.example.ui.AppViewModel
import com.example.ui.components.swipeLeftToGoBack
import com.example.ui.i18n.stringsForLanguage
import com.example.ui.screens.ActiveTestScreen
import com.example.ui.screens.ContributeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.MpinLoginScreen
import com.example.ui.screens.OtpVerifyScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.RegistrationScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StarredScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.TestResultScreen
import com.example.ui.screens.TestSeriesScreen
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.theme.TestPulseTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val vm: AppViewModel = viewModel()
            val prefs by vm.userPrefs.collectAsStateWithLifecycle()

            TestPulseTheme(
                themeMode = prefs.themeMode,
                colorTheme = prefs.colorTheme,
                languageCode = prefs.languageCode,
                fontScale = prefs.fontScale
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    TestPulseAppRoot(vm = vm)
                }
            }
        }
    }
}

private data class NavItemSpec(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@Composable
private fun TestPulseAppRoot(vm: AppViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val prefs by vm.userPrefs.collectAsStateWithLifecycle()
    val attempts by vm.attempts.collectAsStateWithLifecycle()
    val allAnswers by vm.allAttemptAnswers.collectAsStateWithLifecycle()
    val starredRecords by vm.starredRecords.collectAsStateWithLifecycle()
    val remarks by vm.remarks.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    val contributions by vm.contributions.collectAsStateWithLifecycle()
    val speakingId by vm.speakingId.collectAsStateWithLifecycle()

    val selectedLanguage = AppLanguage.fromCode(prefs.languageCode)
    val strings = remember(prefs.languageCode) { stringsForLanguage(prefs.languageCode) }
    val snackbarHostState = remember { SnackbarHostState() }
    var insightsInitialSubTab by remember { mutableIntStateOf(0) }

    val isPro = state.effectiveDbTier == "pro"
    val starredIds = remember(starredRecords) { starredRecords.map { it.questionId }.toSet() }
    val totalCorrect = attempts.sumOf { it.correctCount }
    val totalWrong = attempts.sumOf { it.wrongCount }
    val avgAccuracyPct = if (totalCorrect + totalWrong > 0) (totalCorrect * 100) / (totalCorrect + totalWrong) else 0

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.consumeSnackbar()
        }
    }

    LaunchedEffect(state.translationError) {
        state.translationError?.let { msg ->
            snackbarHostState.showSnackbar("Translation error: $msg")
        }
    }

    when (state.screen) {
        AppScreen.LOADING -> {
            Box(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(44.dp))
                    Text(
                        text = if (state.seedError != null) "Error loading assets" else "Preparing question databases...",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (state.seedError != null) {
                        Text(state.seedError.orEmpty(), style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { vm.retryAssetSeed(force = true) }) {
                            Text("Retry")
                        }
                    }
                }
            }
        }

        AppScreen.AUTH_WELCOME -> {
            WelcomeAuthScreen(
                selectedLanguage = selectedLanguage,
                strings = strings,
                onSelectLanguage = vm::setLanguage,
                onAuthSuccess = vm::onGoogleAuthSuccess,
                onSkipToRegisterDemo = { vm.navigateTo(AppScreen.REGISTER) }
            )
        }

        AppScreen.REGISTER -> {
            val currentUser = Firebase.auth.currentUser
            RegistrationScreen(
                selectedLanguage = selectedLanguage,
                strings = strings,
                busy = state.authBusy,
                errorMessage = state.authMessage,
                prefillEmail = currentUser?.email.orEmpty(),
                prefillName = currentUser?.displayName.orEmpty(),
                onSelectLanguage = vm::setLanguage,
                onSubmit = vm::submitRegistration,
                onAlreadyRegisteredOtp = { target -> vm.openOtpFlow(target) },
                onBack = { vm.navigateTo(AppScreen.AUTH_WELCOME) }
            )
        }

        AppScreen.OTP_VERIFY -> {
            OtpVerifyScreen(
                strings = strings,
                targetContact = state.pendingOtpTarget,
                expectedOtp = state.pendingOtpCode,
                autoDetected = state.otpAutoDetected,
                busy = state.authBusy,
                errorMessage = state.authMessage,
                onSendOtp = { target -> vm.openOtpFlow(target) },
                onVerifyOtp = vm::verifyOtpAndEnter,
                onBack = vm::navigateBack
            )
        }

        AppScreen.MPIN_LOGIN -> {
            val mob = state.localUser?.mobile.orEmpty()
            val masked = if (mob.length >= 4) "••••••${mob.takeLast(4)}" else mob
            MpinLoginScreen(
                userName = state.localUser?.name ?: "Learner",
                maskedMobile = masked,
                strings = strings,
                mpinError = state.mpinError,
                onClearError = vm::clearMpinError,
                onSubmitMpin = vm::verifyDailyMpin,
                onForgotMpinOtp = { vm.openOtpFlow(mob.ifBlank { state.localUser?.email.orEmpty() }) }
            )
        }

        AppScreen.ACTIVE_TEST -> {
            val test = state.activeTest
            val currentEntity = test?.questions?.getOrNull(test.currentIndex)
            if (test != null && currentEntity != null) {
                val display = vm.buildDisplayQuestion(currentEntity, test.dbTier)
                val transKey = "${currentEntity.id}_${selectedLanguage.code}"
                ActiveTestScreen(
                    testState = test,
                    currentDisplay = display,
                    currentEntity = currentEntity,
                    isStarred = currentEntity.id in starredIds,
                    isSpeaking = speakingId == currentEntity.id,
                    isTranslating = state.translatingIds.contains(transKey),
                    targetLanguage = selectedLanguage,
                    imageBitmap = state.imageBitmaps[currentEntity.imageId],
                    strings = strings,
                    onSelectLanguage = vm::setLanguage,
                    onAnswer = vm::answerCurrentQuestion,
                    onClearAnswer = vm::clearCurrentAnswer,
                    onToggleMark = vm::toggleMarkCurrentForReview,
                    onToggleStar = { vm.toggleStar(currentEntity) },
                    onReadAloud = { vm.toggleReadAloud(display) },
                    onTranslateClick = { vm.requestTranslation(currentEntity, selectedLanguage, forceRefresh = display.isTranslated) },
                    onNavigateQuestion = vm::goToTestQuestion,
                    onTogglePalette = vm::setPaletteOpen,
                    onSubmitTest = vm::submitActiveTest,
                    onExitTest = vm::navigateBack
                )
            }
        }

        AppScreen.TEST_RESULT -> {
            val result = state.lastResult
            if (result != null) {
                TestResultScreen(
                    result = result,
                    starredIds = starredIds,
                    speakingId = speakingId,
                    translatingIds = state.translatingIds,
                    targetLanguage = selectedLanguage,
                    imageBitmaps = state.imageBitmaps,
                    strings = strings,
                    buildDisplay = { entity -> vm.buildDisplayQuestion(entity, result.attempt.dbTier) },
                    onToggleStar = vm::toggleStar,
                    onReadAloud = vm::toggleReadAloud,
                    onTranslate = { entity, force -> vm.requestTranslation(entity, selectedLanguage, force) },
                    onDone = vm::navigateBack
                )
            }
        }

        AppScreen.STARRED -> {
            StarredScreen(
                starredRecords = starredRecords,
                speakingId = speakingId,
                translatingIds = state.translatingIds,
                targetLanguage = selectedLanguage,
                imageBitmaps = state.imageBitmaps,
                strings = strings,
                resolveQuestion = { id, tier -> vm.getQuestionAcrossDbs(id, tier) },
                buildDisplay = { entity, tier -> vm.buildDisplayQuestion(entity, tier) },
                onToggleStar = vm::toggleStar,
                onReadAloud = vm::toggleReadAloud,
                onTranslate = { entity, force -> vm.requestTranslation(entity, selectedLanguage, force) },
                onBack = vm::navigateBack
            )
        }

        AppScreen.SUBSCRIPTION -> {
            SubscriptionScreen(
                accessStatus = state.accessStatus,
                hasPaidPro = state.hasPaidPro,
                trialDaysRemaining = state.trialDaysRemaining,
                deviceIdHash = state.deviceIdHash,
                supportUpiId = state.supportUpiId,
                freeCount = state.freeQuestionCount,
                proCount = state.proQuestionCount,
                payments = payments,
                paymentBusy = state.paymentBusy,
                strings = strings,
                onProcessPayment = { plan, method, amt ->
                    vm.processProPayment(plan, method, amt, strings.paymentSuccessMsg)
                },
                onBack = vm::navigateBack
            )
        }

        AppScreen.CONTRIBUTE -> {
            ContributeScreen(
                supportUpiId = state.supportUpiId,
                contributions = contributions,
                busy = state.contributionBusy,
                strings = strings,
                onSubmitContribution = { cat, subj, msg, amt, payMethod ->
                    vm.submitContribution(cat, subj, msg, amt, payMethod, strings.contributionSavedMsg)
                },
                onBack = vm::navigateBack
            )
        }

        AppScreen.SETTINGS -> {
            SettingsScreen(
                localUser = state.localUser,
                prefs = prefs,
                isPro = isPro,
                hasPaidPro = state.hasPaidPro,
                proEnabled = state.proEnabled,
                contributeEnabled = state.contributeEnabled,
                deviceIdHash = state.deviceIdHash,
                subjects = state.subjects,
                freeCount = state.freeQuestionCount,
                proCount = state.proQuestionCount,
                strings = strings,
                onSetLanguage = vm::setLanguage,
                onSetTheme = vm::setThemeMode,
                onSetColorTheme = vm::setColorTheme,
                onSetSubject = vm::setSelectedSubject,
                onSetAudioEnabled = vm::setAudioEnabled,
                onSetSpeechRate = vm::setSpeechRate,
                onSetFontScale = vm::setFontScale,
                onOpenSubscription = { vm.navigateTo(AppScreen.SUBSCRIPTION) },
                onOpenContribute = { vm.navigateTo(AppScreen.CONTRIBUTE) },
                onReseedDatabases = { vm.retryAssetSeed(force = true) },
                onSignedOut = vm::onSignedOut,
                onBack = vm::navigateBack
            )
        }

        AppScreen.MAIN_TABS -> {
            val navItems = listOf(
                NavItemSpec(MainTab.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
                NavItemSpec(MainTab.TESTS, strings.navTests, Icons.Rounded.Quiz, Icons.Outlined.Quiz, "nav_tests"),
                NavItemSpec(MainTab.PRACTICE, strings.navPractice, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "nav_practice"),
                NavItemSpec(MainTab.INSIGHTS, strings.navInsights, Icons.Rounded.Insights, Icons.Outlined.Insights, "nav_insights")
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                navItems.forEach { item ->
                                    val selected = state.activeTab == item.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { vm.selectTab(item.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = { Text(item.label, maxLines = 1) },
                                        modifier = Modifier.testTag(item.tag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(innerPadding)
                            .statusBarsPadding()
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                Spacer(modifier = Modifier.height(12.dp))
                                navItems.forEach { item ->
                                    val selected = state.activeTab == item.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { vm.selectTab(item.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = { Text(item.label) },
                                        modifier = Modifier.testTag(item.tag)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .swipeLeftToGoBack(enabled = state.activeTab != MainTab.HOME) {
                                    vm.selectTab(MainTab.HOME)
                                },
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                                when (state.activeTab) {
                                    MainTab.HOME -> HomeScreen(
                                        userName = state.localUser?.name.orEmpty(),
                                        isPro = isPro,
                                        hasPaidPro = state.hasPaidPro,
                                        proEnabled = state.proEnabled,
                                        contributeEnabled = state.contributeEnabled,
                                        showNewsTicker = state.showNewsTicker,
                                        newsTitle = state.newsTitle,
                                        newsItems = state.newsItems,
                                        customSectionEnabled = state.customSectionEnabled,
                                        customSectionBadge = state.customSectionBadge,
                                        customSectionTitle = state.customSectionTitle,
                                        customSectionBody = state.customSectionBody,
                                        customSectionCtaLabel = state.customSectionCtaLabel,
                                        customSectionUrl = state.customSectionUrl,
                                        accessStatus = state.accessStatus,
                                        trialDaysRemaining = state.trialDaysRemaining,
                                        selectedLanguage = selectedLanguage,
                                        strings = strings,
                                        subjects = state.subjects,
                                        selectedSubjectId = prefs.selectedSubjectId,
                                        questionCount = state.activeQuestions.size,
                                        topicCount = state.topics.size,
                                        attemptCount = attempts.size,
                                        avgAccuracyPct = avgAccuracyPct,
                                        starredCount = starredRecords.size,
                                        remarkCount = remarks.size,
                                        onSelectLanguage = vm::setLanguage,
                                        onSelectSubject = vm::setSelectedSubject,
                                        onOpenTestSeries = { vm.selectTab(MainTab.TESTS) },
                                        onQuickMockTest = {
                                            val chosen = state.subjects.firstOrNull { it.subjectId == prefs.selectedSubjectId }
                                            vm.startTest(
                                                title = chosen?.name ?: "Quick Mock Test",
                                                subjectId = chosen?.subjectId ?: "ALL",
                                                topicId = "ALL",
                                                difficulty = DifficultyLevel.ALL
                                            )
                                        },
                                        onOpenPractice = { vm.selectTab(MainTab.PRACTICE) },
                                        onOpenStatistics = {
                                            insightsInitialSubTab = 0
                                            vm.selectTab(MainTab.INSIGHTS)
                                        },
                                        onOpenEvaluation = {
                                            insightsInitialSubTab = 1
                                            vm.selectTab(MainTab.INSIGHTS)
                                        },
                                        onOpenRemarks = {
                                            insightsInitialSubTab = 2
                                            vm.selectTab(MainTab.INSIGHTS)
                                        },
                                        onOpenStarred = { vm.navigateTo(AppScreen.STARRED) },
                                        onOpenSettings = { vm.navigateTo(AppScreen.SETTINGS) },
                                        onOpenSubscription = { vm.navigateTo(AppScreen.SUBSCRIPTION) },
                                        onOpenContribute = { vm.navigateTo(AppScreen.CONTRIBUTE) }
                                    )

                                    MainTab.TESTS -> TestSeriesScreen(
                                        isPro = isPro,
                                        hasPaidPro = state.hasPaidPro,
                                        proEnabled = state.proEnabled,
                                        subjects = state.subjects,
                                        topics = state.topics,
                                        selectedSubjectId = prefs.selectedSubjectId,
                                        totalQuestions = state.activeQuestions.size,
                                        proQuestionCount = state.proQuestionCount,
                                        strings = strings,
                                        onSelectSubject = vm::setSelectedSubject,
                                        onStartTest = vm::startTest,
                                        onOpenSubscription = { vm.navigateTo(AppScreen.SUBSCRIPTION) }
                                    )

                                    MainTab.PRACTICE -> PracticeScreen(
                                        isPro = isPro,
                                        proEnabled = state.proEnabled,
                                        hasPaidPro = state.hasPaidPro,
                                        subjects = state.subjects,
                                        topics = state.topics,
                                        questions = state.activeQuestions,
                                        selectedSubjectId = state.selectedPracticeSubjectId,
                                        selectedTopicId = state.selectedPracticeTopicId,
                                        selectedDifficulty = state.selectedPracticeDifficulty,
                                        revealedIds = state.practiceRevealedIds,
                                        selectedOptions = state.practiceSelectedOptions,
                                        markedIds = state.practiceMarkedIds,
                                        starredIds = starredIds,
                                        speakingId = speakingId,
                                        translatingIds = state.translatingIds,
                                        targetLanguage = selectedLanguage,
                                        imageBitmaps = state.imageBitmaps,
                                        strings = strings,
                                        buildDisplay = { entity ->
                                            vm.buildDisplayQuestion(entity, if (isPro) "pro" else "free")
                                        },
                                        onSelectSubject = vm::selectPracticeSubject,
                                        onSelectTopic = vm::selectPracticeTopic,
                                        onSelectDifficulty = vm::selectPracticeDifficulty,
                                        onSelectOption = vm::selectPracticeOption,
                                        onClearAnswer = vm::clearPracticeAnswer,
                                        onToggleMark = vm::togglePracticeMark,
                                        onToggleStar = vm::toggleStar,
                                        onReadAloud = vm::toggleReadAloud,
                                        onTranslate = { entity, force ->
                                            vm.requestTranslation(entity, selectedLanguage, force)
                                        }
                                    )

                                    MainTab.INSIGHTS -> InsightsScreen(
                                        attempts = attempts,
                                        allAnswers = allAnswers,
                                        subjects = state.subjects,
                                        topics = state.topics,
                                        remarks = remarks,
                                        initialSubTab = insightsInitialSubTab,
                                        strings = strings,
                                        onOpenAttemptReport = vm::openAttemptReport,
                                        onSaveRemark = vm::saveRemark,
                                        onDeleteRemark = vm::deleteRemark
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
