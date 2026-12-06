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
