# 13. Security Audit Report — RepairDekho

> **Audit Classification Levels:** `CRITICAL` (Immediate full-system compromise or data exposure), `HIGH` (Serious access, integrity, or privacy flaw), `MEDIUM` (Moderate weakness or configuration gap), `LOW` (Hardening & hygiene issue).

---

## Summary of Findings

| Severity | Count | Key Issues |
|---|---:|---|
| **CRITICAL** | 3 | Exported unauthenticated `AdminActivity`; direct Customer→Admin privilege escalation button; completely bypassed mock OTP customer authentication |
| **HIGH** | 4 | Zero RBAC / Firestore security rules; `android:allowBackup="true"` exposing customer PII in Room; unobfuscated release APK (`isMinifyEnabled = false`); hardcoded/fallback dummy `"201301"` location & missing `INTERNET` permission |
| **MEDIUM** | 3 | Unvalidated / unbounded booking & review inputs (no phone format regex or length caps); destructive Room migration (`.fallbackToDestructiveMigration()`); hardcoded debug keystore credentials in `build.gradle.kts` |
| **LOW** | 2 | Unused App Check / AI / HTTP SDK surface compiled into APK; hardcoded phone/email-free support & admin footer metadata |

---

## Detailed Security Findings

### [CRITICAL-01] Unauthenticated & Publicly Exported Admin Panel (`AdminActivity`)
- **File Path:** `app/src/main/AndroidManifest.xml` (lines 31–46); `MainActivity.kt` / `AdminActivity.kt`
- **Function / Component:** `<activity android:name=".AdminActivity" android:exported="true">`
- **Problem Description:** The entire Enterprise Admin Panel ships inside the same Customer APK and is marked `android:exported="true"` with a `MAIN/LAUNCHER` intent filter and **zero authentication**. Both regular device users (via the second home-screen icon `"RepairDekho Admin"`) and any external malicious app on the phone can launch `AdminActivity` directly, view all customer addresses/phone numbers, alter repair prices, delete orders/reviews, and change serviceable pincodes.
- **Business Impact:** Complete compromise of business pricing, operations, and every customer's personal contact details and home address.
- **Recommended Solution:** Split `AdminActivity` into a separate Admin application build/flavor (or enforce Firebase Auth + custom Admin claims / PIN verification before rendering `AdminPanelScreen`), set `android:exported="false"`, and remove the admin launcher intent filter from the customer APK.

### [CRITICAL-02] Direct Customer-to-Admin Privilege Escalation Inside Customer App
- **File Path:** `app/src/main/java/com/example/ui/screens/ProfileScreen.kt` (lines 325–330); `app/src/main/java/com/example/ui/dialogs/QuickActionNavigationSheet.kt` (lines 122–125)
- **Function / Component:** `"Admin Panel"` button & quick action item (`onOpenAdminPanel` → `context.startActivity(Intent(context, AdminActivity::class.java))`)
- **Problem Description:** Customer-facing screens contain prominent buttons that immediately open the full Admin Panel without any login, passcode, or role verification.
- **Business Impact:** Any customer installing the RepairDekho app can open Admin Mode in two taps, set prices to ₹1, cancel/manipulate bookings, or erase reviews.
- **Recommended Solution:** Remove all Admin launch buttons from the Customer UI (`ProfileScreen`, `QuickActionNavigationSheet`), and enforce server-side Role-Based Access Control (RBAC) in backend/Firestore security rules.

### [CRITICAL-03] Mock Customer Login & Unvalidated OTP Verification
- **File Path:** `app/src/main/java/com/example/ui/screens/OnboardingGateScreen.kt` (lines 77–80, 277–284)
- **Function / Component:** `OnboardingGateScreen` OTP pre-fill (`"4821"`) and `"Verify & Login"` `onClick` handler
- **Problem Description:** Customer onboarding pre-fills default user `"Nishant Jaat"`, phone `"9876543210"`, and OTP `"4821"`. Tapping `"Verify & Login"` immediately runs `onCompleteOnboarding(...)` **without even checking whether the user entered `"4821"`**, and without calling any SMS OTP service or Firebase Authentication. Anyone can type any arbitrary phone number and impersonate that customer.
- **Business Impact:** Zero user identity assurance; impossible to trust customer phone numbers or support multi-device login/order history safely.
- **Recommended Solution:** Integrate real Firebase Phone Authentication or Google Sign-In via Jetpack `CredentialManager` (dependencies are already staged in `app/build.gradle.kts:116–119`), require server-verified tokens, and remove prefilled personal details/OTP strings.

