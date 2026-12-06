# 15. Prioritized Recommendations & Remediation Roadmap — RepairDekho

> **For the Business Owner:** Today, RepairDekho works as a **polished single-device prototype/demo**, meaning Customer and Admin screens look great and talk to each other *only on the same phone*, while the Technician App, real login, real cloud sync, payments, and live SEO are not yet built. Below is a clear, prioritized action plan to turn it into a production-ready multi-user business platform.

---

## Priority Matrix Overview

| Priority | Theme | Target Files / Modules | Business Impact |
|---|---|---|---|
| **P0 — Critical** | Security Lockout & Real Auth | `AndroidManifest.xml`, `ProfileScreen.kt`, `QuickActionNavigationSheet.kt`, `OnboardingGateScreen.kt` | Prevents customers from opening Admin Panel & changing prices; verifies real customer phone numbers |
| **P0 — Critical** | Cloud Backend & Real Sync | `FirebaseSyncRepository.kt`, `RepairRepository.kt`, `AndroidManifest.xml` (+ add `google-services.json`, `firestore.rules`) | Enables Customer phone, Admin phone/web, and Technician phone to share live bookings over the internet |
| **P1 — High** | Fix Broken Core Flows | `LocationHelper.kt`, `BookingDao.kt`, `MultiStepBookingSheet.kt`, `MainActivity.kt`, `AdminPanelScreen.kt`, `ModelSpecificReviewsSection.kt` | Fixes wrong prices on checkout, lost technician phone numbers, blocked app tabs, unreachable Coupons admin tab, and fake `"201301"` GPS fallback |
| **P1 — High** | Build Technician App Module | New Technician Activity/App + `technicians` Room/Firestore collection + FCM Push | Lets field technicians receive jobs, update repair status, upload before/after photos, and record COD/UPI cash collection |
| **P2 — Medium** | Real Payments, Invoices, Warranty & SEO | Razorpay/UPI SDK, PDF generator, `Warranty` schema, Web SEO pages (`JSON-LD`) | Enables online payments, real GST invoices, trackable warranty claims, and genuine Google/AI search ranking |
| **P2 — Low/Cleanup** | Technical Debt & Performance | `RepairDatabase.kt`, `app/build.gradle.kts`, `RepairDialogs.kt`, `UnserviceableAreaScreen.kt`, `AdminCatalogTab.kt` | Eliminates crashes on DB upgrades, cuts APK size, cleans dead code, consolidates duplicate service tables |

---

## Detailed Action Plan

### P0 — Stop-Ship Security & Cloud Foundations (Do First Before Any Public Launch)

1. **Separate & Lock Down the Admin Panel**
   - *Files:* `app/src/main/AndroidManifest.xml:31–46`, `ui/screens/ProfileScreen.kt:325–330`, `ui/dialogs/QuickActionNavigationSheet.kt:122–125`
   - *Action:* Remove the `"Admin Panel"` buttons from Customer screens, remove the exported `<intent-filter>` for `.AdminActivity` (or move Admin into a separate `.admin` APK), and gate Admin access behind Firebase Authentication + Admin role claims.

2. **Implement Real Customer Authentication (OTP / Google Sign-In)**
   - *Files:* `ui/screens/OnboardingGateScreen.kt:77–80, 277–284`, `app/build.gradle.kts:116–119`
   - *Action:* Replace the hardcoded `"Nishant Jaat"` / `"4821"` unvalidated login screen with Firebase Phone Auth or Google Sign-In (`CredentialManager`), linking each booking and review to a verified `userId`.

3. **Connect Real Cloud Backend (`google-services.json` + `INTERNET` + Security Rules)**
   - *Files:* `app/src/main/AndroidManifest.xml`, `data/repository/FirebaseSyncRepository.kt`, `data/repository/RepairRepository.kt`, missing `firestore.rules`
   - *Action:*
     - Add `<uses-permission android:name="android.permission.INTERNET" />` to `AndroidManifest.xml`.
     - Provision Firebase (`google-services.json` + `firestore.rules`) and **remove the silent `InMemoryFirebaseRemoteCatalogSource` fallback** in production so sync failures report honestly.
     - Extend cloud sync beyond `catalog_models`/`catalog_services` to sync **`repair_bookings`**, **`serviceable_areas`**, **`discount_codes`**, **`customer_reviews`**, and **`technicians`**.

4. **Disable Unencrypted Auto-Backup & Enable Release Obfuscation**
   - *Files:* `app/src/main/AndroidManifest.xml:10`, `app/build.gradle.kts:46`
   - *Action:* Set `android:allowBackup="false"` (to protect customer PII in Room) and set `isMinifyEnabled = true` for `release` builds.

---

### P1 — Fix Verified Bugs & Build Missing Operational Workflows

5. **Fix Wrong Location Fallback (`"201301"` Bug) & Tab-Lock Contradiction**
   - *Files:* `util/LocationHelper.kt:151–169`, `MainActivity.kt:217–221`, `ui/RepairViewModel.kt:259–265`, `ui/screens/UnserviceableAreaScreen.kt`
   - *Action:* Remove the hardcoded `"201301"` fallback when GPS/Geocoder fails; unlock `MY_REPAIRS`, `ACCESSORIES`, and `PROFILE` tabs cleanly as intended; wire `UnserviceableAreaScreen` when an area is genuinely unserviceable.

