# 09. Complete Technical Architecture — RepairDekho

Visual System Architecture Diagram: [`diagram_system_architecture.svg`](./diagram_system_architecture.svg)

---

## 1. Technology Stack & Component Breakdown (Verified in Source & Gradle)

```mermaid
flowchart TB
    subgraph BUILD ["Build & Packaging (Gradle Kotlin DSL)"]
        G1["AGP + Kotlin + KSP\nCompile/Target SDK 36 | Min SDK 24 | Java 11"]
        G2["App ID: com.aistudio.repairdekho.nvkxyz\nNamespace: com.example"]
        G3["Secrets Gradle Plugin (.env / .env.example)\nMissing google-services.json (WARN mode)"]
    end

    subgraph ENTRY ["Dual Exported Activities (AndroidManifest.xml)"]
        E1[".MainActivity\n'RepairDekho' (Customer)\nlaunchMode=singleTask"]
        E2[".AdminActivity\n'RepairDekho Admin' (Admin)\nlaunchMode=singleTask"]
    end

    subgraph UI ["Presentation Layer (Jetpack Compose + Material 3)"]
        U1["11 Screen Files\n(Home, MyRepairs, Accessories, Profile,\nOnboardingGate, AdminSuite, Unwired Unserviceable)"]
        U2["6 Dialog/Sheet Files + 17 UI Components\n(Canvas Charts, Hero Carousel, Stepper, Reviews)"]
        U3["Theme.kt / Color.kt / Type.kt\n(Light M3 Colors + repairDekhoTextFieldColors)"]
    end

    subgraph VM ["State Management Layer"]
        V1["RepairViewModel\n(StateFlows + Tab/Wizard State)"]
        V2["AdminPanelViewModel\n(Catalog Forms + SharingStarted.Eagerly)"]
    end

    subgraph DATA ["Data & Integration Layer"]
        R1["RepairRepository Instance A (Customer)"]
        R2["RepairRepository Instance B (Admin)"]
        DB[("RepairDatabase (Room SQLite v8)\n9 Entities / 9 DAOs")]
        FS["FirebaseSyncRepository\n(Silent In-Memory Fallback)"]
        LOC["LocationHelper\n(FusedLocationProvider + Geocoder)"]
        INT["Android Intents (ACTION_DIAL / WA / Maps)"]
    end

    E1 --> UI
    E2 --> UI
    U1 & U2 --> V1 & V2
    V1 --> R1
    V2 --> R2
    R1 & R2 --> DB
    R2 --> FS
    E1 --> LOC
    U1 --> INT
```

| Layer | Technology Used | Verification Status & Notes |
|---|---|---|
| **Frontend UI Framework** | **Jetpack Compose** + **Material Design 3** | Active across 100% of UI (`buildFeatures { compose = true }`). Zero XML layouts used (only adaptive icons/backup XMLs). |
| **Programming Language** | **Kotlin** (JVM Target 11) | 100% Kotlin codebase. |
| **Architecture Pattern** | **MVVM (Partially Decoupled)** | UI → ViewModels (`RepairViewModel`, `AdminPanelViewModel`) → `RepairRepository` → Room DAOs. Some business/cost logic still sits inside Composables (`MultiStepBookingSheet.kt`). |
| **Navigation** | **Manual Enum / Integer State** | `navigation-compose` is **commented out** (`app/build.gradle.kts:105`). Uses `AppTab` enum, `selectedTab` int, `ModalBottomSheet`, and `BackHandler`. |
| **Local Database** | **Android Room (`androidx.room`) v8** | Compiled with KSP (`androidx.room:room-compiler`), 9 tables, `.fallbackToDestructiveMigration()`. |
| **Backend Technology** | **NONE ACTIVE** | No Node/Java/Python server; Firebase Firestore SDK is compiled but **unconfigured** (no `google-services.json`, no `INTERNET` permission). |
| **API Architecture** | **NONE ACTIVE** | Retrofit, OkHttp, and Moshi are declared in `app/build.gradle.kts`, with **zero API interfaces or network requests** written. |
| **Authentication System** | **MOCK / NONE** | Customer `OnboardingGateScreen` ignores OTP verification (`"4821"`); Admin & Technician auth do not exist; `firebase-auth` and `credentials` are commented out in Gradle. |
| **State Management** | **Kotlin `StateFlow` & Compose `remember`** | ViewModels expose `StateFlow` / `MutableStateFlow` collected via `collectAsState()`. |
| **Data Visualization** | **Custom Jetpack Compose `Canvas`** | `RepairServicesPriceDistributionChart.kt` draws charts natively; no Vico or web charting library used. |
| **Location & OS Services** | **Google Play Services Location + Android `Geocoder`** | Implemented in `LocationHelper.kt`; Dialer/WhatsApp/Maps launched via standard `Intent`. |
| **Testing Stack** | **JUnit 4 + Robolectric (SDK 36) + `kotlinx-coroutines-test`** | 1 sample test in `ExampleUnitTest.kt`, 32 tests in `ExampleRobolectricTest.kt` (no UI Compose instrumented tests). |