---

### [HIGH-01] Missing Cloud Backend, Authentication & Security Rules
- **File Path:** `app/src/main/java/com/example/data/repository/FirebaseSyncRepository.kt` (lines 199–366); root workspace (no `firestore.rules` or `google-services.json`)
- **Function / Component:** `FirestoreRemoteCatalogSource` & `InMemoryFirebaseRemoteCatalogSource`
- **Problem Description:** There are zero `firestore.rules`, no Firebase project configuration (`google-services.json`), and no server-side authorization checks. When Firebase is later connected, without strict security rules (`request.auth != null` and role checks), `catalog_models` and `catalog_services` could become world-writable.
- **Business Impact:** Unauthorized catalog tampering or PII leaks once cloud sync goes live.
- **Recommended Solution:** Provision Firebase properly, write least-privilege `firestore.rules` (only authenticated Admins write `catalog_*` / `serviceable_areas`; customers can only read/create their own `repair_bookings` scoped by `auth.uid`), and enforce Firebase App Check.

### [HIGH-02] Plaintext Local PII Exposed via Android Auto-Backup (`android:allowBackup="true"`)
- **File Path:** `app/src/main/AndroidManifest.xml` (lines 10–12); `app/src/main/res/xml/backup_rules.xml`; `app/src/main/res/xml/data_extraction_rules.xml`
- **Function / Component:** `<application android:allowBackup="true" ...>`
- **Problem Description:** `allowBackup="true"` is enabled while the backup exclusion rules inside `backup_rules.xml` and `data_extraction_rules.xml` are commented out. The local SQLite database (`repairdekho_database`) stores customer names, primary/alternate phone numbers, full residential addresses, landmarks, and booking histories unencrypted.
- **Business Impact:** Device backups or ADB backup extraction on debuggable/unlocked devices can expose customer PII.
- **Recommended Solution:** Set `android:allowBackup="false"` (or explicitly exclude `repairdekho_database` in both XML rules files) and encrypt sensitive local caches if retained offline.

### [HIGH-03] Release Build Unobfuscated (`isMinifyEnabled = false`)
- **File Path:** `app/build.gradle.kts` (line 46)
- **Function / Component:** `buildTypes { release { isMinifyEnabled = false } }`
- **Problem Description:** R8/ProGuard minification and obfuscation are turned off for release builds, making decompilation of business logic, pricing formulas, and Admin screens trivial.
- **Business Impact:** Intellectual property and internal logic (including pricing multipliers and admin endpoints once added) are easily reverse-engineered from any release APK.
- **Recommended Solution:** Enable `isMinifyEnabled = true` and `isShrinkResources = true` for `release` builds and configure ProGuard keep rules for Room, Kotlinx/Moshi, and Firebase.

### [HIGH-04] Location Validation Bypass via Hardcoded `"201301"` Fallback
- **File Path:** `app/src/main/java/com/example/util/LocationHelper.kt` (lines 151–169)
- **Function / Component:** `LocationHelper.fetchCurrentLocation()`
- **Problem Description:** If GPS returns null or `Geocoder` fails/times out, `LocationHelper` silently returns hardcoded `"201301"` (`"Sector 62, Noida, Delhi NCR"`), falsely marking unserviceable regions as eligible.
- **Business Impact:** Customers outside operational zones can bypass location checks and submit invalid doorstep bookings, causing operational failures or disputes.
- **Recommended Solution:** Return a clean failure/unknown location state (`null` pincode) and prompt manual pincode entry when GPS/Geocoder fails.

---

