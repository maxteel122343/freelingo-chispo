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

## AI Integration Note

Because Firebase setup was declined for this build, live Gemini AI is not connected yet. All AI tutor interactions currently route through `TutorAiRepository` using a clearly labeled offline sample implementation (`LocalPlaceholderTutorAiRepository`). To connect live Gemini responses later, enable Firebase AI Logic and bind a Gemini-backed implementation of `TutorAiRepository`.

## Tech Stack

- Kotlin + Jetpack Compose (Material 3)
- AGP `9.1.1` (built-in Kotlin) + KSP `2.3.6`
- Navigation Compose (`@Serializable` type-safe routes) with adaptive `NavigationBar` / `NavigationRail`
- Room `2.7.1`, DataStore `1.1.4`, Kotlin Coroutines, Kotlinx Serialization
- Bundled local fonts: Space Grotesk, Plus Jakarta Sans, JetBrains Mono
- Custom adaptive launcher icon and generated Chispa artwork
