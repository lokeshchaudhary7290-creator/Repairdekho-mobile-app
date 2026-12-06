# 01. Executive Summary — RepairDekho Technical Audit

> **Prepared For:** Business Owner & Product Stakeholders  
> **Audit Type:** 100% Read-Only Reverse Engineering, Architecture Mapping, Database & Security Audit  
> **Application Package:** `com.aistudio.repairdekho.nvkxyz` (Namespace: `com.example`)  
> **Important Note:** **Zero application code was modified during this audit.** Every finding below comes directly from inspecting 100% of the source files, build scripts, database schemas, and running targeted unit/Robolectric builds.

---

## 1. Plain-English Verdict: What Your App Actually Is Today

Your **RepairDekho** codebase currently works as an **attractive, interactive single-device offline prototype** — not yet a connected multi-user business platform.

* **What works well right now (on one phone):** Customers can browse 8 phone brands and 40+ models, filter repairs, submit doorstep bookings via a 5-step wizard, view active repair progress in *My Repairs*, leave customer reviews, and open the Admin Panel **on the exact same device** to see those bookings, add/edit models/services/pincodes, delete reviews, and advance order statuses via a shared local SQLite (Room) database.
* **What does NOT work across separate phones / real operations:**
  1. **No Real Backend or Cross-Device Sync:** There is no server, no REST API (`0` Retrofit endpoints), no `google-services.json`, no `INTERNET` permission in `AndroidManifest.xml`, and no Firestore Security Rules. A booking made on a customer's phone **will never reach an admin's phone**. The "Firebase Sync" feature runs a silent in-memory simulator (`InMemoryFirebaseRemoteCatalogSource`).
  2. **No Technician App (`0%` built):** There are zero screens, logins, job queues, photo uploads, or completion workflows for field technicians.
  3. **Severe Security Exposure:** Every customer who installs the app can open the full **Admin Panel** in two taps from *Profile* or the top-right menu (with zero password or role check), and `"Verify & Login"` accepts any user without checking the hardcoded `"4821"` OTP.
  4. **Silent Business Logic Bugs:** Checkout line-item prices mismatch the calibrated total, Admin Coupon management UI is unreachable inside an unused file (`AdminCatalogTab.kt`), technician phone numbers are dropped when saving to SQLite, failed GPS silently pretends the user is in `"201301"` (Noida), and the "Wikipedia/AI SEO" card is static app text invisible to Google Search.

---

## 2. Audit Scorecard Summary

### Discovered UI Surfaces: **25 Total**
* **Customer Screens (6):** `OnboardingGateScreen`, `HomeScreen`, `MyRepairsScreen`, `AccessoriesScreen`, `ProfileScreen`, plus **1 dead/unrendered screen** (`UnserviceableAreaScreen`).
* **Customer Modals & Overlays (11):** `MultiStepBookingSheet` (5-step wizard), `MinimizedBookingBar`, `DeviceBrandModelBottomSheet`, `WriteReviewModal`, `QuickActionNavigationSheet`, `LocationPermissionRationaleDialog`, `InvoiceWarrantyDialog`, `CancellationReasonDialog`, `RateOrderDialog`, `EditProfileDialog` / `WarrantyTermsDialog` / City & Offer Popups, plus **1 dead legacy sheet** (`BookingBottomSheet` in `RepairDialogs.kt`).
* **Admin Panel Views (8):** `AdminPanelScreen` (Header + KPI Ticker + 5 tabs: Zones, Orders, Fleet, Catalog, Reviews), `AdminOrderDetailDetailView`, `TechnicianSelectModal`, `CustomerProfileDossierDialog`, `AdminCatalogScreen`, `AdminAddCatalogEntityScreen`, Edit/Delete Catalog Dialogs, plus **1 unreachable legacy view** (`AdminCatalogSection` in `AdminCatalogTab.kt`, where Coupons CRUD & the Price Chart live).
* **Technician Application Screens:** **0** (`0` Activities, `0` Screens).

### Feature Verification Totals: **53 Audited Capabilities**

