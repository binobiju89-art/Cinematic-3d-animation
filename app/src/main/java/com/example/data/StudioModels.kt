package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

enum class StudioDestination(val route: String, val label: String) {
    HOME("home", "Studio"),
    CREATE("create", "AI Create"),
    EDITOR("editor", "Editor"),
    AUDIO("audio", "Audio"),
    PROJECTS("projects", "Library")
}

enum class CreateTab(val label: String) {
    VIDEO_GEN("Video Generator"),
    AD_MAKER("AI Ad Maker")
}

enum class VideoInputMode(val label: String) {
    TEXT_TO_VIDEO("Text to Video"),
    IMAGE_TO_VIDEO("Image to Video")
}

enum class VideoStyleOption(val label: String, val tag: String) {
    REALISTIC_CINEMATIC("Realistic Cinematic", "35mm"),
    ANIMATION_3D("3D Animation", "CGI"),
    ANIME_INSPIRED("Anime-Inspired", "2D"),
    ROBLOX_STYLE("Roblox-Style", "Block"),
    CARTOON("Cartoon Animation", "Toon"),
    FANTASY("Fantasy", "Epic"),
    DOCUMENTARY("Documentary", "Doc"),
    STORY_ANIMATION("Story Animation", "Tale"),
    STICKMAN("Stickman Animation", "Line"),
    CUSTOM("Custom Style", "Free")
}

enum class AspectRatioOption(val label: String, val ratio: Float) {
    LANDSCAPE("16:9", 16f / 9f),
    PORTRAIT("9:16", 9f / 16f),
    SQUARE("1:1", 1f)
}

enum class ResolutionOption(val label: String) {
    HD_720("720p"),
    FHD_1080("1080p")
}

enum class CameraMovementOption(val label: String) {
    STATIC("Static Tripod"),
    DOLLY_IN("Slow Dolly In"),
    ORBIT("360 Orbit"),
    CRANE_UP("Crane Reveal"),
    TRACKING("Tracking Shot"),
    HANDHELD("Handheld Cinema"),
    DRONE_SWEEP("Aerial Drone")
}

enum class AdModeOption(val label: String) {
    TEXT_TO_AD("Text to Ad"),
    PRODUCT_PHOTO_AD("Product Photo Ad"),
    IMAGE_TO_AD_VIDEO("Image to Ad Video"),
    BUSINESS_PROMO("Business Promo"),
    BRAND_AD("Brand Commercial"),
    SOCIAL_MEDIA_AD("Social Media Ad")
}

enum class AdCategoryOption(val label: String) {
    TECHNOLOGY("Technology"),
    FOOD("Food"),
    FASHION("Fashion"),
    ELECTRONICS("Electronics"),
    TOYS("Toys"),
    EDUCATION("Education"),
    BUSINESS("Business"),
    PRODUCT_PROMO("Product Promo"),
    BRAND_COMMERCIAL("Brand Commercial")
}

enum class AdTemplateOption(val label: String, val description: String) {
    HOOK_REVEAL_CTA("Hook → Reveal → CTA", "Fast 3-beat social launch"),
    PROBLEM_SOLUTION("Problem → Solution", "Convert shoppers clearly"),
    CINEMATIC_SPOT("Cinematic Spotlight", "Luxury moody slow reveal"),
    FEATURE_BURST("Feature Burst", "Rapid specs & benefits")
}

enum class TransitionOption(val label: String) {
    CUT("Cut"),
    FADE("Fade"),
    DISSOLVE("Dissolve"),
    SLIDE("Slide"),
    ZOOM("Zoom")
}

enum class VideoFilterOption(val label: String) {
    NONE("Original"),
    CINEMATIC("Teal & Orange"),
    NOIR("Noir B&W"),
    VIBRANT("Vibrant"),
    WARM("Warm Sunset"),
    CYBERPUNK("Cyberpunk"),
    VINTAGE("Vintage Film")
}

enum class ProjectType(val label: String) {
    VIDEO("AI Video"),
    AD("AI Ad"),
    EDITOR("Edit"),
    AUDIO("Audio")
}

enum class ClipType(val label: String) {
    VIDEO("Video/Image"),
    TEXT("Text/Sub"),
    STICKER("Sticker"),
    MUSIC("Music"),
    VOICEOVER("Voice")
}

enum class AudioStudioTab(val label: String) {
    VOICE("Voice Studio"),
    RECORD("Recorder"),
    MUSIC("Music Studio")
}

enum class LibraryTab(val label: String) {
    PROJECTS("My Projects"),
    HISTORY("History"),
    USAGE("Free Usage"),
    SETTINGS("Settings")
}

