package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.QuestionTranslator
import com.example.data.audio.QuestionTtsManager
import com.example.data.firebase.FirestoreRepository
import com.example.data.local.AppPreferences
import com.example.data.local.AppUserDatabase
import com.example.data.local.AssetQuestionSeeder
import com.example.data.local.AttemptAnswerEntity
import com.example.data.local.ContributionEntity
import com.example.data.local.CryptoUtils
import com.example.data.local.DeviceIdHelper
import com.example.data.local.FreeQuestionDatabase
import com.example.data.local.LocalUserEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.ProQuestionDatabase
import com.example.data.local.QuestionBankDao
import com.example.data.local.QuestionEntity
import com.example.data.local.RemarkEntity
import com.example.data.local.StarredQuestionEntity
import com.example.data.local.TestAttemptEntity
import com.example.data.local.TopicEntity
import com.example.data.local.UserPrefsSnapshot
import com.example.data.model.AccessStatus
import com.example.data.model.AppLanguage
import com.example.data.model.AppScreen
import com.example.data.model.DifficultyLevel
import com.example.data.model.MainTab
import com.example.data.model.QuestionAnswerProgress
import com.example.data.model.QuestionDisplay
import com.example.data.model.SubscriptionTier
import com.example.data.model.SubjectSummary
import com.example.data.model.TopicSummary
import com.example.data.model.TranslatedContent
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "TestPulseViewModel"

data class ActiveTestState(
    val title: String = "",
    val topicId: String = "ALL",
    val difficulty: DifficultyLevel = DifficultyLevel.ALL,
    val dbTier: String = "free",
    val questions: List<QuestionEntity> = emptyList(),
    val currentIndex: Int = 0,
    val progress: Map<String, QuestionAnswerProgress> = emptyMap(),
    val remainingSeconds: Int = 0,
    val totalDurationSeconds: Int = 0,
    val isPaletteOpen: Boolean = false
) {
    val answeredCount: Int get() = progress.values.count { it.selectedOption != null }
    val markedCount: Int get() = progress.values.count { it.isMarkedForReview }
    val notAnsweredCount: Int get() = (questions.size - answeredCount).coerceAtLeast(0)
}

data class LastTestResult(
    val attempt: TestAttemptEntity,
    val questions: List<QuestionEntity>,
    val progress: Map<String, QuestionAnswerProgress>
)