| Classification | Count | Share | What It Means |
|---|---:|---:|---|
| **IMPLEMENTED (Local Device Only)** | **13** | 24.5% | Functions properly end-to-end inside local Room SQLite on a single device. |
| **PARTIALLY IMPLEMENTED** | **18** | 34.0% | UI and partial local logic exist, but backed by static data, missing persistence, wrong wiring, or lacking backend sync. |
| **BROKEN / CONTRADICTED** | **6** | 11.3% | Present in code/UI with verified logic defects or broken wiring (price mismatch, tab lock, `"201301"` fallback, tech phone loss, unreachable Admin coupons, fake SEO). |
| **MISSING / NOT IMPLEMENTED** | **16** | 30.2% | Entirely absent (all 9 Technician features, real Auth, API/Cloud backend, File Storage, FCM Push notifications, Payments, Warranty Claims, Security Rules). |
| **TOTAL AUDITED FEATURES** | **53** | **100%** | Full breakdown in [`02_COMPLETE_FEATURE_INVENTORY.md`](./02_COMPLETE_FEATURE_INVENTORY.md). |

*(Runtime visual rendering, phone dialer/WhatsApp/Maps launches, real GPS hardware, and multi-device sync remain **`UNVERIFIED` / `NOT VERIFIED`** due to no Emulator/ADB and no backend credentials; see [`12_FUNCTIONAL_TEST_REPORT.md`](./12_FUNCTIONAL_TEST_REPORT.md).)*

---

## 3. Status Breakdown by Key Module

### Implemented (Working Locally on Single Device)
* Device Type selection (`Phone`, `Tablet`, `iPad`, `Apple Watch`) & model search (`A3106`, `S24`)
* Multi-issue fault selection + `"Doorstep Diagnosis Only (₹149)"` + per-fault customer notes
* Booking submission, *My Repairs* card listing, 1-to-5 star order rating, and booking cancellation with reason
* Admin Zones management (Add/Toggle/Delete 6-digit pincodes — controls customer Step 4 eligibility locally)
* Admin Orders listing, search, status transitions, and call/contact log counter
* Admin Reviews moderation (filter & delete reviews in `customer_reviews`)

### Broken Features (Verified Code Defects)
1. **Booking Price Breakdown Mismatch (`MultiStepBookingSheet.kt:250, 1202` & `MainActivity.kt:241`):** Checkout calculates total using device-calibrated prices, but itemized rows and `MinimizedBookingBar` display raw uncalibrated `estimatedCost`. Also ignores per-model prices in `device_services`.
2. **Location `"201301"` Fallback & Tab Lock (`LocationHelper.kt:151–169`, `MainActivity.kt:217–221`):** Failed GPS/Geocoder fakes `"201301"` (Noida), falsely marking unserviceable regions eligible; meanwhile `MainActivity` silently forces tabs back to `HOME` if GPS permission is denied.
3. **Technician Phone Loss on SQLite Reload (`BookingDao.kt:28–29`):** Assigning a tech updates `technicianPhone` in RAM only—`BookingDao.updateBookingStatusAndTechnician()` never writes `technicianPhone` to SQLite, reverting to `"+91 98765 43210"`.
4. **Admin Coupon Management Unreachable (`AdminPanelScreen.kt` vs `AdminCatalogTab.kt`):** Tab 3 mounts `AdminCatalogScreen` (Models + Services only), hiding `AdminCatalogSection` where the **Coupons/Discounts tab** and Price Chart were built.
5. **Wikipedia / AI SEO Card (`ModelSpecificReviewsSection.kt`, `RepairRepository.kt:1994–2074`):** Hardcoded Kotlin strings + fake `"4.9f"` / `"3840"` rating inside an Android APK — zero Google Search / AI crawler indexing, zero JSON-LD web pages, zero AI calls.
6. **Review Filtering & Service Tagging Bugs (`ModelSpecificReviewsSection.kt:82–89`, `MainActivity.kt:318`):** Filter initializes to `"All"` vs `"All Fixes"` chip, mixes `"global"` reviews under specific phones, and Home reviews hardcode `serviceId = "issue_screen"`.

