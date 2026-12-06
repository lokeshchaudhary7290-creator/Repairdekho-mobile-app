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