data class TimelineClip(
    val id: String,
    val title: String,
    val type: ClipType,
    val startMs: Long,
    val durationMs: Long,
    val mediaUri: String? = null,
    @DrawableRes val fallbackDrawable: Int? = null,
    val textContent: String = "",
    val volume: Float = 1f,
    val speed: Float = 1f,
    val transition: TransitionOption = TransitionOption.CUT,
    val filter: VideoFilterOption = VideoFilterOption.NONE,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val rotationDeg: Float = 0f,
    val scale: Float = 1f,
    val isSubtitle: Boolean = false
)

data class StoryboardScene(
    val index: Int,
    val timeRange: String,
    val visualDescription: String,
    val cameraDirection: String,
    val overlayText: String,
    val voiceoverLine: String
)

data class AdPackageResult(
    val headline: String,
    val tagline: String,
    val script: String,
    val callToAction: String,
    val scenes: List<StoryboardScene>,
    val isPlaceholder: Boolean = true
)

data class VideoDraftResult(
    val enhancedPrompt: String,
    val storyboardSummary: String,
    val scenes: List<StoryboardScene>,
    val negativePrompt: String,
    val isPlaceholder: Boolean = true
)

data class MusicLoopPreset(
    val id: String,
    val title: String,
    val mood: String,
    val bpm: Int,
    val durationSec: Int,
    val baseFreqHz: Float,
    val accentFreqHz: Float,
    val pattern: String
)

data class VideoProviderStatus(
    val providerName: String,
    val isConfigured: Boolean,
    val statusText: String,
    val detail: String,
    val requiredSecretName: String
)

object StudioAssets {
    @DrawableRes val HERO_STUDIO = R.drawable.img_hero_studio_1798208103372
    @DrawableRes val PROJ_NEON_CITY = R.drawable.img_proj_neon_city_1798208100600
    @DrawableRes val PROJ_PRODUCT_AD = R.drawable.img_proj_product_ad_1798208101325
    @DrawableRes val PROJ_FANTASY = R.drawable.img_proj_fantasy_1798208105898

    fun drawableForKey(key: String?): Int = when (key) {
        "neon_city" -> PROJ_NEON_CITY
        "product_ad" -> PROJ_PRODUCT_AD
        "fantasy" -> PROJ_FANTASY
        else -> HERO_STUDIO
    }

    val MUSIC_LIBRARY = listOf(
        MusicLoopPreset("m1", "Midnight Horizon", "Cinematic Pulse", 96, 15, 110f, 165f, "pulse"),
        MusicLoopPreset("m2", "Neon Velocity", "Synthwave Ad", 122, 15, 130.8f, 196f, "arp"),
        MusicLoopPreset("m3", "Obsidian Strings", "Luxury Brand", 82, 20, 98f, 146.8f, "pad"),
        MusicLoopPreset("m4", "Apex Launch", "Tech Trailer", 128, 10, 146.8f, 220f, "drive"),
        MusicLoopPreset("m5", "Velvet Dusk", "Lo-Fi Story", 88, 20, 123.5f, 185f, "calm"),
        MusicLoopPreset("m6", "Solar Echoes", "Documentary", 104, 15, 116.5f, 174.6f, "pad")
    )

    val STICKER_OPTIONS = listOf("LIVE", "4K HDR", "NEW", "HOT", "CINEMA", "PRO", "SALE", "AI")

    val VIDEO_PROVIDERS = listOf(
        VideoProviderStatus(
            providerName = "Veo / Cloud Video API",
            isConfigured = false,
            statusText = "Not Connected",
            detail = "Requires a server-side backend endpoint and API secret. Enable Firebase or connect a custom backend to render MP4 video files.",
            requiredSecretName = "VIDEO_PROVIDER_API_KEY"
        ),
        VideoProviderStatus(
            providerName = "Gemini Prompt & Script AI",
            isConfigured = true,
            statusText = "Connected (Live)",
            detail = "Powered by Firebase AI Logic (gemini-4-hydrogen with gemini-3.5-flash-lite failover) and protected by App Check. No API key needed.",
            requiredSecretName = "None (App Check)"
        ),
        VideoProviderStatus(
            providerName = "On-Device Media & Audio Engine",
            isConfigured = true,
            statusText = "Ready (Free)",
            detail = "Android TextToSpeech, MediaRecorder, AudioTrack synth loops, Photo Picker, ColorMatrix filters, and PNG frame export run locally. Projects sync via Cloud Firestore.",
            requiredSecretName = "None required"
        )
    )
}
