# Chispa (Android)

Native Kotlin and Jetpack Compose rewrite of the FreeLingo / Chispa language tutor.

## Highlights

- **Voice-First Coaching**: Warm sunlit cream interface featuring the animated Chispa mascot, a prominent **Hold to Speak** button with Android `SpeechRecognizer`, `TextToSpeech` playback with instant barge-in interruption, and a discreet **Type** fallback.
- **20 Target Languages (Isolated Progress)**: Canonical default `en-GB` (with `en-US` and 18 other languages supported). Each language maintains isolated study plans, lessons, flashcards, conversations, XP, and streaks.
- **Structured Tutor Feedback**: Every turn returns **Correction**, **Roast**, and **Next Challenge** tuned to the active CEFR level (`A1`–`C2`) and Roast Intensity (`Playful`, `Spicy`, `Surgical`).
- **Study Plan & 50 Speaking Situations**: Deterministic CEFR lesson tracks, an adaptive 12-question Placement Test, and 50 searchable real-life roleplay situations that launch straight into voice practice.
- **SM-2 Spaced Repetition Flashcards**: Flip-card review with exact SM-2 interval scheduling (`Again`, `Hard`, `Good`, `Easy`), searchable library, manual creation, pause/resume, deletion, and sample card generation.
- **Global Tutor Memories**: Cross-language coaching notes (recurring errors, topics, progress notes, preferences) stored locally alongside user preferences.
- **Local Persistence**: All records are stored on-device with **Room** (`SQLite` + KSP) and user settings with **DataStore**.

## AI & Cloud Configuration

- **Qwen AI Tutor (`QwenTutorAiRepository`)**: Calls the OpenAI-compatible endpoint (`https://api.uncensoredllm.ai/v1/chat/completions`, model `qwen4-35b-a3b-uncensored`) with a dynamic system prompt (target/native language, CEFR level, roast intensity, active situation, and latest tutor memories) using the `[CORREÇÃO] ... [ROAST] ... [DESAFIO] ...` format.
- **How to configure secrets**: Open the **Secrets panel in AI Studio** and add `QWEN_API_KEY` (and optionally `SUPABASE_URL` / `SUPABASE_ANON_KEY`). Values are injected into `.env` and exposed via `BuildConfig` using the Secrets Gradle Plugin. Do **not** hardcode keys or commit `.env` (`.env.example` contains placeholder names only).
- **Offline fallback**: When `QWEN_API_KEY` is missing/placeholder, or when the device is offline or the API returns an error, Chispa automatically falls back to `LocalPlaceholderTutorAiRepository`. Room + DataStore remain the local source of truth.
- **Supabase Skeleton (`SupabaseRepository`)**: Prepared with stub methods for saving/fetching tutor memories and language progress (not yet wired to UI screens). Never place a Supabase `service_role` key in the Android app.

## Tech Stack

- Kotlin + Jetpack Compose (Material 3)
- AGP `9.1.1` (built-in Kotlin) + KSP `2.3.6` + Secrets Gradle Plugin `2.0.1`
- Navigation Compose (`@Serializable` type-safe routes) with adaptive `NavigationBar` / `NavigationRail`
- Room `2.7.1`, DataStore `1.1.4`, Kotlin Coroutines, Kotlinx Serialization
- Ktor Client `3.2.2` (`android` engine + `content-negotiation`), Supabase Kotlin `3.2.0` (`postgrest-kt`)
- Bundled local fonts: Space Grotesk, Plus Jakarta Sans, JetBrains Mono
- Custom adaptive launcher icon and generated Chispa artwork