6. **Fix Technician Phone Loss in SQLite (`BookingDao.kt`)**
   - *Files:* `data/local/dao/BookingDao.kt:28–29`, `data/local/entity/BookingEntity.kt:27`, `data/repository/RepairRepository.kt:1333–1351`
   - *Action:* Add `technicianPhone` parameter and `SET technicianPhone = :technicianPhone` to `BookingDao.updateBookingStatusAndTechnician()` so assigned technician phone numbers persist across Room emissions and app restarts.

7. **Fix Price Breakdown Mismatch & Connect `device_services` Table**
   - *Files:* `ui/dialogs/MultiStepBookingSheet.kt:250, 1202`, `MainActivity.kt:241`, `data/repository/RepairRepository.kt`
   - *Action:* Ensure Step 5 itemized rows and `MinimizedBookingBar` display the exact same `getCalibratedIssueCost(issue, selectedModel)` values used in `totalCost` (or read exact per-model prices from `device_services`), and save `couponCode` + `discountAmount` in dedicated `BookingEntity` columns.

8. **Wire Admin Coupons Management & Consolidate Catalog Screens**
   - *Files:* `ui/screens/AdminPanelScreen.kt` (Tab 3), `ui/screens/AdminCatalogScreen.kt`, `ui/screens/AdminCatalogTab.kt`
   - *Action:* Move the Coupons subtab and `RepairServicesPriceDistributionChart` from dead `AdminCatalogSection` (`AdminCatalogTab.kt`) into active `AdminCatalogScreen` (or switch Tab 3 cleanly), fix the DB version label (`"Room DB v6"` → v8 or dynamic), and remove dead `BookingBottomSheet` (`RepairDialogs.kt`).

9. **Fix Model Reviews Filter & Home Review Service Tag**
   - *Files:* `ui/components/ModelSpecificReviewsSection.kt:82–89`, `MainActivity.kt:318`
   - *Action:* Initialize `selectedServiceFilter` to `"All Fixes"` to match the chip label, stop mixing `"global"` reviews into model-specific lists, and let users select the actual service in `WriteReviewModal` instead of hardcoding `"issue_screen"`.

10. **Standardize Support Contact Numbers**
    - *Files:* `MyRepairsScreen.kt:205`, `ProfileScreen.kt:406`, `QuickActionNavigationSheet.kt:257`
    - *Action:* Unify the conflicting support phone numbers (`1800123456`, `+919999988888`) and WhatsApp number (`919876543210`) into a single verified business helpline constant.

11. **Build the Missing Technician App Module & Notifications**
    - *Action:* Create a dedicated Technician workflow (Login, Assigned Jobs list, Customer Navigation/Call, Step Status Updates, Photo/Video Capture via CameraX/Photo Picker, Payment Collected toggle) paired with Firebase Cloud Messaging (FCM) notifications (wiring the unused `POST_NOTIFICATIONS` permission).

---

### P2 — Payments, Real SEO, Database Hardening & Code Cleanup

12. **Add Real Payments, PDF Invoices & Trackable Warranty Claims**
    - *Action:* Integrate Razorpay / UPI for online payments alongside verified Doorstep COD status; generate downloadable/shareable GST PDF invoices; add a `warranties` / `warranty_claims` table calculating real expiry dates (`completedAt + warrantyMonths`) and letting customers submit claim tickets.

13. **Build Real Web SEO & Schema.org Markup (Not In-App Static Text)**
    - *File:* `data/repository/RepairRepository.kt:1994–2074`, `ui/components/ModelSpecificReviewsSection.kt`
    - *Action:* Note that Google Search and AI tools **cannot crawl Kotlin Compose text inside an Android APK**. To rank on Google and AI tools (like Wikipedia/schema results), publish public SSR/HTML web pages (e.g., `repairdekho.in/repair/apple-iphone-15-pro`) containing real `<script type="application/ld+json">` (`Product`, `Service`, `AggregateRating`, `FAQPage`) Schema markup, verified database review counts (removing fake `4.9f` / `3840`), and App Links (`assetlinks.json`) connecting web URLs into the Android app.

14. **Harden Database, Share Repository Singleton & Trim Unused Gradle Dependencies**
    - *Files:* `RepairDatabase.kt`, `MainActivity.kt:66`, `AdminActivity.kt:37`, `app/build.gradle.kts`, `RepairRepository.kt`, `util/LocationHelper.kt`
    - *Action:*
      - Replace `.fallbackToDestructiveMigration()` with explicit Room `Migration` classes and set `exportSchema = true`.
      - Consolidate `repair_issues` and `repair_services` into one unified service schema.
      - Share a single `RepairRepository` singleton across `MainActivity` and `AdminActivity`, fix unmanaged `CoroutineScope(Dispatchers.IO)` leaks, and add `key =` to `LazyColumn` items.
      - Update `Geocoder` to the non-blocking Android 13+ listener/IO dispatcher, replace hardcoded `"Tomorrow (Oct 23)"`, finish or remove the half-built Accessories Cart, and comment out unused libraries (`retrofit`, `okhttp`, `moshi`, `firebase-ai`, `appcheck`) until needed.
