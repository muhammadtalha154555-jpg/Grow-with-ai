package com.example.data.ai

import android.util.Log
import com.example.data.model.AiToolType
import com.example.data.model.ContentLanguage
import com.example.data.model.HashtagIdea
import com.example.data.model.TikTokAccount
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ViralGrowAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AiStreamResult(
    val text: String,
    val modelUsed: String
)

class ViralGrowAiService {

    private val systemPrompt = content {
        text(
            """
            You are ViralGrow AI, a senior organic TikTok growth strategist and short-form content director.
            Always recommend strictly legitimate, platform-safe organic growth strategies: storytelling,
            retention hooks, pacing, SEO keywords, hashtags, posting consistency, and community replies.
            Never suggest bots, fake views, automated likes, engagement pods, or policy-violating tactics.
            Keep formatting clean, mobile-friendly, concise, and actionable using crisp bullet points.
            When analytics are demo/sample or unverified, explicitly acknowledge that and never invent fake stats.
            """.trimIndent()
        )
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                maxOutputTokens = 4096
            }
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                maxOutputTokens = 4096
            }
        )
    }

    private val hashtagSchema = Schema.obj(
        properties = mapOf(
            "hashtags" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "tag" to Schema.string(description = "Hashtag starting with #"),
                        "competition" to Schema.string(description = "Low, Low-Med, Medium, or High"),
                        "reachTier" to Schema.string(description = "Niche, Targeted, Regional, or High Reach"),
                        "nicheFit" to Schema.string(description = "Short niche category"),
                        "whyItWorks" to Schema.string(description = "One-sentence strategic reason")
                    )
                ),
                description = "8 tailored organic TikTok hashtags"
            )
        )
    )

    private val primaryHashtagModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = hashtagSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackHashtagModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = hashtagSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $PRIMARY_MODEL timed out; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model $PRIMARY_MODEL hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    suspend fun streamGrowthContent(
        toolType: AiToolType,
        language: ContentLanguage,
        topicOrNotes: String,
        account: TikTokAccount?,
        isDemoMode: Boolean,
        onChunk: (String) -> Unit
    ): AiStreamResult {
        val languageDirective = when (language) {
            ContentLanguage.ENGLISH -> "Respond in clear, punchy English."
            ContentLanguage.URDU -> "Respond in natural, modern Urdu script (اردو). Keep hashtags clean and readable."
            ContentLanguage.ROMAN_URDU -> "Respond in natural, friendly Pakistani Roman Urdu (English letters) suitable for TikTok creators."
        }

        val accountContext = if (account != null) {
            val sourceLabel = if (isDemoMode || account.dataSource == "DEMO") {
                "SAMPLE DEMO DATA (clearly labeled, not live API data)"
            } else {
                "UNVERIFIED USERNAME-ONLY PROFILE (no live TikTok analytics available yet)"
            }
            """
            Account Handle: ${account.username}
            Niche: ${account.niche}
            Connection Status: ${account.connectionStatus}
            Data Source: $sourceLabel
            ${if (isDemoMode || account.dataSource == "DEMO") "Sample Metrics -> Followers: ${account.followersCount}, Views: ${account.totalViews}, Likes: ${account.totalLikes}, Comments: ${account.totalComments}, Engagement: ${account.engagementRate}%" else "No live metrics available — give niche-based organic strategy without inventing numbers."}
            """.trimIndent()
        } else {
            "No specific account selected — provide general creator organic growth guidance."
        }

        val taskInstructions = when (toolType) {
            AiToolType.GROWTH_STRATEGY ->
                "Provide a personalized 30-day organic TikTok growth strategy covering: Content Pillars (3), Weekly Cadence, First-2-Second Hook Rules, Community Engagement Loops, and Next Milestone Actions."
            AiToolType.VIDEO_IDEAS ->
                "Generate 6 high-retention viral TikTok video ideas tailored to the topic/niche. For each idea include: Title, Opening Hook (0-2s), Visual Shot Idea, and Call-To-Action."
            AiToolType.CAPTION ->
                "Write 5 scroll-stopping TikTok captions (short, curiosity-driven, conversation-starting) with clear CTAs optimized for saves and comments."
            AiToolType.HASHTAGS ->
                "Create 3 balanced organic hashtag sets (Broad, Niche, Local/Community) — 6 hashtags per set — with a 1-line explanation of how to combine them."
            AiToolType.DESCRIPTION ->
                "Write 2 SEO-optimized TikTok video descriptions (around 120-160 words each) weaving natural search keywords, summary lines, and a question for comments."
            AiToolType.HOOK ->
                "Generate 8 powerful first-2-second TikTok hooks across Curiosity, Contrarian, Story, and Visual Proof angles."
            AiToolType.LOW_PERF_FIX ->
                "Diagnose why a video with the described topic/symptoms may underperform organically. Suggest concrete fixes for the first 3 seconds, pacing, text overlays, audio, CTA, and a reshoot remix concept."
            AiToolType.WEEKLY_REPORT ->
                "Draft a clean Weekly Organic Growth Report structured into: Snapshot Summary (explicitly noting demo/unverified status if applicable), What Worked, Biggest Opportunity, and 3 Actionable Next-Week Experiments."
            AiToolType.POSTING_SCHEDULE ->
                "Recommend a practical weekly organic posting schedule (7 days) with best time windows, ideal video formats, and reminder cadence for sustainable consistency."
            AiToolType.HASHTAG_EXPLORER ->
                "Group and explain 10 high-intent organic TikTok hashtags by competition level (Low, Medium, High) for the given niche."
        }

        val prompt = """
            $languageDirective

            $accountContext

            Task: $taskInstructions
            Creator Input / Topic: ${topicOrNotes.ifBlank { account?.niche ?: "General TikTok organic growth" }}
        """.trimIndent()

        return runWithFallback(primaryTextModel, fallbackTextModel) { model, usedModel ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            val result = buffer.toString().trim()
            if (result.isEmpty()) {
                throw IllegalStateException("Gemini returned an empty response. Please try again.")
            }
            AiStreamResult(text = result, modelUsed = usedModel)
        }
    }

    suspend fun exploreHashtagsStructured(
        nicheOrKeyword: String,
        language: ContentLanguage
    ): Pair<List<HashtagIdea>, String> {
        val langNote = when (language) {
            ContentLanguage.ENGLISH -> "Write descriptions in English."
            ContentLanguage.URDU -> "Write whyItWorks in natural Urdu script; keep hashtag tokens concise."
            ContentLanguage.ROMAN_URDU -> "Write whyItWorks in natural Roman Urdu."
        }
        val prompt = """
            $langNote
            Generate 8 strategic organic TikTok hashtags for the niche/keyword: "$nicheOrKeyword".
            Balance low-competition niche tags, targeted mid-tier tags, and 1-2 broader reach tags.
            Do not recommend spammy tags like #f4f or #followforfollow.
        """.trimIndent()

        return runWithFallback(primaryHashtagModel, fallbackHashtagModel) { model, usedModel ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            val rawJson = buffer.toString()
            if (rawJson.isBlank()) {
                throw IllegalStateException("Gemini returned empty hashtag JSON.")
            }
            val root = JSONObject(rawJson)
            val arr = root.getJSONArray("hashtags")
            val parsed = (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                val rawTag = obj.optString("tag").trim()
                val formattedTag = if (rawTag.startsWith("#")) rawTag else "#$rawTag"
                HashtagIdea(
                    tag = formattedTag,
                    competition = obj.optString("competition", "Medium"),
                    reachTier = obj.optString("reachTier", "Targeted"),
                    nicheFit = obj.optString("nicheFit", nicheOrKeyword),
                    whyItWorks = obj.optString("whyItWorks", "Supports organic discovery.")
                )
            }
            parsed to usedModel
        }
    }
}
