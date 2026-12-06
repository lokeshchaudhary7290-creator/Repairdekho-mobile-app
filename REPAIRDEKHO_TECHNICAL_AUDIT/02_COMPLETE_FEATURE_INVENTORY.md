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
