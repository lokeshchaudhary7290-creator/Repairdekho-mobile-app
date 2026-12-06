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
