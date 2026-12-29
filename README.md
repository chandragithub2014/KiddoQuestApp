# KiddoQuest (Native Android)

A 100% offline, ad-free, registration-free **Native Android** educational adventure game for children aged 4+ (LKG, UKG, Grade 1, and Grade 2), built with **Kotlin**, **Jetpack Compose**, **Hilt**, **Room**, **Preferences DataStore**, **Navigation Compose**, and a dedicated 60fps Android `SurfaceView` game-rendering layer.

---

## Opening, Testing & Building in Android Studio

1. Open this repository root directory in **Android Studio Ladybug (2024.2) or newer** with **JDK 17** and **Android SDK 35** installed.
2. Allow Gradle Sync to resolve dependencies from `gradle/libs.versions.toml` (Gradle 8.9, AGP 8.7.2, Kotlin 2.0.21).
3. **Run all JVM unit tests across all modules:**
   ```bash
   ./gradlew testDebugUnitTest
   ```
4. **Install & run Debug build on emulator or Android device (API 24+):**
   ```bash
   ./gradlew :app:installDebug
   ```
5. **Run Android instrumented smoke tests (device/emulator connected):**
   ```bash
   ./gradlew :app:connectedDebugAndroidTest
   ```
6. **Build minified Release APK / AAB (with R8 & resource shrinking):**
   ```bash
   ./gradlew :app:assembleRelease
   ./gradlew :app:bundleRelease
   ```
   *(Configure your release keystore in Android Studio via **Build → Generate Signed App Bundle / APK** before Play Store distribution.)*

---

## Module Architecture (17 Gradle Modules)

- `:app` — Application entry (`KidsLearningAdventureApp`), `MainActivity` (audio resume/pause lifecycle), `MainAppViewModel`, `AdventureNavHost` (all 12 levels + saved painting replay + daily playtime limit overlay), R8 rules, launcher icons
- `:core:common` — Coroutine dispatcher qualifiers & game engine contracts
- `:core:ui` — Child-friendly Material 3 theme, 3D beveled buttons, owl mascot Canvas, reusable educational UI components
- `:core:database` — Offline Room database v2 (`MIGRATION_1_2`, 7 tables including `coloring_artworks`), atomic transaction runner, and centrally configurable 12-level seed data
- `:core:datastore` — Preferences DataStore (voice, music, SFX, volumes, daily playtime limit, automatic midnight rollover)
- `:core:audio` — Offline Android `TextToSpeech` (`!isNetworkConnectionRequired` + API 30+ `TTS_SERVICE` query), pure PCM `OfflineSoundSynthesizer`, and looping `OfflineBackgroundMusicPlayer`
- `:core:game` — 60fps lifecycle-aware Android `SurfaceView` engine (`GameSurfaceHost`, `AdventureGameSurfaceView`, `ParticleBurstSystem`)
- `:domain` — Pure Kotlin domain models, repositories, use cases, `LevelManager`, `EducationalSessionEngine`, `QuestionPoolSelector`, and all 6 question generators (including `NumberSequenceGenerator`)
- `:data` — Atomic Room + DataStore repository implementations
- `:feature:home` — Animated Splash screen and Home screen
- `:feature:adventure` — Illustrated 12-level winding Adventure Map and Common Level Result screen
- `:feature:education` — Offline Canvas illustrations (`KidIllustrations`) and playable screens for Levels 2, 4, 6, 8, 10, and 12 (Number Sequence)
- `:feature:arcade` — 60fps `SurfaceView` arcade games for Level 1 (Target Shooting) and Level 7 (Balloon Shooting)
- `:feature:puzzle` — 60fps `SurfaceView` 6×10 falling-block puzzle game for Level 3 (Color Block Matching)
- `:feature:racing` — 60fps pseudo-3D `SurfaceView` racing games for Level 5 (Car Racing) and Level 9 (Bike Racing)
- `:feature:coloring` — Level 11 (Coloring Adventure) reusable guided painting engine, custom layered Android `View` canvas, 6 offline illustrations, local draft persistence, and PNG artwork export
- `:feature:rewards` — Star Bank, Grand Adventure Trophy showcase, Achievement Badges, Saved Paintings Art Gallery, and Level Star Shelf
- `:feature:parental` — Randomized adult math gate, Parent Dashboard (KPIs, Educational Scores, Recent Activity, Audio & Voice, Daily Playtime Limit, Reset Progress), and child-safe `PlaytimeBreakScreen`

