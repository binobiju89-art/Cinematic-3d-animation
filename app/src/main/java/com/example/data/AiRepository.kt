package com.example.data

import kotlinx.coroutines.delay

interface AiRepository {
    val isLiveAiConnected: Boolean
    val statusBannerMessage: String

    suspend fun enhanceVideoPrompt(
        prompt: String,
        style: VideoStyleOption,
        camera: CameraMovementOption,
        sceneDescription: String
    ): String

    suspend fun buildVideoDraftPackage(
        prompt: String,
        negativePrompt: String,
        style: VideoStyleOption,
        durationSec: Int,
        aspectRatio: AspectRatioOption,
        camera: CameraMovementOption,
        motionIntensity: Float,
        sceneDescription: String
    ): VideoDraftResult

    suspend fun generateAdPackage(
        brandName: String,
        productName: String,
        description: String,
        mode: AdModeOption,
        category: AdCategoryOption,
        template: AdTemplateOption,
        durationSec: Int,
        callToAction: String
    ): AdPackageResult

    suspend fun generateVoiceoverScript(topic: String, durationSec: Int): String

    suspend fun suggestMusicMood(prompt: String): String
}

class PlaceholderAiRepository : AiRepository {
    override val isLiveAiConnected: Boolean = false
    override val statusBannerMessage: String =
        "Sample Mode — Live Gemini AI requires enabling Firebase AI Logic."

