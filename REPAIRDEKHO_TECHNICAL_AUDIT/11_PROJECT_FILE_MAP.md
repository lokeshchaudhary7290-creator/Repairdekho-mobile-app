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
