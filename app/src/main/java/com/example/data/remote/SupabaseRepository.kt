package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.example.data.local.TutorMemoryEntity
import com.example.data.local.UserLanguageEntity
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Optional Supabase client skeleton for future cloud sync of tutor memories and language progress.
 *
 * Secret setup:
 * - TODO: Configure `SUPABASE_URL` and `SUPABASE_ANON_KEY` in the **Secrets panel in AI Studio**
 *   (injected into `.env` / `BuildConfig`). Never commit `.env` and NEVER put a `service_role`
 *   key in an Android app.
 * - Placeholder defaults live in `.env.example`.
 *
 * Offline-first behavior:
 * - This repository is intentionally NOT wired to UI screens yet.
 * - The app continues to run 100% locally on Room + DataStore when unconfigured or offline.
 */
class SupabaseRepository(
    private val supabaseUrl: String = BuildConfig.SUPABASE_URL,
    private val supabaseAnonKey: String = BuildConfig.SUPABASE_ANON_KEY,
) {

    val isConfigured: Boolean
        get() = isCredentialsConfigured(supabaseUrl, supabaseAnonKey)

    private var cachedClient: SupabaseClient? = null

    private fun getOrCreateClient(): SupabaseClient? {
        if (!isConfigured) return null
        return cachedClient ?: synchronized(this) {
            cachedClient ?: createSupabaseClient(
                supabaseUrl = supabaseUrl.trim(),
                supabaseKey = supabaseAnonKey.trim(),
            ) {
                install(Postgrest)
            }.also { cachedClient = it }
        }
    }

    /**
     * Stub: Saves a global tutor memory note to Supabase (`tutor_memories` table).
     * TODO: Create table + RLS policies in Supabase before enabling cloud writes.
     */
    suspend fun saveMemory(memory: TutorMemoryEntity): Result<Unit> = withContext(Dispatchers.IO) {
        val client = getOrCreateClient()
            ?: return@withContext Result.failure(IllegalStateException("Supabase is not configured."))

        try {
            val payload = RemoteTutorMemory(
                localId = memory.id,
                content = memory.content,
                category = memory.category,
                studyLanguageCode = memory.studyLanguageCode,
                createdAtEpochMs = memory.createdAt,
            )
            // Stub — keep local Room as source of truth until schema & auth are finalized:
            // client.from(TABLE_TUTOR_MEMORIES).upsert(payload)
            Log.d(TAG, "Stub saveMemory prepared for client=$client, payload=${payload.category}")
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: Exception) {
            Log.w(TAG, "Supabase saveMemory failed (${ex::class.simpleName}).")
            Result.failure(ex)
        }
    }

    /**
     * Stub: Fetches tutor memories from Supabase (`tutor_memories` table).
     * TODO: Scope queries by authenticated user ID once Supabase Auth is enabled.
     */
    suspend fun fetchMemories(): Result<List<RemoteTutorMemory>> = withContext(Dispatchers.IO) {
        if (getOrCreateClient() == null) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
        }

        try {
            // Stub — replace with:
            // val rows = client.from(TABLE_TUTOR_MEMORIES).select().decodeList<RemoteTutorMemory>()
            Result.success(emptyList())
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: Exception) {
            Log.w(TAG, "Supabase fetchMemories failed (${ex::class.simpleName}).")
            Result.failure(ex)
        }
    }

    /**
     * Stub: Saves isolated language progress (CEFR level, XP, streak) to Supabase (`language_progress` table).
     * TODO: Create table + RLS policies in Supabase before enabling cloud writes.
     */
    suspend fun saveLanguageProgress(language: UserLanguageEntity): Result<Unit> = withContext(Dispatchers.IO) {
        val client = getOrCreateClient()
            ?: return@withContext Result.failure(IllegalStateException("Supabase is not configured."))

        try {
            val payload = RemoteLanguageProgress(
                languageCode = language.code,
                cefrLevel = language.cefrLevel,
                xpTotal = language.xpTotal,
                streakDays = language.streakDays,
                lastActiveDate = language.lastActiveDate,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            // Stub — keep local Room as source of truth until schema & auth are finalized:
            // client.from(TABLE_LANGUAGE_PROGRESS).upsert(payload)
            Log.d(TAG, "Stub saveLanguageProgress prepared for client=$client, lang=${payload.languageCode}")
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: Exception) {
            Log.w(TAG, "Supabase saveLanguageProgress failed (${ex::class.simpleName}).")
            Result.failure(ex)
        }
    }

    /**
     * Stub: Fetches isolated progress for a specific language code.
     * TODO: Scope queries by authenticated user ID once Supabase Auth is enabled.
     */
    suspend fun fetchLanguageProgress(languageCode: String): Result<RemoteLanguageProgress?> =
        withContext(Dispatchers.IO) {
            if (getOrCreateClient() == null) {
                return@withContext Result.failure(IllegalStateException("Supabase is not configured."))
            }

            try {
                // Stub — replace with filtered Postgrest select on TABLE_LANGUAGE_PROGRESS.
                Log.d(TAG, "Stub fetchLanguageProgress requested for lang=$languageCode")
                Result.success(null)
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                Log.w(TAG, "Supabase fetchLanguageProgress failed (${ex::class.simpleName}).")
                Result.failure(ex)
            }
        }

    suspend fun close() {
        cachedClient?.close()
        cachedClient = null
    }

    companion object {
        private const val TAG = "SupabaseRepository"

        const val TABLE_TUTOR_MEMORIES = "tutor_memories"
        const val TABLE_LANGUAGE_PROGRESS = "language_progress"

        private const val PLACEHOLDER_URL = "SUPABASE_URL_DEFAULT_VALUE"
        private const val PLACEHOLDER_ANON_KEY = "SUPABASE_ANON_KEY_DEFAULT_VALUE"

        fun isCredentialsConfigured(
            url: String = BuildConfig.SUPABASE_URL,
            anonKey: String = BuildConfig.SUPABASE_ANON_KEY,
        ): Boolean {
            val cleanUrl = url.trim()
            val cleanKey = anonKey.trim()
            return cleanUrl.startsWith("https://", ignoreCase = true) &&
                !cleanUrl.equals(PLACEHOLDER_URL, ignoreCase = true) &&
                cleanKey.isNotEmpty() &&
                !cleanKey.equals(PLACEHOLDER_ANON_KEY, ignoreCase = true) &&
                !cleanKey.startsWith("YOUR_", ignoreCase = true)
        }
    }
}

@Serializable
data class RemoteTutorMemory(
    @SerialName("local_id") val localId: Long? = null,
    val content: String,
    val category: String,
    @SerialName("study_language_code") val studyLanguageCode: String,
    @SerialName("created_at_epoch_ms") val createdAtEpochMs: Long,
)

@Serializable
data class RemoteLanguageProgress(
    @SerialName("language_code") val languageCode: String,
    @SerialName("cefr_level") val cefrLevel: String,
    @SerialName("xp_total") val xpTotal: Int,
    @SerialName("streak_days") val streakDays: Int,
    @SerialName("last_active_date") val lastActiveDate: String? = null,
    @SerialName("updated_at_epoch_ms") val updatedAtEpochMs: Long,
)