    override suspend fun enhanceVideoPrompt(
        prompt: String,
        style: VideoStyleOption,
        camera: CameraMovementOption,
        sceneDescription: String
    ): String {
        delay(450L)
        val core = prompt.trim().ifBlank { "A dramatic midnight reveal through neon mist" }
        val extra = sceneDescription.trim().takeIf { it.isNotEmpty() }?.let { " Scene: $it." } ?: ""
        return "[SAMPLE PROMPT DRAFT — Enable Firebase for Gemini] " +
            "$core.$extra Styled as ${style.label} (${style.tag}), shot with ${camera.label.lowercase()}, " +
            "volumetric rim lighting, crisp depth of field, smooth cinematic pacing, subtle atmospheric haze, " +
            "balanced shadows and electric violet-cyan highlights."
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
        delay(700L)
        val subject = prompt.trim().ifBlank { "Futuristic skyline at twilight" }
        val energy = when {
            motionIntensity > 0.7f -> "high-energy kinetic"
            motionIntensity > 0.35f -> "smooth steady"
            else -> "slow contemplative"
        }
        val beats = if (durationSec <= 10) 2 else if (durationSec <= 20) 3 else 4
        val slice = (durationSec / beats).coerceAtLeast(2)
        val scenes = (0 until beats).map { idx ->
            val start = idx * slice
            val end = if (idx == beats - 1) durationSec else start + slice
            val role = when (idx) {
                0 -> "Establishing shot introducing: $subject"
                beats - 1 -> "Hero finale frame with lingering atmosphere and fade-out"
                else -> "Mid-sequence progression highlighting ${sceneDescription.ifBlank { "depth, motion, and lighting shifts" }}"
            }
            StoryboardScene(
                index = idx + 1,
                timeRange = "${start}s – ${end}s",
                visualDescription = "$role (${style.label})",
                cameraDirection = "${camera.label} • $energy motion",
                overlayText = if (idx == beats - 1) "CINEMATIC EDITION" else "",
                voiceoverLine = when (idx) {
                    0 -> "Every story begins in a single frame."
                    beats - 1 -> "Crafted in Cinematic AI Studio."
                    else -> "Watch the scene unfold with precision and depth."
                }
            )
        }
        return VideoDraftResult(
            enhancedPrompt = "[SAMPLE] $subject — ${style.label}, ${aspectRatio.label}, ${camera.label}, $energy pacing.",
            storyboardSummary = "[SAMPLE DRAFT] $beats-scene ${durationSec}s blueprint created locally. " +
                "Live Gemini expansion requires Firebase, and real MP4 rendering requires a connected video provider.",
            scenes = scenes,
            negativePrompt = negativePrompt.ifBlank { "blur, distorted geometry, watermark, flicker" },
            isPlaceholder = true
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
        delay(650L)
        val brand = brandName.trim().ifBlank { "Your Brand" }
        val product = productName.trim().ifBlank { "Signature Product" }
        val desc = description.trim().ifBlank { "Built for creators who expect bold performance and sleek design." }
        val cta = callToAction.trim().ifBlank { "Shop Now" }

        val headline = "[SAMPLE] Meet $product by $brand"
        val tagline = "[SAMPLE] Precision ${category.label.lowercase()} engineered to stand out."
        val beatCount = if (durationSec <= 5) 2 else if (durationSec <= 15) 3 else 4
        val slice = (durationSec / beatCount).coerceAtLeast(2)

        val scenes = (0 until beatCount).map { i ->
            val start = i * slice
            val end = if (i == beatCount - 1) durationSec else start + slice
            when (i) {
                0 -> StoryboardScene(
                    index = 1,
                    timeRange = "${start}s – ${end}s",
                    visualDescription = "High-contrast macro hook opening for $product (${mode.label}).",
                    cameraDirection = "Fast dolly push-in",
                    overlayText = "MEET ${product.uppercase()}",
                    voiceoverLine = "Ready to upgrade your ${category.label.lowercase()} experience?"
                )
                beatCount - 1 -> StoryboardScene(
                    index = i + 1,
                    timeRange = "${start}s – ${end}s",
                    visualDescription = "Clean studio packshot of $product with $brand logo lockup.",
                    cameraDirection = "Slow settle & rim light flare",
                    overlayText = cta.uppercase(),
                    voiceoverLine = "$brand — $product. $cta."
                )
                else -> StoryboardScene(
                    index = i + 1,
                    timeRange = "${start}s – ${end}s",
                    visualDescription = "Dynamic lifestyle showcase highlighting: $desc",
                    cameraDirection = if (i % 2 == 1) "360 orbit sweep" else "Smooth tracking pan",
                    overlayText = template.label.uppercase(),
                    voiceoverLine = desc.take(90)
                )
            }
        }

        val script = buildString {
            appendLine("[SAMPLE AD SCRIPT — Enable Firebase AI Logic for live Gemini copywriting]")
            appendLine()
            appendLine("Brand: $brand | Product: $product | Format: ${durationSec}s ${mode.label}")
            appendLine("Headline: $headline")
            appendLine("Tagline: $tagline")
            appendLine()
            scenes.forEach { scene ->
                appendLine("Scene ${scene.index} (${scene.timeRange}): ${scene.visualDescription}")
                appendLine("  Camera: ${scene.cameraDirection}")
                appendLine("  VO: \"${scene.voiceoverLine}\"")
                if (scene.overlayText.isNotBlank()) appendLine("  Text: [${scene.overlayText}]")
            }
        }

        return AdPackageResult(
            headline = headline,
            tagline = tagline,
            script = script.trim(),
            callToAction = cta,
            scenes = scenes,
            isPlaceholder = true
        )
    }

    override suspend fun generateVoiceoverScript(topic: String, durationSec: Int): String {
        delay(350L)
        val clean = topic.trim().ifBlank { "a bold product launch" }
        return "[SAMPLE SCRIPT — Enable Firebase for Gemini] " +
            "Picture $clean brought to life in crisp cinematic detail. " +
            "In the next $durationSec seconds, step beyond the ordinary and experience pure momentum. " +
            "Discover more today."
    }

    override suspend fun suggestMusicMood(prompt: String): String {
        delay(300L)
        val hint = prompt.trim().ifBlank { "cinematic reveal" }
        return "[SAMPLE] For \"$hint\", pair a 96–112 BPM deep sub-bass pulse with shimmering ambient pads and a crisp riser at the 60% mark."
    }
}
