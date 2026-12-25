package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cinematic_studio_prefs"
)

data class StudioSettings(
    val defaultAspectRatio: AspectRatioOption = AspectRatioOption.LANDSCAPE,
    val defaultResolution: ResolutionOption = ResolutionOption.FHD_1080,
    val dailyAiDraftLimit: Int = 25,
    val dailyVideoJobLimit: Int = 5,
    val dailyExportLimit: Int = 20,
    val autoSaveEditor: Boolean = true,
    val watermarkNoticeOnDraft: Boolean = true
)

class StudioPreferences(private val context: Context) {
    private object Keys {
        val DEFAULT_ASPECT = stringPreferencesKey("default_aspect")
        val DEFAULT_RES = stringPreferencesKey("default_res")
        val DAILY_AI_LIMIT = intPreferencesKey("daily_ai_limit")
        val DAILY_VIDEO_LIMIT = intPreferencesKey("daily_video_limit")
        val DAILY_EXPORT_LIMIT = intPreferencesKey("daily_export_limit")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val WATERMARK_NOTICE = booleanPreferencesKey("watermark_notice")
    }

    val settings: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        StudioSettings(
            defaultAspectRatio = AspectRatioOption.entries.firstOrNull {
                it.name == prefs[Keys.DEFAULT_ASPECT]
            } ?: AspectRatioOption.LANDSCAPE,
            defaultResolution = ResolutionOption.entries.firstOrNull {
                it.name == prefs[Keys.DEFAULT_RES]
            } ?: ResolutionOption.FHD_1080,
            dailyAiDraftLimit = prefs[Keys.DAILY_AI_LIMIT] ?: 25,
            dailyVideoJobLimit = prefs[Keys.DAILY_VIDEO_LIMIT] ?: 5,
            dailyExportLimit = prefs[Keys.DAILY_EXPORT_LIMIT] ?: 20,
            autoSaveEditor = prefs[Keys.AUTO_SAVE] ?: true,
            watermarkNoticeOnDraft = prefs[Keys.WATERMARK_NOTICE] ?: true
        )
    }

    suspend fun updateAspectRatio(aspect: AspectRatioOption) {
        context.studioDataStore.edit { it[Keys.DEFAULT_ASPECT] = aspect.name }
    }

    suspend fun updateResolution(resolution: ResolutionOption) {
        context.studioDataStore.edit { it[Keys.DEFAULT_RES] = resolution.name }
    }

    suspend fun updateDailyAiLimit(limit: Int) {
        context.studioDataStore.edit { it[Keys.DAILY_AI_LIMIT] = limit.coerceIn(5, 100) }
    }

    suspend fun updateDailyVideoLimit(limit: Int) {
        context.studioDataStore.edit { it[Keys.DAILY_VIDEO_LIMIT] = limit.coerceIn(1, 30) }
    }

    suspend fun updateAutoSave(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.AUTO_SAVE] = enabled }
    }

    suspend fun updateWatermarkNotice(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.WATERMARK_NOTICE] = enabled }
    }
}
