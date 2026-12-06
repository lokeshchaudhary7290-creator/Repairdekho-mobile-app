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
