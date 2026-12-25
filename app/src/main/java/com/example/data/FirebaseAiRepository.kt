package com.example.data

import android.util.Log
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

private const val TAG = "FirebaseAiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val sceneSchema = Schema.obj(
    properties = mapOf(
        "index" to Schema.integer(description = "1-based scene number"),
        "timeRange" to Schema.string(description = "Time span such as 0s - 5s"),
        "visualDescription" to Schema.string(description = "Clear visual description of the shot"),
        "cameraDirection" to Schema.string(description = "Camera movement and lens direction"),
        "overlayText" to Schema.string(description = "Short on-screen title or empty string"),
        "voiceoverLine" to Schema.string(description = "Concise voiceover line for the scene")
    )
)

private val videoDraftSchema = Schema.obj(
    properties = mapOf(
        "enhancedPrompt" to Schema.string(description = "Rich cinematic production prompt"),
        "storyboardSummary" to Schema.string(description = "Concise summary of the visual sequence"),
        "negativePrompt" to Schema.string(description = "Refined negative prompt"),
        "scenes" to Schema.array(
            items = sceneSchema,
            description = "Ordered scene-by-scene storyboard beats"
        )
    )
)

private val adPackageSchema = Schema.obj(
    properties = mapOf(
        "headline" to Schema.string(description = "Catchy advertisement headline"),
        "tagline" to Schema.string(description = "Memorable brand tagline"),
        "script" to Schema.string(description = "Complete production-ready advertisement script"),
        "callToAction" to Schema.string(description = "Crisp closing call to action"),
        "scenes" to Schema.array(
            items = sceneSchema,
            description = "Ordered advertisement storyboard scenes"
        )
    )
)

