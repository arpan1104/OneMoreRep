# One More Rep (`com.jimmyjim.ironsync`)

**Fast, local-first native Android PR tracker, anatomical strength visualizer, and small-crew training companion.**

Built with **Kotlin · Jetpack Compose · Room (SQLite WAL + FTS4) · Haze Frosted Glass · Supabase (Auth, Postgrest, Realtime, Storage & Edge Functions)** for lifters and small training crews.

| Metric | Value |
| :--- | :--- |
| **Latest Release** | [**v1.0.16 *(Public APK Download)* → GitHub Releases**](https://github.com/arpan1104/OneMoreRep/releases/latest) |
| **User Capacity** | **30** registered cloud accounts max (unlimited offline mode) |
| **Package ID** | `com.jimmyjim.ironsync` |
| **Android Support** | Android 8.0 Oreo+ (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`) |
| **Offline Database** | **5,632** pre-seeded exercises · **341** bundled illustrations · Room **v8** |
| **Strength Tier Catalog** | **21-step** ranked ladder across **7** muscle groups (**5,637** calibrated lift mappings) |
| **Author** | Arpan Suryawanshi |

---

## Table of Contents

- [Screenshots](#screenshots)
- [Architecture Overview](#architecture-overview)
- [Key Features](#key-features)
- [Project Structure](#project-structure)
- [Tech Stack](#tech-stack)
- [Release History](#release-history)
- [Local Development & Build Setup](#local-development--build-setup)
- [Supabase Backend & OTA Updates](#supabase-backend--ota-updates)
- [Unit Tests](#unit-tests)

---

## Screenshots

| Home Dashboard | Body Map — Strength Tiers | Body Map — Red Heatmap |
| :---: | :---: | :---: |
| <img src="docs/screenshots/01-home-dashboard.jpg" alt="Home Dashboard with weight goal line, key lifts, and frosted glass bottom bar" width="240" /> | <img src="docs/screenshots/02-body-map-tiers.jpg" alt="Anatomical Body Map showing 21-step Strength Tiers and rank crests" width="240" /> | <img src="docs/screenshots/03-body-map-heatmap.jpg" alt="Anatomical Body Map showing bodyweight-scaled red strength heatmap" width="240" /> |
| **Home · Weight Goal · Key Lifts** | **21-Step Ranked Strength Tiers** | **Bodyweight-Scaled Red Heatmap** |

| PR Progression Graph | 5,632+ Offline Exercises | Crew Strength Leaderboard |
| :---: | :---: | :---: |
| <img src="docs/screenshots/04-pr-progression.jpg" alt="Exercise PR Progression chart, logged entries with edit/delete, and exercise details" width="240" /> | <img src="docs/screenshots/05-exercise-library.jpg" alt="5,632 offline exercises searchable by muscle group and equipment with illustrations" width="240" /> | <img src="docs/screenshots/06-crew-leaderboard.jpg" alt="Crew Full-Body Strength Leaderboard ranked on common exercises" width="240" /> |
| **1RM Curve & Entry History** | **Offline Library & Vector Art** | **Common-Lift Crew Leaderboard** |

---

## Architecture Overview

**One More Rep** is designed around **0 ms local UI latency** in the gym. Every read, search query, PR log, edit, deletion, and tier calculation runs directly against on-device Room SQLite in WAL mode, while `SyncManager` and `WorkManager` synchronize pending changes and deletes (`pending_deletes`) asynchronously to Supabase.

```mermaid
flowchart LR
    UI["Jetpack Compose UI (Home · PRs · Lifts · Crew · Settings)"] --> VM["MainViewModel (StateFlow + Dispatchers.Default)"]
    VM --> Repo["GymRepository"]
    VM --> Session["UserSessionManager (SharedPreferences + Auth)"]
    Repo --> Room["Room SQLite (WAL · v8 · FTS4)"]
    Session --> Room
    Repo --> Sync["SyncManager (WorkManager + Mutex Outbox)"]
    Sync <--> Supa["Supabase (Postgrest · Auth · Realtime · Storage · Edge Functions)"]
    UI --> Cred["Android Credential Manager (Google One-Tap + OAuth)"]
    Cred --> Session
```

---

## Key Features

### 1. Home Dashboard
- **Body Weight & Target Tracking**: Displays latest body weight, change delta, interactive trend line chart (`1M` / `3M` / `1Y` / `All`) with a visual **Goal Weight threshold line**, and editable/deletable weigh-in history with instant **Undo**.
- **Customizable Key Lifts**: 2×2 configurable Key Lifts grid with exercise illustrations; tapping any lift opens its interactive **PR Progression Graph Sheet** (`1RM`, weight, reps, and exercise details) directly over Home.
- **Body Measurements Card**: Quick status card below Key Lifts tracking latest site measurements and % growth rate, linking directly to the Body Measurements map.
- **Recent PRs Feed & Refresh**: Configurable (`4`, `8`, or `12`) recent lifts feed, top-right status-tinted sync badge, and pull-to-refresh / manual refresh controls.

### 2. Personal Records, Growth & Strength Tier Body Maps
- **My PRs & History**: PR entries grouped by muscle group with filter chips, search, **edit PR log** (weight, reps, date, note), and **delete with Snackbar Undo**.
- **Anatomical Strength Body Map (Dual Mode)**:
  - **Red Heat-Map Mode**: 14 front/back anatomical vector muscle regions scaled on a wide red intensity spectrum relative to user body weight, showing % strength growth over customizable date ranges (`7D`, `30D`, `90D`, `1Y`, `All`, or `Custom` date range).
  - **Strength Tier Mode**: Toggleable overlay coloring **Chest, Back, Legs, Shoulders, Biceps, Triceps, and Core** across a 21-division ranked ladder (**Wood I–III** → **Bronze I–III** → **Silver I–III** → **Gold I–III** → **Platinum I–III** → **Diamond I–III** → **Mythic I–III**) with Valorant-inspired custom vector rank badges and Full-Body aggregate rank displayed on user profiles.
- **Exercise Difficulty Normalization**: Estimates 1RM (Epley, Brzycki, or Lombardi), normalizes each lift by exercise difficulty factor `k` (`score = 1RM / k`) rather than raw body weight, and maps per-group calibrated `floorKg`–`capKg` thresholds via [`muscle_tier_config.json`](app/src/main/resources/muscle_tier_config.json).
- **Body Measurements Map**: Interactive 9-site anthropometric vector map tracking `cm` / `in` changes and weekly growth rate.

### 3. Exercises, Weekly Split & Quick Logger
- **5,632 Offline Exercises**: Seeded from `exercises.json` ordered by popularity, searchable via SQLite **FTS4** + typo-tolerant fuzzy matching (`ExerciseSearchMatcher`), body-part and equipment filters, plus 341 bundled illustrations.
- **Global Custom Exercises**: Custom exercises created by any user save locally and sync to Supabase (`custom_exercises`) so the entire crew can log against them.
- **Quick Log Sheet (`+`)**: Counter-based reps selector (`-` / direct input / `+`), live estimated 1RM preview, optional body-weight inclusion (`Added + BW`) for bodyweight movements, date picker, and note field.
- **Weekly Split & Reminders**: Mon–Sat split planner with daily in-app check-in popup (`Log PR` / `Later` / `No`, skipped on Sunday) and a scheduled **7:00 PM Mon–Sat** local reminder (`DailyPrReminderReceiver` + `AlarmManager`).

### 4. Crew Social, Comparison & Leaderboards
- **Instant Friend Discovery**: Search crew members by email (`search_crew_users_by_email` RPC) with optimistic add (search bar resets cleanly on add) and automatic default friend linking on signup (`handle_new_user` / `add_default_arpan_friend`).
- **Full Friend Data & Head-to-Head Comparison**: Inspect any friend's PRs, Key Lifts, Weight, Split, and Body Map, view **common lift comparisons** side-by-side (including common-lift Body Map comparison), tap exercises to inspect details, or log a competing PR directly from the comparison sheet.
- **Muscle & Full-Body Leaderboards**: Ranks crew members per muscle group (`Chest`, `Shoulder`, `Back`, `Bicep`, `Tricep`, `Leg`, `Abs`) and `Full Body` strictly across **common exercises**, listing the exact common lifts contributing to each score.

### 5. Customization, Performance Tiers & Frosted Glass Bottom Bar
- **4-Stage Performance Tiers**: `Performance` (instant draws), `Balanced` (smooth transitions & chart reveals), `Fidelity` *(default — sliding page transitions, springs, squash-and-stretch toggles)*, and `Liquid Glass` *(adds customizable Apple-style frosted bottom navigation bar powered by Haze blur & grain)*.
- **Bottom Bar Frosted Glass Studio**: Presets (`Apple Frost`, `iOS 26 Liquid`, `VisionOS Air`, `Clear Crystal`, `Smoked Graphite`, `Theme Ice`, and `Classic Liquid`) plus a collapsible **Advanced Settings** drawer for `Apple Squircle Corners`, `Lens Bezel Profile`, `Frost Opacity`, `Backdrop Blur Radius`, `Frosted Micro-Grain`, `Theme Color Tint`, `Specular Rim Catchlight`, `Diagonal Refraction Sheen`, and `Ambient Mesh Glow`.
- **Dynamic App Theme & Icon**: Bronze, Gold, Platinum, and custom HSV color wheel presets, plus 12 dynamic `activity-alias` launcher icons matching the chosen accent theme.
- **Excel Export (`.xlsx`)**: Pure Kotlin Office Open XML workbook generator (`ExcelWorkbookExporter`) exporting 5 worksheets (`Summary`, `Personal Records`, `All PR Entries`, `Body Weight`, `Body Measurements`).
- **Google Sign-In & Realtime OTA Updater**: Credential Manager native Google Sign-In + OAuth fallback, Supabase Realtime listeners, in-app APK updater (`AppUpdater` + `UpdateCheckWorker`) supporting public or email-targeted admin releases, plus admin-only **App Broadcasts**, **User Account Erasure** (`admin-delete-user` Edge Function), and **Database Usage Dashboard** (`500 MB` Postgres + `1 GB` Storage telemetry, category breakdowns, and free-tier runway forecast).

---

## Project Structure

```text
jimmyjim/
├── app/
│   ├── build.gradle.kts                # App module config, release signing, versionCode/Name
│   ├── proguard-rules.pro              # R8 minification & serialization keep rules
│   ├── schemas/                        # Exported Room JSON schemas (v1 – v8)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml     # Permissions, FileProvider, 12 launcher aliases, Boot receiver
│       │   ├── assets/
│       │   │   ├── exercises.json      # 5,632 pre-seeded offline exercises
│       │   │   ├── exercise_art_map.json
│       │   │   └── art/                # 341 bundled exercise illustrations
│       │   ├── resources/
│       │   │   └── muscle_tier_config.json # Tier divisions, group floors/caps, 5,637 lift weights (k)
│       │   └── java/com/jimmyjim/ironsync/
│       │       ├── AppContainer.kt     # Manual DI, cold-start auth recovery, Realtime startup
│       │       ├── IronSyncApp.kt      # Application subclass
│       │       ├── MainActivity.kt     # Pager tabs, Frosted/Sliding NavBar, Quick Log & Update UI
│       │       ├── data/
│       │       │   ├── GymRepository.kt
│       │       │   ├── config/         # MuscleTierConfigLoader
│       │       │   ├── local/          # IronSyncDatabase (v8), ExerciseAssetSeeder, 7 DAOs, 9 Entities
│       │       │   └── remote/         # SyncManager, UserSessionManager, AppUpdater, SupabaseProvider, DTOs
│       │       ├── domain/             # PrEngine, MuscleTierEngine, MuscleGrowthEngine,
│       │       │                       # MuscleLeaderboardEngine, ExerciseSearchMatcher,
│       │       │                       # BodyMeasurements, WorkoutSplit, ExcelWorkbookExporter,
│       │       │                       # DatabaseUsageEstimator, AuthCapacityPolicy
│       │       ├── notifications/      # AppNotifications, DailyPrReminderReceiver,
│       │       │                       # ReminderScheduler, UpdateCheckWorker
│       │       ├── ui/components/      # CommonComponents (switches/toggles/Haze glass), Charts,
│       │       │                       # MuscleBodyMap, BodyMeasurementMap, LogSheets, ThemePicker,
│       │       │                       # ProfilePhotoHelper, GoogleSignInHelper, ExerciseArt
│       │       ├── ui/screens/         # HomeScreen, PrsScreen, ExercisesScreen, CrewScreen, SettingsSheet
│       │       ├── ui/theme/           # Theme tokens, GlassPreset/LiquidGlassConfig, LauncherIconManager
│       │       └── ui/viewmodel/       # MainViewModel (StateFlow reactive state & admin auth)
│       └── test/java/com/jimmyjim/ironsync/
│           └── *Test.kt                # 11 JUnit 4 domain test suites (39 tests)
├── gradle/
│   └── libs.versions.toml              # Centralized dependency catalog
├── docs/screenshots/                   # App preview screenshots embedded in README.md
├── supabase/
│   ├── schema.sql                      # Postgres schema, RLS policies, triggers, RPCs & Realtime config
│   └── functions/admin-delete-user/    # Deno Edge Function for complete user erasure
├── publish-update.ps1                  # Uploads release APK to Supabase Storage & updates app_releases
├── local.properties.example            # Template for SDK, Supabase & release keystore properties
└── README.md
```

---

## Tech Stack

Verified from [`gradle/libs.versions.toml`](gradle/libs.versions.toml) and [`app/build.gradle.kts`](app/build.gradle.kts):

| Layer | Libraries & Versions |
| :--- | :--- |
| **Language & Build** | Kotlin `2.4.21` · Android Gradle Plugin `9.5.3` · KSP `2.3.15` · JVM Target `17` |
| **UI & Blur Effects** | Jetpack Compose BOM `2026.12.00` · Material 3 · Material Icons Extended · Activity Compose `1.13.0` · Navigation `2.10.2` · Haze (`haze`, `haze-blur`, `haze-glass`) `2.3.0` |
| **State & Concurrency** | AndroidX Lifecycle `2.11.1` · Kotlin Coroutines `1.11.0` · `kotlinx-serialization-json` `1.11.0` |
| **Local Storage & Sync** | Room (`room-runtime`, `room-ktx`, `room-compiler`) `2.8.5` · WorkManager `2.12.0` |
| **Backend & Networking** | Supabase Kotlin SDK BOM `3.9.0` (`postgrest-kt`, `auth-kt`, `realtime-kt`) · Ktor OkHttp Engine `3.6.0` |
| **Authentication** | AndroidX Credentials `1.6.0` · Play Services Auth · Google Identity (`googleid`) `1.2.1` |
| **Testing** | JUnit `4.13.2` |

---

## Release History

Download pre-built signed APKs from [**GitHub Releases**](https://github.com/arpan1104/OneMoreRep/releases/latest) *(compiled `.apk` files are excluded from the Git tree via `.gitignore`)*:

| Version | Distribution | Highlights |
| :--- | :--- | :--- |
| **v1.0.16 *(Latest Public)*** | GitHub Releases | Capped cloud signups at **30 active users max** (enforced atomically in Postgres + client capacity messaging across Email Sign-Up, Google Sign-In & OAuth deep-link redirects); updated admin user/cap quota metric |
| **v1.0.15** | Admin-Only OTA | Admin-only **Database Usage** dashboard (`500 MB` Postgres & `1 GB` Storage gauges, per-type/table heap+index+TOAST breakdown, free-tier runway estimator) + RLS targeted OTA gating |
| **v1.0.14** | Public OTA | Fixed cold-start Supabase session initialization race for admin privileges & startup sync, session-refresh retries, `admin-delete-user` v2 (`verify_jwt: false`) |
| **v1.0.13** | Public OTA | Scoped frosted glass to bottom navigation bar, added elastic squash-and-stretch toggle/nav physics, removed dispersion/edge-refraction controls, tucked sliders into expandable **Advanced Settings** |
| **v1.0.12** | Public OTA | Removed easter eggs, added auto friend-linking & admin account erasure tool |
| **v1.0.1 – v1.0.11** | Signed Releases | Historical builds covering core PR logging, Supabase sync, Muscle Map tiers, frosted glass presets, and leaderboard comparisons |

---

## Local Development & Build Setup

### 1. Prerequisites
- Android Studio (or Android SDK Platform 37 + Build Tools) and JDK 17.
- A USB or Wireless ADB device (Android 8.0 Oreo+ / API 26+) or Android Emulator.

### 2. Environment Configuration
The app runs **100% offline** without cloud credentials, or syncs when configured:

1. Copy [`local.properties.example`](local.properties.example) to `local.properties` *(git-ignored)*:
   ```properties
   sdk.dir=C:\\Users\\YOUR_USER\\AppData\\Local\\Android\\Sdk
   SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
   SUPABASE_ANON_KEY=YOUR_SUPABASE_PUBLISHABLE_OR_ANON_KEY
   GOOGLE_WEB_CLIENT_ID=YOUR_GOOGLE_WEB_OAUTH_CLIENT_ID
   ```
2. For signed release builds (`assembleRelease`), also add release keystore entries (`RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`) pointing to your `.jks` keystore in `local.properties` *(never commit `.jks` or `local.properties`)*.

### 3. Build & Install Commands
```powershell
# Run all unit tests
.\gradlew.bat testDebugUnitTest

# Build debug APK
.\gradlew.bat assembleDebug

# Build minified & signed release APK (app\build\outputs\apk\release\app-release.apk)
.\gradlew.bat assembleRelease

# Install the locally built release APK onto a connected ADB device
adb install -r app\build\outputs\apk\release\app-release.apk
```

---

## Supabase Backend & OTA Updates

### Database & Edge Function Setup
1. Run [`supabase/schema.sql`](supabase/schema.sql) in the **Supabase SQL Editor** to create the Postgres tables (`profiles`, `custom_exercises`, `pr_entries`, `personal_records`, `body_weights`, `body_measurements`, `crew_friends`, `app_releases`, `app_notifications`), Row-Level Security policies, triggers, RPCs (`search_crew_users_by_email`, `admin_list_app_users`), `app-releases` public storage bucket, and Realtime publication entries.
2. Deploy [`supabase/functions/admin-delete-user/index.ts`](supabase/functions/admin-delete-user/index.ts) with JWT gateway bypass disabled (`verify_jwt: false`) since the function validates caller sessions and enforces `ADMIN_EMAIL` directly via `supabaseAdmin.auth.getUser(jwt)`.

### Publishing an In-App OTA Update
1. Increment `versionCode` and `versionName` in [`app/build.gradle.kts`](app/build.gradle.kts).
2. Run `.\gradlew.bat assembleRelease` to build `app\build\outputs\apk\release\app-release.apk` (optionally archive locally under gitignored `releases\`).
3. Run [`publish-update.ps1`](publish-update.ps1) with your Supabase service role key *(overwrites the single active `app-releases/latest.apk` object and updates row `id = 1` in `public.app_releases`)*:
   ```powershell
   .\publish-update.ps1 -ServiceRoleKey "<SERVICE_ROLE_KEY>" -VersionCode 15 -VersionName "1.0.14" -ReleaseNotes "v1.0.14 changelog..."
   ```

---

## Unit Tests

Run the full JVM domain test suite with:
```powershell
.\gradlew.bat testDebugUnitTest --console=plain
```

**11 test suites (39 tests)** covering core domain engines:

| Test Suite | Tests | Coverage |
| :--- | :---: | :--- |
| [`AuthCapacityPolicyTest.kt`](app/src/test/java/com/jimmyjim/ironsync/AuthCapacityPolicyTest.kt) | 3 | 30-user ceiling matching, server error resolution & OAuth callback error parsing |
| [`BodyMeasurementTest.kt`](app/src/test/java/com/jimmyjim/ironsync/BodyMeasurementTest.kt) | 2 | `cm`/`in` conversion, site delta & weekly growth rate |
| [`DatabaseUsageEstimatorTest.kt`](app/src/test/java/com/jimmyjim/ironsync/DatabaseUsageEstimatorTest.kt) | 2 | Free-tier quota math, category grouping, burn-rate & scenario runway projection |
| [`ExcelWorkbookExporterTest.kt`](app/src/test/java/com/jimmyjim/ironsync/ExcelWorkbookExporterTest.kt) | 1 | `.xlsx` OOXML ZIP structure & worksheet serialization |
| [`ExerciseSearchMatcherTest.kt`](app/src/test/java/com/jimmyjim/ironsync/ExerciseSearchMatcherTest.kt) | 2 | Typo-tolerant & token-based exercise search ranking |
| [`MuscleGrowthEngineTest.kt`](app/src/test/java/com/jimmyjim/ironsync/MuscleGrowthEngineTest.kt) | 6 | Per-muscle % strength growth across windows & baselines |
| [`MuscleLeaderboardEngineTest.kt`](app/src/test/java/com/jimmyjim/ironsync/MuscleLeaderboardEngineTest.kt) | 3 | Common-lift filtering, muscle & full-body crew ranking |
| [`MuscleTierEngineTest.kt`](app/src/test/java/com/jimmyjim/ironsync/MuscleTierEngineTest.kt) | 9 | 21-tier ladder, Epley 1RM, `k` normalization, floor/cap mapping |
| [`PrEngineTest.kt`](app/src/test/java/com/jimmyjim/ironsync/PrEngineTest.kt) | 5 | Multi-formula 1RM estimation, PR aggregation, `kg`/`lb` formatting |
| [`ReminderSchedulerTest.kt`](app/src/test/java/com/jimmyjim/ironsync/ReminderSchedulerTest.kt) | 3 | 7:00 PM schedule calculation & Sunday skip behavior |
| [`WorkoutSplitTest.kt`](app/src/test/java/com/jimmyjim/ironsync/WorkoutSplitTest.kt) | 3 | Split JSON codec, key lifts persistence, day mapping |
