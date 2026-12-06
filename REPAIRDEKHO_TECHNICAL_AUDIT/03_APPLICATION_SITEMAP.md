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
