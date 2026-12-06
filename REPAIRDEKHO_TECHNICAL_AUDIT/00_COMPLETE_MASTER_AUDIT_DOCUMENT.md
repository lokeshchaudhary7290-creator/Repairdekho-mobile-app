# RepairDekho — Complete Reverse Engineering, Architecture & Technical Audit Document

> **Generated:** 2026-11-13 | **Mode:** 100% Read-Only Source & Architecture Audit | **Package:** `com.aistudio.repairdekho.nvkxyz`
> **Companion Formats:** `REPAIRDEKHO_COMPLETE_AUDIT_REPORT.docx` (MS Word) | `REPAIRDEKHO_COMPLETE_AUDIT_REPORT.html` (Printable HTML with Embedded Visual Diagrams)

## Table of Contents

1. [01. Executive Summary — RepairDekho Technical Audit](#01-executive-summary--repairdekho-technical-audit) *(Source: `01_EXECUTIVE_SUMMARY.md`)*
2. [02. Complete Feature Inventory — RepairDekho](#02-complete-feature-inventory--repairdekho) *(Source: `02_COMPLETE_FEATURE_INVENTORY.md`)*
3. [03. Complete Application Sitemap — RepairDekho](#03-complete-application-sitemap--repairdekho) *(Source: `03_APPLICATION_SITEMAP.md`)*
4. [04. Customer Application Workflows — RepairDekho](#04-customer-application-workflows--repairdekho) *(Source: `04_CUSTOMER_APP_WORKFLOW.md`)*
5. [05. Admin Panel Workflows — RepairDekho](#05-admin-panel-workflows--repairdekho) *(Source: `05_ADMIN_PANEL_WORKFLOW.md`)*
6. [06. Technician Application Workflows — RepairDekho](#06-technician-application-workflows--repairdekho) *(Source: `06_TECHNICIAN_WORKFLOW.md`)*
7. [07. Complete Database Architecture Audit — RepairDekho](#07-complete-database-architecture-audit--repairdekho) *(Source: `07_DATABASE_ARCHITECTURE.md`)*
8. [08. Data Flow Diagram & Analysis — RepairDekho](#08-data-flow-diagram--analysis--repairdekho) *(Source: `08_DATA_FLOW_DIAGRAM.md`)*
9. [09. Complete Technical Architecture — RepairDekho](#09-complete-technical-architecture--repairdekho) *(Source: `09_SYSTEM_ARCHITECTURE.md`)*
10. [10. API & External Integrations Documentation — RepairDekho](#10-api--external-integrations-documentation--repairdekho) *(Source: `10_API_DOCUMENTATION.md`)*
11. [11. Complete Project File Map — RepairDekho](#11-complete-project-file-map--repairdekho) *(Source: `11_PROJECT_FILE_MAP.md`)*
12. [12. Functional Testing & QA Audit Report — RepairDekho](#12-functional-testing--qa-audit-report--repairdekho) *(Source: `12_FUNCTIONAL_TEST_REPORT.md`)*
13. [13. Security Audit Report — RepairDekho](#13-security-audit-report--repairdekho) *(Source: `13_SECURITY_AUDIT.md`)*
14. [14. Performance Audit Report — RepairDekho](#14-performance-audit-report--repairdekho) *(Source: `14_PERFORMANCE_AUDIT.md`)*
15. [15. Prioritized Recommendations & Remediation Roadmap — RepairDekho](#15-prioritized-recommendations--remediation-roadmap--repairdekho) *(Source: `15_FINAL_RECOMMENDATIONS.md`)*

## Visual Diagrams Index

- `diagram_application_sitemap.svg`
- `diagram_data_flow.svg`
- `diagram_database_erd.svg`
- `diagram_feature_workflows.svg`
- `diagram_system_architecture.svg`


---

<!-- SOURCE: 01_EXECUTIVE_SUMMARY.md -->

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

---

<!-- SOURCE: 02_COMPLETE_FEATURE_INVENTORY.md -->

# 02. Complete Feature Inventory — RepairDekho

> **Audit Scope:** Every feature listed below was verified directly against the Kotlin source code, Compose UI screens, ViewModels, Room DAOs, and Gradle configuration. UI buttons without working backend/storage logic are explicitly marked as **PARTIALLY IMPLEMENTED**, **BROKEN**, or **MISSING**.

---

## Summary Scorecard by Module

| Category | Discovered Items | Implemented (Local) | Partially Implemented | Broken / Contradicted | Missing |
|---|---:|---:|---:|---:|---:|
| **A. Customer Application** | 19 | 6 | 9 | 2 | 2 |
| **B. Admin Panel** | 13 | 4 | 5 | 1 | 3 |
| **C. Technician Application** | 9 | 0 | 0 | 0 | 9 |
| **D. Backend & Shared Services** | 7 | 1 | 2 | 2 | 2 |
| **E. Extra Discovered Features** | 5 | 2 | 2 | 1 | 0 |
| **TOTAL** | **53** | **13** | **18** | **6** | **16** |

---

## Category A: Customer Application (19 Features)

### 1. Home Screen (`HomeScreen.kt`, `HomeHeader.kt`, `HeroBanner.kt`)
- **WHAT IT DOES:** Acts as the main storefront showing city location, promotional banners, device/brand picker, common repair problems, model-specific repair pricing, Wiki/AI specs, customer testimonials, and quick booking triggers.
- **HOW IT WORKS:** `MainActivity` loads `HomeScreen` when `currentTab == AppTab.HOME`. Uses `HomeHeader`, `HeroBanner` (4-slide pager), `BrandModelSelectorCard`, `ProblemChecklistSection`, `ModelSpecificReviewsSection`, `DeviceServicesCatalogLayout`, `CustomerReviewsSection`, and `TrustAndPromoSections`.
- **WHERE DATA GOES:** Reads from `RepairViewModel` StateFlows (`repairIssues`, `selectedModel`, `customerReviews`, `discountCodes`). Clicking any service/banner opens `MultiStepBookingSheet`.
- **WHICH OTHER MODULE USES IT:** Shares underlying Room data (`device_models`, `repair_issues`, `customer_reviews`, `discount_codes`) with Admin Panel.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Works smoothly on-device, but `HomeHeader` hardcodes the offer count badge as `"2"` (`HomeHeader.kt:148`) instead of reading the live count of `discountCodes` (4 default), and imports unused `ServiceEligibilityBanner` (`HomeScreen.kt:44`).

### 2. Device Selection (`DeviceType`: Phone, Tablet, iPad, Apple Watch)
- **WHAT IT DOES:** Lets customers filter repairable devices by form factor (Phone, Tablet, iPad, Apple Watch).
- **HOW IT WORKS:** `RepairableDevicesSection` on Home and Step 1 of `MultiStepBookingSheet` update `selectedDeviceType` in `RepairRepository` or local wizard state, persisting `lastSelectedCategory` in `UserPreferenceDao`.
- **WHERE DATA GOES:** Stored in `user_preferences.lastSelectedCategory` (`UserPreferenceEntity.kt`).
- **WHICH OTHER MODULE USES IT:** Filtered model lists in Home and Booking Wizard; Admin can select `DeviceType` when adding models (`AdminAddCatalogEntityScreen.kt`).
- **WHETHER IT WORKS CORRECTLY:** **IMPLEMENTED** — Persists locally in Room and updates model filtering.

### 3. Brand and Model Selection (`BrandModelSelectorCard.kt`, `DeviceBrandModelBottomSheet.kt`)
- **WHAT IT DOES:** Allows choosing among 8 brands and 40+ phone/tablet/watch models, with search by model name or serial number (e.g., `"A3106"`).
- **HOW IT WORKS:** Brands come from a hardcoded list in `RepairRepository.brands`; device models stream reactively from `DeviceModelDao` (`device_models` table). Search runs across brands (`getFilteredModels`).
- **WHERE DATA GOES:** Selected `brandId` and `modelId` save to `user_preferences`.
- **WHICH OTHER MODULE USES IT:** Admin Tab 3 (`Catalog`) adds/edits/disables models in `device_models`, which automatically appears here on the same device.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Models are dynamic in Room, **but the 8 Brands (`Apple`, `Samsung`, `OnePlus`, `Xiaomi`, `Vivo`, `Oppo`, `Realme`, `Google`) are hardcoded in RAM** (`RepairRepository.kt`) and cannot be edited or added in Admin.

### 4. Repair Category (`RepairIssueItem.iconKey` & `RepairServicesCatalogTab`)
- **WHAT IT DOES:** Groups repairs into types such as Screen/Display, Battery, Charging Port, Camera, Speaker/Mic, Liquid Damage, and Back Glass.
- **HOW IT WORKS:** Uses string `iconKey` / `category` tags on `RepairIssueEntity` / `RepairService` to pick icons and filter chips.
- **WHERE DATA GOES:** Stored as plain string (`iconKey`, `category`) inside `repair_issues` and `repair_services`.
- **WHICH OTHER MODULE USES IT:** Admin Catalog filters services using these same keys; Booking Wizard Step 3 maps `iconKey` to icons.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Works as visual tags, **but there is no dedicated `categories` database table** and `AdminCatalogTab` vs `AdminCatalogScreen` use slightly inconsistent icon keys (e.g., `"display"` vs `"screen"`, `"audio"` vs `"speaker"`).

### 5. Fault Selection (`ProblemChecklistSection.kt`, `MultiStepBookingSheet.kt` Step 3)
- **WHAT IT DOES:** Lets customers check one or more device faults (or choose `"Need Doorstep Diagnosis Only? (₹149)"`) and type symptom notes per fault (e.g., `"green line on screen"`).
- **HOW IT WORKS:** Updates `selectedIssueIds` and `issueDescriptions` map in `RepairViewModel` / `MultiStepBookingSheet`, combining them into `issuesDetails` string upon confirmation.
- **WHERE DATA GOES:** Saved into `repair_bookings.issuesSummary` (`" | "` joined titles) and `repair_bookings.issuesDetails`.
- **WHICH OTHER MODULE USES IT:** Admin Orders (`AdminBookingActionCard` & `AdminOrderDetailDetailView`) displays the customer's fault notes verbatim.
- **WHETHER IT WORKS CORRECTLY:** **IMPLEMENTED** — Multi-issue selection, inspection-only toggle, and per-issue symptom notes reach Admin correctly on the same device.

### 6. Repair Pricing (`RepairRepository.getCalibratedIssueCost`, `LockedPriceView.kt`)
- **WHAT IT DOES:** Calculates estimated repair prices calibrated by the selected phone's price tier (e.g., flagship OLED costs more than budget LCD), plus coupon discounts.
- **HOW IT WORKS:** `getCalibratedIssueCost(issue, model)` adjusts issue cost based on `model.startingPrice` (`0.6f` / `0.7f` / `0.45f` multipliers for flagship/mid/budget), and Step 5 subtracts coupon value from `discount_codes`.
- **WHERE DATA GOES:** Calculated `finalPrice` saves to `repair_bookings.totalAmount`.
- **WHICH OTHER MODULE USES IT:** Admin Orders reads `booking.totalAmount`; Admin Catalog edits base `startingPrice` and `estimatedCost`.
- **WHETHER IT WORKS CORRECTLY:** **BROKEN (Pricing Mismatch Bug)** — Two inconsistencies exist:
  1. `MultiStepBookingSheet.kt:250` totals `totalCost` using calibrated prices, **but Step 5's itemized breakdown (`line 1202`) and `MinimizedBookingBar` (`MainActivity.kt:241`) show raw uncalibrated `issue.estimatedCost`**, so the line items may not add up to the total!
  2. `device_services` holds per-model prices, **but the Customer Booking Wizard ignores `device_services`** and uses `repair_issues` + multiplier formula instead. Also, `LockedPriceView.kt` still exists even though location lock was supposedly removed.

### 7. Service Booking (`MultiStepBookingSheet.kt`, `BookingStepperCard.kt`)
- **WHAT IT DOES:** Guides customers through a 5-step repair booking wizard (`1. Brand/Type → 2. Model → 3. Faults → 4. Doorstep & Slot → 5. Summary & Confirm`) with minimize/resume support.
- **HOW IT WORKS:** `MultiStepBookingSheet` binds to `RepairViewModel` wizard state (`wizardStep`, `isWizardMinimized`, etc.). Dismissing minimizes to `MinimizedBookingBar`. Confirming invokes `RepairViewModel.confirmWizardBooking()`.
- **WHERE DATA GOES:** Inserts `BookingEntity` into `repair_bookings` via `BookingDao.insertBooking()` on `Dispatchers.IO`.
- **WHICH OTHER MODULE USES IT:** Redirects customer to `MyRepairsScreen`; same-device `AdminPanelScreen` displays the booking via `BookingDao.getAllBookings()` Flow.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Works end-to-end on one device via Room, **but has dead legacy duplicates** (`RepairDialogs.kt:BookingBottomSheet` and `RepairViewModel.confirmBooking` are unused), **hardcodes `val step1Done = true` in `BookingStepperCard.kt:133`**, and uses a stale hardcoded fallback date `"Tomorrow (Oct 23)"` (`RepairViewModel.kt:78`).

### 8. Customer Details (`OnboardingGateScreen.kt`, `ProfileScreen.kt`, Wizard Step 4)
- **WHAT IT DOES:** Captures customer's Name, Primary Mobile, Alternate/WhatsApp Phone, Complete Address, and Nearby Landmark.
- **HOW IT WORKS:** Pre-populates forms from `user_preferences` (default fallback values: `"Nishant Jaat"`, `"+91 98765 43210"`, `"Sector 100, Noida"`). Edits save via `UserPreferenceDao`.
- **WHERE DATA GOES:** Stored in `user_preferences (id=1)` and copied onto each `BookingEntity` in `repair_bookings`.
- **WHICH OTHER MODULE USES IT:** Admin Order Cards & `CustomerProfileDossierDialog` display these contact fields with one-tap Call/WhatsApp buttons.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Works locally, but **there is no real customer account/authentication** (only a single local row `id = 1`, and login/OTP `"4821"` in `OnboardingGateScreen.kt:79,277` is never validated).

### 9. Address & Location (`LocationHelper.kt`, `LocationPermissionRationaleDialog.kt`, `UnserviceableAreaScreen.kt`)
- **WHAT IT DOES:** Detects customer GPS location + city/pincode via Google `FusedLocationProviderClient` + `Geocoder`, and checks whether the pincode is enabled in Admin Zones (`serviceable_areas`).
- **HOW IT WORKS:** `MainActivity` requests `ACCESS_FINE_LOCATION`/`ACCESS_COARSE_LOCATION` and calls `LocationHelper.fetchCurrentLocation()`. Step 4 validates the 6-digit pincode against active rows in `serviceable_areas`.
- **WHERE DATA GOES:** Pincode and address store in `RepairRepository.customerPincode` (memory) and `user_preferences` (Room).
- **WHICH OTHER MODULE USES IT:** Admin Tab 0 (`Zones`) controls which pincodes pass Step 4 validation.
- **WHETHER IT WORKS CORRECTLY:** **BROKEN** — Three severe defects:
  1. **Fake Location Fallback (`LocationHelper.kt:151–169`):** If GPS returns null or `Geocoder` fails, `LocationHelper` silently returns `"201301"` (`"Sector 62, Noida, Delhi NCR"`), making out-of-service users appear serviceable!
  2. **Tab Lock Contradiction (`MainActivity.kt:217–221`, `RepairViewModel.kt:259–265`):** Switching to `MY_REPAIRS`, `ACCESSORIES`, or `PROFILE` is blocked when `!isLocationPermissionGranted`, contradicting comments/tests (`LockedPriceView.kt:52`, `ExampleRobolectricTest.kt:680`).
  3. **Dead Screen:** `UnserviceableAreaScreen` is imported in `MainActivity.kt:56` but never displayed.

### 10. Appointment Scheduling (`MultiStepBookingSheet.kt` Step 4)
- **WHAT IT DOES:** Lets customers pick a repair date (`Today`, `Tomorrow`, etc.) and 2-hour doorstep arrival window (`10 AM - 12 PM`, `12 PM - 2 PM`, etc.).
- **HOW IT WORKS:** UI chips update local `selectedDate` / `selectedSlot` in `MultiStepBookingSheet`, saved to `BookingEntity.scheduledDate` & `timeSlot`.
- **WHERE DATA GOES:** `repair_bookings` columns `scheduledDate` and `timeSlot`.
- **WHICH OTHER MODULE USES IT:** Displayed in `MyRepairsScreen` and `AdminPanelScreen`.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Dates and slots are **static UI labels** with zero technician calendar availability, capacity limits, or real-time cutoff validation; `RepairViewModel.kt:78` also retains a stale `"Tomorrow (Oct 23)"` string.

### 11. Booking Confirmation (`MultiStepBookingSheet.kt` Step 5)
- **WHAT IT DOES:** Shows final summary, applies promo coupons (`REPAIR200`, `DEKHO50`, etc.), generates a booking ID (`RD-XXXX`), closes the sheet, and opens `MyRepairsScreen`.
- **HOW IT WORKS:** `RepairViewModel.confirmWizardBooking()` computes `finalPrice`, writes `BookingEntity` to Room, clears minimized wizard state, and sets `currentTab = AppTab.MY_REPAIRS`.
- **WHERE DATA GOES:** `repair_bookings` table (and `issuesDetails` receives `" | Coupon: CODE (-₹X)"` appended text).
- **WHICH OTHER MODULE USES IT:** `MyRepairsScreen` and Admin `Orders`.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Works locally, **but sends zero SMS, WhatsApp, email, or push confirmation**, and coupon deduction is flattened into free-text `issuesDetails` rather than dedicated `couponCode` / `discountAmount` DB columns.

### 12. My Repairs (`MyRepairsScreen.kt`)
- **WHAT IT DOES:** Shows active and past repair bookings, technician details, call/WhatsApp shortcuts, cancellation with reason, 1–5 star ratings, and invoice/warranty popups.
- **HOW IT WORKS:** Observes `RepairViewModel.bookings` (`StateFlow` backed by `BookingDao.getAllBookings()`). Filters into Active vs History sections.
- **WHERE DATA GOES:** Reads `repair_bookings`; cancellations write `status = "Cancelled"` + `cancellationReason`; ratings write `rating` (`1..5`).
- **WHICH OTHER MODULE USES IT:** Admin Tab 1 (`Orders`) sees cancellations and ratings immediately on the same device.
- **WHETHER IT WORKS CORRECTLY:** **IMPLEMENTED (Local Only)** — All local UI actions persist in Room; cross-device sync is absent.

### 13. Repair Tracking (`MyRepairsScreen.kt` 4-Stage Stepper)
- **WHAT IT DOES:** Displays a visual progress bar across 4 milestones (`Scheduled` → `Technician Assigned` → `Technician On The Way` / `Repair In Progress` → `Repair Completed`).
- **HOW IT WORKS:** Maps `BookingStatus` enum to step index and renders progress bars inside each active card.
- **WHERE DATA GOES:** Driven purely by `repair_bookings.status`.
- **WHICH OTHER MODULE USES IT:** Updated only by Admin (`AdminPanelViewModel.updateBookingStatus()`).
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Local Room tracking works, **but there is no live GPS technician map, no ETA countdown from a backend, and no Technician App updating statuses**.

### 14. Warranty (`MyRepairsScreen.kt:InvoiceWarrantyDialog`, `ProfileScreen.kt:WarrantyTermsDialog`)
- **WHAT IT DOES:** Shows promised warranty period per service (e.g., `"6 Months Warranty"`, `"90-Day / 6-Month Assured Warranty"`) in the invoice popup and general policy dialog.
- **HOW IT WORKS:** Copies `issue.warrantyText` from `repair_issues` during booking or displays static text inside `AlertDialog`s (`WarrantyTermsDialog`).
- **WHERE DATA GOES:** Stored only as text inside `BookingEntity.issuesSummary` / in-memory `selectedIssues` (not a dedicated table or expiry timestamp).
- **WHICH OTHER MODULE USES IT:** Admin can view booked issue warranties inside Order Detail.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Informational display only; **no digital warranty certificate, serial/IMEI tracking, or expiry countdown exists**.

### 15. Warranty Claims
- **WHAT IT DOES:** Intended to let customers submit a warranty claim on a completed repair.
- **HOW IT WORKS:** Currently only shows static contact options (`Call Support` / `WhatsApp`) in `ProfileScreen` and `MyRepairsScreen`.
- **WHERE DATA GOES:** None — no claim table, form, or DAO exists.
- **WHICH OTHER MODULE USES IT:** None.
- **WHETHER IT WORKS CORRECTLY:** **MISSING / NOT IMPLEMENTED**.

### 16. Customer Support (`MyRepairsScreen.kt`, `ProfileScreen.kt`, `QuickActionNavigationSheet.kt`)
- **WHAT IT DOES:** Provides 1-tap Call Support and WhatsApp Help links.
- **HOW IT WORKS:** Launches Android `Intent.ACTION_DIAL` (`tel:`) and `Intent.ACTION_VIEW` (`https://wa.me/...`).
- **WHERE DATA GOES:** Leaves the app to Phone Dialer or WhatsApp; no in-app ticket or chat database exists.
- **WHICH OTHER MODULE USES IT:** None (customer-initiated support is not logged in `callCount`; only Admin-initiated calls/WA log to `callCount`).
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Intents work if Phone/WhatsApp apps exist, **but phone numbers conflict across files**:
  - `MyRepairsScreen.kt:205` & `ProfileScreen.kt:406` dial `1800123456`
  - `QuickActionNavigationSheet.kt:257` dials `+919999988888`
  - WhatsApp buttons message `919876543210` (same placeholder number as default customer `"Nishant Jaat"`!).

### 17. Profile and Settings (`ProfileScreen.kt`)
- **WHAT IT DOES:** Displays customer info, Edit Profile dialog, active coupon copy cards, Warranty Policy popup, Support buttons, and a button to launch the Admin Panel.
- **HOW IT WORKS:** Reads/writes `user_preferences` via `RepairViewModel.updateProfile()`; copies coupon codes via `LocalClipboardManager`.
- **WHERE DATA GOES:** Room `user_preferences` row `id = 1`.
- **WHICH OTHER MODULE USES IT:** Wizard Step 4 reads saved name/phone/address; Admin `CustomerProfileDossierDialog` reads the booking copy.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Profile editing and coupon copy work locally, **but there are no real Settings (no logout, no notification toggle, no dark mode toggle, no delete account)** and the **"Open Admin Panel" button (`ProfileScreen.kt:325–330`) has zero authentication**.

### 18. Notifications (`AndroidManifest.xml:7`, `MainActivity.kt:171`)
- **WHAT IT DOES:** Requests `POST_NOTIFICATIONS` permission on Android 13+.
- **HOW IT WORKS:** `MainActivity` launches `RequestPermission(Manifest.permission.POST_NOTIFICATIONS)` and flips an in-memory boolean `RepairRepository.isNotificationPermissionGranted`.
- **WHERE DATA GOES:** Stored in RAM only (`isNotificationPermissionGranted` resets on restart).
- **WHICH OTHER MODULE USES IT:** None.
- **WHETHER IT WORKS CORRECTLY:** **MISSING / DEAD PERMISSION** — Zero notification channels, zero `NotificationManager` code, and zero FCM push messaging exist anywhere in the app.

### 19. Payment and Invoice (`MultiStepBookingSheet.kt`, `MyRepairsScreen.kt:1068–1184`)
- **WHAT IT DOES:** Shows `"Pay on Doorstep / After Repair"` text and lets customers open an `InvoiceWarrantyDialog` on a booking.
- **HOW IT WORKS:** `InvoiceWarrantyDialog` formats `"INV-${booking.bookingId}"` and lists the issues and `totalAmount` on screen.
- **WHERE DATA GOES:** Read-only UI popup from `BookingEntity`; no `paymentStatus`, `paymentMethod`, or `transactionId` column exists.
- **WHICH OTHER MODULE USES IT:** Admin Order Detail shows `"Pay on Doorstep"` badge (`AdminPanelScreen.kt:2218`).
- **WHETHER IT WORKS CORRECTLY:** **MISSING (Payments) / PARTIAL (Invoice)** — No UPI, Razorpay, card gateway, payment confirmation tracking, GST breakup, or downloadable/shareable PDF invoice exists.

---

## Category B: Admin Panel (13 Features)

### 1. Admin Dashboard (`AdminPanelScreen.kt` Header & KPI Ticker)
- **WHAT IT DOES:** Shows a dark-navy Command Header (`Active Zones`, `Orders in Pipeline & GMV`, `Techs Fleet`, `Catalog Models/Services/Offers`, plus `Customer App`, `Reset Gate`, `Exit` buttons).
- **HOW IT DOES IT:** Computes counts/sums directly in Compose from StateFlows (`serviceableAreas`, `bookings`, `technicians`, `models`, `issues`, `discountCodes`).
- **WHERE DATA GOES:** Read-only UI aggregation; clicking KPI tiles switches `selectedTab`.
- **WHICH OTHER MODULE USES IT:** Consumes flows from `AdminPanelViewModel`.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Live local KPIs work, **but displays misleading status text**: `"Room DB v6 • Delhi-NCR Cluster"` (`AdminPanelScreen.kt:315`, even though DB is `version = 8`) and `"Live Sync Active"` (despite no real backend).

### 2. Booking Management (`AdminPanelScreen.kt` Tab 1 & `AdminOrderDetailDetailView`)
- **WHAT IT DOES:** Lists all bookings with search (ID, name, phone), status filter chips, status update dropdown, full-screen order detail view, Call/WA/Maps links, and communication logger.
- **HOW IT WORKS:** Filters `bookings` StateFlow; status updates call `AdminPanelViewModel.updateBookingStatus()` → `BookingDao.updateBookingStatus()`; contact logs increment `callCount` + `lastContactNote`.
- **WHERE DATA GOES:** Room `repair_bookings` table.
- **WHICH OTHER MODULE USES IT:** Customer `MyRepairsScreen` immediately reflects status updates on the same device.
- **WHETHER IT WORKS CORRECTLY:** **IMPLEMENTED (Local Only)** — Works smoothly against local Room DB; no multi-device cloud sync.

### 3. Customer Management (`AdminPanelScreen.kt:CustomerProfileDossierDialog`)
- **WHAT IT DOES:** Displays a customer's name, phone, alternate phone, address, landmark, and call logs **per individual booking**.
- **HOW IT WORKS:** Reads fields embedded on `BookingEntity` rather than a dedicated customer directory.
- **WHERE DATA GOES:** Reads/writes `repair_bookings.callCount` and `lastContactNote`.
- **WHICH OTHER MODULE USES IT:** Booking module.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Works per order, **but there is no Customers list tab, no customer lifetime value/history view, and no `customers` database table**.

### 4. Technician Management (`AdminPanelScreen.kt` Tab 2: Fleet)
- **WHAT IT DOES:** Displays a roster of 4 technicians with specialty, rating, completed repair count, and a `"Call"` button.
- **HOW IT WORKS:** Reads hardcoded `RepairRepository.technicians` list; clicking Call opens `Intent.ACTION_DIAL`.
- **WHERE DATA GOES:** Static read-only in-memory list.
- **WHICH OTHER MODULE USES IT:** `TechnicianSelectModal` in Admin Orders.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Roster displays and dials, **but Admin cannot add, edit, delete, toggle availability, or persist technicians to a database**.

### 5. Device and Model Management (`AdminCatalogScreen.kt`, `AdminAddCatalogEntityScreen.kt`, `AdminCatalogTab.kt`)
- **WHAT IT DOES:** Full CRUD for phone/tablet/watch models (add new model, edit starting price, toggle active/disabled, delete, search, filter by brand) plus simulated Firebase sync.
- **HOW IT WORKS:** Calls `RepairRepository.addCustomModel()`, `updateModelPrice()`, `toggleModelActive()`, `deleteModel()` → updates `DeviceModelDao` + pushes to `FirebaseSyncRepository`.
- **WHERE DATA GOES:** Room `device_models` table + `InMemoryFirebaseRemoteCatalogSource` (unless Firebase initialized).
- **WHICH OTHER MODULE USES IT:** Customer Home & Booking Wizard immediately show added/edited models on the same device.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Local Room CRUD works; **cloud sync is a silent in-memory mock** because Firebase has no `google-services.json`.

### 6. Repair Categories
- **WHAT IT DOES:** Filter chips in Admin Catalog (`All`, `Screen / Display`, `Battery`, `Charging Port`, `Camera`, `Audio / Speaker`, `Liquid Damage`).
- **HOW IT WORKS:** Filters `RepairIssueItem` list by string matching on `iconKey`.
- **WHERE DATA GOES:** String property on `repair_issues` / `repair_services`.
- **WHICH OTHER MODULE USES IT:** Customer Step 3 icon mapping.
- **WHETHER IT WORKS CORRECTLY:** **MISSING (Dedicated Management) / PARTIAL (Static Filter)** — Admin cannot create, rename, or delete repair categories.

### 7. Pricing Management (`AdminCatalogScreen.kt`, `AdminCatalogTab.kt`)
- **WHAT IT DOES:** Allows editing model `startingPrice`, editing service `estimatedCost`, and managing discount coupons (in `AdminCatalogSection` / `DiscountCodeDao`).
- **HOW IT WORKS:** Updates `device_models.startingPrice` and `repair_issues.estimatedCost` (and `repair_services.cost` when using sync paths).
- **WHERE DATA GOES:** Room `device_models`, `repair_issues`, `discount_codes`.
- **WHICH OTHER MODULE USES IT:** Customer pricing calculation.
- **WHETHER IT WORKS CORRECTLY:** **BROKEN (Wiring & Sync Gaps)** —
  1. **Coupon Tab Unreachable in Main Admin Flow!** `AdminPanelScreen` Tab 3 renders `AdminCatalogScreen` (which only has Models + Services subtabs), whereas `AdminCatalogSection` (in `AdminCatalogTab.kt`, which has the **Coupons/Discounts subtab**) is **never rendered** by `AdminPanelScreen`! So Admin UI currently has **no reachable screen to add/edit/delete coupons**, even though `AdminPanelViewModel` and `DiscountCodeDao` support it!
  2. Updating a service price in `repair_issues` does not update `device_services`.

### 8. Service Locations (`AdminPanelScreen.kt` Tab 0: Zones)
- **WHAT IT DOES:** Full CRUD for serviceable pincodes (add 6-digit pincode, area name, city, min order value; toggle active/inactive switch; delete zone).
- **HOW IT WORKS:** Writes to `ServiceableAreaDao` (`serviceable_areas` table) via `RepairRepository`.
- **WHERE DATA GOES:** Room `serviceable_areas`.
- **WHICH OTHER MODULE USES IT:** Customer Onboarding & Booking Wizard Step 4 pincode check.
- **WHETHER IT WORKS CORRECTLY:** **IMPLEMENTED (Local Only)** — Tested in Robolectric; admin changes immediately allow/block customer bookings on the same device.

### 9. Assignment Management (`AdminPanelScreen.kt:TechnicianSelectModal`)
- **WHAT IT DOES:** Lets Admin assign one of the 4 technicians to a booking, automatically switching status to `"Technician Assigned"`.
- **HOW IT WORKS:** Calls `AdminPanelViewModel.assignTechnician(bookingId, tech)`.
- **WHERE DATA GOES:** Updates `bookings` in-memory `StateFlow` and calls `BookingDao.updateBookingStatus(bookingId, "Technician Assigned", tech.name)`.
- **WHICH OTHER MODULE USES IT:** Customer `MyRepairsScreen` displays assigned technician's name.
- **WHETHER IT WORKS CORRECTLY:** **BROKEN (`technicianPhone` Data Loss Bug)** — `RepairRepository.assignTechnician()` (`lines 1333–1351`) updates `technicianPhone` in RAM, **but `BookingDao.updateBookingStatusAndTechnician()` (`BookingDao.kt:28–29`) only updates `status` and `technicianName` in SQLite!** When Room re-emits or the app restarts, `technicianPhone` silently reverts to entity default `"+91 98765 43210"` for every technician!

### 10. Payment Management
- **WHAT IT DOES:** Shows `"Total Revenue"` KPI (`sumOf { totalAmount }` for `COMPLETED` bookings) and `"GMV"` in the header.
- **HOW IT WORKS:** Simple Compose sum over `bookings` list; no payment status, refund, payout, or ledger exists.
- **WHERE DATA GOES:** Read-only calculation from `repair_bookings.totalAmount`.
- **WHICH OTHER MODULE USES IT:** None.
- **WHETHER IT WORKS CORRECTLY:** **MISSING / NOT IMPLEMENTED** — No payment verification, COD collection reconciliation, refunds, or technician settlement exists.

### 11. Warranty Management
- **WHAT IT DOES:** Intended to manage warranties and warranty claims.
- **HOW IT WORKS:** Not present in Admin Panel.
- **WHERE DATA GOES:** None.
- **WHICH OTHER MODULE USES IT:** None.
- **WHETHER IT WORKS CORRECTLY:** **MISSING / NOT IMPLEMENTED**.

### 12. Reports and Analytics (`AdminPanelScreen.kt`, `RepairServicesPriceDistributionChart.kt`)
- **WHAT IT DOES:** Shows top KPI counters (Active Zones, Pipeline Orders, GMV, Revenue, Active Visits, Tech count, Model/Service/Offer counts) and a custom Canvas bar chart of service price tiers (`AdminCatalogTab.kt` only).
- **HOW IT WORKS:** Purely client-side Kotlin list sums and Canvas bars; no date filters, CSV/PDF exports, or cohort charts.
- **WHERE DATA GOES:** Derived in memory from Room flows.
- **WHICH OTHER MODULE USES IT:** None.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Top KPIs work, **but the price distribution chart (`RepairServicesPriceDistributionChart`) lives inside unused `AdminCatalogSection` (`AdminCatalogTab.kt:557`) and isn't shown in active `AdminCatalogScreen`**.

### 13. Settings and Permissions (Admin Auth & RBAC)
- **WHAT IT DOES:** Intended to protect Admin Panel with credentials/roles and manage staff permissions.
- **HOW IT WORKS:** Currently **does not exist**. `AdminActivity` is an exported launcher activity and also directly opened from Customer `ProfileScreen` & `QuickActionNavigationSheet`. Includes a `"Reset Gate"` dev button (`AdminPanelScreen.kt:337`).
- **WHERE DATA GOES:** None.
- **WHICH OTHER MODULE USES IT:** Customer app links into Admin without gating.
- **WHETHER IT WORKS CORRECTLY:** **MISSING (CRITICAL SECURITY FLAW)**.

---

## Category C: Technician Application (9 Features — 100% MISSING)

Every item requested under Category C was checked across the entire codebase (`AndroidManifest.xml`, `ui/screens/`, `ui/dialogs/`, `ui/AdminPanelViewModel.kt`, `ui/RepairViewModel.kt`):

| # | Feature | Audit Status | Actual Code Reality |
|---|---|---|---|
| 1 | Technician Login | **MISSING** | No Technician Activity, login screen, or credential store exists. |
| 2 | Assigned Jobs | **MISSING** | No inbox or query filters bookings per logged-in technician. |
| 3 | Booking Details | **MISSING** | Only Admin can open `AdminOrderDetailDetailView`. |
| 4 | Customer Contact | **MISSING** | Only Admin (`Orders`) and Customer (`MyRepairs`) have Call/WhatsApp buttons. |
| 5 | Job Status | **MISSING** | Technicians cannot change status; only Admin dropdown changes `BookingStatus`. |
| 6 | Repair Updates | **MISSING** | Technicians cannot enter diagnostic notes or parts used. |
| 7 | Photos and Videos | **MISSING** | CameraX is commented out in Gradle; no camera, media picker, or file upload exists. |
| 8 | Payment Status | **MISSING** | No COD/UPI cash-collected confirmation workflow exists. |
| 9 | Job Completion | **MISSING** | No OTP/signature completion handshake exists; Admin manually sets `COMPLETED`. |

---

## Category D: Backend and Shared Services (7 Features)

### 1. Authentication
- **WHAT IT DOES:** Customer onboarding form with prefilled name/phone and 4-digit OTP box (`"4821"`).
- **HOW IT WORKS:** `OnboardingGateScreen.kt:277–284` lets the user click `"Verify & Login"` without checking `otpCode`, saving locally to `user_preferences`. Firebase Auth, Credential Manager, and Google Sign-In are commented out in `app/build.gradle.kts:116–119`.
- **WHETHER IT WORKS CORRECTLY:** **MISSING / MOCKED** — Zero real authentication exists for Customers, Admins, or Technicians.

### 2. Database (`RepairDatabase.kt`)
- **WHAT IT DOES:** Stores bookings, preferences, zones, models, issues, services, device-service mappings, coupons, and reviews in local SQLite via Room (`version = 8`).
- **WHETHER IT WORKS CORRECTLY:** **IMPLEMENTED (Local Only)** — Works reliably for single-device storage, but lacks foreign keys, schema export, and safe migrations (uses `.fallbackToDestructiveMigration()`).

### 3. API Endpoints
- **WHAT IT DOES:** Intended to connect Customer, Admin, and Technician apps via REST or cloud SDKs.
- **HOW IT WORKS:** Retrofit, OkHttp, and Moshi are declared in `app/build.gradle.kts`, **but zero `@GET`/`@POST` Retrofit interfaces or HTTP calls exist in Kotlin**. `FirestoreRemoteCatalogSource` runs offline fallback because `google-services.json` and `INTERNET` permission are missing.
- **WHETHER IT WORKS CORRECTLY:** **MISSING / BROKEN**.

### 4. File Storage
- **WHAT IT DOES:** Stores static marketing banners and icons inside `app/src/main/res/drawable/` (16 local images/XMLs).
- **WHETHER IT WORKS CORRECTLY:** **MISSING (Dynamic Cloud Storage)** — No Firebase Storage, S3, or local photo upload exists for device damage photos or PDF invoices.

### 5. Notifications
- **WHAT IT DOES:** Asks for `POST_NOTIFICATIONS` permission at launch (`MainActivity.kt:171`).
- **WHETHER IT WORKS CORRECTLY:** **MISSING** — Zero FCM SDK, notification channels, or `NotificationCompat` builders exist.

### 6. External Integrations
- **WHAT IT DOES:** Integrates Google Play Services `FusedLocationProviderClient` + Android `Geocoder` for address detection, and Android `Intent`s (`ACTION_DIAL`, `https://wa.me/`, `geo:0,0`) for Phone/WhatsApp/Maps.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — External Intents work cleanly; `LocationHelper` is **broken by a hardcoded `"201301"` fallback**; Firebase/AI/Retrofit integrations are inactive.

### 7. Security Rules
- **WHAT IT DOES:** Intended to protect cloud database reads/writes by role and ownership.
- **WHETHER IT WORKS CORRECTLY:** **MISSING** — No `firestore.rules` or `firebase-blueprint.json` exists in the project.

---

## Category E: Additional Discovered Features (5 Extra Features)

### 1. Accessories Store & Cart (`AccessoriesScreen.kt`, `RepairRepository.kt`)
- **WHAT IT DOES:** Displays 5 hardcoded mobile accessories (Tempered Glass, GaN Charger, USB-C Cable, MagSafe Case, Cleaning Kit) with category filters and `"Add to Cart"` toggles.
- **WHERE DATA GOES:** `RepairRepository.cartItemIds` (`MutableStateFlow<Set<String>>` in RAM only).
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Filter and Add/Remove Cart toggle work in memory, **but there is no Cart Checkout, no Accessory Order table, no Admin accessory management, and the cart resets when the app restarts**.

### 2. Customer Reviews Section (Home & Model-Specific) (`CustomerReviewsSection.kt`, `ModelSpecificReviewsSection.kt`, `WriteReviewModal.kt`)
- **WHAT IT DOES:** Shows doorstep customer reviews on Home (`CustomerReviewsSection`) and directly under the selected phone model (`ModelSpecificReviewsSection`) with service filter pills, helpful upvotes (`helpfulCount`), and a `"Write a Review"` modal.
- **WHERE DATA GOES:** Room `customer_reviews` table (`ReviewDao`).
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED (3 Bugs Found):**
  1. `ModelSpecificReviewsSection.kt:82–85`: Filter state starts as `"All"`, while chip labels use `"All Fixes"`, so no filter chip highlights initially.
  2. `ModelSpecificReviewsSection.kt:89`: Mixes `"global"` general reviews into every device model carousel instead of strictly model-matched reviews.
  3. `MainActivity.kt:318`: Submitting a review from Home hardcodes `serviceId = "issue_screen"` regardless of which service the customer actually experienced.

### 3. Reviews Moderation Tab (`AdminReviewsTab.kt`)
- **WHAT IT DOES:** Lets Admin view all `customer_reviews`, filter by rating/model, and delete reviews.
- **WHERE DATA GOES:** Deletes rows from Room `customer_reviews` (`ReviewDao.deleteReviewById()`).
- **WHETHER IT WORKS CORRECTLY:** **IMPLEMENTED (Local Only)** — Works against Room locally.

### 4. "Wikipedia & AI SEO Knowledge" Panel (`ModelSpecificReviewsSection.kt`, `RepairRepository.getWikiInfoForModel`)
- **WHAT IT DOES:** Displays an expandable `"RepairDekho Wiki • AI Knowledge Base"` card under each selected phone model with specs, OEM warranty claims, `"SEO Schema Markup"` badge, and Q&A snippets intended for Google/AI search ranking.
- **WHERE DATA GOES:** Hardcoded Kotlin `when` block (`RepairRepository.kt:1994–2074`) returning static strings for Apple, Samsung, or generic devices — plus hardcoded `"4.9f"` rating / `"3840"` reviews.
- **WHETHER IT WORKS CORRECTLY:** **BROKEN / COSMETIC ONLY** — Android Kotlin Compose UI inside an APK is invisible to Google Search crawlers and AI search bots! There is **no public website/URL, no HTML `<script type="application/ld+json">` Schema.org output, no Wikipedia API, and no live Gemini/Firebase AI generation**.

### 5. Minimized Floating Booking Bar (`MinimizedBookingBar.kt`)
- **WHAT IT DOES:** Keeps an in-progress booking wizard pinned as a compact resume bar above the bottom navigation bar if the user minimizes the sheet to browse other tabs.
- **WHERE DATA GOES:** In-memory StateFlows inside `RepairViewModel`.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Resume/close works nicely across tabs, **but shows uncalibrated base cost sum (`MainActivity.kt:241`) rather than the calibrated model price**.

---

<!-- SOURCE: 03_APPLICATION_SITEMAP.md -->

# 03. Complete Application Sitemap — RepairDekho

> **Plain-English Summary:** Your Android project compiles into **one app package** (`com.aistudio.repairdekho.nvkxyz`) that installs **two separate home-screen launcher icons**: **RepairDekho** (Customer App) and **RepairDekho Admin** (Admin Suite). There is **no Technician App**. Instead of standard Android Navigation routes, screens switch using simple state variables (`AppTab` enum on Customer side, integer `selectedTab` on Admin side) and pop-up bottom sheets/dialogs.

---

## Visual Sitemap Diagram (SVG)

See the full color-coded visual map in: [`diagram_application_sitemap.svg`](./diagram_application_sitemap.svg)

---

## Interactive Mermaid Sitemap

```mermaid
flowchart TD
    %% Entry Points
    L1(["Launcher Icon 1: RepairDekho Customer\n(.MainActivity)"]) --> OG["OnboardingGateScreen\n(Name, Phone, Mock OTP 4821, Pincode)"]
    OG -->|"Complete Onboarding\n(or auto-skip on debug/test)"| MC

    L2(["Launcher Icon 2: RepairDekho Admin\n(.AdminActivity - Exported)"]) --> AP

    %% Customer App Main Scaffold
    subgraph CUSTOMER ["Customer Application (.MainActivity)"]
        MC["Main Scaffold\n(BottomNavBar + Center Book FAB)"]
        MC -->|"Tab: HOME"| H["HomeScreen\n(Banners, Device Picker, Issues,\nModel Reviews, Wiki Card, Testimonials)"]
        MC -->|"Tab: MY_REPAIRS\n(Blocked if GPS denied!)"| MR["MyRepairsScreen\n(Active/Past Jobs, 4-Step Tracker,\nCancel, Rate, Invoice/Warranty)"]
        MC -->|"Tab: ACCESSORIES\n(Blocked if GPS denied!)"| ACC["AccessoriesScreen\n(5 Items, Memory Cart - No Checkout)"]
        MC -->|"Tab: PROFILE\n(Blocked if GPS denied!)"| PROF["ProfileScreen\n(Edit Profile, Coupons, Warranty,\nSupport, Open Admin Button)"]

        %% Home & Shared Modals
        H -->|"Tap Device Selector"| DBM[["DeviceBrandModelBottomSheet"]]
        H -->|"Tap Write Review"| WRM[["WriteReviewModal"]]
        H -->|"Tap City / Offers"| COD[["City & Offers Dialogs"]]
        MC -->|"Tap Menu / Quick Action"| QAS[["QuickActionNavigationSheet"]]
        MC -->|"Denied GPS Trigger"| LRD[["LocationPermissionRationaleDialog"]]

        %% Booking Wizard Flow
        H & MR & ACC & PROF & MC -->|"Book CTA / FAB / Service Card"| WIZ[["MultiStepBookingSheet\nStep 1: Type & Brand\nStep 2: Model\nStep 3: Faults / Rs.149 Checkup\nStep 4: Address, Pincode, Slot\nStep 5: Coupon & Confirm"]]
        WIZ -->|"Swipe/Minimize"| MIN["MinimizedBookingBar\n(Pinned Above Bottom Nav)"]
        MIN -->|"Tap Resume"| WIZ
        WIZ -->|"Booking Confirmed"| MR

        %% Secondary Dialogs on MyRepairs & Profile
        MR -->|"Tap Invoice/Warranty"| IWD[["InvoiceWarrantyDialog"]]
        MR -->|"Tap Cancel"| CRD[["CancellationReasonDialog"]]
        MR -->|"Tap Rate"| ROD[["RateOrderDialog"]]
        PROF -->|"Tap Edit / Policy"| PRD[["EditProfile & WarrantyTerms Dialogs"]]

        %% Dead Screen
        UNW["UnserviceableAreaScreen\n(DEAD - Imported, Never Rendered)"]
    end

    %% Security Bypass Links
    PROF -.->|"CRITICAL: Open Admin Panel\n(Zero Auth Check)"| L2
    QAS -.->|"CRITICAL: Switch to Admin\n(Zero Auth Check)"| L2

    %% Admin Panel
    subgraph ADMIN ["Admin Suite (.AdminActivity)"]
        AP["AdminPanelScreen\n(Command Header + KPI Ticker + 5 Tabs)"]
        AP -->|"Tab 0"| AZ["Zones Tab\n(Add/Toggle/Delete Pincodes)"]
        AP -->|"Tab 1"| AO["Orders Tab\n(Search, Status Filter, Status Menu)"]
        AP -->|"Tab 2"| AF["Fleet Tab\n(4 Hardcoded Techs - Call Only)"]
        AP -->|"Tab 3"| AC["AdminCatalogScreen\n(Models & Services CRUD + Mock Sync)"]
        AP -->|"Tab 4"| AR["AdminReviewsTab\n(Filter & Delete Customer Reviews)"]

        AO -->|"Tap Order Dossier"| AOD["AdminOrderDetailDetailView\n(Full Breakdown + Contact Logger)"]
        AO & AOD -->|"Tap Assign Tech"| TSM[["TechnicianSelectModal"]]
        AO -->|"Dossier Dialog (unused path)"| CPD[["CustomerProfileDossierDialog"]]

        AC -->|"Tap New Entity"| AAC["AdminAddCatalogEntityScreen\n(Add Device Model / Repair Service)"]
        AC_ALT["AdminCatalogSection (AdminCatalogTab.kt)\n(DEAD/UNREACHABLE UI with Coupons Subtab & Chart)"]

        AP -->|"Tap Customer App / Reset Gate"| L1
        AP -->|"Tap Exit"| EXIT(["finish() Closes AdminActivity"])
    end

    %% Missing Tech App
    TECH["Technician App\n(MISSING - 0 Screens, 0 Activities)"]

    %% External OS Exit Points
    MR & PROF & QAS & AO & AF & AOD -->|"External Android Intents"| EXT(["Phone Dialer (tel:) | WhatsApp (wa.me) | Google Maps (geo:)"])
```

---

## Navigation Mechanics & Discovered Screens List

**Important Technical Note:** Jetpack Navigation Compose (`androidx.navigation.compose`) is **commented out** in `app/build.gradle.kts:105`. There are **no `@Serializable` routes or string navigation graphs** anywhere in the codebase. Back-button behavior relies on manual `BackHandler` blocks inside individual screens.

### Complete Screen & Modal Inventory (25 UI Surfaces)

#### A. Entry & Customer Screens (6)
1. **`OnboardingGateScreen`** (`ui/screens/OnboardingGateScreen.kt`)
   - *Entry:* Default first screen on fresh install if `hasCompletedOnboarding == false` (note: `MainActivity.kt:85–88` notes it skips gate during `Debug`/`Instrumentation` or relies on Room flag).
   - *Exit:* Completes onboarding → opens Main Scaffold (`HomeScreen`).
2. **`HomeScreen`** (`ui/screens/HomeScreen.kt`)
   - *Entry:* Default tab (`AppTab.HOME`) in `MainActivity`.
   - *Exit:* Bottom tabs, Quick Action menu, Booking FAB/cards, Device Selector sheet, Review modal.
3. **`MyRepairsScreen`** (`ui/screens/MyRepairsScreen.kt`)
   - *Entry:* Bottom nav tab `AppTab.MY_REPAIRS` or automatic redirect after booking confirmation.
   - *Exit:* `BackHandler` → returns to `HOME`. Opens Invoice, Cancel, Rate dialogs, or Dialer/WhatsApp.
4. **`AccessoriesScreen`** (`ui/screens/AccessoriesScreen.kt`)
   - *Entry:* Bottom nav tab `AppTab.ACCESSORIES`.
   - *Exit:* `BackHandler` → returns to `HOME`. (No checkout screen!)
5. **`ProfileScreen`** (`ui/screens/ProfileScreen.kt`)
   - *Entry:* Bottom nav tab `AppTab.PROFILE`.
   - *Exit:* `BackHandler` → returns to `HOME`. Opens Edit Profile, Warranty Terms, Support Dialer/WhatsApp, or **launches `AdminActivity` directly**.
6. **`UnserviceableAreaScreen`** (`ui/screens/UnserviceableAreaScreen.kt`) — **DEAD / UNUSED**
   - *Status:* Imported at `MainActivity.kt:56`, never called in `setContent`.

#### B. Customer Modals & Overlay Sheets (11)
7. **`MultiStepBookingSheet`** (`ui/dialogs/MultiStepBookingSheet.kt`) — 5-step repair booking wizard (`ModalBottomSheet`).
8. **`MinimizedBookingBar`** (`ui/components/MinimizedBookingBar.kt`) — Persistent floating bar when wizard is minimized.
9. **`DeviceBrandModelBottomSheet`** (`ui/dialogs/DeviceBrandModelBottomSheet.kt`) — Full device/brand picker triggered from Home.
10. **`WriteReviewModal`** (`ui/dialogs/WriteReviewModal.kt`) — Submit star rating & text review for a device model.
11. **`QuickActionNavigationSheet`** (`ui/dialogs/QuickActionNavigationSheet.kt`) — Hamburger/quick-menu bottom sheet (includes direct Admin switch & support call).
12. **`LocationPermissionRationaleDialog`** (`ui/dialogs/LocationPermissionRationaleDialog.kt`) — Explains GPS permission; **incorrectly triggered when blocking non-Home tabs**.
13. **`InvoiceWarrantyDialog`** (`ui/screens/MyRepairsScreen.kt:1068`) — Read-only bill & warranty view.
14. **`CancellationReasonDialog`** (`ui/screens/MyRepairsScreen.kt`) — Cancel booking with preset/custom reason.
15. **`RateOrderDialog`** (`ui/screens/MyRepairsScreen.kt`) — 1–5 star rating popup for completed orders.
16. **`EditProfileDialog` & `WarrantyTermsDialog`** (`ui/screens/ProfileScreen.kt`) — Edit local user info / view warranty text.
17. **`CitySelectorDialog` & `ActiveOffersDialog`** (`ui/components/HomeHeader.kt` / `MainActivity.kt`) — Pick service city or copy coupon codes.
*(Plus 1 dead unused sheet: `BookingBottomSheet` in `ui/dialogs/RepairDialogs.kt:68`.)*

#### C. Admin Panel Screens & Modals (8)
18. **`AdminPanelScreen`** (`ui/screens/AdminPanelScreen.kt`) — Main 5-tab command console (Zones, Orders, Fleet, Catalog, Reviews).
19. **`AdminOrderDetailDetailView`** (`ui/screens/AdminPanelScreen.kt:1904`) — Full-screen breakdown of an individual booking + contact log (`BackHandler` returns to Tab 1).
20. **`AdminCatalogScreen`** (`ui/screens/AdminCatalogScreen.kt`) — Active Tab 3 UI: Models & Services CRUD + Firebase Sync banner.
21. **`AdminAddCatalogEntityScreen`** (`ui/screens/AdminAddCatalogEntityScreen.kt`) — Full-screen form to create a new `DeviceModel` or `RepairService`.
22. **`AdminReviewsTab`** (`ui/screens/AdminReviewsTab.kt`) — Active Tab 4 UI: Moderate/delete customer reviews.
23. **`TechnicianSelectModal`** (`ui/screens/AdminPanelScreen.kt:1843`) — Modal dialog to pick 1 of 4 technicians for an order.
24. **`CustomerProfileDossierDialog`** (`ui/screens/AdminPanelScreen.kt:1523`) — Dossier modal (defined in file; Tab 1 cards currently open `AdminOrderDetailDetailView` instead).
25. **`AdminCatalogSection`** (`ui/screens/AdminCatalogTab.kt:78`) — **DEAD / UNREACHABLE:** Contains the Coupons management UI & Price Chart, never rendered because Tab 3 calls `AdminCatalogScreen` instead.

#### D. Technician App Screens (0)
- **NONE FOUND.**

---

## Navigation Defects & Inconsistencies Found

1. **Tab Blocking Contradicts Design Intent (`MainActivity.kt:217–221`, `RepairViewModel.kt:259–265`):** Attempting to tap `My Repairs`, `Accessories`, or `Profile` when GPS permission is off blocks navigation and pops up the location rationale dialog — contradicting comments in `LockedPriceView.kt:52` and unit tests in `ExampleRobolectricTest.kt:680`.
2. **Unprotected Admin Backdoor (`ProfileScreen.kt:325`, `QuickActionNavigationSheet.kt:122`):** Any customer can tap `"Admin Panel"` inside the customer app and immediately alter prices, view all customer phone numbers/addresses, or delete bookings without entering a password.
3. **Orphaned Coupons Screen (`AdminCatalogTab.kt`):** The UI screen for Admin to manage `discount_codes` exists in code (`AdminCatalogSection`) but is disconnected from `AdminPanelScreen` Tab 3.

---

<!-- SOURCE: 04_CUSTOMER_APP_WORKFLOW.md -->

# 04. Customer Application Workflows — RepairDekho

> **How to read this document:** Every workflow below is traced step-by-step from the screen the user taps, through the exact Kotlin functions and Room database queries executed, down to what is broken or missing. Only code that actually exists is documented.

Visual overview of all 12 workflows: [`diagram_feature_workflows.svg`](./diagram_feature_workflows.svg)

---

## Workflow 1: Customer Registration / Login & Onboarding

```mermaid
flowchart LR
    A["App Launch\nMainActivity"] -->|"hasCompletedOnboarding == false"| B["OnboardingGateScreen\n(Name, Phone, OTP 4821, Pincode)"]
    B -->|"Tap Send OTP"| C["UI sets otpSent = true\n(NO SMS API called!)"]
    C -->|"Tap Verify & Login"| D["RepairViewModel.completeOnboarding()"]
    D -->|"Check serviceable_areas"| E{"Pincode Active?"}
    E -->|"Yes"| F["Save user_preferences (id=1)\nNavigate to HomeScreen"]
    E -->|"No"| G["Set isCurrentAreaServiceable = false\nShow Unserviceable Notice"]
```

- **What triggers it?** Launching `MainActivity` when `UserPreferenceEntity.hasCompletedOnboarding` is `false` (or after Admin clicks `"Reset Gate"`).
- **Screen involved:** `OnboardingGateScreen` (`ui/screens/OnboardingGateScreen.kt`).
- **Function executed:** `RepairViewModel.completeOnboarding(name, phone, address, pincode)` → `RepairRepository.completeOnboarding(...)`.
- **API called:** **NONE.** OTP `"4821"` is pre-filled in UI state (`OnboardingGateScreen.kt:79`) and tapping `"Verify & Login"` (`lines 277–284`) proceeds immediately **without validating whether `otpCode` matches `"4821"` or calling Firebase Auth / any SMS provider**.
- **Data sent:** `name`, `phone`, `address`, `pincode`.
- **Response received:** Boolean (`true` if pincode exists and `isActive == true` in `serviceable_areas`, else `false`).
- **Where data is stored:** Local Room SQLite table `user_preferences` (single row `id = 1`).
- **Which other module uses it:** Pre-fills customer name, phone, address, and pincode in `ProfileScreen` and Step 4 of `MultiStepBookingSheet`.
- **Works correctly?** **BROKEN / MOCK ONLY** — Login has no real identity check, allows any text or blank OTP, and `LocationHelper.fetchCurrentLocation()` silently fakes `"201301"` when GPS returns null (`LocationHelper.kt:151–169`).

---

## Workflow 2: Device and Model Selection

```mermaid
flowchart LR
    A["HomeScreen / Wizard Step 1-2"] -->|"Tap Device Type or Brand"| B["RepairRepository.selectBrand(brandId)\nRepairViewModel.selectModel(model)"]
    B -->|"Type in Search Box"| C["RepairRepository.getFilteredModels(brandId, deviceType, query)"]
    C -->|"Query empty: match brand+type\nQuery non-empty: search ALL brands by name or S/N"| D["Update UI + Save lastSelectedBrandId / ModelId"]
    D --> E["Room: user_preferences (id=1)"]
```

- **What triggers it?** Tapping a device type (`Phone`, `Tablet`, `iPad`, `Apple Watch`), tapping a brand logo, opening `DeviceBrandModelBottomSheet`, or stepping through Steps 1–2 of `MultiStepBookingSheet`.
- **Screens involved:** `HomeScreen`, `BrandModelSelectorCard`, `DeviceBrandModelBottomSheet`, `MultiStepBookingSheet`.
- **Functions executed:** `RepairRepository.selectBrand()`, `RepairRepository.selectModel()`, `RepairRepository.getFilteredModels()`, `UserPreferenceDao.savePreferences()`.
- **API called:** **NONE.** Reads `allModelsFlow` from local Room `DeviceModelDao.getAllModels()`.
- **Data sent:** `brandId`, `deviceType`, `searchQuery`, `modelId`.
- **Response received:** Filtered `List<DeviceModelItem>` sorted/filtered locally.
- **Where data is stored:** Selected model/brand IDs persist in `user_preferences`; available catalog models live in `device_models`.
- **Which other module uses it:** `ProblemChecklistSection`, `ModelSpecificReviewsSection`, `RepairDekho Wiki` card, and Booking Wizard Steps 3–5. Admin Tab 3 edits `device_models`.
- **Works correctly?** **PARTIALLY IMPLEMENTED** — Model selection and cross-brand S/N search work well locally, **but the 8 brands (`Apple`, `Samsung`, `OnePlus`, etc.) are hardcoded in RAM** rather than in a database table.

---

## Workflow 3: Repair Selection and Price Calculation

```mermaid
flowchart LR
    A["Home ProblemChecklist OR\nWizard Step 3"] -->|"Select 1+ Issues OR\nCheckup Only (Rs.149)"| B["RepairRepository.getCalibratedIssueCost(issue, model)"]
    B -->|"Flagship >= 4500 / Mid >= 2500 / Budget"| C["Multiply model.startingPrice\n(Screen: base, Battery: 0.6x, Camera: 0.7x, Other: 0.45x)"]
    C -->|"Step 5 Coupon Input"| D["Validate against active discount_codes in Room"]
    D --> E["Final Total = max(149, Sum - Discount)"]
```

- **What triggers it?** Checking repair issues on Home or in Step 3 of `MultiStepBookingSheet`, or toggling `"Need Doorstep Diagnosis Only? (₹149)"`.
- **Screens involved:** `ProblemChecklistSection`, `MultiStepBookingSheet` Steps 3 & 5, `MinimizedBookingBar`.
- **Functions executed:** `RepairViewModel.toggleIssueSelection()`, `RepairRepository.getCalibratedIssueCost()`, `MultiStepBookingSheet` coupon validation against `discountCodes`.
- **API called:** **NONE.**
- **Data sent:** Selected `RepairIssueItem` list, `DeviceModelItem`, optional coupon string.
- **Response received:** Calibrated ₹ price per issue and final net payable amount.
- **Where data is stored:** In-memory `RepairViewModel` / `MultiStepBookingSheet` state until booking submission; rates read from Room `repair_issues` and `discount_codes`.
- **Which other module uses it:** Booking confirmation saves final `totalAmount` into `repair_bookings`.
- **Works correctly?** **BROKEN (Inconsistent Price Display Bug)** —
  1. `MultiStepBookingSheet.kt:250` calculates `totalCost` using calibrated prices, **but Step 5's itemized breakdown (`line 1202`) and `MinimizedBookingBar` (`MainActivity.kt:241`) display uncalibrated `issue.estimatedCost`**, causing line items not to match the final total!
  2. The `device_services` Room table stores per-model pricing, **but the Customer Wizard never reads it**, relying instead on `0.6f`/`0.7f`/`0.45f` multipliers of `startingPrice`.

---

## Workflow 4: Booking Creation

- **What triggers it?** Customer fills Step 4 (Name, Phone, 6-digit Pincode, Address, Landmark, Alt Phone, Technician Note, Date, Time Slot) and taps `"Confirm Doorstep Booking"` on Step 5.
- **Screen involved:** `MultiStepBookingSheet` Steps 4–5 (`ui/dialogs/MultiStepBookingSheet.kt`).
- **Functions executed:**
  1. Step 4 validates `customerAddress.isNotBlank()` and checks `serviceableAreas.any { it.pincode == customerPincode && it.isActive }`. If unserviceable, blocks advancing (`addressServiceabilityError`).
  2. Step 5 calls `onConfirmBooking(...)` → `RepairViewModel.confirmWizardBooking(...)`.
  3. Calls `RepairRepository.createBooking(...)` (`RepairRepository.kt:1420–1520`), generating a random ID `"RD-${1000..9999}"`, building `RepairBooking` with `BookingStatus.SCHEDULED` and default technician `"Awaiting Assignment"`.
- **API called:** **NONE.**
- **Data sent:** Customer info, brand/model names, selected issues, `" | "` joined per-issue fault descriptions + coupon tag in `issuesDetails`, custom calibrated price, coupon code, discount amount.
- **Response received:** Created `RepairBooking` object; wizard state closes (`closeWizardCompletely()`) and tab switches to `AppTab.MY_REPAIRS`.
- **Where data is stored:** Prepended to in-memory `RepairRepository._bookings` StateFlow and asynchronously saved to Room `repair_bookings`.
- **Which other module uses it:** `MyRepairsScreen` and `AdminPanelScreen` Tab 1 (`Orders`).
- **Works correctly?** **PARTIALLY IMPLEMENTED** — Local validation and creation work, **but fallback date in `RepairViewModel.kt:78` is hardcoded `"Tomorrow (Oct 23)"`**, and `BookingEntity` has no dedicated `couponCode` or `discountAmount` columns (tacked onto `issuesDetails` string).

---

## Workflow 5: Booking Submission to Backend

```mermaid
flowchart LR
    A["RepairViewModel.confirmWizardBooking()"] --> B["RepairRepository.createBooking()"]
    B --> C["Update _bookings StateFlow (RAM)"]
    B --> D["CoroutineScope(Dispatchers.IO).launch\nbookingDao.insertBooking(entity)"]
    D --> E[("Local SQLite\nrepair_bookings")]
    E -->|"Flow Emission"| F["AdminRepository B\n(ONLY on same phone!)"]
    B -.->|"NO REST API\nNO Firestore Push\nNO FCM / SMS"| X["Cloud Backend\n(MISSING)"]
```

- **What triggers it?** Confirmation click in Step 5 of `MultiStepBookingSheet`.
- **Screen involved:** `MultiStepBookingSheet` → transitions to `MyRepairsScreen`.
- **Function executed:** `RepairRepository.createBooking()` spawns `CoroutineScope(Dispatchers.IO).launch { db.bookingDao().insertBooking(entity) }` (`RepairRepository.kt:1499`).
- **API called:** **NONE.** Even `FirebaseSyncRepository` only handles `catalog_models` and `catalog_services` — it has **zero methods for bookings**.
- **Data sent / Response received:** Local SQLite `INSERT OR REPLACE` only; no server response, no HTTP status code, no cloud document ID.
- **Where data is stored:** Local SQLite database `repairdekho_database` on the customer's own phone.
- **Which other module uses it:** Same-device `AdminActivity` reads `repair_bookings`. A separate Admin phone or web dashboard receives **nothing**.
- **Works correctly?** **BROKEN FOR PRODUCTION (Local Only)** — Additionally, uncancelled `CoroutineScope(Dispatchers.IO)` causes SQLite connection-closed race exceptions during unit tests (`RepairRepository.kt:1499`).

---

## Workflow 10: Customer Tracking the Repair

- **What triggers it?** Opening `MyRepairsScreen` (`AppTab.MY_REPAIRS`) or being redirected after booking.
- **Screen involved:** `MyRepairsScreen` (`ui/screens/MyRepairsScreen.kt`).
- **Function executed:** Collects `RepairViewModel.bookings` (`StateFlow` fed by `BookingDao.getAllBookings()` Flow).
- **API called:** **NONE.**
- **Data displayed:** Order ID, device, selected issues, `"Pay on Doorstep"` total, 4-stage visual progress bar (`Scheduled` → `Technician Assigned` → `Technician On The Way` → `Repair Completed`), technician name + Call/WhatsApp buttons, Cancel button, Rate button, Invoice button.
- **Where data is stored:** Reads `repair_bookings`; cancels/ratings write back to `repair_bookings` via `BookingDao`.
- **Which other module uses it:** `AdminPanelScreen` Tab 1 (`Orders`) writes the status/technician changes and reads customer cancellations/ratings.
- **Works correctly?** **PARTIALLY IMPLEMENTED** — Works live on a single phone; **fails across separate Customer/Admin/Technician devices**; displays wrong technician phone after reload because `BookingDao` drops `technicianPhone` (`BookingDao.kt:23`).

---

## Workflow 11: Payment and Invoice Generation

- **What triggers it?** Customer checks payment info in Step 5 / `MyRepairsScreen` or taps `"View Invoice & Warranty"` on an order card.
- **Screens involved:** `MultiStepBookingSheet` Step 5, `MyRepairsScreen` (`InvoiceWarrantyDialog`, `lines 1068–1184`).
- **Function executed:** Pure Compose dialog rendering `booking` fields (`"INV-${booking.bookingId}"`).
- **API called:** **NONE.** Zero Razorpay, UPI, Stripe, Paytm, or backend PDF service exists.
- **Data sent / Where stored:** Read-only UI dialog; **no `payments` table, no `paymentStatus`, no `transactionId`, and no PDF file generated**.
- **Which other module uses it:** Admin Order Detail shows static badge `"Pay on Doorstep"`.
- **Works correctly?** **MISSING (Payment Gateway) / PARTIAL (Static Invoice Popup)**.

---

## Workflow 12: Warranty Creation and Claims

- **What triggers it?** Selecting services creates warranty text (`"6 Months Warranty"`); customer opens `InvoiceWarrantyDialog` (`MyRepairsScreen`) or `"Warranty Policy"` (`ProfileScreen`).
- **Screens involved:** `MyRepairsScreen` (`InvoiceWarrantyDialog`), `ProfileScreen` (`WarrantyTermsDialog`, `lines 85–121`).
- **Function executed:** Renders static warranty strings; Support buttons launch `ACTION_DIAL` (`tel:1800123456`) or `wa.me/919876543210`.
- **API / Storage:** **NONE.** No `warranties` table, no `warranty_claims` table, no expiry date calculation (`completedAt + N months`), and no claim form.
- **Works correctly?** **PARTIALLY IMPLEMENTED (Display Only) / MISSING (Warranty Claims)** — Customers cannot file a warranty claim inside the app.

---

<!-- SOURCE: 05_ADMIN_PANEL_WORKFLOW.md -->

# 05. Admin Panel Workflows — RepairDekho

> **Important Security Note Before Reading:** Every Admin workflow below runs on `.AdminActivity`, which is publicly exported in `AndroidManifest.xml` AND directly accessible from inside the Customer App (`ProfileScreen` and `QuickActionNavigationSheet`) **with zero password, PIN, or role check**.

---

## Workflow 6: Admin Receiving a Booking & Order Management

```mermaid
flowchart LR
    A[("Shared Room SQLite\nrepair_bookings")] -->|"Flow: getAllBookings()"| B["AdminRepository B\n(AdminPanelViewModel.bookings)"]
    B --> C["AdminPanelScreen Tab 1 (Orders)\nSearch + Status Chips + KPI GMV"]
    C -->|"Tap Dossier Button"| D["AdminOrderDetailDetailView\n(Full Profile, Issues, Fault Notes)"]
    C & D -->|"Tap Call / WhatsApp"| E["External Dialer/WA +\nlogCustomerContact() -> Room callCount++"]
    C & D -->|"Status Dropdown"| F["AdminPanelViewModel.updateBookingStatus()\n-> BookingDao.updateBookingStatus()"]
    F --> A
```

- **What triggers it?** Launching `AdminActivity` (or tapping `"Open Admin Panel"` in Customer `ProfileScreen`) and selecting **Tab 1 (`Orders`)** in `AdminPanelScreen`.
- **Screens involved:** `AdminPanelScreen` (Tab 1 `Orders`), `AdminOrderDetailDetailView` (`AdminPanelScreen.kt:1904`), `CustomerProfileDossierDialog` (`lines 1523`, defined in code but bypassed by detail view).
- **Functions executed:**
  - `AdminPanelViewModel.bookings` observes `RepairRepository.bookings` (`BookingDao.getAllBookings()`).
  - Status change calls `AdminPanelViewModel.updateBookingStatus()` → `RepairRepository.updateBookingStatus()` → `BookingDao.updateBookingStatus(bookingId, status, technicianName)`.
  - Contact logging calls `AdminPanelViewModel.logCustomerContact()` → `BookingDao.logCustomerContact(bookingId, note)` (increments `callCount`).
- **API called:** **NONE.** Reads and writes strictly to local SQLite Room.
- **Data sent / Response received:** `bookingId`, `BookingStatus.displayName`, `technicianName`, `contactNote`. Updates in-memory `StateFlow` immediately and writes to SQLite asynchronously.
- **Where data is stored:** `repair_bookings` table in `repairdekho_database`.
- **Which other module uses it:** Customer `MyRepairsScreen` observes the exact same `repair_bookings` Room table when running on the **same device**.
- **Works correctly?** **PARTIALLY IMPLEMENTED** — Works smoothly on one phone for local testing/demo. **Does NOT work across separate devices** (an Admin on Phone B will never receive bookings created by a Customer on Phone A). Also note `AdminPanelScreen.kt:315` falsely labels the database as `"Room DB v6"` (actual schema is `v8`).

---

## Workflow 7: Admin Assigning a Technician

- **What triggers it?** Admin taps `"Assign / Change"` on an Order card (`AdminPanelScreen.kt:1488`) or inside `AdminOrderDetailDetailView` (`line 2500+`).
- **Screens involved:** `AdminPanelScreen` / `AdminOrderDetailDetailView` → `TechnicianSelectModal` (`lines 1843–1900`).
- **Function executed:** Selecting a technician executes `AdminPanelViewModel.assignTechnician(booking.bookingId, tech)` → `RepairRepository.assignTechnician()` (`RepairRepository.kt:1333–1351`).
- **API called:** **NONE.** No notification, SMS, or job push is sent to the technician.
- **Data sent:** `bookingId`, `TechnicianItem` (`id`, `name`, `phone`, `specialty`, `rating`, `completedJobs`) chosen from **4 hardcoded technicians** in `RepairRepository.technicians`.
- **Where data is stored:**
  - Updates `status = "Technician Assigned"`, `technicianName = tech.name`, and `technicianPhone = tech.phone` in RAM (`_bookings` StateFlow).
  - Calls `bookingDao?.updateBookingStatusAndTechnician(bookingId, BookingStatus.ASSIGNED.displayName, tech.name)`.
- **Which other module uses it:** Customer `MyRepairsScreen` reads `booking.technicianName` and `booking.technicianPhone` to display the assigned technician and Call/WhatsApp buttons.
- **Works correctly?** **BROKEN (Silent Phone Number Loss Bug):**
  - `BookingDao.updateBookingStatusAndTechnician()` (`BookingDao.kt:28–29`) **only writes `status` and `technicianName` to SQLite** — `technicianPhone` is never updated in SQLite!
  - Whenever Room re-emits `getAllBookings()` or the app restarts, `BookingEntity.toDomainModel()` resets `technicianPhone` back to the hardcoded entity default **`"+91 98765 43210"`**, regardless of whether Arjun, Vikram, Sandeep, or Rohit was assigned!

---

## Additional Admin Workflows Discovered

### Admin Zone Management (Tab 0: `Zones`)
- **WHAT IT DOES:** Add 6-digit pincodes with locality, city, and minimum order amount; toggle zones Active/Inactive; delete zones.
- **HOW IT WORKS:** `AdminPanelScreen` Tab 0 → `AdminPanelViewModel.addServiceableArea()` / `toggleAreaStatus()` / `deleteArea()` → `ServiceableAreaDao`.
- **WHERE DATA GOES:** Room `serviceable_areas` table.
- **WHICH OTHER MODULE USES IT:** Customer `OnboardingGateScreen` & Booking Wizard Step 4 check `isPincodeServiceable(pincode)`.
- **WHETHER IT WORKS CORRECTLY:** **IMPLEMENTED (Local Only)** — Works immediately on the same device.

### Admin Fleet Roster (Tab 2: `Fleet`)
- **WHAT IT DOES:** Lists 4 technicians (`Arjun Mehta`, `Vikram Rathore`, `Sandeep Verma`, `Rohit Sharma`) with `"Call"` button (`Intent.ACTION_DIAL`).
- **HOW IT WORKS:** Reads hardcoded `RepairRepository.technicians` list.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED** — Read-only roster; Admin **cannot add, edit, or delete technicians**, and no Technician App receives dispatches.

### Admin Catalog CRUD & Cloud Sync (Tab 3: `AdminCatalogScreen` & `AdminAddCatalogEntityScreen`)
- **WHAT IT DOES:** Add/edit/toggle/delete Phone Models and Repair Services, plus trigger `"Sync Firebase"`.
- **HOW IT WORKS:** Updates `DeviceModelDao` / `RepairIssueDao` (and `RepairServiceDao` via `AdminPanelViewModel`) and calls `FirebaseSyncRepository.synchronizeWithRemoteFirebase()` / `addOrUpdateDeviceModel()` / `addOrUpdateRepairService()`.
- **WHERE DATA GOES:** Room (`device_models`, `repair_issues`, `repair_services`) + `FirestoreRemoteCatalogSource`.
- **WHETHER IT WORKS CORRECTLY:** **PARTIALLY IMPLEMENTED / MISLEADING SYNC & MISSING COUPONS TAB:**
  1. Because `google-services.json` and `INTERNET` permission do not exist, `FirestoreRemoteCatalogSource` silently diverts to `InMemoryFirebaseRemoteCatalogSource`, returning `true` in RAM while the UI displays **"Firebase Remote Backend Synced"**!
  2. `AdminPanelScreen` Tab 3 renders `AdminCatalogScreen` (Models + Services only), **leaving `AdminCatalogSection` (`AdminCatalogTab.kt`, which holds the Coupons CRUD UI & Price Chart) completely unreachable**!
  3. Modifying a service price in `repair_issues` does not cascade to `device_services`.

### Admin Review Moderation (Tab 4: `AdminReviewsTab`)
- **WHAT IT DOES:** Lists all `customer_reviews` with rating/model filters and allows deleting inappropriate reviews.
- **HOW IT WORKS:** Calls `RepairRepository.deleteReview(reviewId)` → `ReviewDao.deleteReviewById()`.
- **WHETHER IT WORKS CORRECTLY:** **IMPLEMENTED (Local Only)** — Deletions immediately reflect in Customer `HomeScreen` and `ModelSpecificReviewsSection`.

### Admin Dev Shortcuts (Top Bar Buttons)
- **`Customer App` button:** Launches `MainActivity` directly.
- **`Reset Gate` button (`AdminPanelScreen.kt:337`):** Resets `user_preferences.hasCompletedOnboarding = false` in Room and launches `MainActivity` so onboarding can be re-tested.
- **`Exit` button:** Calls `finish()` on `AdminActivity`.

---

<!-- SOURCE: 06_TECHNICIAN_WORKFLOW.md -->

# 06. Technician Application Workflows — RepairDekho

> **Executive Finding:** There is **NO Technician Application** anywhere in the RepairDekho codebase. Zero screens, zero login flows, zero job queues, and zero photo/status tools exist for field technicians.

---

## Workflow 8: Technician Receiving an Assignment — **MISSING / NOT IMPLEMENTED**

```mermaid
flowchart LR
    A["Admin Selects Technician\nin TechnicianSelectModal"] -->|"assignTechnician()"| B["Saves technicianName in Room\n(Drops technicianPhone!)"]
    B -.->|"Intended: Push Notification / Tech App"| X["MISSING\nNo Technician App,\nNo FCM, No SMS"]
    B -->|"Actual Workaround"| C["Admin manually taps 'Call' in Fleet Tab\n(Launches Android Phone Dialer)"]
```

- **Intended Trigger:** Admin assigns a technician to a customer booking in `AdminPanelScreen`.
- **Actual Implementation Status:** **NOT IMPLEMENTED**.
- **What actually happens in code:**
  1. `AdminPanelScreen` displays 4 **hardcoded** technician profiles defined in `RepairRepository.kt` (`TechnicianItem` objects: `Arjun Mehta`, `Vikram Rathore`, `Sandeep Verma`, `Rohit Sharma`).
  2. When Admin picks a technician in `TechnicianSelectModal` (`AdminPanelScreen.kt:1843`), `RepairRepository.assignTechnician()` (`RepairRepository.kt:1333–1351`) updates the booking status to `"Technician Assigned"` and writes `technicianName` to local SQLite Room (`BookingDao.updateBookingStatusAndTechnician()`).
  3. **No notification, SMS, API call, or app screen delivers this job to the technician.** The only way for Admin to inform the technician is clicking `"Call"` on Tab 2 (`Fleet`, `AdminPanelScreen.kt:1058`), which opens the phone's standard dialer (`Intent.ACTION_DIAL`).

---

## Workflow 9: Technician Updating Job Status — **MISSING / NOT IMPLEMENTED**

- **Actual Implementation Status:** **NOT IMPLEMENTED**.
- **Missing Capabilities Verified Across Codebase:**

| Required Technician Feature | Status | Verified Evidence in Codebase |
|---|---|---|
| **Technician Login** | **MISSING** | `AndroidManifest.xml` declares only `.MainActivity` (Customer) and `.AdminActivity` (Admin). No Technician authentication or role exists. |
| **Assigned Jobs Inbox** | **MISSING** | No DAO query or ViewModel filters `repair_bookings` for a signed-in technician. |
| **Booking Details View** | **MISSING** | Only Admin (`AdminOrderDetailDetailView`) and Customer (`MyRepairsScreen`) can inspect order details. |
| **Customer Contact from Tech** | **MISSING** | Technicians have no app screen to call, WhatsApp, or navigate to the customer's address. |
| **Job Status Transitions** | **MISSING** | `BookingStatus` transitions (`Assigned` → `Technician On The Way` → `Repair In Progress` → `Repair Completed`) can only be triggered manually by Admin (`AdminPanelScreen.kt:1212, 2001`). |
| **Repair Notes / Updates** | **MISSING** | No field or screen exists for a technician to log diagnosis findings or spare parts replaced. |
| **Photos and Videos Upload** | **MISSING** | CameraX dependencies are commented out (`app/build.gradle.kts:90–93`), no Photo Picker is wired, and no cloud file storage exists. |
| **Payment Collection Status** | **MISSING** | No Cash/UPI collection confirmation screen or `paymentStatus` field exists on `BookingEntity`. |
| **Job Completion Handshake** | **MISSING** | No completion OTP, digital signature, or checklist verification exists. |

---

## Related Bug Impacting Technician Display on Customer Side

Even when Admin manually assigns a technician on the Admin Panel:
- `RepairRepository.assignTechnician()` (`lines 1333–1351`) sets `technicianPhone = tech.phone` in RAM, **but `BookingDao.updateBookingStatusAndTechnician()` (`BookingDao.kt:28–29`) only updates `status` and `technicianName` in Room SQLite**.
- Whenever SQLite emits fresh data or the app restarts, `BookingEntity.toDomainModel()` populates `technicianPhone` with the default placeholder **`"+91 98765 43210"`** — so customers calling their assigned technician from `MyRepairsScreen` dial a hardcoded dummy number instead of the real technician's phone!

---

<!-- SOURCE: 07_DATABASE_ARCHITECTURE.md -->

# 07. Complete Database Architecture Audit — RepairDekho

> **Plain-English Summary:** RepairDekho does **NOT** currently store data on any cloud server or online database. Every booking, review, pincode zone, device model, coupon, and profile edit lives strictly inside **a single local SQLite file** (`repairdekho_database`, Room Version 8) on the user's phone, supplemented by several **hardcoded lists** and **RAM-only states** that erase on app restart.

Visual Database Diagram (ERD): [`diagram_database_erd.svg`](./diagram_database_erd.svg)

---

## 1. Database Provider & Configuration (`RepairDatabase.kt`)

| Property | Verified Code Value | Business / Engineering Implication |
|---|---|---|
| **Database Engine** | Android Jetpack **Room** over local **SQLite** | Offline single-device file; no cross-device sync or web dashboard access. |
| **Database File Name** | `"repairdekho_database"` (`RepairDatabase.kt:62`) | Shared locally between `.MainActivity` and `.AdminActivity` inside the same APK. |
| **Schema Version** | `version = 8` (`RepairDatabase.kt:38`) | Note: `AdminPanelScreen.kt:315` falsely displays `"Room DB v6"`. |
| **Schema Export** | `exportSchema = false` (`RepairDatabase.kt:39`) | No migration history JSON files are saved for version upgrades. |
| **Migration Strategy** | `.fallbackToDestructiveMigration()` (`RepairDatabase.kt:64`) | **HIGH RISK:** Any future version bump without manual migrations silently **wipes all customer bookings, reviews, and custom catalog items**. |
| **Cloud Database** | **DISCONNECTED / FALLBACK ONLY** | `FirebaseSyncRepository` falls back to `InMemoryFirebaseRemoteCatalogSource` (RAM map) because `google-services.json` and `INTERNET` permission do not exist. |

---

## 2. Room Tables, Columns, Keys & Relationships (`9 Tables`)

### Mermaid Entity Relationship Diagram (Showing Missing Foreign Keys)

```mermaid
erDiagram
    user_preferences {
        Int id PK "Always 1"
        String lastSelectedCategory
        String lastSelectedBrandId
        String lastSelectedModelId
        String savedName
        String savedPhone
        String savedAddress
        String savedCity
        String savedPincode
        Boolean hasCompletedOnboarding
    }

    repair_bookings {
        String bookingId PK "RD-XXXX"
        String customerName
        String customerPhone
        String address
        String city
        String landmark
        String alternatePhone
        String brandName "Plain text, no FK"
        String deviceModelName "Plain text, no FK"
        String issuesSummary "Pipe-joined string"
        String issuesDetails "Includes coupon note"
        String customerNote
        String scheduledDate
        String timeSlot
        String status
        Boolean isInspectionOnly
        Int totalAmount
        String technicianName "Saved on assign"
        String technicianPhone "Defaults +91 98765 43210; never updated by DAO!"
        Int rating
        String cancellationReason
        Long bookingTimestamp
        Int callCount
        String lastContactNote
    }

    serviceable_areas {
        String pincode PK "6-digit pincode"
        String areaName
        String city
        Boolean isActive
        Int minOrderValue
        Long createdAt
    }

    device_models {
        String id PK
        String brandId "Refers to hardcoded list"
        String name
        String modelNumber
        String deviceType
        Int startingPrice
        Boolean isActive
        Long lastUpdated
        Long createdAt
    }

    repair_issues {
        String id PK
        String title
        String subtitle
        String tagText
        String warrantyText
        Int estimatedCost
        Int turnaroundMinutes
        String iconKey
        Boolean isActive
        Long createdAt
    }

    repair_services {
        String id PK
        String title
        String description
        Int cost
        Int turnaroundMinutes
        Int warrantyMonths
        String category
        String tagText
        String iconKey
        Boolean isActive
        Long lastUpdated
    }

    device_services {
        String id PK
        String deviceModelId "Unique Index w/ serviceId"
        String serviceId "Unique Index w/ modelId"
        String serviceTitle
        String serviceSubtitle
        String tagText
        String warrantyText
        Int cost
        Int turnaroundMinutes
        String iconKey
        Boolean isActive
        Long createdAt
    }

    discount_codes {
        String code PK
        String title
        String description
        Int discountAmount
        String discountType
        Int minOrderValue
        Boolean isActive
        Long createdAt
    }

    customer_reviews {
        String id PK
        String customerName
        String location
        String deviceModelId
        String deviceModelName
        String brandId
        String serviceId
        String serviceTitle
        Int rating
        String reviewText
        String dateText
        Boolean isVerifiedDoorstep
        Int turnaroundMinutes
        Int helpfulCount
        Long createdAt
    }

    device_models ||..o{ device_services : "logical string match (NO @ForeignKey)"
    repair_issues ||..o{ device_services : "logical string match (NO @ForeignKey)"
    device_models ||..o{ customer_reviews : "logical deviceModelId (NO @ForeignKey)"
    repair_issues ||..o{ customer_reviews : "logical serviceId (NO @ForeignKey)"
    repair_issues ||..|| repair_services : "DUPLICATE overlapping tables!"
```

### Detailed Table Audit

| # | Table Name | Entity Class (`data/local/entity/`) | Primary Key | Key Indices / Constraints | Critical Issues Found |
|---|---|---|---|---|---|
| 1 | `repair_bookings` | `BookingEntity` | `bookingId` (`String`) | None | Missing `customerId` FK, `deviceModelId` FK, `couponCode`, `paymentStatus`, and **`technicianPhone` is never saved on assignment** (`BookingDao.kt:23`). |
| 2 | `user_preferences` | `UserPreferenceEntity` | `id` (`Int = 1`) | Single-row pattern | Overwrites one local profile; no Firebase UID or multi-user support. |
| 3 | `serviceable_areas` | `ServiceableAreaEntity` | `pincode` (`String`) | None | Clean CRUD; local only unless synced to a backend. |
| 4 | `device_models` | `DeviceModel` (`DeviceModelEntity.kt`) | `id` (`String`) | None | `brandId` references a hardcoded in-memory brand list; no `@ForeignKey`. |
| 5 | `repair_issues` | `RepairIssueEntity` | `id` (`String`) | None | Overlaps heavily with `repair_services` and `device_services`. |
| 6 | `repair_services` | `RepairService` | `id` (`String`) | None | Created for `FirebaseSyncRepository`; duplicates `repair_issues`. |
| 7 | `device_services` | `DeviceServiceEntity` | `id` (`String`) | Unique composite index `[deviceModelId, serviceId]` | Zero `@ForeignKey` constraints; **Customer Wizard does not read its per-model prices**; Admin updates to `repair_issues` do not sync here. |
| 8 | `discount_codes` | `DiscountCodeEntity` | `code` (`String`) | None | Active codes work in checkout Step 5, but Admin coupon management screen (`AdminCatalogTab.kt`) is currently unreachable. |
| 9 | `customer_reviews` | `ReviewEntity` | `id` (`String`) | None | Home review submission hardcodes `serviceId = "issue_screen"`; no cloud storage. |

---

## 3. Data Stored Outside Any Database (Hardcoded or RAM-Only)

| Dataset | Location in Code | Storage Type | Business Problem |
|---|---|---|---|
| **Device Brands (8)** | `RepairRepository.brands` | Hardcoded Kotlin list | Admin cannot add, rename, or disable brands. |
| **Technicians Roster (4)** | `RepairRepository.technicians` | Hardcoded Kotlin list | Admin Tab 2 is read-only; cannot onboard/remove technicians; no `technicians` DB table. |
| **Accessories Catalog (5)** | `RepairRepository.accessories` | Hardcoded Kotlin list | Admin cannot manage accessory prices or stock. |
| **Shopping Cart** | `RepairRepository.cartItemIds` | In-Memory `StateFlow<Set<String>>` | Cart clears when app closes; no checkout table exists. |
| **Cities List (8)** | `HomeHeader.kt` | Hardcoded UI list | Not tied to `serviceable_areas` DB table cleanly. |
| **Wiki / AI Knowledge** | `RepairRepository.getWikiInfoForModel()` | Hardcoded `when` (`apple`/`samsung`/`else`) | Static strings & fake `4.9f` / `3840` stats; zero DB rows. |
| **Permissions State** | `isLocationPermissionGranted`, `isNotificationPermissionGranted` | In-Memory `StateFlow` | Not persisted; separate `RepairRepository` instances in Main vs Admin do not share RAM state. |
| **Catalog Cloud Cache** | `InMemoryFirebaseRemoteCatalogSource` | In-Memory `MutableList` | Mock fallback masquerading as Firebase Firestore (`FirebaseSyncRepository.kt:80–189`). |

---

## 4. Database & Synchronization Problems Checklist

- **Duplicate Data:** Three separate service catalog tables (`repair_issues`, `repair_services`, `device_services`) plus hardcoded default seed lists inside `RepairRepository.kt` and `InMemoryFirebaseRemoteCatalogSource`.
- **Missing Relationships:** Zero `@ForeignKey` constraints across all 9 tables; renaming or deleting a `DeviceModel` leaves orphaned rows in `device_services`, `customer_reviews`, and `repair_bookings`.
- **Unused / Disconnected Data:** `device_services` is populated (`RepairRepository.kt`) and tested (`ExampleRobolectricTest.kt`), yet the Customer Booking Wizard prices items via a formula (`getCalibratedIssueCost`) rather than reading `device_services`.
- **Broken API Connections:** `FirestoreRemoteCatalogSource` points to Firestore collections `"catalog_models"` and `"catalog_services"` (`FirebaseSyncRepository.kt:200–201`), which cannot execute because `google-services.json` and `INTERNET` permission are absent.
- **Cross-Activity Repository Split:** `MainActivity.kt:66` and `AdminActivity.kt:37` each instantiate `new RepairRepository(applicationContext)` instead of sharing one singleton repository. While SQLite Room `Flow`s sync across both instances on the same phone, any in-memory `StateFlow` (cart, permissions, current location) diverges immediately.

---

<!-- SOURCE: 08_DATA_FLOW_DIAGRAM.md -->

# 08. Data Flow Diagram & Analysis — RepairDekho

Visual Comparison Diagram: [`diagram_data_flow.svg`](./diagram_data_flow.svg)

---

## 1. Intended Business Flow vs. Actual Verified Implementation

### What Was Requested / Expected:
> `Customer App → API / Backend → Cloud Database → Admin Panel → Technician App → Cloud Database → Customer App`

### What Actually Exists in Code Today:

```mermaid
flowchart LR
    subgraph SAME_PHONE ["Single Android Device (Same APK)"]
        CA["Customer App\n(.MainActivity)\nRepairRepository A"]
        DB[("Local SQLite Room v8\nrepairdekho_database")]
        AD["Admin Panel\n(.AdminActivity)\nRepairRepository B"]

        CA -->|"Inserts Bookings, Reviews,\nProfile Prefs (Local Only)"| DB
        DB -->|"Live Room Flows:\nBookings, Areas, Models,\nServices, Coupons, Reviews"| AD
        AD -->|"Updates Status, Tech Name,\nZones, Catalog, Deletes Reviews"| DB
        DB -->|"Live Room Flows\n(Same Phone Only!)"| CA
    end

    FB["FirebaseSyncRepository\n(Catalog Models & Services Only)"]
    MEM["InMemoryFirebaseRemoteCatalogSource\n(RAM Mock Fallback)"]
    TECH["Technician App\n(MISSING)"]
    CLOUD["Cloud API / Firestore / Auth / Payments\n(MISSING / DISCONNECTED)"]

    AD -.->|"Sync Button"| FB
    FB -->|"FirebaseApp.getApps() empty\n& NO INTERNET permission"| MEM
    AD -.->|"Manual Phone Dialer (tel:)"| TECH
    CA -.->|"Zero Network Calls"| CLOUD
```

> **Bottom Line for Business Operations:** Today, Customer and Admin screens share data **ONLY when both apps are opened on the exact same physical smartphone** because both read the phone's internal `repairdekho_database` SQLite file. A customer on their own phone cannot send a booking to an admin on a different phone or computer.

---

## 2. Feature-by-Feature Data Origin, Travel & Storage Audit

| Feature | Where Data Originates | Where It Travels | Where It Is Stored | Which Other Module Uses It | Synchronization Status / Gaps |
|---|---|---|---|---|---|
| **Customer Profile & Login** | `OnboardingGateScreen` / `ProfileScreen` | `RepairViewModel` → `RepairRepository A` → `UserPreferenceDao` | Room `user_preferences (id=1)` | Pre-fills Wizard Step 4 | **Local only.** Overwrites single row `id=1`; no cloud user account or OTP check. |
| **GPS / Pincode** | `FusedLocationProvider` + `Geocoder` in `LocationHelper.kt` | `MainActivity` → `RepairRepository A` StateFlow & `user_preferences` | RAM + `user_preferences` | Onboarding & Wizard Step 4 | **BROKEN FALLBACK:** Returns fake `"201301"` when GPS is null or Geocoder fails. |
| **Service Booking** | `MultiStepBookingSheet` Steps 1–5 | `RepairViewModel` → `RepairRepository A` → `BookingDao` | Room `repair_bookings` | `MyRepairsScreen` + Admin `Orders` (same phone) | **Local only.** Unmanaged `Dispatchers.IO` coroutine; no REST/Firestore push; `issuesDetails` mixes fault notes & coupon text. |
| **Price Calibration** | `RepairRepository.getCalibratedIssueCost()` | Computed in Kotlin UI/Repo during Wizard | Stored only as final `totalAmount` on `repair_bookings` | Admin `Orders` / `MyRepairsScreen` | **MISMATCH BUG:** Step 5 line items & `MinimizedBookingBar` show uncalibrated cost while final total is calibrated. |
| **Order Status & Tech Assign** | `AdminPanelScreen` Tab 1 / `AdminOrderDetailDetailView` | `AdminPanelViewModel` → `RepairRepository B` → `BookingDao` | Room `repair_bookings` | Customer `MyRepairsScreen` (same phone) | **DATA DROP BUG:** `technicianPhone` updates in RAM only and resets to `"+91 98765 43210"` on Room reload (`BookingDao.kt:28–29`). |
| **Call / WA Contact Log** | Admin clicks Call/WA or submits note in `AdminOrderDetailDetailView` | `AdminPanelViewModel` → `BookingDao.logCustomerContact()` | Room `repair_bookings.callCount` & `lastContactNote` | Admin Order Card & Detail View | Works locally in Room. Customer support calls are not logged here. |
| **Serviceable Pincode Zones** | Admin Tab 0 (`Zones`) | `AdminPanelViewModel` → `ServiceableAreaDao` | Room `serviceable_areas` | Customer Onboarding & Wizard Step 4 | Syncs instantaneously on the same device via Room Flow. |
| **Models & Services Catalog** | Admin Tab 3 (`AdminCatalogScreen` / `AdminAddCatalogEntityScreen`) | `AdminPanelViewModel` → `DeviceModelDao`, `RepairIssueDao`, `RepairServiceDao` + `FirebaseSyncRepository` | Room (`device_models`, `repair_issues`, `repair_services`) + RAM Mock | Customer Home & Wizard | **BROKEN CLOUD SYNC:** `FirestoreRemoteCatalogSource` diverts to RAM mock; updating `repair_issues` does not update `device_services`. |
| **Discount Coupons** | Default Room seed + `DiscountCodeDao` | `RepairRepository` StateFlow | Room `discount_codes` | Checkout Step 5 & Profile Offers | **BROKEN ADMIN WIRING:** Admin Coupons UI (`AdminCatalogTab.kt`) is disconnected from `AdminPanelScreen` Tab 3. |
| **Customer Reviews** | `WriteReviewModal` (Customer) / Delete in Admin Tab 4 | `RepairRepository` → `ReviewDao` | Room `customer_reviews` | `CustomerReviewsSection`, `ModelSpecificReviewsSection`, `AdminReviewsTab` | Home review modal hardcodes `serviceId = "issue_screen"`; model carousel mixes `"global"` reviews. |
| **Accessories Cart** | `AccessoriesScreen` ("Add to Cart") | `RepairRepository A.cartItemIds` | **RAM ONLY** | None (no checkout) | Erased on app restart; not visible in Admin or DB. |
| **Wiki / AI SEO Card** | Hardcoded `when` block in `RepairRepository.getWikiInfoForModel()` | Returned directly to `ModelSpecificReviewsSection` | **Hardcoded in APK** | None | Not indexed by Google/AI crawlers; fake rating/count numbers. |

---

## 3. Summary of Data Sync Failures

1. **Dual Repository Desynchronization (`MainActivity.kt:66` vs `AdminActivity.kt:37`):** Creating two separate `RepairRepository` instances means any non-Room `MutableStateFlow` (permissions, cart, selected pincode) cannot stay synchronized between Customer and Admin tasks even on the same device.
2. **False "Firebase Synced" Feedback (`AdminCatalogScreen.kt:552`):** Tapping `"Sync Firebase"` triggers `InMemoryFirebaseRemoteCatalogSource` and reports success (`"Firebase Remote Backend Synced"`), misleading operators into thinking cloud data is backed up or pushed to customer phones.
3. **No Push Notifications / Event Bus:** Neither Customer nor Admin nor Technician receives alerts when bookings are created, cancelled, or updated while an app is closed.

---

<!-- SOURCE: 09_SYSTEM_ARCHITECTURE.md -->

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

---

<!-- SOURCE: 10_API_DOCUMENTATION.md -->

# 10. API & External Integrations Documentation — RepairDekho

> **Critical Audit Finding:** RepairDekho currently has **ZERO active REST API endpoints and ZERO active cloud network calls**. Even though `Retrofit`, `OkHttp`, and `Moshi` are bundled in `app/build.gradle.kts`, no REST service interface exists, and `INTERNET` permission is not declared in `AndroidManifest.xml`.

---

## 1. REST / HTTP API Endpoints: **NONE IMPLEMENTED (0)**

- **Verified by full codebase inspection:** Zero occurrences of `@GET`, `@POST`, `@PUT`, `@DELETE`, `Retrofit.Builder()`, or `OkHttpClient` exist inside `/app/src/main/java/`.

---

## 2. Firebase Firestore Sync Contract (Currently Diverted to Offline Mock)

Defined in `/app/src/main/java/com/example/data/repository/FirebaseSyncRepository.kt`.

### Remote Interface (`FirebaseRemoteCatalogSource`)
| Method | Target Firestore Collection | Payload / Behavior | Current Runtime Behavior |
|---|---|---|---|
| `fetchRemoteModels(): List<DeviceModel>` | `catalog_models` | Reads all documents mapped to `DeviceModel` | **Falls back to `InMemoryFirebaseRemoteCatalogSource`** (8 seeded items in RAM) because `FirebaseApp.getApps(context)` is empty. |
| `fetchRemoteServices(): List<RepairService>` | `catalog_services` | Reads all documents mapped to `RepairService` | **Falls back to `InMemoryFirebaseRemoteCatalogSource`** (6 seeded items in RAM). |
| `pushModel(model: DeviceModel): Boolean` | `catalog_models/{model.id}` | `.set(map)` on Firestore document | Updates RAM map and **always returns `true`** on fallback! |
| `pushService(service: RepairService): Boolean` | `catalog_services/{service.id}` | `.set(map)` on Firestore document | Updates RAM map and **always returns `true`** on fallback! |
| `deleteModel(modelId: String): Boolean` | `catalog_models/{modelId}` | `.delete()` document | Deletes from RAM map and returns `true`. |
| `deleteService(serviceId: String): Boolean` | `catalog_services/{serviceId}` | `.delete()` document | Deletes from RAM map and returns `true`. |

**What Is NOT Covered by FirebaseSyncRepository:**
- `repair_bookings` (Customer bookings)
- `customer_reviews` (Customer testimonials)
- `serviceable_areas` (Admin pincodes)
- `discount_codes` (Promo coupons)
- `user_preferences` (Customer profile)
- Technician roster / authentication

---

## 3. Device Hardware & Google Play Services APIs

### Location & Reverse Geocoding (`LocationHelper.kt`, `util/LocationHelper.kt`)
- **`LocationServices.getFusedLocationProviderClient(context)`**
  - Calls `.lastLocation` first; if null, requests a fresh `PRIORITY_HIGH_ACCURACY` location via `getCurrentLocation()`.
- **`android.location.Geocoder(context, Locale.getDefault())`**
  - Calls `geocoder.getFromLocation(lat, lon, 1)` synchronously on Main/caller callback (Android 13+ uses synchronous fallback or listener? *Note: `LocationHelper.kt` uses deprecated `getFromLocation` synchronously inside a `try/catch`*).
  - **CRITICAL LOGIC BUG (`LocationHelper.kt:151–169`):** Whenever `location` is null or `Geocoder` fails/throws, `LocationHelper` returns `DetectedLocationResult(pincode = "201301", address = "Sector 62, Noida, Delhi NCR", city = "Delhi NCR")` instead of reporting an error!

---

## 4. External App Intents (Android OS Handoffs)

| Caller Screen(s) | Intent Action & URI Scheme | Target Value(s) in Code | Issue / Inconsistency |
|---|---|---|---|
| `MyRepairsScreen.kt:205`, `ProfileScreen.kt:406` | `Intent.ACTION_DIAL` (`tel:...`) | `tel:1800123456` | Toll-free placeholder support number. |
| `QuickActionNavigationSheet.kt:257` | `Intent.ACTION_DIAL` (`tel:...`) | `tel:+919999988888` | **Conflicts** with `1800123456` on Profile/MyRepairs! |
| `MyRepairsScreen.kt:717`, `AdminPanelScreen.kt:1059, 1375, 1592, 2088` | `Intent.ACTION_DIAL` (`tel:...`) | `tel:${booking.technicianPhone}` / `customerPhone` | Customer `MyRepairsScreen` dials wrong number (`+91 98765 43210`) after reload due to `BookingDao` dropping `technicianPhone`. |
| `MyRepairsScreen.kt`, `ProfileScreen.kt`, `AdminPanelScreen.kt` | `Intent.ACTION_VIEW` (`https://wa.me/...`) | `https://wa.me/919876543210` (Support) or customer/tech phone | Customer support WA number (`919876543210`) is identical to default dummy customer phone! |
| `AdminPanelScreen.kt:1402, 2181` | `Intent.ACTION_VIEW` (`geo:0,0?q=...`) | `Uri.encode(booking.address)` | Opens Google Maps / default maps app to navigate to customer address. |

---

## 5. Internal Room DAO Contracts (9 DAOs)

All internal persistence flows through 9 `@Dao` interfaces inside `/app/src/main/java/com/example/data/local/dao/`:
1. **`BookingDao`**: `getAllBookings(): Flow<List<BookingEntity>>`, `insertBooking`, `updateBookingStatus(bookingId, status)`, `updateBookingStatusAndTechnician(bookingId, status, technicianName)`, `updateBookingSchedule`, `cancelBooking`, `submitRating`, `logContact`, `deleteBooking`.
2. **`UserPreferenceDao`**: `getUserPreferencesFlow()`, `getUserPreferences()`, `savePreferences`, `clearPreferences`.
3. **`ServiceableAreaDao`**: `getAllAreas()`, `getActiveAreas()`, `getAreaByPincode`, `insertAreas`, `insertArea`, `updateActiveStatus`, `deleteArea`.
4. **`DeviceModelDao`**: `getAllModels()`, `getActiveModels()`, `getModelsByBrand()`, `getModelById`, `insertModels`, `insertModel`, `updatePrice`, `updateModelDetails`, `updateActiveStatus`, `deleteModelById`, `deleteModelsByBrand`.
5. **`RepairIssueDao`**: `getAllIssues()`, `getActiveIssues()`, `insertIssues`, `insertIssue`, `updateCost`, `updateActiveStatus`, `deleteIssueById`.
6. **`RepairServiceDao`**: `getAllRepairServices()`, `getActiveRepairServices()`, `getRepairServicesByCategory()`, `getRepairServiceById`, `insertRepairServices`, `insertRepairService`, `updateServiceCost`, `updateServiceDetails`, `updateActiveStatus`, `deleteRepairServiceById`, `deleteRepairServicesByCategory`.
7. **`DeviceServiceDao`**: `getActiveServicesForDevice()`, `getAllDeviceServices()`, `insertDeviceServices`, `updateCost`, `updateActiveStatus`, `deleteDeviceServiceById`.
8. **`DiscountCodeDao`**: `getAllDiscountCodes()`, `getActiveDiscountCodes()`, `getDiscountCodeByCode`, `insertCodes`, `insertCode`, `updateCodeDetails`, `updateActiveStatus`, `deleteCode`.
9. **`ReviewDao`**: `getAllReviews()`, `getReviewsByModel()`, `getReviewsByModelAndService()`, `insertReview`, `insertReviews`, `incrementHelpful`, `deleteReviewById`.

---

<!-- SOURCE: 11_PROJECT_FILE_MAP.md -->

# 11. Complete Project File Map — RepairDekho

> **Scope:** Complete directory and file inventory of `/app` and root workspace files (excluding generated `/build`, `/.gradle`, and audit output `/REPAIRDEKHO_TECHNICAL_AUDIT`).

---

## 1. Root Workspace Configuration Files

| File / Folder | Purpose in Application | Audit Notes |
|---|---|---|
| `/settings.gradle.kts` | Configures Gradle plugin management, Google/Maven repositories, and project name (`"RepairDekho"`). | Properly aligned with `app_name`. |
| `/build.gradle.kts` | Root Gradle plugin declarations (Android Application, Kotlin Compose, KSP, Secrets, Google Services). | Standard project-level Gradle setup. |
| `/gradle/libs.versions.toml` | Central Version Catalog managing Compose, Room, Coroutines, Firebase, Retrofit, Moshi, and test versions. | Several declared libraries are unused in code. |
| `/app/build.gradle.kts` | Module `:app` configuration: `applicationId`, SDK versions (`24..36`), signingConfigs, Secrets plugin, Google Services (`WARN` mode), dependencies. | Contains unused dependencies (`retrofit`, `okhttp`, `moshi`, `firebase-ai`, `appcheck`) and commented-out auth/nav/camera deps. |
| `/metadata.json` | Google AI Studio platform project metadata (`name`, `description`, capabilities). | Matches Android `app_name`. |
| `/.env.example` | Template for build environment variables (`# GEMINI_API_KEY=...`). | Commented out; unused in Kotlin source. |

---

## 2. Manifest, Resources & XML Config (`/app/src/main/`)

| Path | Purpose | Audit Notes |
|---|---|---|
| `/app/src/main/AndroidManifest.xml` | Declares permissions (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `POST_NOTIFICATIONS`), `allowBackup="true"`, and 2 exported launcher activities (`.MainActivity`, `.AdminActivity`). | **Missing `INTERNET` permission**; `.AdminActivity` is exported without protection. |
| `/app/src/main/res/values/strings.xml` | Stores app labels (`RepairDekho`, `RepairDekho Admin`). | Many UI strings are hardcoded directly in Compose files rather than in `strings.xml`. |
| `/app/src/main/res/xml/backup_rules.xml` & `data_extraction_rules.xml` | Android auto-backup/transfer rules. | Rules are commented out while `allowBackup="true"` exposes Room database PII. |
| `/app/src/main/res/drawable/` (16 files) | Brand logos, adaptive icon layers (`ic_launcher_*`, `ic_admin_*`), device thumbnails (`img_device_*`), 4 hero banners (`img_hero_banner1..4.jpg`). | Bundled locally; no dynamic cloud image loading used. |
| `/app/src/main/res/mipmap-*` | Launcher icon densities (`anydpi-v26`, `hdpi`..`xxxhdpi`) for both Customer & Admin icons. | Custom adaptive icons configured. |

---

## 3. Kotlin Source Code (`/app/src/main/java/com/example/`)

### Entry Points & ViewModels
| File | Purpose |
|---|---|
| `MainActivity.kt` | Customer App entry point (`RepairDekho`). Requests permissions, manages bottom bar/FAB navigation (`AppTab`), opens `OnboardingGateScreen`, Booking Wizard, Quick Actions, and Review modal. Contains location tab-lock bug & imports unused `UnserviceableAreaScreen`. |
| `AdminActivity.kt` | Admin Suite entry point (`RepairDekho Admin`). Instantiates a **separate** `RepairRepository` and `AdminPanelViewModel`; renders `AdminPanelScreen`. |
| `ui/RepairViewModel.kt` | Customer `ViewModel` managing `AppTab`, Booking Wizard state machine (Step 1–5, minimize/resume, notes, coupon prefill), and review submission. |
| `ui/AdminPanelViewModel.kt` | Admin `ViewModel` managing reactive catalog streams (`SharingStarted.Eagerly`), search/brand filters, New Model/Service form validation, and Firebase sync actions. |
| `util/LocationHelper.kt` | Wraps `FusedLocationProviderClient` + `Geocoder` to resolve GPS pincode/city. **Contains critical fallback bug returning `"201301"` on null/error.** |

### Data & Storage Layer (`data/`)
| File | Purpose |
|---|---|
| `data/model/RepairModels.kt` | Domain models (`DeviceType`, `BrandItem`, `DeviceModelItem`, `RepairIssueItem`, `TechnicianItem`, `AccessoryItem`, `OfferItem`, `RepairBooking`, `BookingStatus`, `DeviceWikiInfo`). |
| `data/model/CustomerReview.kt` | Domain model (`CustomerReviewItem`) + `BrandTrustMetric` data class. |
| `data/local/RepairDatabase.kt` | Room database singleton (`"repairdekho_database"`, `version = 8`, `exportSchema = false`, `.fallbackToDestructiveMigration()`) uniting 9 entities & 9 DAOs. |
| `data/local/entity/*.kt` (9 files) | SQLite table schemas: `BookingEntity.kt`, `UserPreferenceEntity.kt`, `ServiceableAreaEntity.kt`, `DeviceModelEntity.kt`, `RepairIssueEntity.kt`, `RepairService.kt`, `DeviceServiceEntity.kt`, `DiscountCodeEntity.kt`, `ReviewEntity.kt`. |
| `data/local/dao/*.kt` (9 files) | Room SQL queries & Flows: `BookingDao.kt`, `UserPreferenceDao.kt`, `ServiceableAreaDao.kt`, `DeviceModelDao.kt`, `RepairIssueDao.kt`, `RepairServiceDao.kt`, `DeviceServiceDao.kt`, `DiscountCodeDao.kt`, `ReviewDao.kt`. |
| `data/repository/RepairRepository.kt` | Central data orchestrator (~2,076 lines). Holds Room DAO streams, default seed data, hardcoded `brands`/`technicians`/`accessories`, RAM `cartItemIds`, pricing formula (`getCalibratedIssueCost`), and hardcoded `getWikiInfoForModel()`. |
| `data/repository/FirebaseSyncRepository.kt` | Bidirectional timestamp sync for `catalog_models` & `catalog_services`. Contains `FirestoreRemoteCatalogSource` and silent fallback `InMemoryFirebaseRemoteCatalogSource`. |

### UI Screens (`ui/screens/` — 11 files)
| File | Purpose | Status |
|---|---|---|
| `OnboardingGateScreen.kt` | Customer Name/Phone/Mock-OTP (`"4821"`)/Pincode gate. | Mock auth; auto-skips OTP check. |
| `HomeScreen.kt` | Main customer storefront assembling header, banners, device picker, issues, model reviews, wiki, testimonials. | Active. |
| `MyRepairsScreen.kt` | Customer booking tracker, 4-stage stepper, Call/WA, cancel reason, rating, and `InvoiceWarrantyDialog`. | Active (Local Room). |
| `AccessoriesScreen.kt` | 5 hardcoded accessories + RAM cart toggle. | Partial (No checkout). |
| `ProfileScreen.kt` | Profile editor, coupon copy cards, Warranty policy dialog, Support Call/WA, **"Open Admin Panel"** backdoor. | Active + Security Risk. |
| `UnserviceableAreaScreen.kt` | Out-of-coverage notice screen. | **DEAD / NEVER RENDERED.** |
| `AdminPanelScreen.kt` | 5-tab Admin console (`Zones`, `Orders`, `Fleet`, `Catalog`, `Reviews`) + `AdminOrderDetailDetailView`, `TechnicianSelectModal`, `CustomerProfileDossierDialog`. | Active (Unprotected). |
| `AdminCatalogScreen.kt` | Active Tab 3 UI: Device Models & Repair Services CRUD + Firebase Sync status banner. | Active (Omits Coupons subtab). |
| `AdminAddCatalogEntityScreen.kt` | Full-screen Admin form to add a `DeviceModel` or `RepairService`. | Active. |
| `AdminCatalogTab.kt` | Alternate `AdminCatalogSection` containing Coupons CRUD & Price Distribution Chart. | **UNREACHABLE / DEAD CODE.** |
| `AdminReviewsTab.kt` | Admin Tab 4 UI: View, filter, and delete customer reviews. | Active. |

### UI Dialogs & Sheets (`ui/dialogs/` — 6 files)
| File | Purpose | Status |
|---|---|---|
| `MultiStepBookingSheet.kt` | Active 5-step repair booking modal sheet (Brand → Model → Faults → Address/Slot → Summary/Coupon). | Active (Has price breakdown mismatch bug). |
| `DeviceBrandModelBottomSheet.kt` | Quick search/filter sheet for choosing brand & phone model on Home. | Active. |
| `QuickActionNavigationSheet.kt` | Bottom sheet menu for fast jumps, booking, support dialer (`+919999988888`), and Admin switch. | Active (Security Risk). |
| `WriteReviewModal.kt` | Form modal to submit a 1–5 star doorstep review into Room `customer_reviews`. | Active. |
| `LocationPermissionRationaleDialog.kt` | Permission explanation modal triggered when location permission is missing. | Active (Misused to block tabs). |
| `RepairDialogs.kt` | Legacy `BookingBottomSheet` & `LocationCheckDialog`. | **DEAD LEGACY CODE (`BookingBottomSheet` unused).** |

### UI Components (`ui/components/` — 17 files) & Theme (`ui/theme/` — 3 files)
| File(s) | Purpose |
|---|---|
| `HomeHeader.kt`, `HeroBanner.kt`, `BookingStepperCard.kt` | Top bar (city picker, offers badge hardcoded `"2"`), 4-slide hero pager, visual 3-step guide (hardcoded `step1Done = true`). |
| `BrandModelSelectorCard.kt`, `RepairableDevicesSection.kt`, `DeviceModelVisual.kt`, `BrandLogoView.kt` | Device type cards, selected phone showcase, brand logos, device artwork helpers. |
| `ProblemChecklistSection.kt`, `DeviceServicesCatalogLayout.kt`, `LockedPriceView.kt` | Interactive issue picker on Home; `LockedPriceView` left as no-op after location lock removal. |
| `CustomerReviewsSection.kt`, `ModelSpecificReviewsSection.kt` | Home testimonials carousel + model-specific reviews, service filter pills (with `"All"` vs `"All Fixes"` default bug), and hardcoded Wiki/AI SEO knowledge card. |
| `TrustAndPromoSections.kt`, `ServiceEligibilityBanner.kt`, `MinimizedBookingBar.kt`, `BottomNavBarWithFab.kt`, `RepairServicesPriceDistributionChart.kt` | Trust badges, floating resume-booking bar, custom bottom bar with center FAB, Canvas bar chart (`AdminCatalogTab` only), and unused `ServiceEligibilityBanner`. |
| `ui/theme/Color.kt`, `Theme.kt`, `Type.kt` | Centralized brand palette (`RepairDekhoOrange`, `BrandDarkNavy`, `BrandBlue`, `BrandGreen`), Material 3 light color scheme, custom `repairDekhoTextFieldColors()`. |

---

## 4. Automated Test Files (`/app/src/test/java/com/example/`)

| File | Tests Count | Scope Covered |
|---|---:|---|
| `ExampleUnitTest.kt` | 1 | Template sanity check (`2 + 2 == 4`). |
| `ExampleRobolectricTest.kt` | 32 | Room DAO CRUD (Bookings, Preferences, Areas, Models, Issues, Services, DeviceServices, Coupons, Reviews), `RepairRepository` filters/bookings/reviews/Wiki strings, `FirebaseSyncRepository` & `InMemoryFirebaseRemoteCatalogSource` sync, `RepairViewModel` & `AdminPanelViewModel` state logic, and location helper check. |
| `/app/src/androidTest/` | 0 | No Android instrumented/UI tests exist. |

---

<!-- SOURCE: 12_FUNCTIONAL_TEST_REPORT.md -->

# 12. Functional Testing & QA Audit Report — RepairDekho

> **For the Business Owner:** This report checks every screen, button, form, database write, and business workflow against both **real automated tests we executed** and **direct code inspection**. We never mark a feature as `PASS` unless an executed test or verified runtime path genuinely proves it works—and whenever an automated test passes only because of a mock/shortcut, we explain that honestly.

---

## 1. Testing Environment & Verification Limitations (Important Disclosure)

Before reviewing the test table, note these strict real-world environment boundaries:

1. **No Live Android Emulator / ADB Access:** The build environment has no Android Emulator or ADB connection (`androidTest/` Espresso/UI Compose tests cannot run). Therefore, live visual rendering, touch gestures, scrolling, and Android system apps (Phone Dialer, WhatsApp, Google Maps, GPS hardware) are marked **`NOT VERIFIED`** unless source code inspection definitively proves broken/missing logic (`FAIL` / `NOT IMPLEMENTED`).
2. **No Live Backend, Credentials, or Firebase Project:** The repository contains **no `google-services.json`**, **no `firestore.rules`**, **no `INTERNET` permission** in `AndroidManifest.xml`, and **no REST API server**. All `"Firebase"` tests run solely against `InMemoryFirebaseRemoteCatalogSource` (a RAM simulator).
3. **Executed Build & Automated Tests Summary:**
   - **Full App Compilation (`compile_applet`):** **PASSED** (`Build succeeded`). Zero Kotlin/Resource compile errors.
   - **Pure JVM Unit Test (`ExampleUnitTest.addition_isCorrect`):** **PASSED** (`1/1` test, 14s).
   - **Targeted Robolectric Suite Run 1 (`2026-11-13T10:52:27.933Z`):** **5/5 PASSED** (`verify customer review submission and model-specific filtering`, `verify Wikipedia AI knowledge generation for device models`, `verify RepairViewModel wizard service selection and coupon prefill flows`, `verify Room ReviewEntity persistence and helpful upvoting`, `verify customer app and admin panel end to end integration flow`).
   - **Targeted Robolectric Suite Run 2 (`2026-11-13T11:15:42.353Z`, latest XML in `app/build/test-results/`):** **5/5 PASSED** in `9.211s` (`verify FirebaseSyncRepository bidirectional sync and timestamp conflict resolution`, `verify customer app and admin panel end to end integration flow`, `verify onboarding serviceability check rules`, `verify admin panel dynamic serviceable area rule controls customer booking serviceability`, `verify unobstructed navigation and booking access without location lock`), plus standalone `verify app name resource` (`1/1` in 13s).
   - **Unfiltered Full Test Suite Limitation:** Running all 33 tests in one command (`gradle :app:testDebugUnitTest`) stalled/timed out (>5 minutes) twice in the container and had to be cancelled. Consequently, 9 distinct Robolectric tests + 1 JUnit test were executed and observed passing, while the remaining 23 Robolectric methods were verified via code reading and were not individually executed in this session.
   - **Observed Teardown Errors in Test Logs (`system-err`):** Even in passing Robolectric runs, `RepairRepository$addCustomModel$2` (`line 1566`), `FirebaseSyncRepository$addOrUpdateDeviceModel$2` (`line 469`), and `BookingDao_Impl.getAllBookings` threw `java.lang.IllegalStateException: attempt to re-open an already-closed object: SQLiteDatabase: :memory:` and `connection pool has been closed` after `@After closeDb()`, proving unmanaged `CoroutineScope(Dispatchers.IO)` background jobs outlive component teardowns.

---

## 2. Complete QA Test Case Matrix

**Status Legend:** `PASS` | `PARTIALLY WORKING` | `FAIL` | `NOT IMPLEMENTED` | `NOT VERIFIED`

| # | Feature | Expected Result | Actual Result | Test Status | Evidence | Issue |
|---|---|---|---|---|---|---|
| 1 | **Build & Compilation (`compile_applet`)** | App & Admin resources, Compose screens, Room KSP codegen, and Gradle config compile cleanly into debug APK. | Compilation completes with zero errors. | **PASS** | `compile_applet` tool output (`Build succeeded`). App name `"RepairDekho"` verified by Robolectric `verify app name resource`. | Unused dependencies (`retrofit`, `okhttp`, `moshi`, `firebase-ai`) remain compiled, inflating APK size. |
| 2 | **Bottom Navigation & Screen Switching** | Tapping Home, My Repairs, Accessories, and Profile tabs switches screens freely regardless of GPS permission. | `RepairViewModel.setTab()` works in unit test, **but in real UI `MainActivity.kt:217–221` silently forces user back to `AppTab.HOME` whenever `!isLocationPermissionGranted`**. | **FAIL** | Robolectric `verify unobstructed navigation...` (`0.077s`) passed only because it bypasses `MainActivity`; static inspection of `MainActivity.kt:217–221` proves UI lock. | Contradiction between `RepairViewModel` (unblocked) and `MainActivity` (`LaunchedEffect` snaps tab back to `HOME` if GPS denied). |
| 3 | **Customer Onboarding & OTP Login (`OnboardingGateScreen`)** | Customer enters phone, receives real SMS OTP, verifies it, and cannot log in with an invalid code. | OTP is prefilled as `"4821"` (`line 79`); clicking `"Verify & Login"` immediately succeeds (`lines 277–284`) without checking OTP input or calling any SMS/Firebase Auth service. | **FAIL** | Code audit: `OnboardingGateScreen.kt:77–80, 277–284`. Robolectric `verify onboarding serviceability check rules` (`0.105s`) tests only pincode check in repository. | Mock authentication — zero security or phone ownership verification. |
| 4 | **Serviceability Check & GPS Location (`LocationHelper`)** | Real GPS + Geocoder detects pincode, allows active Admin zones, and rejects out-of-service areas (`UnserviceableAreaScreen`). | Active/inactive pincode check works in Room (`201301` accepted, `302001`/`560001` rejected). **However**, GPS/Geocoder failure silently returns fake `"201301"` (`LocationHelper.kt:151–169`), and `UnserviceableAreaScreen` is never rendered. | **PARTIALLY WORKING** | Robolectric `verify admin panel dynamic serviceable area rule...` (`0.088s`) passed for `RepairRepository.isPincodeServiceable()`; code audit of `LocationHelper.kt:151–169` & `MainActivity.kt:56,207`. | Out-of-zone users whose GPS fails appear to be in Noida (`201301`), bypassing zone restrictions. |
| 5 | **Device & Model Search & Selection** | Customer filters by Device Type/Brand, searches by model or serial number (`A3106`, `S24`), and selects models added by Admin. | Model filtering & cross-brand search work via `RepairRepository` + `DeviceModelDao`; Admin-added models appear on Home immediately on the same device. | **PARTIALLY WORKING** | Robolectric `verify customer app and admin panel end to end integration flow` (`0.261s`); code audit of `RepairRepository.kt` & `DeviceModelDao.kt`. | The 8 phone Brands (`Apple`, `Samsung`, etc.) are hardcoded in RAM (`RepairRepository.kt`) and cannot be edited from Admin; live UI scrolling is `NOT VERIFIED` without emulator. |
| 6 | **Dynamic Pricing & Breakdown Consistency** | Itemized fault prices in Checkout Summary & Minimized Bar match calibrated device tier pricing (`totalAmount`) and reflect `device_services` rates. | `MultiStepBookingSheet.kt:250` totals calibrated prices (`getCalibratedIssueCost`), **but Step 5 summary rows (`line 1202`) & `MinimizedBookingBar` (`MainActivity.kt:241`) display uncalibrated `issue.estimatedCost`**, and wizard ignores `device_services`. | **FAIL** | Code audit: `MultiStepBookingSheet.kt:250, 1202`, `MainActivity.kt:241`. | Customers see itemized prices that do not add up to the final total, and Admin per-model `device_services` edits do not update checkout totals. |
| 7 | **Forms & Validation (Booking Step 4, Reviews, Admin Forms)** | Required fields, 10-digit Indian phone numbers, 6-digit active pincodes, and numeric prices validate cleanly with helpful error messages. | Step 4 enforces 6-digit active pincode and non-blank name/address, **but accepts arbitrary phone strings, allows `" | "` delimiter injection in notes/symptoms, and uses static `"Tomorrow"` date / `"Tomorrow (Oct 23)"` fallback (`RepairViewModel.kt:78`)**. | **PARTIALLY WORKING** | Code audit: `MultiStepBookingSheet.kt`, `WriteReviewModal.kt`, `AdminPanelScreen.kt`, `RepairViewModel.kt:78`. | Missing phone format regex, missing text length caps, and static/stale appointment slot strings. |
| 8 | **Service Booking Submission & Room Persistence** | Completing Step 5 saves `BookingEntity` with customer notes, alternate phone, landmark, issue details, coupon deduction, and opens `MyRepairsScreen`. | `confirmWizardBooking()` calculates `totalAmount - discountAmount`, saves `BookingEntity` in Room (`repair_bookings`), minimizes/clears wizard, and switches to `MY_REPAIRS`. | **PARTIALLY WORKING** | Robolectric `verify customer app and admin panel end to end integration flow` (`0.261s`, verified `4999 - 200 = 4799`). | Works **only locally on the same device**; zero server submission (`API 0/0`); coupon is appended to free-text `issuesDetails` instead of structured DB columns; background DB write lacks cancellation safety. |
| 9 | **Booking Creation → Admin Visibility (Cross-Module)** | New customer booking appears in Admin Panel Orders tab immediately. | When running inside **the same app process/device**, Room `BookingDao.getAllBookings()` Flow updates Admin Orders. Across two separate phones (Customer phone → Admin phone), **bookings never transfer**. | **PARTIALLY WORKING** | Robolectric `verify customer app and admin panel end to end integration flow` (`0.261s`); code audit of `FirebaseSyncRepository.kt`. | `FirebaseSyncRepository` syncs only catalog models/services (to RAM mock), **never** `repair_bookings` or `serviceable_areas`. Also `MainActivity` & `AdminActivity` hold separate `RepairRepository` instances. |
| 10 | **Admin Technician Assignment (`assignTechnician`)** | Admin assigns technician; both `technicianName` and `technicianPhone` persist in database and show accurately on Customer `MyRepairsScreen`. | Robolectric test checked in-RAM `_bookings` and passed, **but SQLite `BookingDao.updateBookingStatusAndTechnician()` (`BookingDao.kt:28–29`) omits `technicianPhone`**, causing phone to revert to `"+91 98765 43210"` on Room reload/restart! | **FAIL** | Code audit: `BookingDao.kt:28–29`, `BookingEntity.kt:27`, `RepairRepository.kt:1333–1351`; Robolectric masked bug by checking `_bookings.value` before Room re-emission. | **Data Loss Bug:** Every technician's real phone number is lost on SQLite reload; technician roster (`4` items) is also hardcoded in RAM with no DB CRUD. |
| 11 | **Repair Status Sync (Admin → Customer `MyRepairsScreen`)** | Updating status (`SCHEDULED → ASSIGNED → OUT_FOR_SERVICE → COMPLETED`) updates tracking stepper in Customer app and records cancellation/rating. | Local same-device Room update & tracking state transitions succeed (`status` + `technicianName` persist via `BookingDao`); Customer can cancel with reason and submit 1–5 rating locally. | **PARTIALLY WORKING** | Robolectric `verify customer app and admin panel end to end integration flow` (`0.261s`); code audit of `BookingDao.kt` & `MyRepairsScreen.kt`. | Same-device local SQLite only; zero push notifications (`POST_NOTIFICATIONS` dead); zero multi-device sync; Admin `"Room DB v6"` header text (`AdminPanelScreen.kt:315`) mismatches actual DB `v8`. |
| 12 | **Admin Panel Coupons & Catalog Management** | Admin can create/edit/delete Models, Repair Services, and Discount Coupons, and see price distribution analytics. | Models & Services CRUD work in `AdminCatalogScreen` (`device_models`, `repair_issues`), **but Discount Coupon management & Price Chart live in unreachable `AdminCatalogSection` (`AdminCatalogTab.kt`), so Admin UI cannot manage coupons!** | **FAIL** | Code audit: `AdminPanelScreen.kt` Tab 3 renders `AdminCatalogScreen` (`AdminCatalogTab.kt:AdminCatalogSection` never called anywhere in active UI). | Coupon CRUD exists in Room (`DiscountCodeDao`) & `AdminPanelViewModel`, yet is completely unreachable from the running Admin app UI. |
| 13 | **Cloud Backend / API Requests (`FirebaseSyncRepository`)** | Catalog and orders sync cleanly over HTTPS with Firebase Firestore / REST API, handling network errors honestly. | Retrofit/OkHttp/Moshi have **0 interfaces**; `google-services.json` is missing; `INTERNET` permission is missing; `FirestoreRemoteCatalogSource` silently falls back to `InMemoryFirebaseRemoteCatalogSource` (returns fake `"Success"`). | **FAIL** | Robolectric `verify FirebaseSyncRepository bidirectional sync...` (`8.17s`) passed against `InMemoryFirebaseRemoteCatalogSource`; code audit of `AndroidManifest.xml` & `FirebaseSyncRepository.kt`. | Admin & users see `"Live Sync Active"` / `"Cloud Sync Success"` when **zero network requests actually occur**. |
| 14 | **Customer Reviews & Model-Specific Reviews** | Home and per-model carousels show matching reviews, default chip matches list, new reviews store exact model + selected service, and Admin can delete reviews. | Room CRUD, helpful upvoting, and review submission work locally. **However:** `ModelSpecificReviewsSection.kt:82` sets initial filter `"All"` vs chip `"All Fixes"`; `line 89` leaks `"global"` reviews into specific phone models; `MainActivity.kt:318` hardcodes `serviceId = "issue_screen"`. | **PARTIALLY WORKING** | Robolectric Run 1 (`verify customer review submission...`, `0.085s`; `verify Room ReviewEntity persistence...`, `0.169s`) + code audit of `ModelSpecificReviewsSection.kt:82–89` & `MainActivity.kt:318`. | Initial filter chip unhighlighted; `"global"` reviews pollute model lists; Home review modal mislabels every review as screen replacement. |
| 15 | **Wikipedia / AI SEO Knowledge Feature** | Provides real Wikipedia/AI facts and public Schema.org (`JSON-LD`) SEO crawlable by Google & AI bots to rank repair model pages. | Hardcoded Kotlin `when` block returns static Apple/Samsung/generic strings (`RepairRepository.kt:1994–2074`) + fake `"4.9f"` / `"3840"` counts inside an Android APK screen that Google/AI web crawlers **cannot index**. | **FAIL** | Robolectric Run 1 (`verify Wikipedia AI knowledge...`, `0.075s`) asserts static Kotlin strings; code audit confirms 0 HTTP/AI calls, 0 HTML/JSON-LD, 0 web URLs. | Zero actual SEO/AEO impact on Google/ChatGPT/Perplexity; misleading UI `"AI Knowledge Base"` / `"SEO Schema Markup"` badges. |
| 16 | **Admin Security & Access Control (`AdminActivity`)** | Only authenticated Admin staff can open Admin Panel; customers cannot escalate privileges or read other customers' PII. | Customer `ProfileScreen.kt:325` and `QuickActionNavigationSheet.kt:122` directly launch exported `AdminActivity` with **zero login/PIN**, and `AndroidManifest.xml:31` exposes Admin as a public launcher icon. | **FAIL** | Code audit: `AndroidManifest.xml:31–46`, `ProfileScreen.kt:325–330`, `QuickActionNavigationSheet.kt:122–125`. | **CRITICAL Security Failure:** Every app user has full Admin privileges. |
| 17 | **Payment Processing & PDF Invoices** | Customers can pay via UPI/Card or confirmed COD, receive verified GST breakdown, and download/share PDF invoices. | `InvoiceWarrantyDialog` (`MyRepairsScreen.kt:1068–1184`) displays read-only screen text `"INV-${bookingId}"`; zero payment SDKs, zero `paymentStatus` DB columns, and zero PDF generation/sharing exist. | **PARTIALLY WORKING** | Code audit: `MyRepairsScreen.kt:1068–1184`, `BookingEntity.kt`, `app/build.gradle.kts`. | Online payments, payment verification, GST tax fields, and downloadable receipts are **NOT IMPLEMENTED**. |
| 18 | **Warranty Creation & Claims** | Completed repairs auto-generate dated warranty records; customers submit warranty claim tickets tracked by Admin. | Only informational warranty text strings (`"6 Months Warranty"`) appear on issues & invoice modal; zero expiry calculation, zero claim form, and zero Admin claim queue exist. | **NOT IMPLEMENTED** | Code audit: `RepairDatabase.kt` (no warranty/claim entity), `MyRepairsScreen.kt`, `ProfileScreen.kt`, `AdminPanelScreen.kt`. | No actionable warranty tracking or claim submission exists. |
| 19 | **Accessories Cart & Checkout** | Customers browse accessories, add items to cart, persist cart across restarts, and place accessory orders. | Browse, category chips, and `"Add to Cart"` toggle work in RAM (`RepairRepository.cartItemIds`), **but zero Checkout screen, zero Accessory Order DB table, and zero persistence across restarts exist**. | **PARTIALLY WORKING** | Code audit: `AccessoriesScreen.kt`, `RepairRepository.kt`. | Cart items vanish on restart and cannot be purchased (`NOT IMPLEMENTED` checkout). |
| 20 | **Technician Application (All 9 Workflows)** | Field technicians log in, see assigned jobs, view customer details, update repair statuses, upload photos/videos, and complete jobs. | Zero Technician UI screens, zero Activities, zero status update flow, and zero camera/media upload exist. | **NOT IMPLEMENTED** | Code audit: `AndroidManifest.xml`, `ui/screens/`, `app/build.gradle.kts` (CameraX commented out). | Entire Technician operational app must be built from scratch. |
| 21 | **Empty States, Error Handling & Loading States** | Graceful empty lists, inline validation errors, network/DB retry states, and loading spinners during async work. | `MyRepairsScreen`, `AdminPanelScreen`, and `ModelSpecificReviewsSection` provide clean empty-state cards (`"No bookings found"` / `"Be the first to review"`). Async errors in `BookingDao` / `RepairRepository` fire-and-forget IO jobs are **silently dropped** (never surfaced to UI). Loading spinner exists on catalog sync only (`AdminCatalogScreen`). | **PARTIALLY WORKING** | Code audit: `MyRepairsScreen.kt`, `AdminPanelScreen.kt`, `RepairRepository.kt`, `AdminCatalogScreen.kt`. | Silent DB/sync failures; UI cannot show real error banners when writes fail. |
| 22 | **Mobile Responsiveness, Touch Targets & Live UI** | Responsive across phone/foldable/tablet (`WindowSizeClass`), 48dp targets, working Dialer/WhatsApp/Maps Intents, and real GPS hardware lock. | Static inspection finds **zero `WindowSizeClass` / tablet / List-Detail layouts** (fixed vertical mobile Column/BottomBar layouts; `MainActivity` locks bottom bar and dialogs are width-constrained only by default M3 sheets). Runtime UI clicks, TalkBack, and external intents could not be tapped without an emulator. | **NOT VERIFIED** | Code audit (absence of `material3-window-size-class`); build environment has **no Emulator / ADB**. | Runtime rendering, tablet adaptation, and external app handoffs (`1800123456` vs `+919999988888` vs `919876543210` conflict) require physical device/emulator QA. |

---

## 3. Why Existing Automated Tests Look Greener Than Production Reality

Four specific patterns in `app/src/test/java/com/example/ExampleRobolectricTest.kt` caused automated checks to pass while real user bugs remain:

1. **`verify customer app and admin panel end to end integration flow` (`lines 1113–1210`):** Asserts `updatedBooking.technicianPhone == tech.phone` against `repository.bookings.value` (RAM state) right after `assignTechnician()`. Because Room's asynchronous emission doesn't overwrite RAM immediately in that synchronous snippet, it never catches that `BookingDao.updateBookingStatusAndTechnician()` (`BookingDao.kt:28–29`) drops `technicianPhone` in SQLite.
2. **`verify unobstructed navigation...` (`lines 680–695`):** Calls `viewModel.setTab(...)` directly without mounting `MainActivity`, so it never triggers `MainActivity.kt:217–221`'s `LaunchedEffect` that kicks users back to `HOME` when `!isLocationPermissionGranted`.
3. **`verify FirebaseSyncRepository...` & `verify FirestoreRemoteCatalogSource...` (`lines 856–924, 1063–1110`):** Pass cleanly because FirebaseApp isn't initialized in test/device builds, routing every call into `InMemoryFirebaseRemoteCatalogSource` (RAM list) instead of a live Firestore server.
4. **`verify Wikipedia AI knowledge generation...` (`lines 1274–1289`):** Asserts against hardcoded Kotlin strings in `RepairRepository.getWikiInfoForModel()`, providing zero verification of actual AI/SEO or web crawler visibility.

---

<!-- SOURCE: 13_SECURITY_AUDIT.md -->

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

---

<!-- SOURCE: 14_PERFORMANCE_AUDIT.md -->

# 14. Performance Audit Report — RepairDekho

> **Scope:** Static performance analysis of database queries, coroutine lifecycle management, Compose recompositions, startup overhead, and APK size based on full source inspection.

---

## Summary of Performance Findings

| Severity | Count | Focus Area |
|---|---:|---|
| **HIGH** | 3 | Unmanaged `CoroutineScope(Dispatchers.IO)` leaks; dual `RepairRepository` instances loading full tables twice; synchronous `Geocoder.getFromLocation()` deprecation/blocking |
| **MEDIUM** | 4 | Unused SDK bloat in APK (`Retrofit`, `OkHttp`, `Moshi`, `Firebase AI`, `App Check`); `SharingStarted.Eagerly` starting 6+ DB flows eagerly; missing `key =` in multiple `LazyColumn`/`LazyRow` lists; redundant `repair_issues`/`repair_services`/`device_services` seeding |
| **LOW** | 2 | Unindexed Room query filters (`deviceModelId`, `pincode`, `status`); filtering/sum calculations inside Compose bodies instead of `derivedStateOf` / ViewModel |

---

## Detailed Performance Findings

### [HIGH-01] Unmanaged Fire-and-Forget Coroutine Scopes Leak Jobs & Crash Closed DB
- **File Path:** `app/src/main/java/com/example/data/repository/RepairRepository.kt` (lines 639, 1499, and multiple DAO write wrappers)
- **Function / Component:** `CoroutineScope(Dispatchers.IO).launch { ... }` inside `RepairRepository.init` and `createBooking()` / mutations
- **Problem Description:** `RepairRepository` spawns uncancelled `CoroutineScope(Dispatchers.IO).launch` jobs on every repository construction and database write rather than binding to a structured lifecycle scope (`viewModelScope` / application `SupervisorJob`) or `suspend fun` DAO calls.
- **Observed Evidence:** During Robolectric test execution (`TEST-com.example.ExampleRobolectricTest.xml:10–110`), background coroutines from `RepairRepository$1` (`line 639`) and `RepairRepository$createBooking$2` (`line 1499`) continued executing **after** DB teardown, throwing `IllegalStateException: attempt to re-open an already-closed object: SQLiteDatabase` and `connection pool has been closed`.
- **Business Impact:** Potential memory leaks, race conditions when switching rapidly between Customer and Admin tasks, and unpredictable crashes under lifecycle teardown.
- **Recommended Solution:** Convert repository mutation methods to `suspend fun` called inside `viewModelScope.launch`, and pass a cancellable `CoroutineScope(SupervisorJob() + Dispatchers.IO)` for initialization seeding.

### [HIGH-02] Duplicate `RepairRepository` Instances & Repeated Full-Table Observation
- **File Path:** `MainActivity.kt` (line 66); `AdminActivity.kt` (line 37)
- **Function / Component:** `RepairRepository(applicationContext)` instantiated independently in both Activities
- **Problem Description:** Launching both Customer and Admin activities spawns **two separate `RepairRepository` objects**, each launching its own IO initialization checks, loading static seed lists (`40+` models, reviews, areas), and maintaining duplicate `MutableStateFlow` pipelines.
- **Business Impact:** Doubles memory footprint for repository caches and causes non-Room states to go out of sync.
- **Recommended Solution:** Provide a single shared `RepairRepository` instance from a custom `Application` class or Hilt `@Singleton`.

### [HIGH-03] Deprecated Synchronous `Geocoder.getFromLocation()` & Startup Cost
- **File Path:** `app/src/main/java/com/example/util/LocationHelper.kt`
- **Function / Component:** `LocationHelper.fetchCurrentLocation()` (`geocoder.getFromLocation(lat, lon, 1)`)
- **Problem Description:** Uses the deprecated synchronous `Geocoder.getFromLocation(lat, lon, maxResults)` API directly inside location callbacks, which performs a blocking IPC/network lookup and is deprecated on Android 13+ (API 33+) in favor of `Geocoder.GeocodeListener` (`getFromLocation(lat, lon, 1, listener)`).
- **Business Impact:** Can stall the main thread (ANR/jank risk) during app startup location checks on slower network connections.
- **Recommended Solution:** Move geocoding to `Dispatchers.IO` or use the async `Geocoder.GeocodeListener` API on API 33+, with proper timeout handling.

---

## Medium & Low Findings

### [MEDIUM-01] APK Size Bloat from 7+ Unused Heavy Dependencies
- **File Path:** `app/build.gradle.kts` (lines 109–128, 143)
- **Problem Description:** Compiles `retrofit`, `okhttp`, `logging-interceptor`, `moshi-kotlin`, `ksp(moshi-kotlin-codegen)`, `firebase-ai`, `firebase-appcheck-recaptcha`, and `firebase-appcheck-debug` with **zero Kotlin usages**, plus bundles 16 raster drawables while `isMinifyEnabled = false` disables dead-code stripping.
- **Recommended Solution:** Comment out unused dependencies and enable R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) on release builds.

### [MEDIUM-02] `SharingStarted.Eagerly` Runs All Admin Streams Unconditionally
- **File Path:** `app/src/main/java/com/example/ui/AdminPanelViewModel.kt`
- **Problem Description:** Converts multiple repository flows to `StateFlow` using `SharingStarted.Eagerly` immediately when `AdminPanelViewModel` initializes, keeping filter/transform collectors running even when the Admin Panel is backgrounded.
- **Recommended Solution:** Use `SharingStarted.WhileSubscribed(5_000)` so UI streams pause 5 seconds after the screen leaves composition.

### [MEDIUM-03] Missing `key = { ... }` in Lazy Lists Causes Unnecessary Recompositions
- **File Path:** `AdminPanelScreen.kt` (lines 758, 974, 1018), `MultiStepBookingSheet.kt`
- **Function / Component:** `LazyColumn { items(serviceableAreas) ... }`, `items(filteredBookings) ...`, `items(technicians) ...`
- **Problem Description:** Several `LazyColumn` / `LazyRow` lists omit stable `key` lambdas (unlike `AdminCatalogTab.kt`, which uses `key = { it.id }`). When one booking changes status or an area toggles, Compose may recompose all visible cards.
- **Recommended Solution:** Add `key = { it.bookingId }`, `key = { it.pincode }`, `key = { it.id }` to all `items(...)` blocks.

### [MEDIUM-04] Redundant Catalog Storage (`repair_issues`, `repair_services`, `device_services`)
- **File Path:** `RepairDatabase.kt`, `RepairRepository.kt`
- **Problem Description:** Seeding and syncing three overlapping repair service tables increases cold-start DB transactions and creates UI conversion overhead between `RepairIssueEntity` and `RepairService`.
- **Recommended Solution:** Consolidate into a single `repair_services` table with per-model price overrides in `device_services`.

### [LOW-01] Missing SQLite Indexes on Frequently Queried Columns
- **File Path:** `BookingEntity.kt`, `ReviewEntity.kt`, `DeviceModelEntity.kt`
- **Problem Description:** Columns used in filters (`status`, `deviceModelId`, `brandId`) have no `@Index` annotations (only `device_services` defines an index). At small local sizes (`<100` rows) impact is negligible, but as history grows, full-table scans slow queries.
- **Recommended Solution:** Add `@Index` on `deviceModelId`, `brandId`, and `status` in Room entities.

### [LOW-02] Heavy Filtering & Aggregations Inside Compose Scope
- **File Path:** `AdminPanelScreen.kt` (lines 386, 392, 829–841), `ModelSpecificReviewsSection.kt`
- **Problem Description:** Booking filtering, GMV sums, and active counts run inside `@Composable` bodies without `remember(...)` or `derivedStateOf` in `AdminPanelScreen` Tab 1 (`lines 829–841`), recomputing on every UI state tick (e.g., typing a single character in search).
- **Recommended Solution:** Move list filtering and KPI totals into `ViewModel` flows or wrap them with `remember(bookings, bookingSearchQuery, selectedStatusFilter)`.

---

<!-- SOURCE: 15_FINAL_RECOMMENDATIONS.md -->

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
