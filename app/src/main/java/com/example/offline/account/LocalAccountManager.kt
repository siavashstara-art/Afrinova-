package com.example.offline.account

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BusinessPersona
import com.example.offline.models.EngineFailureReason
import com.example.offline.models.EngineKind
import com.example.offline.models.EngineOutcome
import com.example.offline.models.LocalProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.afrinovaLocalAccountDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "afrinova_local_account",
)

/**
 * Purely local shop profile store backed by AndroidX DataStore (`1.1.7`).
 * Distinct from Firebase Gmail/SMS Authentication. Zero `runBlocking`.
 */
class LocalAccountManager(
    private val dataStore: DataStore<Preferences>,
) {
    constructor(context: Context) : this(context.applicationContext.afrinovaLocalAccountDataStore)

    private object Keys {
        val DISPLAY_NAME = stringPreferencesKey("local_profile_display_name")
        val BUSINESS_PERSONA = stringPreferencesKey("local_profile_business_persona")
        val WATERMARK_ENABLED = booleanPreferencesKey("local_profile_watermark_enabled")
        val WATERMARK_TEXT = stringPreferencesKey("local_profile_watermark_text")
        val BUSINESS_ADDRESS = stringPreferencesKey("local_profile_business_address")
        val BUSINESS_HOURS = stringPreferencesKey("local_profile_business_hours")
        val BUSINESS_SOCIAL = stringPreferencesKey("local_profile_business_social")
        val UPDATED_AT = longPreferencesKey("local_profile_updated_at_ms")
    }

    val profileFlow: Flow<LocalProfile> = dataStore.data
        .map { prefs -> prefs.toLocalProfile() }

    suspend fun readProfile(): EngineOutcome<LocalProfile> = try {
        val profile = dataStore.data.first().toLocalProfile()
        EngineOutcome.Success(profile, EngineKind.LOCAL_OFFLINE)
    } catch (ce: CancellationException) {
        throw ce
    } catch (e: Exception) {
        EngineOutcome.Failure(
            reason = EngineFailureReason.IO_ERROR,
            message = "خطا در خواندن پروفایل محلی: ${e.message ?: "نامشخص"}",
            cause = e,
        )
    }

    suspend fun saveProfile(profile: LocalProfile): EngineOutcome<LocalProfile> = try {
        val sanitized = profile.copy(
            displayName = profile.displayName.trim(),
            watermarkText = profile.watermarkText.trim(),
            businessAddress = profile.businessAddress.trim(),
            businessHours = profile.businessHours.trim(),
            businessSocial = profile.businessSocial.trim(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = sanitized.displayName
            prefs[Keys.BUSINESS_PERSONA] = sanitized.businessPersona.name
            prefs[Keys.WATERMARK_ENABLED] = sanitized.watermarkEnabled
            prefs[Keys.WATERMARK_TEXT] = sanitized.watermarkText
            prefs[Keys.BUSINESS_ADDRESS] = sanitized.businessAddress
            prefs[Keys.BUSINESS_HOURS] = sanitized.businessHours
            prefs[Keys.BUSINESS_SOCIAL] = sanitized.businessSocial
            prefs[Keys.UPDATED_AT] = sanitized.updatedAtEpochMs
        }
        EngineOutcome.Success(sanitized, EngineKind.LOCAL_OFFLINE)
    } catch (ce: CancellationException) {
        throw ce
    } catch (e: Exception) {
        EngineOutcome.Failure(
            reason = EngineFailureReason.IO_ERROR,
            message = "خطا در ذخیره پروفایل محلی: ${e.message ?: "نامشخص"}",
            cause = e,
        )
    }

    suspend fun clearProfile(): EngineOutcome<Unit> = try {
        dataStore.edit { prefs ->
            prefs.remove(Keys.DISPLAY_NAME)
            prefs.remove(Keys.BUSINESS_PERSONA)
            prefs.remove(Keys.WATERMARK_ENABLED)
            prefs.remove(Keys.WATERMARK_TEXT)
            prefs.remove(Keys.BUSINESS_ADDRESS)
            prefs.remove(Keys.BUSINESS_HOURS)
            prefs.remove(Keys.BUSINESS_SOCIAL)
            prefs.remove(Keys.UPDATED_AT)
        }
        EngineOutcome.Success(Unit, EngineKind.LOCAL_OFFLINE)
    } catch (ce: CancellationException) {
        throw ce
    } catch (e: Exception) {
        EngineOutcome.Failure(
            reason = EngineFailureReason.IO_ERROR,
            message = "خطا در پاک‌کردن پروفایل محلی: ${e.message ?: "نامشخص"}",
            cause = e,
        )
    }

    private fun Preferences.toLocalProfile(): LocalProfile {
        val rawPersona = this[Keys.BUSINESS_PERSONA]
        val persona = BusinessPersona.entries.firstOrNull { it.name == rawPersona }
            ?: BusinessPersona.GENERAL
        return LocalProfile(
            displayName = this[Keys.DISPLAY_NAME].orEmpty(),
            businessPersona = persona,
            watermarkEnabled = this[Keys.WATERMARK_ENABLED] ?: false,
            watermarkText = this[Keys.WATERMARK_TEXT].orEmpty(),
            businessAddress = this[Keys.BUSINESS_ADDRESS].orEmpty(),
            businessHours = this[Keys.BUSINESS_HOURS].orEmpty(),
            businessSocial = this[Keys.BUSINESS_SOCIAL].orEmpty(),
            updatedAtEpochMs = this[Keys.UPDATED_AT] ?: 0L,
        )
    }
}