### Missing / Unbuilt Capabilities
* **Technician App (all 9 features):** Login, Assigned Jobs, Booking Details, Customer Contact, Status Updates, Repair Notes, Photos/Videos, Payment Collected, Job Completion OTP.
* **Cloud Backend & Security:** Live Firebase Firestore / REST backend, `google-services.json`, `INTERNET` permission, Firestore security rules, real Phone/Google Auth, File/Photo Storage.
* **Payments, Push Notifications & Warranty Claims:** No Razorpay/UPI SDK, no PDF invoice export, no FCM push notifications (`POST_NOTIFICATIONS` is unused), and no Warranty Claim submission/expiry tracking.

---

## 4. Architecture, Database & Data Flow at a Glance

* **System Stack:** Single Kotlin + Jetpack Compose (Material 3) Android app (`minSdk 26`, `targetSdk 36`, `compileSdk 36`) using Manual Constructor DI, StateFlows, and Room SQLite (`version = 8`). See [`diagram_system_architecture.svg`](./diagram_system_architecture.svg) & [`09_SYSTEM_ARCHITECTURE.md`](./09_SYSTEM_ARCHITECTURE.md).
* **Database (`repairdekho_database` v8):** 9 Room tables (`repair_bookings`, `user_preferences`, `serviceable_areas`, `device_models`, `repair_issues`, `repair_services`, `device_services`, `discount_codes`, `customer_reviews`), **zero foreign keys**, and `.fallbackToDestructiveMigration()` (risk of wiping data on future schema bumps). Duplicate `repair_issues` and `repair_services` tables exist alongside unqueried `device_services`. See [`diagram_database_erd.svg`](./diagram_database_erd.svg) & [`07_DATABASE_ARCHITECTURE.md`](./07_DATABASE_ARCHITECTURE.md).
* **Actual Data Flow:** Data travels `Customer Screen → RepairViewModel → RepairRepository → Room SQLite` and `Admin Screen ← AdminPanelViewModel ← RepairRepository ← Room SQLite` **on the same phone only** (and each Activity creates a *separate* `RepairRepository` instance in memory). No data leaves the device except outbound OS Intents (`tel:`, `wa.me`, `geo:`). See [`diagram_data_flow.svg`](./diagram_data_flow.svg) & [`08_DATA_FLOW_DIAGRAM.md`](./08_DATA_FLOW_DIAGRAM.md).

---

## 5. Top Security & Performance Findings

### Security Audit (`3 CRITICAL`, `4 HIGH`, `3 MEDIUM`, `2 LOW`) — Full Report: [`13_SECURITY_AUDIT.md`](./13_SECURITY_AUDIT.md)
* **`[CRITICAL-01]` Exported Unauthenticated Admin App:** `AdminActivity` is `android:exported="true"` in `AndroidManifest.xml` with zero password/auth.
* **`[CRITICAL-02]` Customer-to-Admin Privilege Escalation:** Customer `ProfileScreen` & `QuickActionNavigationSheet` include direct buttons to open `AdminActivity`.
* **`[CRITICAL-03]` Unvalidated Mock OTP Login:** `OnboardingGateScreen` prefills `"Nishant Jaat"` / `"4821"` and signs in anyone without checking the OTP.
* **`[HIGH]` Key Issues:** Zero Firestore security rules/RBAC; `android:allowBackup="true"` exposes customer PII in Room; release obfuscation disabled (`isMinifyEnabled = false`); hardcoded `"201301"` GPS fallback.

