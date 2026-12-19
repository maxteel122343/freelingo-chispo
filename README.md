# Chispa (Android + Web PWA)

Native Kotlin / Jetpack Compose language tutor paired with a companion Next.js PWA in `/web`, sharing the same **Qwen** prompt contract (`[CORREÇÃO]`, `[ROAST]`, `[DESAFIO]`) and **Supabase** backend schema.

## Highlights

- **Voice-First Coaching + Modo Conversa Contínua**: Animated Chispa mascot with **Hold to Speak** mode and an optional **Modo Conversa** toggle (persisted in DataStore). When enabled, the mic stays active with a pulsing red indicator and waveform, automatically submits after ~1.8s of silence, reopens after Chispa finishes speaking (TTS), and supports instant barge-in interruption.
- **20 Target Languages (Isolated Progress)**: Canonical default `en-GB` (with `en-US` and 18 other languages). Each language tracks isolated study plans, lessons, flashcards, conversations, XP, and streaks.
- **Offline-First + Supabase Auth & Sync**: Room + DataStore remain the local source of truth. When signed in with Supabase Auth (email + password) in **Settings → Conta e Sincronização**, `tutor_memories` and `language_progress` sync automatically without breaking offline mode.
- **Structured Tutor Feedback**: Every turn returns **Correction**, **Roast**, and **Next Challenge** tuned to CEFR level (`A1`–`C2`) and Roast Intensity (`Playful`, `Spicy`, `Surgical`).
- **Companion Web PWA (`/web`)**: Next.js 15 App Router PWA sharing the same Supabase tables and Qwen response format, featuring login/sign-up, text chat (via server-side `/api/chat`), basic **Web Speech API** voice input/output + continuous toggle, progress view, and memories management.

## Secrets & Backend Setup

### 1. Supabase database schema
Run `supabase/schema.sql` in your Supabase project's **SQL Editor** to create `tutor_memories` and `language_progress` with **Row Level Security (RLS)** enabled so every user only accesses their own data.

### 2. Android secrets (AI Studio Secrets panel)
Open the **Secrets panel in AI Studio** and configure:
- `QWEN_API_KEY`: Bearer token for `https://api.uncensoredllm.ai/v1/chat/completions` (`qwen4-35b-a3b-uncensored`). If omitted, Chispa automatically falls back to `LocalPlaceholderTutorAiRepository`.
- `SUPABASE_URL`: Your Supabase project URL (`https://<ref>.supabase.co`).
- `SUPABASE_ANON_KEY`: Your Supabase **public anon key** (never use `service_role` in Android or web clients).

Secrets are injected into `.env` and exposed via `BuildConfig` using the Secrets Gradle Plugin. Placeholder defaults live in `.env.example`.

## Running the Web Version (`/web`)

```bash
cd web
cp .env.example .env.local
# Fill in server-only QWEN_API_KEY, NEXT_PUBLIC_SUPABASE_URL, and NEXT_PUBLIC_SUPABASE_ANON_KEY
npm install
npm run dev
```

On the web app, `QWEN_API_KEY` stays strictly server-side inside `/web/src/app/api/chat/route.ts`. When omitted, the web app also falls back to offline example responses.

## Tech Stack

- **Android**: Kotlin, Jetpack Compose (Material 3), AGP `9.1.1`, KSP `2.3.6`, Secrets Gradle Plugin `2.0.1`, Room `2.7.1`, DataStore `1.1.4`, Navigation Compose, Ktor `3.2.2`, Supabase Kotlin `3.2.0` (`auth-kt` + `postgrest-kt`)
- **Web (`/web`)**: Next.js `15`, React `19`, TypeScript, Tailwind CSS `4`, `@supabase/supabase-js`, Web Speech API, PWA manifest + service worker
- **Database**: Shared RLS-protected Supabase schema in `supabase/schema.sql`
