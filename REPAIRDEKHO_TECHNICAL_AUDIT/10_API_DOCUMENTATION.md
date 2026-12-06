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