class FirebaseAiRepository : AiRepository {
    override val isLiveAiConnected: Boolean = true
    override val statusBannerMessage: String =
        "Live Gemini AI Logic connected — real prompts, scripts, and storyboards."

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are a senior film director and commercial creative strategist for Cinematic AI Studio. " +
                        "Write crisp, production-ready, original copy without markdown fences or filler."
                )
            }
        )

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are a senior film director and ad producer. Respond strictly matching the JSON schema. " +
                        "Never claim to have rendered an MP4 video file; you are drafting prompts, scripts, and storyboards."
                )
            }
        )

    private val primaryTextModel by lazy { createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val primaryVideoModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, videoDraftSchema) }
    private val fallbackVideoModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, videoDraftSchema) }

    private val primaryAdModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, adPackageSchema) }
    private val fallbackAdModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, adPackageSchema) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamText(model: GenerativeModel, prompt: String): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        return buffer.toString().trim()
    }

    override suspend fun enhanceVideoPrompt(
        prompt: String,
        style: VideoStyleOption,
        camera: CameraMovementOption,
        sceneDescription: String
    ): String {
        val userPrompt = buildString {
            appendLine("Enhance the following video generation prompt into one cohesive, vivid paragraph (max 80 words).")
            appendLine("Base prompt: ${prompt.ifBlank { "A dramatic midnight reveal through neon rain" }}")
            appendLine("Style: ${style.label} (${style.tag})")
            appendLine("Camera movement: ${camera.label}")
            if (sceneDescription.isNotBlank()) appendLine("Extra scene details: $sceneDescription")
            appendLine("Include lighting, lens/depth, atmosphere, and motion cues. Return plain text only.")
        }
        val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            streamText(model, userPrompt)
        }
        if (result.isBlank()) throw IllegalStateException("Gemini returned an empty prompt.")
        return result
    }

    override suspend fun buildVideoDraftPackage(
        prompt: String,
        negativePrompt: String,
        style: VideoStyleOption,
        durationSec: Int,
        aspectRatio: AspectRatioOption,
        camera: CameraMovementOption,
        motionIntensity: Float,
        sceneDescription: String
    ): VideoDraftResult {
        val beats = when {
            durationSec <= 10 -> 2
            durationSec <= 20 -> 3
            else -> 4
        }
        val energy = when {
            motionIntensity > 0.7f -> "high-energy kinetic"
            motionIntensity > 0.35f -> "smooth steady"
            else -> "slow contemplative"
        }
        val userPrompt = buildString {
            appendLine("Create a $beats-scene video storyboard blueprint totaling $durationSec seconds.")
            appendLine("Concept: ${prompt.ifBlank { "Futuristic skyline at twilight" }}")
            appendLine("Style: ${style.label} (${style.tag})")
            appendLine("Aspect ratio: ${aspectRatio.label}")
            appendLine("Camera direction: ${camera.label} with $energy motion (${(motionIntensity * 100).toInt()}% intensity)")
            if (sceneDescription.isNotBlank()) appendLine("Scene notes: $sceneDescription")
            appendLine("Existing negative prompt: ${negativePrompt.ifBlank { "blur, distorted geometry, watermark, flicker" }}")
        }

        val jsonText = runWithFallback(primaryVideoModel, fallbackVideoModel) { model ->
            streamText(model, userPrompt)
        }
        if (jsonText.isBlank()) throw IllegalStateException("Gemini returned an empty storyboard.")

        val json = JSONObject(jsonText)
        val scenes = parseScenes(json.optJSONArray("scenes"))
        return VideoDraftResult(
            enhancedPrompt = json.optString("enhancedPrompt", prompt),
            storyboardSummary = json.optString(
                "storyboardSummary",
                "$beats-scene ${durationSec}s storyboard generated by Gemini AI Logic."
            ),
            scenes = scenes,
            negativePrompt = json.optString("negativePrompt", negativePrompt),
            isPlaceholder = false
        )
    }

    override suspend fun generateAdPackage(
        brandName: String,
        productName: String,
        description: String,
        mode: AdModeOption,
        category: AdCategoryOption,
        template: AdTemplateOption,
        durationSec: Int,
        callToAction: String
    ): AdPackageResult {
        val beatCount = when {
            durationSec <= 5 -> 2
            durationSec <= 15 -> 3
            else -> 4
        }
        val brand = brandName.trim().ifBlank { "Your Brand" }
        val product = productName.trim().ifBlank { "Signature Product" }
        val cta = callToAction.trim().ifBlank { "Shop Now" }

        val userPrompt = buildString {
            appendLine("Write a $durationSec-second commercial advertisement package with $beatCount scenes.")
            appendLine("Brand: $brand")
            appendLine("Product: $product")
            appendLine("Mode: ${mode.label}")
            appendLine("Category: ${category.label}")
            appendLine("Template arc: ${template.label}")
            appendLine("Product description: ${description.ifBlank { "Sleek modern product built for creators." }}")
            appendLine("Call to action: $cta")
            appendLine("Provide a punchy headline, tagline, full voiceover/visual script, CTA, and ordered scenes.")
        }

        val jsonText = runWithFallback(primaryAdModel, fallbackAdModel) { model ->
            streamText(model, userPrompt)
        }
        if (jsonText.isBlank()) throw IllegalStateException("Gemini returned an empty ad package.")

        val json = JSONObject(jsonText)
        val scenes = parseScenes(json.optJSONArray("scenes"))
        return AdPackageResult(
            headline = json.optString("headline", "Introducing $product"),
            tagline = json.optString("tagline", "Designed by $brand."),
            script = json.optString("script", ""),
            callToAction = json.optString("callToAction", cta),
            scenes = scenes,
            isPlaceholder = false
        )
    }

    override suspend fun generateVoiceoverScript(topic: String, durationSec: Int): String {
        val prompt = buildString {
            appendLine("Write a crisp, natural spoken voiceover script for roughly $durationSec seconds.")
            appendLine("Topic: ${topic.ifBlank { "a bold cinematic product launch" }}")
            appendLine("Return only the spoken words without stage directions or quotes.")
        }
        val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            streamText(model, prompt)
        }
        if (result.isBlank()) throw IllegalStateException("Gemini returned an empty voiceover script.")
        return result
    }

    override suspend fun suggestMusicMood(prompt: String): String {
        val userPrompt = buildString {
            appendLine("In 1-2 short sentences, suggest a soundtrack direction (BPM range, instruments, energy curve).")
            appendLine("Video mood/topic: ${prompt.ifBlank { "cinematic product reveal" }}")
            appendLine("Return plain text only.")
        }
        val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            streamText(model, userPrompt)
        }
        if (result.isBlank()) throw IllegalStateException("Gemini returned an empty music suggestion.")
        return result
    }

    private fun parseScenes(array: org.json.JSONArray?): List<StoryboardScene> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { idx ->
            val obj = array.optJSONObject(idx) ?: return@mapNotNull null
            StoryboardScene(
                index = obj.optInt("index", idx + 1),
                timeRange = obj.optString("timeRange", "${idx * 4}s – ${(idx + 1) * 4}s"),
                visualDescription = obj.optString("visualDescription", ""),
                cameraDirection = obj.optString("cameraDirection", "Smooth dolly"),
                overlayText = obj.optString("overlayText", ""),
                voiceoverLine = obj.optString("voiceoverLine", "")
            )
        }
    }
}