### Performance & QA Highlights — Full Reports: [`14_PERFORMANCE_AUDIT.md`](./14_PERFORMANCE_AUDIT.md) & [`12_FUNCTIONAL_TEST_REPORT.md`](./12_FUNCTIONAL_TEST_REPORT.md)
* **Coroutines & Lifecycle (`[HIGH]`):** Fire-and-forget `CoroutineScope(Dispatchers.IO)` calls leak background DB writes (verified in Robolectric logs throwing `SQLiteDatabase: :memory:` closed-pool exceptions on teardown), while `MainActivity` and `AdminActivity` instantiate duplicate `RepairRepository` objects.
* **Build & Test Reality:** `compile_applet` passes; `ExampleUnitTest` (`1/1`) passes; 9 targeted Robolectric tests pass against local in-memory Room/RAM mocks; full 33-test Gradle run timed out (>5 min) twice; live UI/hardware flows could not be verified without an emulator or backend.

---

## 6. Prioritized Next Steps for Business Readiness

1. **P0 (Stop-Ship Security & Cloud):** Remove Admin access buttons from Customer UI, split/authenticate `AdminActivity`, implement real OTP / Google Sign-In, add `INTERNET` permission + real Firebase (`google-services.json` + strict `firestore.rules`), and sync `repair_bookings` & `serviceable_areas` across devices.
2. **P1 (Fix Broken Core Flows & Build Technician App):** Fix `BookingDao` to save `technicianPhone`, fix checkout itemized pricing & wire `device_services`, remove fake `"201301"` location fallback, restore reachable Admin Coupon UI, fix Review filter/service bugs, and build the dedicated Technician App module.
3. **P2 (Revenue, Warranty & True Web SEO):** Add Razorpay/UPI + PDF invoices, structured warranty claims, public web pages with `<script type="application/ld+json">` for real Google/AI SEO, safe Room migrations, and trimmed unused Gradle dependencies.

*(Detailed file-by-file remediation roadmap: [`15_FINAL_RECOMMENDATIONS.md`](./15_FINAL_RECOMMENDATIONS.md))*

---

## 7. Complete Audit Index (`REPAIRDEKHO_TECHNICAL_AUDIT/`)

| # | Document / Diagram | Purpose |
|---|---|---|
| 01 | `01_EXECUTIVE_SUMMARY.md` | High-level business & engineering summary (this file) |
| 02 | `02_COMPLETE_FEATURE_INVENTORY.md` | Complete 53-feature audit across Customer, Admin, Technician & Backend |
| 03 | `03_APPLICATION_SITEMAP.md` | Screen inventory (25 UI surfaces), entry/exit points & Mermaid map |
| 04 | `04_CUSTOMER_APP_WORKFLOW.md` | Step-by-step Customer journeys (Login, Model, Pricing, Booking, Tracking, Reviews) |
| 05 | `05_ADMIN_PANEL_WORKFLOW.md` | Admin Zone, Order, Fleet, Catalog, Review workflows & dead UI audit |
| 06 | `06_TECHNICIAN_WORKFLOW.md` | Audit of all 9 missing Technician workflows & schema gaps |
| 07 | `07_DATABASE_ARCHITECTURE.md` | All 9 Room tables, columns, missing relationships & duplicated data |
| 08 | `08_DATA_FLOW_DIAGRAM.md` | Claimed vs Actual data flow across Customer, Admin, Room & Cloud mock |
| 09 | `09_SYSTEM_ARCHITECTURE.md` | Tech stack, dependencies, env vars & Activity/ViewModel wiring |
| 10 | `10_API_DOCUMENTATION.md` | Audit of 0 REST endpoints, Room DAOs & Android external intents |
| 11 | `11_PROJECT_FILE_MAP.md` | Complete directory & file guide across the project |
| 12 | `12_FUNCTIONAL_TEST_REPORT.md` | 22 QA test cases, observed Gradle/Robolectric results & test limitations |
| 13 | `13_SECURITY_AUDIT.md` | 12 classified security vulnerabilities (`CRITICAL` to `LOW`) + fixes |
| 14 | `14_PERFORMANCE_AUDIT.md` | 9 performance & memory findings (`HIGH` to `LOW`) |
| 15 | `15_FINAL_RECOMMENDATIONS.md` | P0 / P1 / P2 roadmap to production readiness |
| SVG | `diagram_*.svg` (5 files) | Visual System Architecture, Sitemap, Database ERD, Data Flow & Feature Workflows |