---

## Automated Test Suite Index

| Module | Test Class | Coverage |
|---|---|---|
| `:core:database` | `DefaultDatabaseSeedTest` | All 12 level thresholds, Level 1 default unlock & 7 achievements |
| `:domain` | `ObserveAdventureOverviewUseCaseTest` | Star totals, completion counts & active level calculation |
| `:domain` | `LevelManagerTest` | Passing/failing rules, star scoring, race ranks, replays & achievements |
| `:domain` | `AdventureEndToEndProgressionTest` | Full 12-level progression, best race-rank preservation & parental reset |
| `:domain` | `QuestionPoolSelectorTest` | No-repeat history filtering & pool exhaustion reset |
| `:domain` | `EducationalSessionEngineTest` | Session lifecycle, scoring, attempt persistence & retry freshness |
| `:domain` | `EducationalQuestionGeneratorsTest` | Educational generators (Levels 2, 4, 6, 8, 10) |
| `:domain` | `NumberSequenceGeneratorTest` | +5 / +10 skip-counting validity, 1–100 bounds & progressive blanks (L12) |
| `:feature:arcade` | `ArcadeSimulationsTest` | Target Shooting (L1) & Balloon Shooting (L7) gameplay & win rules |
| `:feature:puzzle` | `ColorBlockSimulationTest` | 4+ horizontal/vertical matches, cascades & 500-point goal (L3) |
| `:feature:racing` | `RacingSimulationTest` | Car (L5) & Bike (L9) steering, boost stars, obstacles & Top-3 ranking |
| `:feature:coloring` | `ColoringEngineTest` | Hit-testing zOrder, fill/brush/eraser validation, state serializer & scene rotation (L11) |
| `:feature:parental` | `ParentalChallengeGeneratorTest` | Randomized math gate accuracy & daily playtime limit boundaries |
| `:app` | `AppRoutesTest` | Navigation route formatting for play, coloring replay & result screens |
| `:app` (androidTest) | `AdventureAppSmokeTest` | Zero-permission offline verification & Splash → Home launch smoke test |

---

## Offline & Child-Safety Verification Checklist

- Zero `INTERNET`, `ACCESS_NETWORK_STATE`, `CAMERA`, `RECORD_AUDIO`, or location permissions in `AndroidManifest.xml`
- Zero ads, zero in-app purchases, zero accounts/registration, zero external links on child screens
- 100% local persistence (Room + Preferences DataStore) and 100% offline illustrations, PCM sound effects, PCM background music, and offline-preferred Android TTS
- Verified in Airplane Mode: Splash → Home → Adventure Map → Levels 1–12 → Common Result → Rewards & Art Gallery → Parental Dashboard → Reset

---

## Development Progress Checklist

- [x] **Milestone 1 – Project Foundation**
- [x] **Milestone 2 – Adventure Map, LevelManager & Common Level Result Screen**
- [x] **Milestone 3 – Common Educational Engine & Offline Voice/Audio Layer**
- [x] **Milestone 4 – Educational Levels (Levels 2, 4, 6, 8, 10)**
- [x] **Milestone 5 – Arcade Shooting Games (Levels 1 & 7)**
- [x] **Milestone 6 – Puzzle & Racing Games (Levels 3, 5 & 9)**
- [x] **Milestone 7 – Rewards, Playtime Enforcement & Full Parent Dashboard**
- [x] **Milestone 8 – Full Testing, Offline Verification & Release Hardening**
