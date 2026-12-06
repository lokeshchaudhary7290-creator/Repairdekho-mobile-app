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
