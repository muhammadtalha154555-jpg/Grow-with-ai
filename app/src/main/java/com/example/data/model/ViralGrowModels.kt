package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ContentLanguage(val label: String, val nativeHint: String) {
    ENGLISH("English", "Global English"),
    URDU("Urdu", "اردو رسم الخط"),
    ROMAN_URDU("Roman Urdu", "Aasan Roman Urdu");

    companion object {
        fun fromRaw(raw: String?): ContentLanguage =
            entries.firstOrNull { it.name == raw } ?: ENGLISH
    }
}

enum class ConnectionStatus(val badge: String) {
    UNVERIFIED("Unverified"),
    PENDING_OAUTH("Pending OAuth"),
    CONNECTED("Connected (OAuth)");

    companion object {
        fun fromRaw(raw: String?): ConnectionStatus =
            entries.firstOrNull { it.name == raw } ?: UNVERIFIED
    }
}

enum class AccountDataSource(val label: String) {
    NONE("No Live API Data"),
    DEMO("Sample Demo Data"),
    AUTHORIZED_API("Authorized TikTok API");

    companion object {
        fun fromRaw(raw: String?): AccountDataSource =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class ContentStatus(val label: String) {
    DRAFT("Draft"),
    SCHEDULED("Scheduled"),
    REMINDED("Reminded"),
    PUBLISHED("Published");

    companion object {
        fun fromRaw(raw: String?): ContentStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class AiToolType(val title: String, val shortLabel: String) {
    GROWTH_STRATEGY("Organic Growth Strategy", "Strategy"),
    VIDEO_IDEAS("Viral Video Ideas", "Ideas"),
    CAPTION("AI Caption Generator", "Caption"),
    HASHTAGS("Hashtag Generator", "Hashtags"),
    DESCRIPTION("Video Description", "Description"),
    HOOK("Scroll-Stopping Hooks", "Hooks"),
    LOW_PERF_FIX("Fix Low-Performing Video", "Fix Video"),
    WEEKLY_REPORT("Weekly Growth Report", "Report"),
    POSTING_SCHEDULE("Optimal Posting Schedule", "Schedule"),
    HASHTAG_EXPLORER("Hashtag Explorer", "Explorer");

    companion object {
        fun fromRaw(raw: String?): AiToolType =
            entries.firstOrNull { it.name == raw } ?: VIDEO_IDEAS
    }
}

enum class NotificationCategory(val label: String) {
    REMINDER("Reminder"),
    GROWTH_TIP("Growth Tip"),
    SYSTEM("System"),
    ACCOUNT("Account");

    companion object {
        fun fromRaw(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

@Keep
@IgnoreExtraProperties
data class ViralUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val preferredLanguage: String = ContentLanguage.ENGLISH.name,
    val demoModeEnabled: Boolean = true,
    val remindersEnabled: Boolean = true,
    val weeklyReportEnabled: Boolean = true,
    val activeAccountId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TikTokAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val niche: String = "",
    val bio: String? = null,
    val connectionStatus: String = ConnectionStatus.UNVERIFIED.name,
    val dataSource: String = AccountDataSource.NONE.name,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val totalLikes: Long = 0L,
    val totalViews: Long = 0L,
    val totalComments: Long = 0L,
    val engagementRate: Double = 0.0,
    @ServerTimestamp val lastSyncedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String = "",
    val accountUsername: String = "",
    val title: String = "",
    val hook: String? = null,
    val caption: String? = null,
    val description: String? = null,
    val hashtags: List<String>? = null,
    val language: String = ContentLanguage.ENGLISH.name,
    val status: String = ContentStatus.DRAFT.name,
    val scheduledDateIso: String = "",
    val scheduledTimeLabel: String = "",
    val reminderEnabled: Boolean = true,
    val niche: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiOutputRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String? = null,
    val accountUsername: String? = null,
    val toolType: String = AiToolType.VIDEO_IDEAS.name,
    val language: String = ContentLanguage.ENGLISH.name,
    val promptSummary: String = "",
    val resultText: String = "",
    val modelName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GrowthNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = NotificationCategory.SYSTEM.name,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class TrendPoint(
    val label: String,
    val value: Float
)

data class VideoPerformanceItem(
    val id: String,
    val title: String,
    val views: Long,
    val likes: Long,
    val comments: Long,
    val engagementRate: Double,
    val retentionPct: Int,
    val performanceTag: String
)

data class HashtagIdea(
    val tag: String,
    val competition: String,
    val reachTier: String,
    val nicheFit: String,
    val whyItWorks: String
)

data class PostingSlot(
    val day: String,
    val window: String,
    val audienceActivity: Int,
    val formatTip: String
)

sealed interface UiStreamState<out T> {
    data object Loading : UiStreamState<Nothing>
    data class Success<T>(val data: T) : UiStreamState<T>
    data class Error(val message: String) : UiStreamState<Nothing>
}

sealed interface AiGenState {
    data object Idle : AiGenState
    data object Loading : AiGenState
    data class Streaming(val text: String, val toolType: AiToolType) : AiGenState
    data class Success(val text: String, val toolType: AiToolType, val modelName: String) : AiGenState
    data class Error(val message: String) : AiGenState
}

/**
 * Clearly labeled sample data exclusively for Demo Mode preview.
 * Never presented as real authorized TikTok API telemetry.
 */
object DemoSampleData {
    val niches = listOf(
        "Tech & AI",
        "Food & Cooking",
        "Fitness & Health",
        "Education & Tips",
        "Travel & Vlogs",
        "E-commerce & Small Biz",
        "Motivation & Mindset",
        "Comedy & Skits",
        "Beauty & Fashion",
        "Gaming & Esports"
    )

    val demoAccounts = listOf(
        TikTokAccount(
            id = "demo_acc_1",
            userId = "demo",
            username = "@techpulse.pk",
            displayName = "TechPulse Daily (Demo)",
            niche = "Tech & AI",
            bio = "Sample account showing how ViralGrow AI tracks multi-profile organic metrics.",
            connectionStatus = ConnectionStatus.UNVERIFIED.name,
            dataSource = AccountDataSource.DEMO.name,
            followersCount = 48200L,
            followingCount = 184L,
            totalLikes = 694500L,
            totalViews = 2840000L,
            totalComments = 28940L,
            engagementRate = 8.6
        ),
        TikTokAccount(
            id = "demo_acc_2",
            userId = "demo",
            username = "@chai.aur.recipes",
            displayName = "Chai Aur Recipes (Demo)",
            niche = "Food & Cooking",
            bio = "Sample food niche account with Roman Urdu & Urdu recipe hooks.",
            connectionStatus = ConnectionStatus.UNVERIFIED.name,
            dataSource = AccountDataSource.DEMO.name,
            followersCount = 19450L,
            followingCount = 92L,
            totalLikes = 312800L,
            totalViews = 1120000L,
            totalComments = 14320L,
            engagementRate = 10.4
        ),
        TikTokAccount(
            id = "demo_acc_3",
            userId = "demo",
            username = "@fitwithhamza.demo",
            displayName = "Fit With Hamza (Demo)",
            niche = "Fitness & Health",
            bio = "Sample home workout & habit coaching account for A/B hook testing.",
            connectionStatus = ConnectionStatus.PENDING_OAUTH.name,
            dataSource = AccountDataSource.DEMO.name,
            followersCount = 8930L,
            followingCount = 61L,
            totalLikes = 118400L,
            totalViews = 486000L,
            totalComments = 5610L,
            engagementRate = 6.2
        )
    )

    fun dailyFollowerTrend(accountId: String): List<TrendPoint> = when (accountId) {
        "demo_acc_2" -> listOf(
            TrendPoint("Mon", 18100f),
            TrendPoint("Tue", 18340f),
            TrendPoint("Wed", 18590f),
            TrendPoint("Thu", 18720f),
            TrendPoint("Fri", 19010f),
            TrendPoint("Sat", 19280f),
            TrendPoint("Sun", 19450f)
        )
        "demo_acc_3" -> listOf(
            TrendPoint("Mon", 8420f),
            TrendPoint("Tue", 8490f),
            TrendPoint("Wed", 8560f),
            TrendPoint("Thu", 8630f),
            TrendPoint("Fri", 8720f),
            TrendPoint("Sat", 8840f),
            TrendPoint("Sun", 8930f)
        )
        else -> listOf(
            TrendPoint("Mon", 45100f),
            TrendPoint("Tue", 45650f),
            TrendPoint("Wed", 46020f),
            TrendPoint("Thu", 46490f),
            TrendPoint("Fri", 47120f),
            TrendPoint("Sat", 47780f),
            TrendPoint("Sun", 48200f)
        )
    }

    fun weeklyViewsTrend(accountId: String): List<TrendPoint> = when (accountId) {
        "demo_acc_2" -> listOf(
            TrendPoint("W1", 112f),
            TrendPoint("W2", 148f),
            TrendPoint("W3", 136f),
            TrendPoint("W4", 189f),
            TrendPoint("W5", 224f),
            TrendPoint("W6", 268f)
        )
        "demo_acc_3" -> listOf(
            TrendPoint("W1", 52f),
            TrendPoint("W2", 61f),
            TrendPoint("W3", 58f),
            TrendPoint("W4", 74f),
            TrendPoint("W5", 89f),
            TrendPoint("W6", 96f)
        )
        else -> listOf(
            TrendPoint("W1", 210f),
            TrendPoint("W2", 265f),
            TrendPoint("W3", 240f),
            TrendPoint("W4", 332f),
            TrendPoint("W5", 398f),
            TrendPoint("W6", 465f)
        )
    }

    fun sampleVideos(accountId: String): List<VideoPerformanceItem> = when (accountId) {
        "demo_acc_2" -> listOf(
            VideoPerformanceItem("v21", "10-Min Masala Chai Hack (Roman Urdu Hook)", 218000, 29400, 1420, 14.1, 68, "Top Performer"),
            VideoPerformanceItem("v22", "3 Desi Breakfast Mistakes to Avoid", 124500, 12800, 610, 10.7, 54, "Strong"),
            VideoPerformanceItem("v23", "Quick Chicken Karahi Prep POV", 41200, 2100, 95, 5.3, 31, "Needs Better Hook")
        )
        "demo_acc_3" -> listOf(
            VideoPerformanceItem("v31", "No-Equipment Morning Core (15 Min)", 84500, 6120, 310, 7.6, 51, "Strong"),
            VideoPerformanceItem("v32", "High Protein Desi Snack Ideas", 53900, 3780, 195, 7.3, 49, "Steady"),
            VideoPerformanceItem("v33", "Why Your Stretching Routine Feels Slow", 18400, 620, 38, 3.5, 22, "Low Retention")
        )
        else -> listOf(
            VideoPerformanceItem("v11", "3 Hidden Android Settings That Save Battery", 482000, 49200, 2810, 10.8, 66, "Top Performer"),
            VideoPerformanceItem("v12", "Free AI Tools Students Use Daily", 319000, 31400, 1920, 10.4, 59, "Strong"),
            VideoPerformanceItem("v13", "Best Budget Mic Comparison Test", 64800, 2410, 142, 3.9, 26, "Needs Better Hook")
        )
    }

    val sampleCalendarItems = listOf(
        ContentItem(
            id = "demo_cal_1",
            userId = "demo",
            accountId = "demo_acc_1",
            accountUsername = "@techpulse.pk",
            title = "3 AI Shortcuts for Busy Creators",
            hook = "Stop spending 3 hours editing captions — try this 10-second workflow.",
            caption = "Organic consistency beats random viral luck. Save this checklist!",
            hashtags = listOf("#CreatorTips", "#TikTokGrowth", "#AITools", "#Productivity"),
            language = ContentLanguage.ENGLISH.name,
            status = ContentStatus.SCHEDULED.name,
            scheduledDateIso = "2026-12-20",
            scheduledTimeLabel = "7:30 PM PKT",
            reminderEnabled = true,
            niche = "Tech & AI"
        ),
        ContentItem(
            id = "demo_cal_2",
            userId = "demo",
            accountId = "demo_acc_2",
            accountUsername = "@chai.aur.recipes",
            title = "5-Min Crispy Paratha Roll Secret",
            hook = "Agar paratha crispy nahi banta to yeh ek step zaroor miss kar rahe ho!",
            caption = "Ghar par bazaar jaisa crisp paratha roll — comment mein apna favorite sauce likho!",
            hashtags = listOf("#FoodTokPK", "#DesiRecipes", "#ParathaRoll", "#RomanUrdu"),
            language = ContentLanguage.ROMAN_URDU.name,
            status = ContentStatus.DRAFT.name,
            scheduledDateIso = "2026-12-22",
            scheduledTimeLabel = "8:15 PM PKT",
            reminderEnabled = true,
            niche = "Food & Cooking"
        ),
        ContentItem(
            id = "demo_cal_3",
            userId = "demo",
            accountId = "demo_acc_1",
            accountUsername = "@techpulse.pk",
            title = "موبائل ویڈیو کوالٹی بہتر بنانے کے 3 طریقے",
            hook = "مہنگا کیمرہ لینے سے پہلے اپنے فون کی یہ 3 سیٹنگز آن کر لیں!",
            caption = "صاف روشنی اور مضبوط ہک سے واچ ٹائم بڑھائیں۔",
            hashtags = listOf("#UrduTech", "#CreatorPakistan", "#VideoTips"),
            language = ContentLanguage.URDU.name,
            status = ContentStatus.SCHEDULED.name,
            scheduledDateIso = "2026-12-24",
            scheduledTimeLabel = "9:00 PM PKT",
            reminderEnabled = true,
            niche = "Tech & AI"
        )
    )

    val sampleHashtags = listOf(
        HashtagIdea("#TikTokGrowthTips", "Medium", "High Reach", "Universal", "Signals educational creator intent and drives saves."),
        HashtagIdea("#OrganicGrowth", "Low-Med", "Targeted", "Creator / SaaS", "Attracts creators focused on long-term retention over trends."),
        HashtagIdea("#CreatorWorkflow", "Low", "Niche", "Tech & Productivity", "Less crowded pool with strong watch-completion rates."),
        HashtagIdea("#PakistaniCreators", "Medium", "Regional", "Pakistan / Urdu", "Improves local For You feed clustering for Urdu & Roman Urdu."),
        HashtagIdea("#DesiTech", "Low", "Niche", "Tech & AI", "Helps early videos rank quickly among tech-curious viewers."),
        HashtagIdea("#FoodTokPK", "Medium", "High Reach", "Food & Cooking", "Strong discovery anchor for recipe and street-food clips."),
        HashtagIdea("#HookFirst", "Low", "Emerging", "Video Strategy", "Pairs naturally with first-2-second retention tutorials."),
        HashtagIdea("#SmallBizTips", "Medium", "Targeted", "E-commerce", "Converts viewers into repeat followers looking for value.")
    )

    val samplePostingSlots = listOf(
        PostingSlot("Mon - Wed", "7:30 PM - 9:30 PM", 88, "Fast educational listicles (30-45s)"),
        PostingSlot("Thu", "6:00 PM - 8:00 PM", 79, "Problem-solution hooks with on-screen captions"),
        PostingSlot("Fri", "8:30 PM - 10:30 PM", 94, "Storytelling & community Q&A videos"),
        PostingSlot("Sat - Sun", "1:00 PM - 3:00 PM & 8:00 PM", 96, "Deep-value tutorials, saves & shareable checklists")
    )

    val sampleNotifications = listOf(
        GrowthNotification(
            id = "demo_n1",
            userId = "demo",
            title = "Demo Posting Window Tonight",
            message = "Peak sample activity for @techpulse.pk is 7:30 PM – 9:30 PM PKT. Review your hook before uploading.",
            category = NotificationCategory.REMINDER.name,
            read = false
        ),
        GrowthNotification(
            id = "demo_n2",
            userId = "demo",
            title = "Hook Retention Opportunity (Sample)",
            message = "Videos opening with a visual result in the first 1.5s showed 2.1× higher sample completion rate.",
            category = NotificationCategory.GROWTH_TIP.name,
            read = false
        ),
        GrowthNotification(
            id = "demo_n3",
            userId = "demo",
            title = "TikTok OAuth Status Notice",
            message = "Username-only accounts remain Unverified until official TikTok OAuth authorization succeeds.",
            category = NotificationCategory.ACCOUNT.name,
            read = true
        )
    )
}
