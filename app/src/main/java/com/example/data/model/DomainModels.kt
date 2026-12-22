package com.example.data.model

enum class AppLanguage(val code: String, val nativeLabel: String, val fullName: String, val localeTag: String) {
    EN("en", "EN", "English", "en-IN"),
    TA("ta", "தமிழ்", "Tamil", "ta-IN"),
    HI("hi", "हिन्दी", "Hindi", "hi-IN");

    companion object {
        fun fromCode(code: String): AppLanguage = entries.firstOrNull { it.code == code } ?: EN
    }
}

enum class ThemeMode(val value: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromValue(value: String): ThemeMode = entries.firstOrNull { it.value == value } ?: SYSTEM
    }
}

enum class SubscriptionTier(val value: String) {
    FREE("free"),
    PRO("pro");

    companion object {
        fun fromValue(value: String): SubscriptionTier = entries.firstOrNull { it.value == value } ?: FREE
    }
}

enum class DifficultyLevel(val value: String, val label: String) {
    ALL("all", "All"),
    EASY("easy", "Easy"),
    MODERATE("moderate", "Moderate"),
    DIFFICULT("difficult", "Difficult");

    companion object {
        fun fromValue(value: String): DifficultyLevel = entries.firstOrNull { it.value == value.lowercase() } ?: EASY
    }
}

data class TranslatedContent(
    val languageCode: String,
    val question: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val explanation: String
)

data class QuestionDisplay(
    val id: String,
    val question: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctAnswer: String,
    val explanation: String,
    val difficulty: String,
    val sourceLanguage: String,
    val displayLanguage: String,
    val topic: String,
    val topicId: String,
    val imageId: String,
    val dbTier: String,
    val isTranslated: Boolean = false,
    val subject: String = "",
    val subjectId: String = ""
)

data class TopicSummary(
    val topicId: String,
    val name: String,
    val easyIds: List<String>,
    val moderateIds: List<String>,
    val difficultIds: List<String>,
    val dbTier: String,
    val subjectId: String = "",
    val subjectName: String = ""
) {
    val totalCount: Int get() = easyIds.size + moderateIds.size + difficultIds.size
}

data class SubjectSummary(
    val subjectId: String,
    val name: String,
    val topics: List<TopicSummary>,
    val dbTier: String
) {
    val totalCount: Int get() = topics.sumOf { it.totalCount }
    val easyCount: Int get() = topics.sumOf { it.easyIds.size }
    val moderateCount: Int get() = topics.sumOf { it.moderateIds.size }
    val difficultCount: Int get() = topics.sumOf { it.difficultIds.size }
}

data class QuestionAnswerProgress(
    val selectedOption: String? = null,
    val isMarkedForReview: Boolean = false
)

enum class AccessStatus {
    PAID_PRO,
    TRIAL_FULL_ACCESS,
    FREE_TRIAL_EXPIRED,
    PRO_DISABLED_FREE
}

enum class AppScreen {
    LOADING,
    AUTH_WELCOME,
    REGISTER,
    OTP_VERIFY,
    MPIN_LOGIN,
    MAIN_TABS,
    ACTIVE_TEST,
    TEST_RESULT,
    STARRED,
    SUBSCRIPTION,
    CONTRIBUTE,
    SETTINGS
}

enum class MainTab {
    HOME,
    TESTS,
    PRACTICE,
    INSIGHTS
}
