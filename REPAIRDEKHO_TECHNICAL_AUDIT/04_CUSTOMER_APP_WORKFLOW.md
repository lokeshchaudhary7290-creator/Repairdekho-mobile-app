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
