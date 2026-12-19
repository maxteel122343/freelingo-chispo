package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.example.data.local.TutorMemoryEntity
import com.example.data.local.UserLanguageEntity
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class AuthUser(
    val id: String,
    val email: String?,
)

sealed interface AuthUiState {
    data object NotConfigured : AuthUiState
    data object Loading : AuthUiState
    data object SignedOut : AuthUiState
    data class SignedIn(val user: AuthUser) : AuthUiState
}

/**
 * Real Supabase Auth + Postgrest repository for optional cloud sync.
 *
 * Security & offline-first rules:
 * - Reads `SUPABASE_URL` and `SUPABASE_ANON_KEY` from `BuildConfig` (injected from AI Studio
 *   Secrets panel / `.env`). NEVER ship a `service_role` key in the Android app.
 * - All Postgrest reads/writes are scoped to `user_id = currentUser.id`, matching the
 *   RLS policies defined in `supabase/schema.sql`.
 * - Room remains the primary offline source of truth; cloud errors never break local usage.
 */
class SupabaseRepository(
    private val supabaseUrl: String = BuildConfig.SUPABASE_URL,
    private val supabaseAnonKey: String = BuildConfig.SUPABASE_ANON_KEY,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val isConfigured: Boolean
        get() = isCredentialsConfigured(supabaseUrl, supabaseAnonKey)

    private val _authState = MutableStateFlow<AuthUiState>(
        if (isConfigured) AuthUiState.Loading else AuthUiState.NotConfigured,
    )
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private var cachedClient: SupabaseClient? = null

    init {
        if (isConfigured) {
            observeSession()
        }
    }

    private fun observeSession() {
        val client = getOrCreateClient() ?: return
        scope.launch {
            try {
                client.auth.sessionStatus.collect { status ->
                    _authState.value = when (status) {
                        is SessionStatus.Authenticated -> {
                            val user = status.session.user
                            if (user != null) {
                                AuthUiState.SignedIn(AuthUser(id = user.id, email = user.email))
                            } else {
                                AuthUiState.SignedOut
                            }
                        }
                        is SessionStatus.NotAuthenticated -> AuthUiState.SignedOut
                        is SessionStatus.Initializing -> AuthUiState.Loading
                        is SessionStatus.RefreshFailure -> AuthUiState.SignedOut
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                Log.w(TAG, "Failed observing Supabase session (${ex::class.simpleName}).")
                _authState.value = AuthUiState.SignedOut
            }
        }
    }

    private fun getOrCreateClient(): SupabaseClient? {
        if (!isConfigured) return null
        return cachedClient ?: synchronized(this) {
            cachedClient ?: createSupabaseClient(
                supabaseUrl = supabaseUrl.trim(),
                supabaseKey = supabaseAnonKey.trim(),
            ) {
                install(Auth)
                install(Postgrest)
            }.also { cachedClient = it }
        }
    }

    fun currentUserId(): String? = (authState.value as? AuthUiState.SignedIn)?.user?.id

    suspend fun signInWithEmail(email: String, password: String): Result<AuthUser> =
        withContext(Dispatchers.IO) {
            val client = getOrCreateClient()
                ?: return@withContext Result.failure(IllegalStateException("Supabase não configurado."))
            val cleanEmail = email.trim()
            if (cleanEmail.isEmpty() || password.length < 6) {
                return@withContext Result.failure(
                    IllegalArgumentException("Informe um e-mail válido e senha com ao menos 6 caracteres."),
                )
            }
            try {
                client.auth.signInWith(Email) {
                    this.email = cleanEmail
                    this.password = password
                }
                val user = client.auth.currentUserOrNull()
                    ?: return@withContext Result.failure(IllegalStateException("Não foi possível carregar o usuário."))
                val authUser = AuthUser(id = user.id, email = user.email)
                _authState.value = AuthUiState.SignedIn(authUser)
                Result.success(authUser)
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                Log.w(TAG, "Supabase signIn failed (${ex::class.simpleName}).")
                Result.failure(Exception(friendlyAuthError(ex.message, isSignUp = false)))
            }
        }

    suspend fun signUpWithEmail(email: String, password: String): Result<AuthUser?> =
        withContext(Dispatchers.IO) {
            val client = getOrCreateClient()
                ?: return@withContext Result.failure(IllegalStateException("Supabase não configurado."))
            val cleanEmail = email.trim()
            if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
                return@withContext Result.failure(IllegalArgumentException("Informe um e-mail válido."))
            }
            if (password.length < 6) {
                return@withContext Result.failure(IllegalArgumentException("A senha deve ter pelo menos 6 caracteres."))
            }
            try {
                client.auth.signUpWith(Email) {
                    this.email = cleanEmail
                    this.password = password
                }
                val user = client.auth.currentUserOrNull()
                if (user != null) {
                    val authUser = AuthUser(id = user.id, email = user.email)
                    _authState.value = AuthUiState.SignedIn(authUser)
                    Result.success(authUser)
                } else {
                    // Email confirmation may be enabled in the Supabase dashboard.
                    Result.success(null)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                Log.w(TAG, "Supabase signUp failed (${ex::class.simpleName}).")
                Result.failure(Exception(friendlyAuthError(ex.message, isSignUp = true)))
            }
        }

    suspend fun signOut(): Result<Unit> = withContext(Dispatchers.IO) {
        val client = getOrCreateClient() ?: return@withContext Result.success(Unit)
        try {
            client.auth.signOut()
            _authState.value = AuthUiState.SignedOut
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: Exception) {
            Log.w(TAG, "Supabase signOut failed (${ex::class.simpleName}).")
            Result.failure(ex)
        }
    }

    suspend fun saveMemory(memory: TutorMemoryEntity): Result<Unit> = withContext(Dispatchers.IO) {
        val client = getOrCreateClient()
            ?: return@withContext Result.failure(IllegalStateException("Supabase não configurado."))
        val userId = currentUserId()
            ?: return@withContext Result.failure(IllegalStateException("Faça login para sincronizar memórias."))

        try {
            val payload = RemoteTutorMemory(
                userId = userId,
                localId = memory.id,
                content = memory.content.trim(),
                category = memory.category,
                studyLanguageCode = memory.studyLanguageCode,
                createdAtEpochMs = memory.createdAt,
            )
            client.from(TABLE_TUTOR_MEMORIES).upsert(payload) {
                onConflict = "user_id,study_language_code,content"
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: Exception) {
            Log.w(TAG, "Supabase saveMemory failed (${ex::class.simpleName}).")
            Result.failure(ex)
        }
    }

    suspend fun deleteMemoryByContent(
        content: String,
        studyLanguageCode: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val client = getOrCreateClient()
            ?: return@withContext Result.failure(IllegalStateException("Supabase não configurado."))
        val userId = currentUserId()
            ?: return@withContext Result.failure(IllegalStateException("Usuário não autenticado."))

        try {
            client.from(TABLE_TUTOR_MEMORIES).delete {
                filter {
                    eq("user_id", userId)
                    eq("study_language_code", studyLanguageCode)
                    eq("content", content)
                }
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: Exception) {
            Log.w(TAG, "Supabase deleteMemory failed (${ex::class.simpleName}).")
            Result.failure(ex)
        }
    }

    suspend fun fetchMemories(): Result<List<RemoteTutorMemory>> = withContext(Dispatchers.IO) {
        val client = getOrCreateClient()
            ?: return@withContext Result.failure(IllegalStateException("Supabase não configurado."))
        val userId = currentUserId()
            ?: return@withContext Result.failure(IllegalStateException("Usuário não autenticado."))

        try {
            val rows = client.from(TABLE_TUTOR_MEMORIES)
                .select {
                    filter {
                        eq("user_id", userId)
                    }
                }
                .decodeList<RemoteTutorMemory>()
            Result.success(rows)
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: Exception) {
            Log.w(TAG, "Supabase fetchMemories failed (${ex::class.simpleName}).")
            Result.failure(ex)
        }
    }

    suspend fun saveLanguageProgress(language: UserLanguageEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            val client = getOrCreateClient()
                ?: return@withContext Result.failure(IllegalStateException("Supabase não configurado."))
            val userId = currentUserId()
                ?: return@withContext Result.failure(IllegalStateException("Usuário não autenticado."))

            try {
                val payload = RemoteLanguageProgress(
                    userId = userId,
                    languageCode = language.code,
                    cefrLevel = language.cefrLevel,
                    xpTotal = language.xpTotal,
                    streakDays = language.streakDays,
                    lastActiveDate = language.lastActiveDate,
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
                client.from(TABLE_LANGUAGE_PROGRESS).upsert(payload) {
                    onConflict = "user_id,language_code"
                }
                Result.success(Unit)
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                Log.w(TAG, "Supabase saveLanguageProgress failed (${ex::class.simpleName}).")
                Result.failure(ex)
            }
        }

    suspend fun fetchAllLanguageProgress(): Result<List<RemoteLanguageProgress>> =
        withContext(Dispatchers.IO) {
            val client = getOrCreateClient()
                ?: return@withContext Result.failure(IllegalStateException("Supabase não configurado."))
            val userId = currentUserId()
                ?: return@withContext Result.failure(IllegalStateException("Usuário não autenticado."))

            try {
                val rows = client.from(TABLE_LANGUAGE_PROGRESS)
                    .select {
                        filter {
                            eq("user_id", userId)
                        }
                    }
                    .decodeList<RemoteLanguageProgress>()
                Result.success(rows)
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                Log.w(TAG, "Supabase fetchAllLanguageProgress failed (${ex::class.simpleName}).")
                Result.failure(ex)
            }
        }

    suspend fun fetchLanguageProgress(languageCode: String): Result<RemoteLanguageProgress?> =
        withContext(Dispatchers.IO) {
            val client = getOrCreateClient()
                ?: return@withContext Result.failure(IllegalStateException("Supabase não configurado."))
            val userId = currentUserId()
                ?: return@withContext Result.failure(IllegalStateException("Usuário não autenticado."))

            try {
                val row = client.from(TABLE_LANGUAGE_PROGRESS)
                    .select {
                        filter {
                            eq("user_id", userId)
                            eq("language_code", languageCode)
                        }
                    }
                    .decodeSingleOrNull<RemoteLanguageProgress>()
                Result.success(row)
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                Log.w(TAG, "Supabase fetchLanguageProgress failed (${ex::class.simpleName}).")
                Result.failure(ex)
            }
        }

    suspend fun close() {
        scope.cancel()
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

        private fun friendlyAuthError(raw: String?, isSignUp: Boolean): String {
            val lower = raw.orEmpty().lowercase()
            return when {
                "invalid login" in lower || "invalid credentials" in lower ->
                    "E-mail ou senha incorretos."
                "already registered" in lower || "user already exists" in lower ->
                    "Este e-mail já está cadastrado. Tente entrar."
                "network" in lower || "timeout" in lower || "unable to resolve" in lower ->
                    "Sem conexão com o servidor. Você pode continuar offline."
                "email not confirmed" in lower ->
                    "Confirme seu e-mail antes de entrar."
                isSignUp -> "Não foi possível criar a conta. Verifique seus dados."
                else -> "Não foi possível entrar agora. Tente novamente ou continue offline."
            }
        }
    }
}

@Serializable
data class RemoteTutorMemory(
    @SerialName("user_id") val userId: String? = null,
    @SerialName("local_id") val localId: Long? = null,
    val content: String,
    val category: String,
    @SerialName("study_language_code") val studyLanguageCode: String,
    @SerialName("created_at_epoch_ms") val createdAtEpochMs: Long,
)

@Serializable
data class RemoteLanguageProgress(
    @SerialName("user_id") val userId: String? = null,
    @SerialName("language_code") val languageCode: String,
    @SerialName("cefr_level") val cefrLevel: String,
    @SerialName("xp_total") val xpTotal: Int,
    @SerialName("streak_days") val streakDays: Int,
    @SerialName("last_active_date") val lastActiveDate: String? = null,
    @SerialName("updated_at_epoch_ms") val updatedAtEpochMs: Long,
)