---

## 2. External Libraries: Active vs. Unused Bloat (`app/build.gradle.kts`)

### Active Libraries (Used in Kotlin Code)
- AndroidX Core KTX, Activity Compose, Lifecycle Runtime/ViewModel Compose
- Compose BOM (`ui`, `ui-graphics`, `ui-tooling-preview`, `material3`, `material-icons-core`, `material-icons-extended`)
- Room Runtime & Room KTX (`ksp` compiler)
- Kotlin Coroutines Core & Android
- Google Play Services Location (`play-services-location`)
- Firebase BOM + `firebase-firestore` (imported in `FirebaseSyncRepository.kt`, guarded by `FirebaseApp.getApps().isNotEmpty()` check that currently resolves to `false`)

### Compiled-In Unused Libraries (Zero Imports in `app/src/main` — Increases APK Size)
- `retrofit` (`app/build.gradle.kts:128`)
- `okhttp` & `logging-interceptor` (`lines 124, 126`)
- `moshi-kotlin`, `converter-moshi`, and `ksp(moshi-kotlin-codegen)` (`lines 109, 125, 143`)
- `firebase-ai` (`line 110`)
- `firebase-appcheck-recaptcha` & `firebase-appcheck-debug` (`lines 120–121`)

### Commented-Out Dependencies in Gradle (`app/build.gradle.kts`)
- `accompanist-permissions`, `camera-camera2/core/lifecycle/view`, `datastore-preferences`, `navigation-compose`, `coil-compose`, `firebase-auth`, `androidx.credentials`, `credentials-play-services`, `googleid`.

---

## 3. Hosting, Build & Deployment Configuration

- **Package & Build Setup:** Single Android app module `:app` (`settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`).
- **Dual Launcher Design (`AndroidManifest.xml:18–46`):**
  - `.MainActivity`: `android:exported="true"`, `android:taskAffinity="com.example.repairdekho.customer"`, `launchMode="singleTask"`, label `@string/app_name` (`"RepairDekho"`).
  - `.AdminActivity`: `android:exported="true"`, `android:taskAffinity="com.example.repairdekho.admin"`, `launchMode="singleTask"`, `clearTaskOnLaunch="true"`, label `@string/admin_app_name` (`"RepairDekho Admin"`), custom adaptive icon `ic_launcher_admin`.
- **AndroidManifest Permissions (`AndroidManifest.xml:5–7`):**
  - `ACCESS_FINE_LOCATION`
  - `ACCESS_COARSE_LOCATION`
  - `POST_NOTIFICATIONS` (unused)
  - **`INTERNET` permission is MISSING**, preventing all network/cloud traffic even if `google-services.json` were added later!
- **Signing & ProGuard (`app/build.gradle.kts:27–57`):**
  - `debug`: uses `${rootDir}/debug.keystore` with hardcoded credentials in Gradle (`debugConfig`).
  - `release`: `isMinifyEnabled = false` (code is **unobfuscated** if released as-is), reads `KEYSTORE_PATH` (defaulting to `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, and `KEY_PASSWORD`.

---

## 4. Environment Variables Discovered (Names Only — Never Values)

| Variable Name | Where Referenced | Current Purpose & Status |
|---|---|---|
| `KEYSTORE_PATH` | `app/build.gradle.kts:29` | Path to release upload keystore `.jks`. |
| `STORE_PASSWORD` | `app/build.gradle.kts:31` | Release keystore password from environment. |
| `KEY_PASSWORD` | `app/build.gradle.kts:33` | Release key password from environment. |
| `FIREBASE_APPCHECK_DEBUG_TOKEN` | `app/build.gradle.kts:78` | Ignored by Secrets Gradle Plugin (`secrets.ignoreList`). |
| `GEMINI_API_KEY` | `.env.example:7` | Commented placeholder (`# GEMINI_API_KEY=...`); unused in code. |