### [MEDIUM-01] Insufficient Input Validation on Forms & Reviews
- **File Path:** `ui/dialogs/MultiStepBookingSheet.kt`, `ui/dialogs/WriteReviewModal.kt`, `ui/screens/AdminPanelScreen.kt`
- **Function / Component:** Customer address/phone/review forms and Admin zone/price inputs
- **Problem Description:** Booking phone numbers are not strictly validated for 10-digit Indian mobile syntax (`^[6-9]\d{9}$`) across all inputs; `customerNote`, `issuesDetails`, and `reviewText` have no max length limits or sanitization before joining with `" | "` delimiters (a user typing `" | "` in issue details could spoof structured fields). Also, Admin `EditModelPriceDialog` / `AddArea` allows arbitrary zero/negative or unbounded numbers if unguarded.
- **Business Impact:** Corrupted order summaries, UI overflow, and broken invoice totals.
- **Recommended Solution:** Enforce strict length limits, regex validation for phone/pincode, numeric bounds (`> 0`), and store structured data (JSON/child table) instead of `" | "` string concatenation.

### [MEDIUM-02] Destructive Database Migration (`fallbackToDestructiveMigration`)
- **File Path:** `app/src/main/java/com/example/data/local/RepairDatabase.kt` (lines 39, 64)
- **Function / Component:** `RepairDatabase.getInstance()` (`exportSchema = false`, `.fallbackToDestructiveMigration()`)
- **Problem Description:** Any Room schema change (`version = 8 → 9`) will permanently destroy all customer bookings, profile data, and admin edits on existing installations.
- **Business Impact:** Total data loss on app update if any developer increments the DB version without writing a manual `Migration(8, 9)`.
- **Recommended Solution:** Set `exportSchema = true`, remove `.fallbackToDestructiveMigration()` in production, and write explicit `Migration` scripts.

### [MEDIUM-03] Hardcoded Debug Keystore Credentials & Missing Release Verification
- **File Path:** `app/build.gradle.kts` (lines 28–40)
- **Function / Component:** `signingConfigs.debugConfig` & `signingConfigs.release`
- **Problem Description:** Debug signing uses literal `"android"` credentials committed to Gradle (standard for debug, though noted), while `release` references env vars `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` without failing fast if `STORE_PASSWORD` or `KEY_PASSWORD` is missing at build time.
- **Business Impact:** Risk of broken release CI pipelines or accidental debug-signed distribution.
- **Recommended Solution:** Keep secrets strictly in CI/Secrets Manager, validate release signing env vars when building release tasks, and never commit `.jks` files.

---

### [LOW-01] Unnecessary Bundled Libraries Expand Attack & APK Footprint
- **File Path:** `app/build.gradle.kts` (lines 109–128, 143)
- **Function / Component:** `dependencies` block (`retrofit`, `okhttp`, `logging-interceptor`, `moshi`, `firebase-ai`, `firebase-appcheck-*`)
- **Problem Description:** Unused networking and App Check libraries are compiled into the APK; notably, `logging-interceptor` (if later wired with `Level.BODY` in release) can leak auth tokens/PII to Logcat.
- **Business Impact:** Larger APK download size and avoidable dependency vulnerability exposure.
- **Recommended Solution:** Remove or comment out unused libraries until actively implemented, and guard HTTP logging with `if (BuildConfig.DEBUG)`.

### [LOW-02] PII-Like Default Placeholder Values Shipped in Production UI & Repo
- **File Path:** `ui/screens/OnboardingGateScreen.kt:77–79`, `data/local/entity/BookingEntity.kt`, `data/repository/RepairRepository.kt`
- **Function / Component:** Default pre-populated state (`"Nishant Jaat"`, `"+91 98765 43210"`, `"Sector 100, Noida"`, OTP `"4821"`)
- **Problem Description:** Developer test defaults are shipped in production defaults, including using `919876543210` for WhatsApp support links (`MyRepairsScreen.kt`, `ProfileScreen.kt`).
- **Business Impact:** Customer support WhatsApp messages route to a dummy placeholder number instead of the business support desk.
- **Recommended Solution:** Replace all dummy names/phones with empty inputs and centralized production business contact config.