data class AppUiState(
    val screen: AppScreen = AppScreen.LOADING,
    val activeTab: MainTab = MainTab.HOME,
    val isSeeding: Boolean = true,
    val seedError: String? = null,
    val freeQuestionCount: Int = 0,
    val proQuestionCount: Int = 0,
    val localUser: LocalUserEntity? = null,
    val subjects: List<SubjectSummary> = emptyList(),
    val topics: List<TopicSummary> = emptyList(),
    val activeQuestions: List<QuestionEntity> = emptyList(),
    val selectedPracticeSubjectId: String = "ALL",
    val selectedPracticeTopicId: String = "ALL",
    val selectedPracticeDifficulty: DifficultyLevel = DifficultyLevel.ALL,
    val practiceRevealedIds: Set<String> = emptySet(),
    val practiceSelectedOptions: Map<String, String> = emptyMap(),
    val practiceMarkedIds: Set<String> = emptySet(),
    val activeTest: ActiveTestState? = null,
    val lastResult: LastTestResult? = null,
    val translations: Map<String, TranslatedContent> = emptyMap(),
    val translatingIds: Set<String> = emptySet(),
    val translationError: String? = null,
    val imageBitmaps: Map<String, Bitmap> = emptyMap(),
    val authBusy: Boolean = false,
    val authMessage: String? = null,
    val pendingOtpCode: String? = null,
    val pendingOtpTarget: String = "",
    val otpAutoDetected: Boolean = false,
    val mpinError: String? = null,
    val snackbarMessage: String? = null,
    // Trial, Device Registry, Remote Control Flags, Payments & Contributions
    val deviceIdHash: String = "",
    val proEnabled: Boolean = true,
    val contributeEnabled: Boolean = true,
    val defaultTrialDays: Int = 7,
    val supportUpiId: String = "testpulse@upi",
    val trialDaysRemaining: Int = 7,
    val hasPaidPro: Boolean = false,
    val accessStatus: AccessStatus = AccessStatus.TRIAL_FULL_ACCESS,
    val effectiveDbTier: String = SubscriptionTier.FREE.value,
    val paymentBusy: Boolean = false,
    val contributionBusy: Boolean = false,
    // News Ticker & Customizable Front-Screen Section (Firebase appConfig/settings)
    val showNewsTicker: Boolean = true,
    val newsTitle: String = "",
    val newsItems: List<String> = emptyList(),
    val customSectionEnabled: Boolean = true,
    val customSectionBadge: String = "",
    val customSectionTitle: String = "",
    val customSectionBody: String = "",
    val customSectionCtaLabel: String = "",
    val customSectionUrl: String = ""
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val prefs = AppPreferences(appContext)
    private val freeDb = FreeQuestionDatabase.getInstance(appContext)
    private val proDb = ProQuestionDatabase.getInstance(appContext)
    private val userDb = AppUserDatabase.getInstance(appContext)
    private val userDao = userDb.userDao()
    private val seeder = AssetQuestionSeeder(appContext, freeDb, proDb, prefs)
    private val firestoreRepo = FirestoreRepository(appContext)
    private val translator = QuestionTranslator(userDao)
    val ttsManager = QuestionTtsManager(appContext)

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    val userPrefs: StateFlow<UserPrefsSnapshot> = prefs.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPrefsSnapshot())

    val attempts: StateFlow<List<TestAttemptEntity>> = userDao.observeAttempts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allAttemptAnswers: StateFlow<List<AttemptAnswerEntity>> = userDao.observeAllAttemptAnswers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val starredRecords: StateFlow<List<StarredQuestionEntity>> = userDao.observeStarred()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val remarks: StateFlow<List<RemarkEntity>> = userDao.observeRemarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val payments: StateFlow<List<PaymentEntity>> = userDao.observePayments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val contributions: StateFlow<List<ContributionEntity>> = userDao.observeContributions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val speakingId: StateFlow<String?> = ttsManager.speakingId

    private var timerJob: Job? = null

    init {
        bootstrap()
    }

    private fun activeDaoForTier(tier: String): QuestionBankDao =
        if (tier == SubscriptionTier.PRO.value) proDb.questionDao() else freeDb.questionDao()

    private fun bootstrap() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSeeding = true, seedError = null) }
            val seedResult = seeder.ensureSeeded()
            if (seedResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isSeeding = false,
                        seedError = seedResult.exceptionOrNull()?.localizedMessage ?: "Failed to load question bank."
                    )
                }
            }

            val freeCount = withContext(Dispatchers.IO) { freeDb.questionDao().getQuestionCount() }
            val proCount = withContext(Dispatchers.IO) { proDb.questionDao().getQuestionCount() }
            val localUser = withContext(Dispatchers.IO) { userDao.getUser() }
            val currentPrefs = prefs.prefsFlow.first()

            loadTranslationCache(currentPrefs.languageCode)

            val today = CryptoUtils.todayIsoDate()
            val startScreen = when {
                localUser == null -> {
                    if (Firebase.auth.currentUser != null) AppScreen.REGISTER else AppScreen.AUTH_WELCOME
                }
                localUser.mobile.isBlank() || localUser.mpinHash.isBlank() -> AppScreen.REGISTER
                localUser.lastLoginDate != today -> AppScreen.MPIN_LOGIN
                else -> AppScreen.MAIN_TABS
            }

            _uiState.update {
                it.copy(
                    isSeeding = false,
                    freeQuestionCount = freeCount,
                    proQuestionCount = proCount,
                    localUser = localUser,
                    screen = startScreen
                )
            }

            syncAccessAndRemoteConfig(localUser)
        }
    }

    private fun resolveAccessState(
        hasPaidPro: Boolean,
        proEnabled: Boolean,
        trialStartMillis: Long,
        defaultTrialDays: Int
    ): Triple<AccessStatus, String, Int> {
        if (hasPaidPro) {
            return Triple(AccessStatus.PAID_PRO, SubscriptionTier.PRO.value, 0)
        }
        if (!proEnabled) {
            return Triple(AccessStatus.PRO_DISABLED_FREE, SubscriptionTier.FREE.value, 0)
        }
        val dayMs = 86_400_000L
        val now = System.currentTimeMillis()
        val start = if (trialStartMillis > 0L) trialStartMillis else now
        val elapsedDays = ((now - start).coerceAtLeast(0L) / dayMs).toInt()
        val remaining = (defaultTrialDays - elapsedDays).coerceAtLeast(0)
        return if (remaining > 0) {
            Triple(AccessStatus.TRIAL_FULL_ACCESS, SubscriptionTier.PRO.value, remaining)
        } else {
            Triple(AccessStatus.FREE_TRIAL_EXPIRED, SubscriptionTier.FREE.value, 0)
        }
    }

    private suspend fun syncAccessAndRemoteConfig(localUserInput: LocalUserEntity?) {
        val now = System.currentTimeMillis()
        val fallbackUuid = prefs.ensureDeviceFallbackId(UUID.randomUUID().toString())
        val deviceHash = DeviceIdHelper.getHashedDeviceId(appContext, fallbackUuid)
        val cachedPrefs = prefs.prefsFlow.first()

        var proEnabled = cachedPrefs.proEnabled
        var contributeEnabled = cachedPrefs.contributeEnabled
        var defaultTrialDays = cachedPrefs.defaultTrialDays
        var supportUpiId = cachedPrefs.supportUpiId
        var showNewsTicker = cachedPrefs.showNewsTicker
        var newsTitle = cachedPrefs.newsTitle
        var newsItems = cachedPrefs.newsItems
        var customSectionEnabled = cachedPrefs.customSectionEnabled
        var customSectionBadge = cachedPrefs.customSectionBadge
        var customSectionTitle = cachedPrefs.customSectionTitle
        var customSectionBody = cachedPrefs.customSectionBody
        var customSectionCtaLabel = cachedPrefs.customSectionCtaLabel
        var customSectionUrl = cachedPrefs.customSectionUrl
        var resolvedTrialStart = listOfNotNull(
            cachedPrefs.trialStartMillis.takeIf { it > 0L },
            localUserInput?.trialStartMillis?.takeIf { it > 0L }
        ).minOrNull() ?: now

        val localPayments = withContext(Dispatchers.IO) { userDao.getAllPayments() }
        var hasPaidPro = localUserInput?.hasPaidPro == true || localPayments.any { it.status == "success" }
        var latestPaymentId = localUserInput?.lastPaymentId.orEmpty()
            .ifBlank { localPayments.firstOrNull { it.status == "success" }?.paymentId.orEmpty() }

        if (Firebase.auth.currentUser != null) {
            // 1. Remote Firebase control document (/appConfig/settings)
            firestoreRepo.fetchAppConfig().getOrNull()?.let { cfg ->
                proEnabled = cfg.proEnabled
                contributeEnabled = cfg.contributeEnabled
                defaultTrialDays = cfg.defaultTrialDays.toInt().coerceIn(0, 365)
                supportUpiId = cfg.upiId.ifBlank { supportUpiId }
                showNewsTicker = cfg.showNewsTicker
                newsTitle = cfg.newsTitle.trim()
                newsItems = cfg.newsItems.map { it.trim() }.filter { it.isNotEmpty() }
                customSectionEnabled = cfg.customSectionEnabled
                customSectionBadge = cfg.customSectionBadge.trim()
                customSectionTitle = cfg.customSectionTitle.trim()
                customSectionBody = cfg.customSectionBody.trim()
                customSectionCtaLabel = cfg.customSectionCtaLabel.trim()
                customSectionUrl = cfg.customSectionUrl.trim()
                prefs.updateRemoteConfig(
                    proEnabled = proEnabled,
                    contributeEnabled = contributeEnabled,
                    defaultTrialDays = defaultTrialDays,
                    supportUpiId = supportUpiId,
                    showNewsTicker = showNewsTicker,
                    newsTitle = newsTitle,
                    newsItems = newsItems,
                    customSectionEnabled = customSectionEnabled,
                    customSectionBadge = customSectionBadge,
                    customSectionTitle = customSectionTitle,
                    customSectionBody = customSectionBody,
                    customSectionCtaLabel = customSectionCtaLabel,
                    customSectionUrl = customSectionUrl
                )
            }

            // 2. Blind device hash trial registry (/deviceTrials/{deviceIdHash})
            firestoreRepo.getOrRegisterDeviceTrial(deviceHash, resolvedTrialStart).getOrNull()?.let { remoteFirst ->
                if (remoteFirst > 0L && remoteFirst < resolvedTrialStart) {
                    resolvedTrialStart = remoteFirst
                }
            }

            // 3. Remote user profile check
            firestoreRepo.fetchUserProfile().getOrNull()?.let { remoteProfile ->
                if (remoteProfile.trialStartMillis > 0L && remoteProfile.trialStartMillis < resolvedTrialStart) {
                    resolvedTrialStart = remoteProfile.trialStartMillis
                }
                if (remoteProfile.hasPaidPro) {
                    hasPaidPro = true
                    if (remoteProfile.lastPaymentId.isNotBlank()) {
                        latestPaymentId = remoteProfile.lastPaymentId
                    }
                }
            }

            // 4. Remote payment records sync into Room DB
            firestoreRepo.fetchPayments().getOrNull()?.let { remotePayments ->
                val uid = Firebase.auth.currentUser?.uid.orEmpty()
                withContext(Dispatchers.IO) {
                    remotePayments.forEach { rp ->
                        val pid = rp.id.ifBlank { return@forEach }
                        if (rp.status == "success") {
                            hasPaidPro = true
                            if (latestPaymentId.isBlank()) latestPaymentId = pid
                        }
                        userDao.insertPayment(
                            PaymentEntity(
                                paymentId = pid,
                                userId = rp.userId.ifBlank { uid },
                                planType = rp.planType,
                                paymentMethod = rp.paymentMethod,
                                amountInr = rp.amountInr.toInt(),
                                status = rp.status,
                                deviceIdHash = rp.deviceIdHash,
                                timestampMillis = rp.createdAt?.toDate()?.time ?: now
                            )
                        )
                    }
                }
            }

            // 5. Remote contributions sync into Room DB
            firestoreRepo.fetchContributions().getOrNull()?.let { remoteContribs ->
                val uid = Firebase.auth.currentUser?.uid.orEmpty()
                withContext(Dispatchers.IO) {
                    remoteContribs.forEach { rc ->
                        val cid = rc.id.ifBlank { return@forEach }
                        userDao.insertContribution(
                            ContributionEntity(
                                contributionId = cid,
                                userId = rc.userId.ifBlank { uid },
                                category = rc.category,
                                subject = rc.subject,
                                message = rc.message,
                                amountInr = rc.amountInr.toInt(),
                                paymentMethod = rc.paymentMethod,
                                createdAtMillis = rc.createdAt?.toDate()?.time ?: now
                            )
                        )
                    }
                }
            }
        }

        prefs.setTrialStartMillis(resolvedTrialStart)

        val (accessStatus, effectiveTier, remainingDays) = resolveAccessState(
            hasPaidPro = hasPaidPro,
            proEnabled = proEnabled,
            trialStartMillis = resolvedTrialStart,
            defaultTrialDays = defaultTrialDays
        )

        val updatedUser = localUserInput?.copy(
            deviceIdHash = deviceHash,
            trialStartMillis = resolvedTrialStart,
            trialDays = defaultTrialDays,
            hasPaidPro = hasPaidPro,
            lastPaymentId = latestPaymentId,
            subscriptionTier = effectiveTier
        )
        if (updatedUser != null) {
            withContext(Dispatchers.IO) {
                userDao.updateTrialInfo(resolvedTrialStart, defaultTrialDays, deviceHash)
                if (hasPaidPro) {
                    userDao.updateProPaymentStatus(latestPaymentId.ifBlank { "synced" })
                } else {
                    userDao.updateSubscriptionTier(effectiveTier)
                }
            }
        }

        _uiState.update {
            it.copy(
                localUser = updatedUser ?: it.localUser,
                deviceIdHash = deviceHash,
                proEnabled = proEnabled,
                contributeEnabled = contributeEnabled,
                defaultTrialDays = defaultTrialDays,
                supportUpiId = supportUpiId,
                trialDaysRemaining = remainingDays,
                hasPaidPro = hasPaidPro,
                accessStatus = accessStatus,
                effectiveDbTier = effectiveTier,
                showNewsTicker = showNewsTicker,
                newsTitle = newsTitle,
                newsItems = newsItems,
                customSectionEnabled = customSectionEnabled,
                customSectionBadge = customSectionBadge,
                customSectionTitle = customSectionTitle,
                customSectionBody = customSectionBody,
                customSectionCtaLabel = customSectionCtaLabel,
                customSectionUrl = customSectionUrl
            )
        }
        loadQuestionBank(effectiveTier)
    }

    fun retryAssetSeed(force: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSeeding = true, seedError = null) }
            val result = seeder.ensureSeeded(forceReseed = force)
            val freeCount = withContext(Dispatchers.IO) { freeDb.questionDao().getQuestionCount() }
            val proCount = withContext(Dispatchers.IO) { proDb.questionDao().getQuestionCount() }
            _uiState.update {
                it.copy(
                    isSeeding = false,
                    freeQuestionCount = freeCount,
                    proQuestionCount = proCount,
                    seedError = result.exceptionOrNull()?.localizedMessage,
                    snackbarMessage = if (result.isSuccess) "Question banks refreshed ($freeCount Free / $proCount Pro)." else null
                )
            }
            loadQuestionBank(_uiState.value.effectiveDbTier)
        }
    }

    private suspend fun loadQuestionBank(tier: String) {
        val dao = activeDaoForTier(tier)
        val entities = withContext(Dispatchers.IO) { dao.getAllQuestions() }
        val topicEntities = withContext(Dispatchers.IO) { dao.getAllTopics() }
        val topics = topicEntities.map { it.toSummary(tier) }
        val subjects = topics
            .groupBy { it.subjectId.ifBlank { "SUB_${it.topicId.removePrefix("TOP_")}" } }
            .map { (subjectId, topicList) ->
                SubjectSummary(
                    subjectId = subjectId,
                    name = topicList.firstOrNull()?.subjectName?.ifBlank { subjectId } ?: subjectId,
                    topics = topicList.sortedBy { it.name },
                    dbTier = tier
                )
            }
            .sortedBy { it.name }
        val imageIds = entities.mapNotNull { it.imageId.takeIf(String::isNotBlank) }.distinct()
        val bitmaps = mutableMapOf<String, Bitmap>()
        withContext(Dispatchers.IO) {
            imageIds.forEach { imgId ->
                dao.getImageById(imgId)?.blobBase64?.takeIf(String::isNotBlank)?.let { b64 ->
                    try {
                        val clean = b64.substringAfter("base64,", b64)
                        val bytes = Base64.decode(clean, Base64.DEFAULT)
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                        var sampleSize = 1
                        val maxDim = 512
                        while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                            sampleSize *= 2
                        }
                        val opts = BitmapFactory.Options().apply {
                            inSampleSize = sampleSize
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.let { bmp ->
                            bitmaps[imgId] = bmp
                        }
                    } catch (_: Exception) {
                    } catch (_: OutOfMemoryError) {
                    }
                }
            }
        }
        val savedSubject = prefs.prefsFlow.first().selectedSubjectId
        val resolvedSavedSubject = if (savedSubject != "ALL" && subjects.none { it.subjectId == savedSubject }) {
            prefs.setSelectedSubject("ALL")
            "ALL"
        } else {
            savedSubject
        }
        _uiState.update { state ->
            val selectedSubject = resolvedSavedSubject
            val selectedTopic = state.selectedPracticeTopicId.takeIf { tid ->
                tid == "ALL" || topics.any { t ->
                    t.topicId == tid && (selectedSubject == "ALL" || t.subjectId == selectedSubject)
                }
            } ?: "ALL"
            state.copy(
                activeQuestions = entities,
                subjects = subjects,
                topics = topics,
                selectedPracticeSubjectId = selectedSubject,
                selectedPracticeTopicId = selectedTopic,
                imageBitmaps = bitmaps
            )
        }
    }

    private suspend fun loadTranslationCache(languageCode: String) {
        val cached = withContext(Dispatchers.IO) { userDao.getTranslationsForLanguage(languageCode) }
        val map = cached.associate {
            "${it.questionId}_${it.targetLanguage}" to TranslatedContent(
                languageCode = it.targetLanguage,
                question = it.question,
                optionA = it.optionA,
                optionB = it.optionB,
                optionC = it.optionC,
                optionD = it.optionD,
                explanation = it.explanation
            )
        }
        _uiState.update { it.copy(translations = it.translations + map) }
    }

    fun onGoogleAuthSuccess() {
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authMessage = null) }
            val profileResult = firestoreRepo.fetchUserProfile()
            val remoteProfile = profileResult.getOrNull()
            val localUser = withContext(Dispatchers.IO) { userDao.getUser() }
            if (remoteProfile != null && remoteProfile.mobile.isNotBlank() && remoteProfile.mpinHash.isNotBlank()) {
                val synced = LocalUserEntity(
                    firebaseUid = remoteProfile.userId,
                    name = remoteProfile.name,
                    dob = remoteProfile.dob,
                    mobile = remoteProfile.mobile,
                    mobileHash = remoteProfile.mobileHash,
                    email = remoteProfile.email,
                    mpinHash = remoteProfile.mpinHash,
                    subscriptionTier = remoteProfile.subscriptionTier,
                    lastLoginDate = CryptoUtils.todayIsoDate(),
                    deviceIdHash = remoteProfile.deviceIdHash,
                    trialStartMillis = remoteProfile.trialStartMillis,
                    hasPaidPro = remoteProfile.hasPaidPro,
                    lastPaymentId = remoteProfile.lastPaymentId
                )
                withContext(Dispatchers.IO) { userDao.saveUser(synced) }
                prefs.setLanguage(remoteProfile.preferredLanguage)
                prefs.setThemeMode(remoteProfile.themeMode)
                prefs.setAudioEnabled(remoteProfile.audioEnabled)
                loadTranslationCache(remoteProfile.preferredLanguage)
                syncAccessAndRemoteConfig(synced)
                _uiState.update {
                    it.copy(
                        authBusy = false,
                        screen = AppScreen.MAIN_TABS,
                        activeTab = MainTab.HOME
                    )
                }
            } else if (localUser != null && localUser.mobile.isNotBlank() && localUser.mpinHash.isNotBlank()) {
                val today = CryptoUtils.todayIsoDate()
                syncAccessAndRemoteConfig(localUser)
                _uiState.update {
                    it.copy(
                        authBusy = false,
                        screen = if (localUser.lastLoginDate == today) AppScreen.MAIN_TABS else AppScreen.MPIN_LOGIN
                    )
                }
            } else {
                _uiState.update { it.copy(authBusy = false, screen = AppScreen.REGISTER) }
            }
        }
    }

    fun submitRegistration(
        name: String,
        dob: String,
        mobile: String,
        email: String,
        mpin: String,
        confirmMpin: String
    ) {
        val cleanMobile = CryptoUtils.normalizeMobile(mobile)
        when {
            name.trim().length < 2 -> {
                _uiState.update { it.copy(authMessage = "Please enter your full name.") }
                return
            }
            dob.isBlank() -> {
                _uiState.update { it.copy(authMessage = "Please select your date of birth.") }
                return
            }
            cleanMobile.length != 10 -> {
                _uiState.update { it.copy(authMessage = "Enter a valid 10-digit mobile number.") }
                return
            }
            !email.contains("@") || !email.contains(".") -> {
                _uiState.update { it.copy(authMessage = "Enter a valid email address.") }
                return
            }
            mpin.length != 4 || !mpin.all(Char::isDigit) -> {
                _uiState.update { it.copy(authMessage = "MPIN must be exactly 4 digits.") }
                return
            }
            mpin != confirmMpin -> {
                _uiState.update { it.copy(authMessage = "MPIN and Confirm MPIN do not match.") }
                return
            }
        }

        val mobileHash = CryptoUtils.hashMobile(cleanMobile)
        val mpinHash = CryptoUtils.hashMpin(mpin)

        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authMessage = null) }

            // Check Firebase first for duplicate mobile registration
            if (Firebase.auth.currentUser != null) {
                val dupCheck = firestoreRepo.checkMobileRegistered(mobileHash)
                val alreadyRegistered = dupCheck.getOrNull() == true
                if (alreadyRegistered) {
                    val otp = CryptoUtils.generateSixDigitOtp()
                    _uiState.update {
                        it.copy(
                            authBusy = false,
                            screen = AppScreen.OTP_VERIFY,
                            pendingOtpTarget = cleanMobile,
                            pendingOtpCode = otp,
                            otpAutoDetected = false,
                            authMessage = null
                        )
                    }
                    simulateSmsAutoDetect()
                    return@launch
                }
            }

            val currentPrefs = prefs.prefsFlow.first()
            val uid = Firebase.auth.currentUser?.uid.orEmpty()
            val now = System.currentTimeMillis()
            val fallbackUuid = prefs.ensureDeviceFallbackId(UUID.randomUUID().toString())
            val deviceHash = DeviceIdHelper.getHashedDeviceId(appContext, fallbackUuid)
            val trialStart = currentPrefs.trialStartMillis.takeIf { it > 0L } ?: now
            val (initialStatus, initialTier, initialRemaining) = resolveAccessState(
                hasPaidPro = false,
                proEnabled = currentPrefs.proEnabled,
                trialStartMillis = trialStart,
                defaultTrialDays = currentPrefs.defaultTrialDays
            )

            val entity = LocalUserEntity(
                firebaseUid = uid,
                name = name.trim(),
                dob = dob.trim(),
                mobile = cleanMobile,
                mobileHash = mobileHash,
                email = email.trim(),
                mpinHash = mpinHash,
                subscriptionTier = initialTier,
                lastLoginDate = CryptoUtils.todayIsoDate(),
                deviceIdHash = deviceHash,
                trialStartMillis = trialStart,
                trialDays = currentPrefs.defaultTrialDays,
                hasPaidPro = false
            )

            withContext(Dispatchers.IO) { userDao.saveUser(entity) }

            if (uid.isNotBlank()) {
                val fsRes = firestoreRepo.registerUserWithMobileIndex(
                    name = entity.name,
                    dob = entity.dob,
                    mobile = entity.mobile,
                    mobileHash = entity.mobileHash,
                    email = entity.email,
                    mpinHash = entity.mpinHash,
                    preferredLanguage = currentPrefs.languageCode,
                    themeMode = currentPrefs.themeMode,
                    audioEnabled = currentPrefs.audioEnabled,
                    subscriptionTier = entity.subscriptionTier,
                    deviceIdHash = deviceHash,
                    trialStartMillis = trialStart,
                    hasPaidPro = false
                )
                if (fsRes.isFailure) {
                    Log.w(TAG, "Cloud save failed: ${fsRes.exceptionOrNull()?.message}")
                }
                firestoreRepo.getOrRegisterDeviceTrial(deviceHash, trialStart)
            }

            syncAccessAndRemoteConfig(entity)
            _uiState.update {
                it.copy(
                    authBusy = false,
                    screen = AppScreen.MAIN_TABS,
                    activeTab = MainTab.HOME,
                    snackbarMessage = if (initialStatus == AccessStatus.TRIAL_FULL_ACCESS) {
                        "Welcome! $initialRemaining-day full-access trial activated."
                    } else {
                        "Registration complete! Question DB ready."
                    }
                )
            }
        }
    }

    fun openOtpFlow(target: String) {
        val otp = CryptoUtils.generateSixDigitOtp()
        _uiState.update {
            it.copy(
                screen = AppScreen.OTP_VERIFY,
                pendingOtpTarget = target.trim(),
                pendingOtpCode = otp,
                otpAutoDetected = false,
                authMessage = null
            )
        }
        simulateSmsAutoDetect()
    }

    private fun simulateSmsAutoDetect() {
        viewModelScope.launch {
            delay(1800L)
            if (_uiState.value.screen == AppScreen.OTP_VERIFY && _uiState.value.pendingOtpCode != null) {
                _uiState.update { it.copy(otpAutoDetected = true) }
            }
        }
    }

    fun resendOtp() {
        val otp = CryptoUtils.generateSixDigitOtp()
        _uiState.update {
            it.copy(
                pendingOtpCode = otp,
                otpAutoDetected = false,
                authMessage = null
            )
        }
        simulateSmsAutoDetect()
    }

    fun verifyOtpAndEnter(enteredCode: String) {
        val expected = _uiState.value.pendingOtpCode
        if (expected == null || enteredCode.trim() != expected) {
            _uiState.update { it.copy(authMessage = "Invalid OTP. Please check the 6-digit code.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authMessage = null) }
            val existingLocal = withContext(Dispatchers.IO) { userDao.getUser() }
            val today = CryptoUtils.todayIsoDate()
            val remote = if (Firebase.auth.currentUser != null) {
                firestoreRepo.fetchUserProfile().getOrNull()
            } else null

            val resolvedUser = when {
                remote != null && remote.mobile.isNotBlank() -> LocalUserEntity(
                    firebaseUid = remote.userId,
                    name = remote.name,
                    dob = remote.dob,
                    mobile = remote.mobile,
                    mobileHash = remote.mobileHash,
                    email = remote.email,
                    mpinHash = remote.mpinHash,
                    subscriptionTier = remote.subscriptionTier,
                    lastLoginDate = today,
                    deviceIdHash = remote.deviceIdHash,
                    trialStartMillis = remote.trialStartMillis,
                    hasPaidPro = remote.hasPaidPro,
                    lastPaymentId = remote.lastPaymentId
                )
                existingLocal != null -> existingLocal.copy(lastLoginDate = today)
                else -> LocalUserEntity(
                    firebaseUid = Firebase.auth.currentUser?.uid.orEmpty(),
                    name = "Learner",
                    dob = "2000-01-01",
                    mobile = CryptoUtils.normalizeMobile(_uiState.value.pendingOtpTarget).ifBlank { "9999999999" },
                    mobileHash = CryptoUtils.hashMobile(_uiState.value.pendingOtpTarget.ifBlank { "9999999999" }),
                    email = if (_uiState.value.pendingOtpTarget.contains("@")) _uiState.value.pendingOtpTarget else Firebase.auth.currentUser?.email.orEmpty(),
                    mpinHash = CryptoUtils.hashMpin("1234"),
                    subscriptionTier = SubscriptionTier.FREE.value,
                    lastLoginDate = today
                )
            }
            withContext(Dispatchers.IO) { userDao.saveUser(resolvedUser) }
            syncAccessAndRemoteConfig(resolvedUser)
            _uiState.update {
                it.copy(
                    authBusy = false,
                    pendingOtpCode = null,
                    otpAutoDetected = false,
                    screen = AppScreen.MAIN_TABS,
                    activeTab = MainTab.HOME,
                    snackbarMessage = "OTP verified! Welcome back."
                )
            }
        }
    }

    fun verifyDailyMpin(enteredMpin: String) {
        val user = _uiState.value.localUser ?: return
        if (enteredMpin.length != 4) return
        if (CryptoUtils.hashMpin(enteredMpin) == user.mpinHash) {
            val today = CryptoUtils.todayIsoDate()
            viewModelScope.launch {
                withContext(Dispatchers.IO) { userDao.updateLastLoginDate(today) }
                _uiState.update {
                    it.copy(
                        localUser = user.copy(lastLoginDate = today),
                        mpinError = null,
                        screen = AppScreen.MAIN_TABS,
                        activeTab = MainTab.HOME
                    )
                }
            }
        } else {
            _uiState.update { it.copy(mpinError = "Incorrect MPIN") }
        }
    }

    fun clearMpinError() {
        _uiState.update { it.copy(mpinError = null) }
    }

    fun clearAuthMessage() {
        _uiState.update { it.copy(authMessage = null) }
    }

    fun navigateTo(screen: AppScreen) {
        ttsManager.stop()
        _uiState.update { it.copy(screen = screen) }
    }

    fun selectTab(tab: MainTab) {
        ttsManager.stop()
        _uiState.update { it.copy(screen = AppScreen.MAIN_TABS, activeTab = tab) }
    }

    fun navigateBack() {
        ttsManager.stop()
        when (_uiState.value.screen) {
            AppScreen.ACTIVE_TEST -> {
                timerJob?.cancel()
                _uiState.update { it.copy(activeTest = null, screen = AppScreen.MAIN_TABS) }
            }
            AppScreen.TEST_RESULT,
            AppScreen.STARRED,
            AppScreen.SUBSCRIPTION,
            AppScreen.CONTRIBUTE,
            AppScreen.SETTINGS -> _uiState.update { it.copy(screen = AppScreen.MAIN_TABS) }
            AppScreen.OTP_VERIFY -> {
                val target = if (_uiState.value.localUser != null) AppScreen.MPIN_LOGIN else AppScreen.REGISTER
                _uiState.update { it.copy(screen = target, pendingOtpCode = null, authMessage = null) }
            }
            else -> _uiState.update { it.copy(screen = AppScreen.MAIN_TABS) }
        }
    }

    // Preferences
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            ttsManager.stop()
            prefs.setLanguage(language.code)
            loadTranslationCache(language.code)
            if (Firebase.auth.currentUser != null && _uiState.value.localUser != null) {
                firestoreRepo.updatePreferences(preferredLanguage = language.code)
            }
            // Trigger dynamic translation for current visible test question
            _uiState.value.activeTest?.let { test ->
                test.questions.getOrNull(test.currentIndex)?.let { q ->
                    requestTranslation(q, language)
                }
            }
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            prefs.setThemeMode(mode)
            if (Firebase.auth.currentUser != null && _uiState.value.localUser != null) {
                firestoreRepo.updatePreferences(themeMode = mode)
            }
        }
    }

    fun setColorTheme(code: String) {
        viewModelScope.launch { prefs.setColorTheme(code) }
    }

    fun setAudioEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (!enabled) ttsManager.stop()
            prefs.setAudioEnabled(enabled)
            if (Firebase.auth.currentUser != null && _uiState.value.localUser != null) {
                firestoreRepo.updatePreferences(audioEnabled = enabled)
            }
        }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { prefs.setSpeechRate(rate) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { prefs.setFontScale(scale.coerceIn(0.85f, 1.45f)) }
    }

    fun setSelectedSubject(subjectId: String) {
        viewModelScope.launch {
            val normalized = subjectId.ifBlank { "ALL" }
            prefs.setSelectedSubject(normalized)
            _uiState.update { state ->
                val validTopic = if (
                    state.selectedPracticeTopicId == "ALL" ||
                    normalized == "ALL" ||
                    state.topics.any { it.topicId == state.selectedPracticeTopicId && it.subjectId == normalized }
                ) {
                    state.selectedPracticeTopicId
                } else {
                    "ALL"
                }
                state.copy(
                    selectedPracticeSubjectId = normalized,
                    selectedPracticeTopicId = validTopic
                )
            }
        }
    }

    // Dynamic Translation via Firebase AI Logic (Gemini Hydrogen + Flash-Lite fallback)
    fun requestTranslation(
        question: QuestionEntity,
        targetLanguage: AppLanguage = AppLanguage.fromCode(userPrefs.value.languageCode),
        forceRefresh: Boolean = false
    ) {
        if (question.languageType.equals(targetLanguage.code, ignoreCase = true)) return
        val key = "${question.id}_${targetLanguage.code}"
        if (!forceRefresh && _uiState.value.translations.containsKey(key)) return
        if (_uiState.value.translatingIds.contains(key)) return

        viewModelScope.launch {
            _uiState.update { it.copy(translatingIds = it.translatingIds + key, translationError = null) }
            val result = translator.translateQuestion(question, targetLanguage, forceRefresh)
            result.onSuccess { content ->
                _uiState.update {
                    it.copy(
                        translations = it.translations + (key to content),
                        translatingIds = it.translatingIds - key
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        translatingIds = it.translatingIds - key,
                        translationError = err.localizedMessage ?: "Translation failed."
                    )
                }
            }
        }
    }

    fun buildDisplayQuestion(entity: QuestionEntity, dbTier: String): QuestionDisplay {
        val targetLang = userPrefs.value.languageCode
        val cacheKey = "${entity.id}_$targetLang"
        val translated = _uiState.value.translations[cacheKey]
        return if (translated != null && !entity.languageType.equals(targetLang, ignoreCase = true)) {
            QuestionDisplay(
                id = entity.id,
                question = translated.question,
                optionA = translated.optionA,
                optionB = translated.optionB,
                optionC = translated.optionC,
                optionD = translated.optionD,
                correctAnswer = entity.correctAnswer,
                explanation = translated.explanation,
                difficulty = entity.difficulty,
                sourceLanguage = entity.languageType,
                displayLanguage = targetLang,
                topic = entity.topic,
                topicId = entity.topicId,
                imageId = entity.imageId,
                dbTier = dbTier,
                isTranslated = true,
                subject = entity.subject,
                subjectId = entity.subjectId
            )
        } else {
            QuestionDisplay(
                id = entity.id,
                question = entity.question,
                optionA = entity.optionA,
                optionB = entity.optionB,
                optionC = entity.optionC,
                optionD = entity.optionD,
                correctAnswer = entity.correctAnswer,
                explanation = entity.explanation,
                difficulty = entity.difficulty,
                sourceLanguage = entity.languageType,
                displayLanguage = entity.languageType,
                topic = entity.topic,
                topicId = entity.topicId,
                imageId = entity.imageId,
                dbTier = dbTier,
                isTranslated = false,
                subject = entity.subject,
                subjectId = entity.subjectId
            )
        }
    }

    fun toggleReadAloud(display: QuestionDisplay) {
        if (!userPrefs.value.audioEnabled) {
            _uiState.update { it.copy(snackbarMessage = "Enable Audio Read-Aloud in Settings first.") }
            return
        }
        val lang = AppLanguage.fromCode(display.displayLanguage)
        val speech = "${display.question}. A: ${display.optionA}. B: ${display.optionB}. C: ${display.optionC}. D: ${display.optionD}."
        ttsManager.speak(display.id, speech, lang, userPrefs.value.speechRate)
    }

    // Chapterwise Practice
    fun selectPracticeSubject(subjectId: String) {
        val normalized = subjectId.ifBlank { "ALL" }
        _uiState.update { state ->
            val validTopic = if (
                state.selectedPracticeTopicId == "ALL" ||
                normalized == "ALL" ||
                state.topics.any { it.topicId == state.selectedPracticeTopicId && it.subjectId == normalized }
            ) {
                state.selectedPracticeTopicId
            } else {
                "ALL"
            }
            state.copy(
                selectedPracticeSubjectId = normalized,
                selectedPracticeTopicId = validTopic
            )
        }
    }

    fun selectPracticeTopic(topicId: String) {
        _uiState.update { it.copy(selectedPracticeTopicId = topicId.ifBlank { "ALL" }) }
    }

    fun selectPracticeDifficulty(level: DifficultyLevel) {
        _uiState.update { it.copy(selectedPracticeDifficulty = level) }
    }

    fun selectPracticeOption(questionId: String, option: String) {
        _uiState.update {
            it.copy(
                practiceSelectedOptions = it.practiceSelectedOptions + (questionId to option),
                practiceRevealedIds = it.practiceRevealedIds + questionId
            )
        }
    }

    fun togglePracticeExplanation(questionId: String) {
        _uiState.update {
            val next = if (questionId in it.practiceRevealedIds) {
                it.practiceRevealedIds - questionId
            } else {
                it.practiceRevealedIds + questionId
            }
            it.copy(practiceRevealedIds = next)
        }
    }

    fun togglePracticeMark(questionId: String) {
        _uiState.update {
            val next = if (questionId in it.practiceMarkedIds) {
                it.practiceMarkedIds - questionId
            } else {
                it.practiceMarkedIds + questionId
            }
            it.copy(practiceMarkedIds = next)
        }
    }

    fun clearPracticeAnswer(questionId: String) {
        _uiState.update {
            it.copy(
                practiceSelectedOptions = it.practiceSelectedOptions - questionId,
                practiceRevealedIds = it.practiceRevealedIds - questionId
            )
        }
    }

    // Starred Questions
    fun toggleStar(question: QuestionEntity) {
        val currentTier = _uiState.value.effectiveDbTier
        val alreadyStarred = starredRecords.value.any { it.questionId == question.id }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (alreadyStarred) {
                    userDao.unstarQuestion(question.id)
                } else {
                    userDao.starQuestion(
                        StarredQuestionEntity(
                            questionId = question.id,
                            dbTier = currentTier,
                            topicId = question.topicId
                        )
                    )
                }
            }
            if (Firebase.auth.currentUser != null) {
                firestoreRepo.setStarredQuestion(question.id, currentTier, question.topicId, !alreadyStarred)
            }
        }
    }

    suspend fun getQuestionAcrossDbs(questionId: String, preferredTier: String): QuestionEntity? =
        withContext(Dispatchers.IO) {
            activeDaoForTier(preferredTier).getQuestionById(questionId)
                ?: freeDb.questionDao().getQuestionById(questionId)
                ?: proDb.questionDao().getQuestionById(questionId)
        }

    // Test Engine
    fun startTest(
        title: String,
        subjectId: String = "ALL",
        topicId: String = "ALL",
        difficulty: DifficultyLevel = DifficultyLevel.ALL
    ) {
        viewModelScope.launch {
            val tier = _uiState.value.effectiveDbTier
            val dao = activeDaoForTier(tier)
            val list = withContext(Dispatchers.IO) {
                when {
                    topicId != "ALL" && difficulty != DifficultyLevel.ALL ->
                        dao.getQuestionsByTopicAndDifficulty(topicId, difficulty.value)
                    topicId != "ALL" ->
                        dao.getQuestionsByTopic(topicId)
                    subjectId != "ALL" && difficulty != DifficultyLevel.ALL ->
                        dao.getQuestionsBySubjectAndDifficulty(subjectId, difficulty.value)
                    subjectId != "ALL" ->
                        dao.getQuestionsBySubject(subjectId)
                    difficulty != DifficultyLevel.ALL ->
                        dao.getQuestionsByDifficulty(difficulty.value)
                    else ->
                        dao.getAllQuestions()
                }
            }
            if (list.isEmpty()) {
                _uiState.update { it.copy(snackbarMessage = "No questions match this filter.") }
                return@launch
            }
            val duration = (list.size * 60).coerceAtLeast(180)
            val recordedScopeId = if (topicId != "ALL") topicId else subjectId
            _uiState.update {
                it.copy(
                    screen = AppScreen.ACTIVE_TEST,
                    activeTest = ActiveTestState(
                        title = title,
                        topicId = recordedScopeId,
                        difficulty = difficulty,
                        dbTier = tier,
                        questions = list,
                        currentIndex = 0,
                        progress = emptyMap(),
                        remainingSeconds = duration,
                        totalDurationSeconds = duration
                    )
                )
            }
            startTimer()
            list.firstOrNull()?.let { q ->
                val targetLang = AppLanguage.fromCode(userPrefs.value.languageCode)
                if (!q.languageType.equals(targetLang.code, ignoreCase = true)) {
                    requestTranslation(q, targetLang)
                }
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _uiState.value.activeTest ?: break
                if (current.remainingSeconds <= 1) {
                    submitActiveTest()
                    break
                }
                _uiState.update {
                    it.copy(activeTest = current.copy(remainingSeconds = current.remainingSeconds - 1))
                }
            }
        }
    }

    fun answerCurrentQuestion(option: String) {
        val test = _uiState.value.activeTest ?: return
        val q = test.questions.getOrNull(test.currentIndex) ?: return
        val existing = test.progress[q.id] ?: QuestionAnswerProgress()
        val updated = test.progress + (q.id to existing.copy(selectedOption = option))
        _uiState.update { it.copy(activeTest = test.copy(progress = updated)) }
    }

    fun clearCurrentAnswer() {
        val test = _uiState.value.activeTest ?: return
        val q = test.questions.getOrNull(test.currentIndex) ?: return
        val existing = test.progress[q.id] ?: QuestionAnswerProgress()
        val updated = test.progress + (q.id to existing.copy(selectedOption = null))
        _uiState.update { it.copy(activeTest = test.copy(progress = updated)) }
    }

    fun toggleMarkCurrentForReview() {
        val test = _uiState.value.activeTest ?: return
        val q = test.questions.getOrNull(test.currentIndex) ?: return
        val existing = test.progress[q.id] ?: QuestionAnswerProgress()
        val updated = test.progress + (q.id to existing.copy(isMarkedForReview = !existing.isMarkedForReview))
        _uiState.update { it.copy(activeTest = test.copy(progress = updated)) }
    }

    fun goToTestQuestion(index: Int) {
        val test = _uiState.value.activeTest ?: return
        val clamped = index.coerceIn(0, (test.questions.size - 1).coerceAtLeast(0))
        ttsManager.stop()
        _uiState.update { it.copy(activeTest = test.copy(currentIndex = clamped, isPaletteOpen = false)) }
        test.questions.getOrNull(clamped)?.let { q ->
            val targetLang = AppLanguage.fromCode(userPrefs.value.languageCode)
            if (!q.languageType.equals(targetLang.code, ignoreCase = true)) {
                requestTranslation(q, targetLang)
            }
        }
    }

    fun setPaletteOpen(open: Boolean) {
        val test = _uiState.value.activeTest ?: return
        _uiState.update { it.copy(activeTest = test.copy(isPaletteOpen = open)) }
    }

    fun submitActiveTest() {
        val test = _uiState.value.activeTest ?: return
        timerJob?.cancel()
        ttsManager.stop()

        val attemptId = "att_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        var attempted = 0
        var correct = 0
        var wrong = 0
        var marked = 0
        val answerEntities = test.questions.map { q ->
            val p = test.progress[q.id]
            val selected = p?.selectedOption
            val isMarked = p?.isMarkedForReview == true
            val isCorrect = selected != null && selected.equals(q.correctAnswer, ignoreCase = true)
            if (selected != null) attempted++
            if (isCorrect) correct++ else if (selected != null) wrong++
            if (isMarked) marked++
            AttemptAnswerEntity(
                attemptId = attemptId,
                questionId = q.id,
                topicId = q.topicId,
                selectedOption = selected,
                correctOption = q.correctAnswer,
                isCorrect = isCorrect,
                isMarked = isMarked
            )
        }
        val elapsed = (test.totalDurationSeconds - test.remainingSeconds).coerceAtLeast(1)
        val attempt = TestAttemptEntity(
            attemptId = attemptId,
            title = test.title,
            topicId = test.topicId,
            difficulty = test.difficulty.value,
            dbTier = test.dbTier,
            totalQuestions = test.questions.size,
            attemptedCount = attempted,
            correctCount = correct,
            wrongCount = wrong,
            markedCount = marked,
            durationSeconds = elapsed,
            timestampMillis = System.currentTimeMillis()
        )

        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                userDao.insertAttempt(attempt)
                userDao.insertAttemptAnswers(answerEntities)
            }
            if (Firebase.auth.currentUser != null) {
                firestoreRepo.saveAttempt(
                    attemptId = attempt.attemptId,
                    title = attempt.title,
                    topicId = attempt.topicId,
                    difficulty = attempt.difficulty,
                    dbTier = attempt.dbTier,
                    totalQuestions = attempt.totalQuestions,
                    attemptedCount = attempt.attemptedCount,
                    correctCount = attempt.correctCount,
                    wrongCount = attempt.wrongCount,
                    markedCount = attempt.markedCount,
                    durationSeconds = attempt.durationSeconds
                )
            }
            _uiState.update {
                it.copy(
                    activeTest = null,
                    lastResult = LastTestResult(attempt, test.questions, test.progress),
                    screen = AppScreen.TEST_RESULT
                )
            }
        }
    }

    fun openAttemptReport(attempt: TestAttemptEntity) {
        viewModelScope.launch {
            val savedAnswers = withContext(Dispatchers.IO) {
                userDao.getAnswersForAttempt(attempt.attemptId)
            }
            if (savedAnswers.isEmpty()) {
                _uiState.update { it.copy(snackbarMessage = "Detailed answers are not available for this attempt.") }
                return@launch
            }
            val loadedQuestions = mutableListOf<QuestionEntity>()
            val progressMap = mutableMapOf<String, QuestionAnswerProgress>()
            withContext(Dispatchers.IO) {
                savedAnswers.forEach { ans ->
                    val q = activeDaoForTier(attempt.dbTier).getQuestionById(ans.questionId)
                        ?: freeDb.questionDao().getQuestionById(ans.questionId)
                        ?: proDb.questionDao().getQuestionById(ans.questionId)
                    if (q != null) {
                        loadedQuestions += q
                        progressMap[q.id] = QuestionAnswerProgress(
                            selectedOption = ans.selectedOption,
                            isMarkedForReview = ans.isMarked
                        )
                    }
                }
            }
            if (loadedQuestions.isEmpty()) {
                _uiState.update { it.copy(snackbarMessage = "Questions for this attempt could not be loaded.") }
                return@launch
            }
            _uiState.update {
                it.copy(
                    lastResult = LastTestResult(attempt, loadedQuestions, progressMap),
                    screen = AppScreen.TEST_RESULT
                )
            }
        }
    }

    // Remarks
    fun saveRemark(existingId: String?, title: String, note: String, topicId: String) {
        if (title.isBlank() || note.isBlank()) return
        val now = System.currentTimeMillis()
        val isNew = existingId == null
        val id = existingId ?: "rem_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val existingCreated = remarks.value.firstOrNull { it.remarkId == id }?.createdAtMillis ?: now
        val entity = RemarkEntity(
            remarkId = id,
            title = title.trim().take(120),
            note = note.trim().take(1000),
            topicId = topicId,
            createdAtMillis = existingCreated,
            updatedAtMillis = now
        )
        viewModelScope.launch {
            withContext(Dispatchers.IO) { userDao.upsertRemark(entity) }
            if (Firebase.auth.currentUser != null) {
                firestoreRepo.upsertRemark(id, entity.title, entity.note, entity.topicId, isNew)
            }
            _uiState.update { it.copy(snackbarMessage = "Remark saved.") }
        }
    }

    fun deleteRemark(remarkId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { userDao.deleteRemark(remarkId) }
            if (Firebase.auth.currentUser != null) {
                firestoreRepo.deleteRemark(remarkId)
            }
        }
    }

    // Pro Payment Checkout (Demo) — stores payment in BOTH Room & Firestore and unlocks Pro DB
    fun processProPayment(planType: String, paymentMethod: String, amountInr: Int, successMessage: String) {
        if (_uiState.value.paymentBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(paymentBusy = true) }
            delay(900L) // Brief simulated processing feedback
            val paymentId = "pay_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val uid = Firebase.auth.currentUser?.uid.orEmpty().ifBlank { _uiState.value.localUser?.firebaseUid.orEmpty() }
            val deviceHash = _uiState.value.deviceIdHash
            val now = System.currentTimeMillis()

            val record = PaymentEntity(
                paymentId = paymentId,
                userId = uid.ifBlank { "local_user" },
                planType = planType,
                paymentMethod = paymentMethod,
                amountInr = amountInr,
                status = "success",
                deviceIdHash = deviceHash,
                timestampMillis = now
            )

            withContext(Dispatchers.IO) {
                userDao.insertPayment(record)
                userDao.updateProPaymentStatus(paymentId, now)
            }

            if (Firebase.auth.currentUser != null) {
                val fsRes = firestoreRepo.recordPayment(
                    paymentId = paymentId,
                    planType = planType,
                    paymentMethod = paymentMethod,
                    amountInr = amountInr,
                    deviceIdHash = deviceHash
                )
                if (fsRes.isFailure) {
                    Log.w(TAG, "Payment cloud sync failed: ${fsRes.exceptionOrNull()?.message}")
                }
            }

            val updatedUser = _uiState.value.localUser?.copy(
                subscriptionTier = SubscriptionTier.PRO.value,
                hasPaidPro = true,
                lastPaymentId = paymentId,
                updatedAtMillis = now
            )
            loadQuestionBank(SubscriptionTier.PRO.value)
            _uiState.update {
                it.copy(
                    paymentBusy = false,
                    localUser = updatedUser,
                    hasPaidPro = true,
                    accessStatus = AccessStatus.PAID_PRO,
                    effectiveDbTier = SubscriptionTier.PRO.value,
                    trialDaysRemaining = 0,
                    snackbarMessage = successMessage,
                    screen = if (it.screen == AppScreen.SUBSCRIPTION) AppScreen.MAIN_TABS else it.screen
                )
            }
        }
    }

    // Contributions (question suggestions, feedback, voluntary demo donations)
    fun submitContribution(
        category: String,
        subject: String,
        message: String,
        amountInr: Int,
        paymentMethod: String,
        successMessage: String
    ) {
        if (subject.isBlank() || message.isBlank() || _uiState.value.contributionBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(contributionBusy = true) }
            val contribId = "cnt_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val uid = Firebase.auth.currentUser?.uid.orEmpty().ifBlank { _uiState.value.localUser?.firebaseUid.orEmpty() }
            val now = System.currentTimeMillis()
            val entity = ContributionEntity(
                contributionId = contribId,
                userId = uid.ifBlank { "local_user" },
                category = category,
                subject = subject.trim().take(120),
                message = message.trim().take(1500),
                amountInr = amountInr.coerceAtLeast(0),
                paymentMethod = paymentMethod.take(40),
                createdAtMillis = now
            )
            withContext(Dispatchers.IO) { userDao.insertContribution(entity) }
            if (Firebase.auth.currentUser != null) {
                firestoreRepo.saveContribution(
                    contributionId = contribId,
                    category = entity.category,
                    subject = entity.subject,
                    message = entity.message,
                    amountInr = entity.amountInr,
                    paymentMethod = entity.paymentMethod
                )
            }
            _uiState.update {
                it.copy(
                    contributionBusy = false,
                    snackbarMessage = successMessage
                )
            }
        }
    }

    // Subscription Tier Upgrade (switches separate Room question database!)
    fun setSubscriptionTier(tier: SubscriptionTier) {
        viewModelScope.launch {
            val current = _uiState.value.localUser ?: return@launch
            withContext(Dispatchers.IO) { userDao.updateSubscriptionTier(tier.value) }
            val updated = current.copy(subscriptionTier = tier.value)
            loadQuestionBank(tier.value)
            if (Firebase.auth.currentUser != null) {
                firestoreRepo.updatePreferences(subscriptionTier = tier.value)
            }
            val msg = if (tier == SubscriptionTier.PRO) {
                "Pro unlocked! Switched to Pro Question DB (${_uiState.value.proQuestionCount} questions)."
            } else {
                "Switched to Free Question DB (${_uiState.value.freeQuestionCount} questions)."
            }
            _uiState.update {
                it.copy(
                    localUser = updated,
                    effectiveDbTier = tier.value,
                    snackbarMessage = msg,
                    screen = if (it.screen == AppScreen.SUBSCRIPTION) AppScreen.MAIN_TABS else it.screen
                )
            }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun onSignedOut() {
        timerJob?.cancel()
        ttsManager.stop()
        _uiState.update {
            it.copy(
                activeTest = null,
                screen = AppScreen.AUTH_WELCOME,
                activeTab = MainTab.HOME
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        ttsManager.release()
    }
}

private fun TopicEntity.toSummary(dbTier: String): TopicSummary = TopicSummary(
    topicId = topicId,
    name = name,
    easyIds = easyIdsCsv.split(",").filter { it.isNotBlank() },
    moderateIds = moderateIdsCsv.split(",").filter { it.isNotBlank() },
    difficultIds = difficultIdsCsv.split(",").filter { it.isNotBlank() },
    dbTier = dbTier,
    subjectId = subjectId,
    subjectName = subject
)
