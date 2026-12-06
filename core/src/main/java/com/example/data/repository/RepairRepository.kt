package com.example.data.repository

import com.example.data.local.RepairDatabase
import com.example.data.local.entity.BookingEntity
import com.example.data.local.entity.BrandEntity
import com.example.data.local.entity.BrandModelServiceRow
import com.example.data.local.entity.BrandWithModelsAndServices
import com.example.data.local.entity.DeviceModelEntity
import com.example.data.local.entity.DeviceModelWithServices
import com.example.data.local.entity.DeviceServiceEntity
import com.example.data.local.entity.DiscountCodeEntity
import com.example.data.local.entity.MobileRepairOrderEntity
import com.example.data.local.entity.MobileRepairOrderWithHistory
import com.example.data.local.entity.RepairIssueEntity
import com.example.data.local.entity.DeviceModel
import com.example.data.local.entity.RepairOrderStatusHistoryEntity
import com.example.data.local.entity.RepairService
import com.example.data.local.entity.ReviewEntity
import com.example.data.local.entity.ServiceableAreaEntity
import com.example.data.local.entity.SyncHistoryEntity
import com.example.data.local.entity.UserPreferenceEntity
import com.example.data.local.entity.WarrantyClaimEntity
import com.example.data.model.AccessoryItem
import com.example.data.model.AssociatedServiceItem
import com.example.data.model.BookingStatus
import com.example.data.model.BrandItem
import com.example.data.model.CustomerReviewItem
import com.example.data.model.DeviceModelItem
import com.example.data.model.DeviceRepairWikiInfo
import com.example.data.model.DeviceType
import com.example.data.model.OfferItem
import com.example.data.model.PaymentCollectionStatus
import com.example.data.model.PaymentMethodOption
import com.example.data.model.RepairBooking
import com.example.data.model.RepairIssueItem
import com.example.data.model.SyncAttemptStatus
import com.example.data.model.SyncHistoryItem
import com.example.data.model.TechnicianItem
import com.example.data.model.WarrantyClaimItem
import com.example.data.model.WarrantyClaimStatus
import com.example.data.model.WikiFaqSnippet
import android.content.Context
import com.example.data.model.ServiceEligibility
import com.example.data.model.SimpleRepairOrderStatus
import com.example.data.remote.RepairFirestoreRepository
import com.example.util.FuzzySearchMatcher
import com.example.util.InputValidator
import com.example.util.LocationHelper
import com.example.util.NetworkReconnectSyncObserver
import com.example.util.NoOpRepairNotificationDispatcher
import com.example.util.ProofPhotoStorageHelper
import com.example.util.RepairAlertItem
import com.example.util.RepairNotificationDispatcher
import com.example.util.RepairWarrantyHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class RepairRepository(
    private val database: RepairDatabase? = null,
    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.IO),
    private val firestore: FirebaseFirestore? = null,
    private val currentUserId: String? = null,
    private val currentUserEmail: String = "",
    private val auth: FirebaseAuth? = null,
    private val isAdminSession: Boolean = false,
    private val isTechnicianSession: Boolean = false,
    private val technicianNameFilter: String = "",
    private val notificationDispatcher: RepairNotificationDispatcher = NoOpRepairNotificationDispatcher,
    private val context: Context? = null
) {
    private val repoJob: Job = SupervisorJob(coroutineScope.coroutineContext[Job])
    private val repoScope: CoroutineScope = CoroutineScope(coroutineScope.coroutineContext + repoJob)
    private val bookingWriteMutex = Mutex()
    private val pendingBookingWriteOps = java.util.concurrent.atomic.AtomicInteger(0)
    private var networkReconnectObserver: NetworkReconnectSyncObserver? = null
    private val bookingWriteDispatcher =
        if (coroutineScope.coroutineContext[kotlin.coroutines.ContinuationInterceptor] == Dispatchers.Unconfined) {
            Dispatchers.Unconfined
        } else {
            Dispatchers.IO.limitedParallelism(1)
        }

    private fun launchBookingDbWrite(block: suspend (RepairDatabase) -> Unit) {
        val db = database ?: return
        pendingBookingWriteOps.incrementAndGet()
        repoScope.launch(bookingWriteDispatcher) {
            try {
                bookingWriteMutex.withLock {
                    block(db)
                }
            } finally {
                if (pendingBookingWriteOps.decrementAndGet() == 0) {
                    val freshEntities = runCatching {
                        db.bookingDao().getAllBookings().first()
                    }.getOrNull()
                    if (freshEntities != null && pendingBookingWriteOps.get() == 0) {
                        _bookings.value = freshEntities.map { bookingSyncRepository.mapEntityToDomain(it) }
                    }
                }
            }
        }
    }

    fun close() {
        networkReconnectObserver?.stop()
        networkReconnectObserver = null
        repoJob.cancel()
    }

    private val defaultSeedBrands = listOf(
        BrandItem(id = "apple", name = "Apple", shortCode = "🍎", brandColorHex = 0xFF000000),
        BrandItem(id = "samsung", name = "Samsung", shortCode = "SAM", brandColorHex = 0xFF1428A0),
        BrandItem(id = "oneplus", name = "OnePlus", shortCode = "1+", brandColorHex = 0xFFE02B20),
        BrandItem(id = "xiaomi", name = "Xiaomi", shortCode = "mi", brandColorHex = 0xFFFF6900),
        BrandItem(id = "vivo", name = "Vivo", shortCode = "vivo", brandColorHex = 0xFF415FFF),
        BrandItem(id = "oppo", name = "Oppo", shortCode = "OPPO", brandColorHex = 0xFF048A43),
        BrandItem(id = "realme", name = "Realme", shortCode = "RME", brandColorHex = 0xFFFFC915, textColorHex = 0xFF000000),
        BrandItem(id = "google", name = "Google", shortCode = "G", brandColorHex = 0xFF4285F4)
    )

    private val _brands = MutableStateFlow(defaultSeedBrands)
    val brandsFlow: StateFlow<List<BrandItem>> = _brands.asStateFlow()
    val brands: List<BrandItem>
        get() = _brands.value

    private val _allBrandEntities = MutableStateFlow<List<BrandEntity>>(
        defaultSeedBrands.mapIndexed { index, item ->
            BrandEntity(
                id = item.id,
                name = item.name,
                shortCode = item.shortCode,
                brandColorHex = item.brandColorHex,
                textColorHex = item.textColorHex,
                sortOrder = index,
                isActive = true
            )
        }
    )
    val allBrandEntitiesFlow: StateFlow<List<BrandEntity>> = _allBrandEntities.asStateFlow()

    private val _categorizedServicesCatalog = MutableStateFlow<List<BrandWithModelsAndServices>>(emptyList())
    val categorizedServicesCatalogFlow: StateFlow<List<BrandWithModelsAndServices>> =
        _categorizedServicesCatalog.asStateFlow()

    private val _catalogSearchQuery = MutableStateFlow("")
    val catalogSearchQueryFlow: StateFlow<String> = _catalogSearchQuery.asStateFlow()

    private val _searchedCategorizedCatalog = MutableStateFlow<List<BrandWithModelsAndServices>>(emptyList())
    val searchedCategorizedCatalogFlow: StateFlow<List<BrandWithModelsAndServices>> =
        _searchedCategorizedCatalog.asStateFlow()

    private val _mobileRepairOrders = MutableStateFlow<List<MobileRepairOrderWithHistory>>(emptyList())
    val mobileRepairOrdersFlow: StateFlow<List<MobileRepairOrderWithHistory>> =
        _mobileRepairOrders.asStateFlow()

    val defaultSeedModels = listOf(
        // Apple
        DeviceModelItem("m_ip15pm", "apple", "iPhone 15 Pro Max", "S/N: A3106", DeviceType.PHONE, 3499),
        DeviceModelItem("m_ip15p", "apple", "iPhone 15 Pro", "S/N: A3102", DeviceType.PHONE, 3299),
        DeviceModelItem("m_ip15", "apple", "iPhone 15", "S/N: A3090", DeviceType.PHONE, 2999),
        DeviceModelItem("m_ip15plus", "apple", "iPhone 15 Plus", "S/N: A3094", DeviceType.PHONE, 2999),
        DeviceModelItem("m_ip14pm", "apple", "iPhone 14 Pro Max", "S/N: A2894", DeviceType.PHONE, 2899),
        DeviceModelItem("m_ip14", "apple", "iPhone 14", "S/N: A2882", DeviceType.PHONE, 2499),
        DeviceModelItem("m_ip13p", "apple", "iPhone 13 Pro", "S/N: A2638", DeviceType.PHONE, 2299),
        DeviceModelItem("m_ip13", "apple", "iPhone 13", "S/N: A2633", DeviceType.PHONE, 2099),
        DeviceModelItem("m_ip12", "apple", "iPhone 12", "S/N: A2403", DeviceType.PHONE, 1899),
        DeviceModelItem("m_ip11", "apple", "iPhone 11", "S/N: A2221", DeviceType.PHONE, 1699),

        // Apple iPad
        DeviceModelItem("m_ipadpro", "apple", "iPad Pro 12.9\"", "S/N: A2436", DeviceType.IPAD, 4999),
        DeviceModelItem("m_ipadair", "apple", "iPad Air M2", "S/N: A2902", DeviceType.IPAD, 3999),
        DeviceModelItem("m_ipadmini", "apple", "iPad Mini 6", "S/N: A2567", DeviceType.IPAD, 3499),

        // Apple Watch
        DeviceModelItem("m_awultra2", "apple", "Apple Watch Ultra 2", "S/N: A2986", DeviceType.APPLE_WATCH, 4499),
        DeviceModelItem("m_aw9", "apple", "Apple Watch Series 9", "S/N: A2980", DeviceType.APPLE_WATCH, 2999),
        DeviceModelItem("m_awse", "apple", "Apple Watch SE 2", "S/N: A2722", DeviceType.APPLE_WATCH, 2199),

        // Samsung
        DeviceModelItem("m_s24u", "samsung", "Galaxy S24 Ultra", "S/N: SM-S928B", DeviceType.PHONE, 3799),
        DeviceModelItem("m_s24p", "samsung", "Galaxy S24+", "S/N: SM-S926B", DeviceType.PHONE, 3199),
        DeviceModelItem("m_s24", "samsung", "Galaxy S24", "S/N: SM-S921B", DeviceType.PHONE, 2799),
        DeviceModelItem("m_s23u", "samsung", "Galaxy S23 Ultra", "S/N: SM-S918B", DeviceType.PHONE, 3199),
        DeviceModelItem("m_zfold5", "samsung", "Galaxy Z Fold 5", "S/N: SM-F946B", DeviceType.PHONE, 5999),
        DeviceModelItem("m_zflip5", "samsung", "Galaxy Z Flip 5", "S/N: SM-F731B", DeviceType.PHONE, 4299),
        DeviceModelItem("m_a55", "samsung", "Galaxy A55 5G", "S/N: SM-A556E", DeviceType.PHONE, 1799),

        // Samsung Tablets
        DeviceModelItem("m_tab_s9u", "samsung", "Galaxy Tab S9 Ultra", "S/N: SM-X910", DeviceType.TABLET, 4299),
        DeviceModelItem("m_tab_s9", "samsung", "Galaxy Tab S9", "S/N: SM-X710", DeviceType.TABLET, 3499),

        // OnePlus
        DeviceModelItem("m_op12", "oneplus", "OnePlus 12", "S/N: CPH2581", DeviceType.PHONE, 2899),
        DeviceModelItem("m_op12r", "oneplus", "OnePlus 12R", "S/N: CPH2585", DeviceType.PHONE, 2199),
        DeviceModelItem("m_opopen", "oneplus", "OnePlus Open", "S/N: CPH2551", DeviceType.PHONE, 5499),
        DeviceModelItem("m_op11", "oneplus", "OnePlus 11", "S/N: CPH2449", DeviceType.PHONE, 2399),
        DeviceModelItem("m_opnord4", "oneplus", "OnePlus Nord 4", "S/N: CPH2663", DeviceType.PHONE, 1699),

        // Xiaomi
        DeviceModelItem("m_mi14u", "xiaomi", "Xiaomi 14 Ultra", "S/N: 24030PN60G", DeviceType.PHONE, 3299),
        DeviceModelItem("m_mi14", "xiaomi", "Xiaomi 14", "S/N: 23127PN0CG", DeviceType.PHONE, 2499),
        DeviceModelItem("m_rn13pro", "xiaomi", "Redmi Note 13 Pro+", "S/N: 23090RA98G", DeviceType.PHONE, 1499),

        // Google
        DeviceModelItem("m_pix8p", "google", "Pixel 8 Pro", "S/N: GC3VE", DeviceType.PHONE, 3199),
        DeviceModelItem("m_pix8", "google", "Pixel 8", "S/N: GKWS6", DeviceType.PHONE, 2499),
        DeviceModelItem("m_pix7p", "google", "Pixel 7 Pro", "S/N: GE2AE", DeviceType.PHONE, 2199),

        // Vivo
        DeviceModelItem("m_vx100", "vivo", "Vivo X100 Pro", "S/N: V2309", DeviceType.PHONE, 2999),
        DeviceModelItem("m_vv30", "vivo", "Vivo V30 Pro", "S/N: V2319", DeviceType.PHONE, 1899),

        // Oppo
        DeviceModelItem("m_ofind7", "oppo", "Oppo Find X7 Ultra", "S/N: PHY110", DeviceType.PHONE, 3399),
        DeviceModelItem("m_oreno11", "oppo", "Oppo Reno 11 Pro", "S/N: CPH2607", DeviceType.PHONE, 1799),

        // Realme
        DeviceModelItem("m_rmgt6", "realme", "Realme GT 6", "S/N: RMX3851", DeviceType.PHONE, 1999),
        DeviceModelItem("m_rm12p", "realme", "Realme 12 Pro+", "S/N: RMX3840", DeviceType.PHONE, 1699)
    )

    private val _allModels = MutableStateFlow<List<DeviceModelItem>>(defaultSeedModels)
    val allModelsFlow: StateFlow<List<DeviceModelItem>> = _allModels.asStateFlow()
    val allModels: List<DeviceModelItem> get() = _allModels.value

    val defaultSeedIssues = listOf(
        RepairIssueItem(
            id = "issue_screen",
            title = "Broken Screen / Display",
            subtitle = "Original Display • 6M",
            tagText = "Tap to fix",
            warrantyText = "6 Months Warranty",
            estimatedCost = 3499,
            turnaroundMinutes = 45,
            iconKey = "broken_screen"
        ),
        RepairIssueItem(
            id = "issue_battery",
            title = "Battery Draining Fast",
            subtitle = "100% Health • 1 Year",
            tagText = "Tap to fix",
            warrantyText = "1 Year Warranty",
            estimatedCost = 1899,
            turnaroundMinutes = 30,
            iconKey = "battery"
        ),
        RepairIssueItem(
            id = "issue_charging",
            title = "Not Charging",
            subtitle = "Quick Port Fix • 30 Mins",
            tagText = "Tap to fix",
            warrantyText = "3 Months Warranty",
            estimatedCost = 899,
            turnaroundMinutes = 30,
            iconKey = "charging"
        ),
        RepairIssueItem(
            id = "issue_water",
            title = "Water Damage / Dead Phone",
            subtitle = "Free Diagnosis • Safe",
            tagText = "Tap to fix",
            warrantyText = "Diagnosis Included",
            estimatedCost = 1199,
            turnaroundMinutes = 60,
            iconKey = "water_damage"
        ),
        RepairIssueItem(
            id = "issue_audio",
            title = "Speaker / Mic Audio Issue",
            subtitle = "Crystal Clear Audio Fix",
            tagText = "Tap to fix",
            warrantyText = "3 Months Warranty",
            estimatedCost = 799,
            turnaroundMinutes = 30,
            iconKey = "speaker"
        ),
        RepairIssueItem(
            id = "issue_camera",
            title = "Camera Faulty / Blurry",
            subtitle = "Original Lens Replacement",
            tagText = "Tap to fix",
            warrantyText = "6 Months Warranty",
            estimatedCost = 1499,
            turnaroundMinutes = 45,
            iconKey = "camera"
        )
    )

    private val _repairIssues = MutableStateFlow<List<RepairIssueItem>>(defaultSeedIssues)
    val repairIssuesFlow: StateFlow<List<RepairIssueItem>> = _repairIssues.asStateFlow()
    val repairIssues: List<RepairIssueItem> get() = _repairIssues.value

    val accessories = listOf(
        AccessoryItem(
            id = "acc_glass",
            name = "9D Tempered Glass",
            price = 249,
            originalPrice = 599,
            badge = "Free Install",
            category = "Screen Protection",
            rating = 4.9f,
            reviewsCount = 4280,
            iconKey = "glass"
        ),
        AccessoryItem(
            id = "acc_charger",
            name = "25W Fast Charger",
            price = 599,
            originalPrice = 999,
            badge = "0-50% in 25m",
            category = "Power & Cables",
            rating = 4.8f,
            reviewsCount = 3120,
            iconKey = "charger"
        ),
        AccessoryItem(
            id = "acc_cable",
            name = "Heavy-Duty Type-C Cable",
            price = 299,
            originalPrice = 499,
            badge = "100W Fast",
            category = "Power & Cables",
            rating = 4.7f,
            reviewsCount = 2890,
            iconKey = "cable"
        ),
        AccessoryItem(
            id = "acc_case",
            name = "MagSafe Shockproof Case",
            price = 399,
            originalPrice = 799,
            badge = "Military Grade",
            category = "Cases & Covers",
            rating = 4.8f,
            reviewsCount = 1850,
            iconKey = "case"
        ),
        AccessoryItem(
            id = "acc_lens",
            name = "Sapphire Camera Lens Protector",
            price = 149,
            originalPrice = 349,
            badge = "HD Clarity",
            category = "Camera Protection",
            rating = 4.9f,
            reviewsCount = 920,
            iconKey = "lens"
        )
    )

    val defaultSeedOffers = listOf(
        OfferItem(
            id = "off_1",
            title = "First Time Repair Offer",
            description = "Get flat ₹200 off on any screen or battery repair at doorstep.",
            couponCode = "REPAIR200",
            discountText = "₹200 OFF",
            discountAmount = 200,
            minOrderValue = 999,
            isActive = true
        ),
        OfferItem(
            id = "off_2",
            title = "Instant Booking Savings",
            description = "Get instant ₹50 discount on any doorstep inspection or repair.",
            couponCode = "DEKHO50",
            discountText = "₹50 OFF",
            discountAmount = 50,
            minOrderValue = 149,
            isActive = true
        ),
        OfferItem(
            id = "off_3",
            title = "Combo Protection Discount",
            description = "Get flat ₹150 off on combined display + battery servicing.",
            couponCode = "COMBOSAVE",
            discountText = "₹150 OFF",
            discountAmount = 150,
            minOrderValue = 1499,
            isActive = true
        ),
        OfferItem(
            id = "off_4",
            title = "Festive Display Care",
            description = "Flat ₹100 off on all certified OLED and AMOLED screens.",
            couponCode = "SCREEN100",
            discountText = "₹100 OFF",
            discountAmount = 100,
            minOrderValue = 1299,
            isActive = true
        )
    )

    private val _discountCodes = MutableStateFlow<List<OfferItem>>(defaultSeedOffers)
    val discountCodesFlow: StateFlow<List<OfferItem>> = _discountCodes.asStateFlow()
    val offers: List<OfferItem> get() = _discountCodes.value.filter { it.isActive }

    private val _deviceServices = MutableStateFlow<List<AssociatedServiceItem>>(emptyList())
    val deviceServicesFlow: StateFlow<List<AssociatedServiceItem>> = _deviceServices.asStateFlow()

    val defaultSeedReviews = listOf(
        CustomerReviewItem(
            id = "rev_1",
            customerName = "Vikram Malhotra",
            location = "DLF Cyber City, Gurugram",
            deviceModelId = "m_ip15p",
            deviceModelName = "iPhone 15 Pro",
            brandId = "apple",
            serviceId = "issue_screen",
            serviceTitle = "OLED Display & Screen Replacement",
            rating = 5,
            reviewText = "Technician arrived in 25 mins at my office reception. Replaced the shattered Dynamic Island screen right in front of me with original TrueTone display calibration. Flawless doorstep experience!",
            dateText = "2 hrs ago",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 26,
            helpfulCount = 48
        ),
        CustomerReviewItem(
            id = "rev_2",
            customerName = "Pooja Singhania",
            location = "Indirapuram, Ghaziabad",
            deviceModelId = "m_s24u",
            deviceModelName = "Galaxy S24 Ultra",
            brandId = "samsung",
            serviceId = "issue_battery",
            serviceTitle = "Certified High-Health Battery Replacement",
            rating = 5,
            reviewText = "Phone was draining 40% in an hour. RepairDekho engineer tested battery cycle count live on his diagnostic tablet. Installed OEM unit, now getting 8.5 hours screen-on-time with 45W superfast charging verified.",
            dateText = "Yesterday",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 28,
            helpfulCount = 35
        ),
        CustomerReviewItem(
            id = "rev_3",
            customerName = "Arjun Kulkarni",
            location = "Dwarka Sector 11, New Delhi",
            deviceModelId = "m_op12",
            deviceModelName = "OnePlus 12",
            brandId = "oneplus",
            serviceId = "issue_screen",
            serviceTitle = "Fluid AMOLED Curved Display Replacement",
            rating = 5,
            reviewText = "Had green lines and touch dead zones after a bike drop. Original 120Hz display with curved edges replaced seamlessly. 6 months doorstep warranty card handed over on spot.",
            dateText = "3 days ago",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 35,
            helpfulCount = 41
        ),
        CustomerReviewItem(
            id = "rev_4",
            customerName = "Rohan Mehra",
            location = "Sector 62, Noida",
            deviceModelId = "m_ip14pm",
            deviceModelName = "iPhone 14 Pro Max",
            brandId = "apple",
            serviceId = "issue_camera",
            serviceTitle = "Rear Camera Module & Optical Lens Repair",
            rating = 5,
            reviewText = "48MP camera focus was blurry after lens shattered. Doorstep engineer used clean-room suction hood at my dining table, zero dust inside sensor, portrait mode 4K 60fps working like day one.",
            dateText = "4 days ago",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 32,
            helpfulCount = 29
        ),
        CustomerReviewItem(
            id = "rev_5",
            customerName = "Dr. Ananya Sen",
            location = "Connaught Place, Central Delhi",
            deviceModelId = "m_ipadpro",
            deviceModelName = "iPad Pro 12.9\"",
            brandId = "apple",
            serviceId = "issue_screen",
            serviceTitle = "OLED Screen & Digitizer Glass Repair",
            rating = 5,
            reviewText = "Doctor here, use iPad for patient records. Cannot leave device at local market shops due to privacy. RepairDekho engineer fixed glass digitizer at my clinic in 40 mins. Zero data wipe, Apple Pencil pressure sensitivity 100% intact.",
            dateText = "5 days ago",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 40,
            helpfulCount = 56
        ),
        CustomerReviewItem(
            id = "rev_6",
            customerName = "Karan Chawla",
            location = "Golf Course Road, Gurugram",
            deviceModelId = "m_zfold5",
            deviceModelName = "Galaxy Z Fold 5",
            brandId = "samsung",
            serviceId = "issue_screen",
            serviceTitle = "Ultra Thin Glass (UTG) Display Service",
            rating = 5,
            reviewText = "Foldable inner hinge crease had black pixel bleeding. Company service center quoted 3 weeks. RepairDekho sent master technician who fixed it doorstep with certified hinge tooling.",
            dateText = "1 week ago",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 45,
            helpfulCount = 62
        ),
        CustomerReviewItem(
            id = "rev_7",
            customerName = "Aman Verma",
            location = "South Extension, New Delhi",
            deviceModelId = "m_ip15pm",
            deviceModelName = "iPhone 15 Pro Max",
            brandId = "apple",
            serviceId = "issue_screen",
            serviceTitle = "Super Retina XDR OLED Screen Replacement",
            rating = 5,
            reviewText = "Titanium frame had no dents, but screen was completely black. Engineer tested TrueTone sensor and applied factory-grade water-resistant adhesive. Incredible professionalism.",
            dateText = "1 week ago",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 27,
            helpfulCount = 33
        ),
        CustomerReviewItem(
            id = "rev_8",
            customerName = "Siddharth Jain",
            location = "Koramangala, Bengaluru",
            deviceModelId = "m_ip15p",
            deviceModelName = "iPhone 15 Pro",
            brandId = "apple",
            serviceId = "issue_battery",
            serviceTitle = "Certified High-Health Battery Replacement",
            rating = 5,
            reviewText = "Battery was swollen and health showed 77%. Replaced in 20 minutes on my work desk. Zero error popup in iOS Settings, 100% battery health restored.",
            dateText = "1 week ago",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 22,
            helpfulCount = 27
        ),
        CustomerReviewItem(
            id = "rev_9",
            customerName = "Rajeev Gupta",
            location = "Sector 18, Noida",
            deviceModelId = "m_s24u",
            deviceModelName = "Galaxy S24 Ultra",
            brandId = "samsung",
            serviceId = "issue_screen",
            serviceTitle = "Dynamic AMOLED 2X Display Replacement",
            rating = 5,
            reviewText = "Anti-reflective Gorilla Glass Armor coating and S-Pen latency tested thoroughly right after doorstep assembly. Best repair service in NCR hands down.",
            dateText = "2 weeks ago",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 33,
            helpfulCount = 38
        ),
        CustomerReviewItem(
            id = "rev_10",
            customerName = "Gaurav Joshi",
            location = "Vaishali, Ghaziabad",
            deviceModelId = "m_op12",
            deviceModelName = "OnePlus 12",
            brandId = "oneplus",
            serviceId = "issue_battery",
            serviceTitle = "Dual-Cell Battery Replacement",
            rating = 5,
            reviewText = "100W SUPERVOOC charging was heating up before. Post-battery swap, charging is ultra cool and lasts 1.5 days on heavy usage. Technician carried all antistatic gear.",
            dateText = "2 weeks ago",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 25,
            helpfulCount = 19
        ),
        CustomerReviewItem(
            id = "rev_11",
            customerName = "Tarun Batra",
            location = "Lajpat Nagar, New Delhi",
            deviceModelId = "m_ip15p",
            deviceModelName = "iPhone 15 Pro",
            brandId = "apple",
            serviceId = "issue_charging",
            serviceTitle = "Original USB Type-C Port Repair",
            rating = 5,
            reviewText = "Port was not holding cable securely. Technician cleaned micro-particles and replaced damaged pin array in 20 mins. Saved thousands compared to full motherboard replacement.",
            dateText = "2 weeks ago",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 20,
            helpfulCount = 22
        ),
        CustomerReviewItem(
            id = "rev_12",
            customerName = "Nisha Kapoor",
            location = "DLF Phase 2, Gurugram",
            deviceModelId = "m_ip15pm",
            deviceModelName = "iPhone 15 Pro Max",
            brandId = "apple",
            serviceId = "issue_camera",
            serviceTitle = "Rear Camera Module & Optical Lens Repair",
            rating = 5,
            reviewText = "5x Telephoto prism was rattling. Repaired right at my doorstep in 35 mins. Tested Night mode portraits and optical stabilization on spot.",
            dateText = "3 weeks ago",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 35,
            helpfulCount = 31
        ),
        CustomerReviewItem(
            id = "rev_13",
            customerName = "Aditya Rao",
            location = "Cyber Hub, Gurugram",
            deviceModelId = "m_pix8p",
            deviceModelName = "Pixel 8 Pro",
            brandId = "google",
            serviceId = "issue_screen",
            serviceTitle = "Super Actua OLED Display Replacement",
            rating = 5,
            reviewText = "Display had vertical pink line. Repaired at doorstep, optical fingerprint calibrated using Google calibration tool right in front of me.",
            dateText = "3 weeks ago",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 34,
            helpfulCount = 44
        ),
        CustomerReviewItem(
            id = "rev_14",
            customerName = "Sneha Agarwal",
            location = "Preet Vihar, East Delhi",
            deviceModelId = "m_ip14",
            deviceModelName = "iPhone 14",
            brandId = "apple",
            serviceId = "issue_screen",
            serviceTitle = "OLED Screen & Display Replacement",
            rating = 5,
            reviewText = "Quick 25 minute doorstep screen repair. Very polite engineer, explained all safety testing procedures, 6 months warranty QR code issued.",
            dateText = "3 weeks ago",
            isVerifiedDoorstep = true,
            turnaroundMinutes = 25,
            helpfulCount = 26
        )
    )

    private val _customerReviews = MutableStateFlow<List<CustomerReviewItem>>(defaultSeedReviews)
    val customerReviewsFlow: StateFlow<List<CustomerReviewItem>> = _customerReviews.asStateFlow()

    // State
    private val _selectedDeviceType = MutableStateFlow(DeviceType.PHONE)
    val selectedDeviceType: StateFlow<DeviceType> = _selectedDeviceType.asStateFlow()

    private val _selectedBrandId = MutableStateFlow("")
    val selectedBrandId: StateFlow<String> = _selectedBrandId.asStateFlow()

    private val _selectedModel = MutableStateFlow<DeviceModelItem?>(null)
    val selectedModel: StateFlow<DeviceModelItem?> = _selectedModel.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedIssueIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedIssueIds: StateFlow<Set<String>> = _selectedIssueIds.asStateFlow()

    private val _cartItemIds = MutableStateFlow<Set<String>>(emptySet())
    val cartItemIds: StateFlow<Set<String>> = _cartItemIds.asStateFlow()

    private val resolvedAuth: FirebaseAuth? = auth ?: firestore?.let {
        try {
            Firebase.auth
        } catch (_: Exception) {
            null
        }
    }

    private val firestoreRepo: RepairFirestoreRepository? = firestore?.let { db ->
        resolvedAuth?.let { firebaseAuth -> RepairFirestoreRepository(db, firebaseAuth) }
    }

    private val initialGoogleDisplayName: String =
        resolvedAuth?.currentUser?.displayName?.trim()?.takeIf { it.isNotBlank() } ?: ""

    // Saved user details for prefilling booking forms (never pre-populate demo PII in production/guest sessions)
    private val _savedCustomerName = MutableStateFlow(
        if (firestore != null || currentUserId != null) initialGoogleDisplayName else "Nishant Jaat"
    )
    val savedCustomerName: StateFlow<String> = _savedCustomerName.asStateFlow()

    private val _savedCustomerPhone = MutableStateFlow(
        if (firestore != null || currentUserId != null) "" else "+91 98765 43210"
    )
    val savedCustomerPhone: StateFlow<String> = _savedCustomerPhone.asStateFlow()

    private val _savedAddress = MutableStateFlow(
        if (firestore != null || currentUserId != null) "" else "Flat 402, Lotus Boulevard, Sector 100, Noida"
    )
    val savedAddress: StateFlow<String> = _savedAddress.asStateFlow()

    private val defaultSeedAreas = listOf(
        ServiceableAreaEntity("201301", "Sector 100 / Expressway", "Noida", isActive = true, minOrderValue = 149),
        ServiceableAreaEntity("110001", "Connaught Place / Central Delhi", "New Delhi", isActive = true, minOrderValue = 149),
        ServiceableAreaEntity("110016", "Hauz Khas / Green Park", "South Delhi", isActive = true, minOrderValue = 149),
        ServiceableAreaEntity("122001", "Cyber City / DLF Phase 1-5", "Gurugram", isActive = true, minOrderValue = 149),
        ServiceableAreaEntity("121001", "Sector 15 / NIT", "Faridabad", isActive = true, minOrderValue = 149),
        ServiceableAreaEntity("201014", "Indirapuram / Vaishali", "Ghaziabad", isActive = true, minOrderValue = 149)
    )

    private val _serviceableAreas = MutableStateFlow<List<ServiceableAreaEntity>>(defaultSeedAreas)
    val serviceableAreas: StateFlow<List<ServiceableAreaEntity>> = _serviceableAreas.asStateFlow()

    // Permissions & Serviceability Gate State - Unlocked by default so customer can freely book
    private val _isLocationPermissionGranted = MutableStateFlow(true)
    val isLocationPermissionGranted: StateFlow<Boolean> = _isLocationPermissionGranted.asStateFlow()

    private val _isNotificationPermissionGranted = MutableStateFlow(true)
    val isNotificationPermissionGranted: StateFlow<Boolean> = _isNotificationPermissionGranted.asStateFlow()

    private val _hasCompletedOnboarding = MutableStateFlow(false)
    val hasCompletedOnboarding: StateFlow<Boolean> = _hasCompletedOnboarding.asStateFlow()

    private val _currentPincode = MutableStateFlow("")
    val currentPincode: StateFlow<String> = _currentPincode.asStateFlow()

    private val _isCurrentAreaServiceable = MutableStateFlow(false)
    val isCurrentAreaServiceable: StateFlow<Boolean> = _isCurrentAreaServiceable.asStateFlow()

    private val _serviceEligibility = MutableStateFlow<ServiceEligibility>(
        ServiceEligibility.PermissionRequired
    )
    val serviceEligibility: StateFlow<ServiceEligibility> = _serviceEligibility.asStateFlow()

    private val defaultSeedTechnicians = listOf(
        TechnicianItem("t_1", "Vikram Malhotra", "+91 98112 34567", 4.9f, "Apple & Flagship Specialist", 342),
        TechnicianItem("t_2", "Rahul Sharma", "+91 98223 45678", 4.8f, "Display & Touch Micro-soldering", 280),
        TechnicianItem("t_3", "Priya Verma", "+91 98334 56789", 4.9f, "Battery & Charging IC Expert", 215),
        TechnicianItem("t_4", "Amit Saxena", "+91 98445 67890", 4.7f, "Smartwatch & Tablet Lead", 190)
    )

    private val _technicians = MutableStateFlow<List<TechnicianItem>>(defaultSeedTechnicians)
    val techniciansFlow: StateFlow<List<TechnicianItem>> = _technicians.asStateFlow()
    val technicians: List<TechnicianItem>
        get() = _technicians.value

    private val defaultSeedBookings = listOf(
        RepairBooking(
            bookingId = "RD-94821",
            customerName = "Nishant Jaat",
            customerPhone = "+91 98765 43210",
            alternatePhone = "+91 99112 23344",
            address = "Flat 402, Lotus Boulevard, Sector 100, Noida",
            landmark = "Opposite Gate 2 Clubhouse",
            city = "Delhi NCR",
            deviceModelName = "iPhone 15 Pro Max",
            brandName = "Apple",
            selectedIssues = listOf(repairIssues[0]),
            issuesDetails = "Display Glass Cracked on top corner; Touch is functional",
            customerNote = "Doorbell is broken, please call on reaching gate",
            scheduledDate = com.example.util.BookingScheduleHelper.defaultTomorrowDate(),
            timeSlot = com.example.util.BookingScheduleHelper.DEFAULT_BOOKING_SLOT,
            status = BookingStatus.SCHEDULED,
            totalAmount = 3499,
            technicianName = "Vikram Malhotra",
            technicianPhone = "+91 98112 34567",
            callCount = 1,
            lastContactNote = "Customer called to confirm technician carries genuine part",
            rating = 0,
            bookingTimestamp = System.currentTimeMillis() - 300_000L
        )
    )

    private val _bookings = MutableStateFlow<List<RepairBooking>>(
        if (firestore == null) defaultSeedBookings else emptyList()
    )
    val bookings: StateFlow<List<RepairBooking>> = _bookings.asStateFlow()

    private val _warrantyClaims = MutableStateFlow<List<WarrantyClaimItem>>(emptyList())
    val warrantyClaims: StateFlow<List<WarrantyClaimItem>> = _warrantyClaims.asStateFlow()

    private val _dispatchAlerts = MutableStateFlow<List<RepairAlertItem>>(emptyList())
    val dispatchAlerts: StateFlow<List<RepairAlertItem>> = _dispatchAlerts.asStateFlow()

    private val _autoPushNotificationsEnabled = MutableStateFlow(true)
    val autoPushNotificationsEnabled: StateFlow<Boolean> = _autoPushNotificationsEnabled.asStateFlow()

    private val _manualForceOfflineSyncEnabled = MutableStateFlow(false)
    val manualForceOfflineSyncEnabled: StateFlow<Boolean> = _manualForceOfflineSyncEnabled.asStateFlow()

    private val _isManualSyncing = MutableStateFlow(false)
    val isManualSyncing: StateFlow<Boolean> = _isManualSyncing.asStateFlow()

    private val _lastOfflineSyncMessage = MutableStateFlow<String?>(null)
    val lastOfflineSyncMessage: StateFlow<String?> = _lastOfflineSyncMessage.asStateFlow()

    private val _syncHistory = MutableStateFlow<List<SyncHistoryItem>>(emptyList())
    val syncHistory: StateFlow<List<SyncHistoryItem>> = _syncHistory.asStateFlow()

    val pendingOfflineSyncCount: StateFlow<Int> = _bookings
        .map { list -> list.count { it.hasPendingOfflineSync } }
        .stateIn(repoScope, SharingStarted.Eagerly, 0)

    fun dismissAlert(alertId: String) {
        _dispatchAlerts.update { current -> current.filterNot { it.id == alertId } }
    }

    private fun recordAlert(
        bookingId: String,
        title: String,
        message: String,
        audience: String
    ) {
        val alert = RepairAlertItem(
            id = "alert_${bookingId}_${audience}_${System.nanoTime()}",
            bookingId = bookingId,
            title = title,
            message = message,
            audience = audience
        )
        _dispatchAlerts.update { current -> (listOf(alert) + current).take(25) }
        if (_autoPushNotificationsEnabled.value) {
            when (audience) {
                "TECHNICIAN" -> notificationDispatcher.notifyTechnicianDispatch(bookingId, title, message)
                "ADMIN" -> notificationDispatcher.notifyAdminBookingAlert(bookingId, title, message)
                else -> notificationDispatcher.notifyCustomerBookingUpdate(bookingId, title, message)
            }
        }
    }

    private fun parseProofPhotoUris(raw: String): List<String> =
        raw.split(",").map { it.trim() }.filter { it.isNotBlank() }

    private fun resolveIssuesFromSummary(
        issuesSummary: String,
        isInspectionOnly: Boolean,
        totalAmount: Int,
        warrantyMonths: Int
    ): List<RepairIssueItem> {
        if (isInspectionOnly || issuesSummary.isBlank()) return emptyList()

        val matchedFromIssues = repairIssues.filter { issue ->
            issuesSummary.contains(issue.title, ignoreCase = true)
        }
        val matchedTitlesLower = matchedFromIssues.map { it.title.lowercase() }.toMutableSet()

        val matchedFromCatalog = _repairServicesCatalog.value
            .filter { service ->
                !matchedTitlesLower.contains(service.title.lowercase()) &&
                    issuesSummary.contains(service.title, ignoreCase = true)
            }
            .map { service ->
                matchedTitlesLower.add(service.title.lowercase())
                RepairIssueItem(
                    id = service.id,
                    title = service.title,
                    subtitle = service.description,
                    tagText = service.tagText,
                    warrantyText = if (service.warrantyMonths > 0) "${service.warrantyMonths} Months Warranty" else "Standard Service",
                    estimatedCost = service.cost,
                    turnaroundMinutes = service.turnaroundMinutes,
                    iconKey = service.iconKey,
                    isActive = service.isActive
                )
            }

        val combinedMatched = matchedFromIssues + matchedFromCatalog
        val ignoredPlaceholders = setOf(
            "doorstep repair",
            "doorstep repair service",
            "inspection diagnostic",
            "genuine accessories order"
        )
        val unmatchedTokens = issuesSummary.split(",")
            .map { it.trim() }
            .filter { token ->
                token.isNotBlank() &&
                    !ignoredPlaceholders.contains(token.lowercase()) &&
                    matchedTitlesLower.none { known ->
                        known.contains(token.lowercase()) || token.lowercase().contains(known)
                    }
            }

        val syntheticItems = unmatchedTokens.mapIndexed { index, token ->
            RepairIssueItem(
                id = "custom_summary_${index}_${token.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                title = token,
                subtitle = "Booked Service",
                tagText = "Booked",
                warrantyText = if (warrantyMonths > 0) "$warrantyMonths Months Warranty" else "Standard Service",
                estimatedCost = if (combinedMatched.isEmpty() && unmatchedTokens.size == 1) totalAmount else 0,
                turnaroundMinutes = 45,
                iconKey = "build"
            )
        }

        return combinedMatched + syntheticItems
    }

    val firebaseSyncRepository: FirebaseSyncRepository? = database?.let { db ->
        FirebaseSyncRepository(
            database = db,
            remoteSource = FirestoreRemoteCatalogSource(firestore = firestore)
        )
    }
    val catalogSyncStatus: StateFlow<CatalogSyncStatus> = firebaseSyncRepository?.syncStatus ?: MutableStateFlow(CatalogSyncStatus.Idle())

    private val _repairServicesCatalog = MutableStateFlow<List<RepairService>>(emptyList())
    val repairServicesCatalog: StateFlow<List<RepairService>> = _repairServicesCatalog.asStateFlow()

    private val _proofPhotoSyncVersion = MutableStateFlow(0)
    val proofPhotoSyncVersion: StateFlow<Int> = _proofPhotoSyncVersion.asStateFlow()

    private fun isCloudSessionReady(): Boolean =
        firestoreRepo != null && !currentUserId.isNullOrBlank() && resolvedAuth?.currentUser != null

    val bookingSyncRepository: BookingSyncRepository by lazy {
        BookingSyncRepository(
            bookingDao = database?.bookingDao(),
            firestoreRepo = firestoreRepo,
            resolveIssues = ::resolveIssuesFromSummary
        )
    }

    fun observeBookingDetail(bookingId: String): kotlinx.coroutines.flow.Flow<BookingDetailSyncState> =
        bookingSyncRepository.observeBookingDetail(
            bookingId = bookingId,
            hasCloudSession = isCloudSessionReady()
        )

    suspend fun refreshBookingFromFirestore(bookingId: String): Result<RepairBooking> {
        val result = bookingSyncRepository.syncBookingFromFirestore(bookingId)
        val synced = result.getOrNull()
        if (synced != null) {
            _bookings.update { current ->
                if (current.any { it.bookingId == synced.bookingId }) {
                    current.map { if (it.bookingId == synced.bookingId) synced else it }
                } else {
                    listOf(synced) + current
                }
            }
        }
        return result
    }

    fun setAutoPushNotificationsEnabled(enabled: Boolean) {
        _autoPushNotificationsEnabled.value = enabled
        persistPreferences()
    }

    fun setManualForceOfflineSyncEnabled(enabled: Boolean) {
        _manualForceOfflineSyncEnabled.value = enabled
        persistPreferences()
    }

    private suspend fun recordSyncHistoryAttempt(
        bookingId: String,
        triggerSource: String,
        status: SyncAttemptStatus,
        attemptedCount: Int,
        syncedCount: Int,
        failedCount: Int,
        message: String,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        val cleanBookingId = bookingId.trim().take(240)
        val cleanMsg = message.trim().take(400)
        val insertedId = if (database != null) {
            try {
                database.syncHistoryDao().insertSyncAttempt(
                    SyncHistoryEntity(
                        bookingId = cleanBookingId,
                        triggerSource = triggerSource,
                        status = status.name,
                        attemptedCount = attemptedCount,
                        syncedCount = syncedCount,
                        failedCount = failedCount,
                        message = cleanMsg,
                        timestampMillis = timestampMillis
                    )
                )
            } catch (e: IllegalStateException) {
                if (database.isOpen) throw e
                System.nanoTime()
            } catch (e: android.database.sqlite.SQLiteException) {
                if (database.isOpen) throw e
                System.nanoTime()
            }
        } else {
            System.nanoTime()
        }
        val item = SyncHistoryItem(
            id = insertedId,
            bookingId = cleanBookingId,
            triggerSource = triggerSource,
            status = status,
            attemptedCount = attemptedCount,
            syncedCount = syncedCount,
            failedCount = failedCount,
            message = cleanMsg,
            timestampMillis = timestampMillis
        )
        _syncHistory.update { current ->
            val withoutSameId = current.filterNot { it.id == insertedId }
            (listOf(item) + withoutSameId)
                .sortedWith(compareByDescending<SyncHistoryItem> { it.timestampMillis }.thenByDescending { it.id })
                .take(100)
        }
    }

    fun clearSyncHistory() {
        _syncHistory.value = emptyList()
        if (database != null) {
            repoScope.launch(bookingWriteDispatcher) {
                try {
                    database.syncHistoryDao().clearSyncHistory()
                } catch (e: IllegalStateException) {
                    if (database.isOpen) throw e
                } catch (e: android.database.sqlite.SQLiteException) {
                    if (database.isOpen) throw e
                }
            }
        }
    }

    suspend fun forceSyncPendingOfflineUpdates(
        triggerSource: String = "Manual Force Sync"
    ): Result<OfflineSyncReport> {
        if (_isManualSyncing.value) {
            val pendingNow = _bookings.value.count { it.hasPendingOfflineSync }
            return Result.success(
                OfflineSyncReport(
                    attemptedCount = pendingNow,
                    syncedCount = 0,
                    failedCount = 0,
                    message = "Synchronization already in progress..."
                )
            )
        }

        _isManualSyncing.value = true
        return try {
            val inMemoryPending = _bookings.value.filter { it.hasPendingOfflineSync }
            val pendingBookingIdsLabel = inMemoryPending.joinToString(", ") { it.bookingId }
            val attemptTime = System.currentTimeMillis()
            if (!isCloudSessionReady() && inMemoryPending.isNotEmpty() && firestoreRepo == null) {
                val msg = "${inMemoryPending.size} pending offline update(s) queued — connect to Firestore to sync."
                _lastOfflineSyncMessage.value = msg
                recordSyncHistoryAttempt(
                    bookingId = pendingBookingIdsLabel,
                    triggerSource = triggerSource,
                    status = SyncAttemptStatus.FAILED,
                    attemptedCount = inMemoryPending.size,
                    syncedCount = 0,
                    failedCount = inMemoryPending.size,
                    message = msg,
                    timestampMillis = attemptTime
                )
                return Result.failure(IllegalStateException(msg))
            }

            if (firestore != null && !isCloudSessionReady() && inMemoryPending.isNotEmpty()) {
                val msg = "Sign in to Firestore to push ${inMemoryPending.size} pending offline update(s)."
                _lastOfflineSyncMessage.value = msg
                recordSyncHistoryAttempt(
                    bookingId = pendingBookingIdsLabel,
                    triggerSource = triggerSource,
                    status = SyncAttemptStatus.FAILED,
                    attemptedCount = inMemoryPending.size,
                    syncedCount = 0,
                    failedCount = inMemoryPending.size,
                    message = msg,
                    timestampMillis = attemptTime
                )
                return Result.failure(IllegalStateException(msg))
            }

            val result = bookingSyncRepository.syncPendingOfflineUpdates(inMemoryPending)
            result.onSuccess { report ->
                val resolvedBookingIds = report.syncedBookingIds
                    .ifEmpty { inMemoryPending.map { it.bookingId } }
                    .joinToString(", ")
                val resolvedStatus = if (report.failedCount > 0) SyncAttemptStatus.PARTIAL else SyncAttemptStatus.SUCCESS
                recordSyncHistoryAttempt(
                    bookingId = resolvedBookingIds,
                    triggerSource = triggerSource,
                    status = resolvedStatus,
                    attemptedCount = report.attemptedCount,
                    syncedCount = report.syncedCount,
                    failedCount = report.failedCount,
                    message = report.message,
                    timestampMillis = report.timestampMillis
                )
                if (report.syncedBookingIds.isNotEmpty()) {
                    val syncedSet = report.syncedBookingIds.toSet()
                    inMemoryPending
                        .filter { syncedSet.contains(it.bookingId) && it.proofPhotoUris.isNotEmpty() }
                        .forEach { pending ->
                            uploadBookingProofPhotosToCloud(pending.bookingId, pending.proofPhotoUris)
                        }
                    _bookings.update { current ->
                        current.map { booking ->
                            if (syncedSet.contains(booking.bookingId)) {
                                booking.copy(
                                    hasPendingOfflineSync = false,
                                    lastSyncedAtMillis = report.timestampMillis
                                )
                            } else booking
                        }
                    }
                    if (_autoPushNotificationsEnabled.value) {
                        recordAlert(
                            bookingId = report.syncedBookingIds.first(),
                            title = "Offline Updates Synced to Firestore",
                            message = report.message,
                            audience = if (isTechnicianSession) "TECHNICIAN" else "CUSTOMER"
                        )
                    }
                }
                _lastOfflineSyncMessage.value = report.message
            }.onFailure { err ->
                val failMsg = err.localizedMessage
                    ?: "Offline or unable to reach Firestore. Updates remain safely stored in Room."
                _lastOfflineSyncMessage.value = failMsg
                val pendingFallbackIds = pendingBookingIdsLabel.ifBlank {
                    database?.bookingDao()?.getPendingOfflineSyncBookings()
                        ?.joinToString(", ") { it.bookingId }
                        .orEmpty()
                }
                val failCount = inMemoryPending.size.coerceAtLeast(1)
                recordSyncHistoryAttempt(
                    bookingId = pendingFallbackIds,
                    triggerSource = triggerSource,
                    status = SyncAttemptStatus.FAILED,
                    attemptedCount = failCount,
                    syncedCount = 0,
                    failedCount = failCount,
                    message = failMsg,
                    timestampMillis = System.currentTimeMillis()
                )
            }
            result
        } finally {
            _isManualSyncing.value = false
        }
    }

    private fun syncProfileToCloud() {
        val repo = firestoreRepo ?: return
        if (!isCloudSessionReady()) return
        repoScope.launch {
            repo.upsertUserProfile(
                displayName = _savedCustomerName.value.ifBlank { initialGoogleDisplayName.ifBlank { "Customer" } },
                email = currentUserEmail.ifBlank { resolvedAuth?.currentUser?.email.orEmpty() },
                phone = _savedCustomerPhone.value,
                address = _savedAddress.value,
                city = "Delhi NCR",
                pincode = _currentPincode.value,
                isOnboarded = _hasCompletedOnboarding.value,
                savedCartItemIds = _cartItemIds.value.toList()
            )
        }
    }

    private fun startCloudRealtimeSync() {
        val repo = firestoreRepo ?: return
        val uid = currentUserId?.takeIf { it.isNotBlank() } ?: return
        if (resolvedAuth?.currentUser == null) return

        // 1. User profile & synced cart items
        repoScope.launch {
            repo.observeUserProfile(uid)
                .catch { /* logged by RepairFirestoreRepository */ }
                .collectLatest { profile ->
                    if (profile != null) {
                        val validAccessoryIds = accessories.map { it.id }.toSet()
                        val cloudCart = profile.savedCartItemIds
                            .filter { validAccessoryIds.contains(it) }
                            .toSet()
                        if (profile.displayName.isNotBlank()) {
                            _savedCustomerName.value = profile.displayName
                        }
                        if (profile.phone.isNotBlank()) {
                            _savedCustomerPhone.value = profile.phone
                        }
                        if (profile.address.isNotBlank()) {
                            _savedAddress.value = profile.address
                        }
                        if (profile.pincode.isNotBlank()) {
                            _currentPincode.value = profile.pincode
                        }
                        _hasCompletedOnboarding.value = profile.isOnboarded
                        _cartItemIds.value = cloudCart
                        recalculateServiceEligibility()
                        if (database != null && database.isOpen) {
                            database.userPreferenceDao().savePreferences(
                                UserPreferenceEntity(
                                    id = 1,
                                    lastSelectedCategory = _selectedDeviceType.value.name,
                                    lastSelectedBrandId = _selectedBrandId.value,
                                    lastSelectedModelId = _selectedModel.value?.id ?: "",
                                    savedName = _savedCustomerName.value,
                                    savedPhone = _savedCustomerPhone.value,
                                    savedAddress = _savedAddress.value,
                                    savedCity = profile.city.ifBlank { "Delhi NCR" },
                                    isOnboarded = _hasCompletedOnboarding.value,
                                    savedPincode = _currentPincode.value,
                                    isLocationPermissionGranted = _isLocationPermissionGranted.value,
                                    savedCartItemIds = cloudCart.joinToString(","),
                                    autoPushNotificationsEnabled = _autoPushNotificationsEnabled.value,
                                    manualForceOfflineSyncEnabled = _manualForceOfflineSyncEnabled.value
                                )
                            )
                        }
                    }
                }
        }

        // 2. Bookings real-time listener (admin sees all bookings, technician sees assigned, customer queries own bookings)
        repoScope.launch {
            var hasInitialBookingSnapshot = false
            var lastKnownStatuses = emptyMap<String, BookingStatus>()
            val bookingsFlow = when {
                isAdminSession -> repo.observeAllBookingsForAdmin()
                isTechnicianSession -> repo.observeBookingsForTechnician(uid, technicianNameFilter)
                else -> repo.observeUserBookings(uid)
            }
            bookingsFlow
                .catch { /* logged by RepairFirestoreRepository */ }
                .collectLatest { remoteBookings ->
                    val syncedAt = System.currentTimeMillis()
                    val localPendingById = _bookings.value
                        .filter { it.hasPendingOfflineSync }
                        .associateBy { it.bookingId }
                    val mapped = remoteBookings.map { dto ->
                        val remoteMapped = bookingSyncRepository.mapFirestoreToDomain(dto, syncedAtMillis = syncedAt)
                        bookingSyncRepository.preservePendingOfflineChanges(
                            remoteBooking = remoteMapped,
                            localPending = localPendingById[remoteMapped.bookingId]
                        )
                    }

                    if (hasInitialBookingSnapshot) {
                        mapped.forEach { booking ->
                            val previousStatus = lastKnownStatuses[booking.bookingId]
                            when {
                                isAdminSession && previousStatus == null -> {
                                    recordAlert(
                                        bookingId = booking.bookingId,
                                        title = "New Customer Booking: ${booking.bookingId}",
                                        message = "${booking.customerName} booked ${booking.deviceModelName} (${booking.scheduledDate})",
                                        audience = "ADMIN"
                                    )
                                }
                                isAdminSession && previousStatus != null && previousStatus != booking.status -> {
                                    recordAlert(
                                        bookingId = booking.bookingId,
                                        title = "Order ${booking.bookingId}: ${booking.status.displayName}",
                                        message = "${booking.deviceModelName} updated from ${previousStatus.displayName} to ${booking.status.displayName}.",
                                        audience = "ADMIN"
                                    )
                                }
                                isTechnicianSession && previousStatus == null -> {
                                    recordAlert(
                                        bookingId = booking.bookingId,
                                        title = "New Doorstep Job Assigned: ${booking.bookingId}",
                                        message = "${booking.deviceModelName} • ${booking.scheduledDate} (${booking.timeSlot}) at ${booking.address}",
                                        audience = "TECHNICIAN"
                                    )
                                }
                                isTechnicianSession && previousStatus != null && previousStatus != booking.status && !booking.hasPendingOfflineSync -> {
                                    recordAlert(
                                        bookingId = booking.bookingId,
                                        title = "Job ${booking.bookingId} Updated: ${booking.status.displayName}",
                                        message = "${booking.deviceModelName} for ${booking.customerName} is now ${booking.status.displayName}.",
                                        audience = "TECHNICIAN"
                                    )
                                }
                                !isAdminSession && !isTechnicianSession && previousStatus != null && previousStatus != booking.status -> {
                                    val techLabel = booking.technicianName.takeIf { it.isNotBlank() && it != "Awaiting Assignment" } ?: "Your technician"
                                    recordAlert(
                                        bookingId = booking.bookingId,
                                        title = "${booking.bookingId}: ${booking.status.displayName}",
                                        message = "$techLabel updated your ${booking.deviceModelName} repair status to ${booking.status.displayName}.",
                                        audience = "CUSTOMER"
                                    )
                                }
                            }
                        }
                    }
                    hasInitialBookingSnapshot = true
                    lastKnownStatuses = mapped.associate { it.bookingId to it.status }

                    _bookings.value = mapped
                    if (database != null && database.isOpen) {
                        bookingSyncRepository.persistBookingsToRoom(mapped)
                        bookingWriteMutex.withLock {
                            syncBookingsIntoMobileRepairOrdersLocked(database, mapped)
                        }
                        repoScope.launch {
                            syncOrderStatusHistoryFromCloud(database, repo, mapped.take(30))
                            syncBookingProofPhotosFromCloud(repo, mapped.take(30))
                        }
                    } else {
                        repoScope.launch {
                            syncBookingProofPhotosFromCloud(repo, mapped.take(30))
                        }
                    }
                }
        }

        // 3. Verified reviews real-time listener
        repoScope.launch {
            repo.observeVerifiedReviews()
                .catch { /* logged by RepairFirestoreRepository */ }
                .collectLatest { remoteReviews ->
                    if (remoteReviews.isNotEmpty() && database != null && database.isOpen) {
                        database.reviewDao().insertAll(
                            remoteReviews.map { dto ->
                                ReviewEntity(
                                    id = dto.id,
                                    customerName = dto.customerName,
                                    location = dto.location,
                                    deviceModelId = dto.deviceModelId,
                                    deviceModelName = dto.deviceModelName,
                                    brandId = dto.brandId,
                                    serviceId = dto.serviceId,
                                    serviceTitle = dto.serviceTitle,
                                    rating = dto.rating.toInt(),
                                    reviewText = dto.reviewText,
                                    dateText = dto.dateText,
                                    isVerifiedDoorstep = dto.isVerifiedDoorstep,
                                    turnaroundMinutes = dto.turnaroundMinutes.toInt(),
                                    helpfulCount = dto.helpfulCount.toInt(),
                                    timestamp = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                                )
                            }
                        )
                    }
                }
        }

        // 4. Serviceable areas & discount codes sync
        repoScope.launch {
            repo.observeActiveServiceableAreas()
                .catch { /* logged by RepairFirestoreRepository */ }
                .collectLatest { remoteAreas ->
                    if (remoteAreas.isNotEmpty() && database != null && database.isOpen) {
                        database.serviceableAreaDao().insertAreas(remoteAreas)
                    }
                }
        }

        repoScope.launch {
            repo.observeActiveDiscountCodes()
                .catch { /* logged by RepairFirestoreRepository */ }
                .collectLatest { remoteOffers ->
                    if (remoteOffers.isNotEmpty() && database != null && database.isOpen) {
                        database.discountCodeDao().insertCodes(
                            remoteOffers.map { offer ->
                                DiscountCodeEntity(
                                    code = offer.couponCode,
                                    title = offer.title,
                                    description = offer.description,
                                    discountAmount = offer.discountAmount,
                                    discountType = if (offer.discountText.contains("%")) "PERCENTAGE" else "FLAT",
                                    minOrderValue = offer.minOrderValue,
                                    isActive = offer.isActive
                                )
                            }
                        )
                    }
                }
        }

        // 5. Warranty claims real-time listener
        if (!isTechnicianSession) {
            repoScope.launch {
                val claimsFlow = if (isAdminSession) {
                    repo.observeAllWarrantyClaimsForAdmin()
                } else {
                    repo.observeUserWarrantyClaims(uid)
                }
                claimsFlow
                    .catch { /* logged by RepairFirestoreRepository */ }
                    .collectLatest { remoteClaims ->
                        _warrantyClaims.value = remoteClaims
                        if (database != null && database.isOpen) {
                            database.warrantyClaimDao().insertClaims(
                                remoteClaims.map { claim ->
                                    WarrantyClaimEntity(
                                        claimId = claim.claimId,
                                        bookingId = claim.bookingId,
                                        userId = claim.userId,
                                        customerName = claim.customerName,
                                        customerPhone = claim.customerPhone,
                                        deviceModelName = claim.deviceModelName,
                                        brandName = claim.brandName,
                                        issueDescription = claim.issueDescription,
                                        status = claim.status.displayName,
                                        resolutionNotes = claim.resolutionNotes,
                                        createdAtMillis = claim.createdAtMillis,
                                        updatedAtMillis = claim.updatedAtMillis
                                    )
                                }
                            )
                        }
                    }
            }
        }

        // 6. Admin-only dynamic technician fleet listener (/technicians + /technician_invites)
        if (isAdminSession) {
            repoScope.launch {
                combine(
                    repo.observeAllTechnicians().catch { emit(emptyList()) },
                    repo.observeAllTechnicianInvites().catch { emit(emptyList()) }
                ) { claimedTechs, invites ->
                    val merged = mutableListOf<TechnicianItem>()
                    merged.addAll(claimedTechs)
                    invites.forEach { invite ->
                        val alreadyClaimed = claimedTechs.any { claimed ->
                            claimed.id == invite.techId ||
                                (claimed.email.isNotBlank() && claimed.email.equals(invite.emailLower, ignoreCase = true))
                        }
                        if (!alreadyClaimed) {
                            merged.add(
                                TechnicianItem(
                                    id = invite.techId.ifBlank { invite.inviteId },
                                    name = invite.name.ifBlank { "Invited Technician" },
                                    phone = invite.phone,
                                    rating = invite.rating.toFloat(),
                                    specialty = invite.specialty.ifBlank { "Doorstep Repair Specialist" },
                                    completedJobs = invite.completedJobs.toInt(),
                                    uid = "",
                                    email = invite.emailLower,
                                    isActive = invite.isActive
                                )
                            )
                        }
                    }
                    merged.sortedBy { it.name.lowercase() }
                }
                    .catch { /* logged by RepairFirestoreRepository */ }
                    .collectLatest { mergedFleet ->
                        if (mergedFleet.isNotEmpty()) {
                            _technicians.value = mergedFleet
                        }
                    }
            }
        }
    }

    init {
        // If Room database is supplied, wire up persistence and load saved data
        if (database != null) {
            repoScope.launch {
                try {
                // Prevent same-device Room PII leakage when switching Google accounts or entering Guest Mode
                if (context != null && currentUserId != null) {
                    val sessionPrefs = context.applicationContext
                        .getSharedPreferences(SESSION_META_PREFS, Context.MODE_PRIVATE)
                    val previousUid = sessionPrefs.getString(KEY_LAST_SESSION_UID, null)
                    if (previousUid != null && previousUid != currentUserId) {
                        clearUserSessionCache(database, context)
                    }
                    sessionPrefs.edit().putString(KEY_LAST_SESSION_UID, currentUserId).apply()
                }

                // Seed and observe serviceable areas
                val areaCount = database.serviceableAreaDao().getAreaCount()
                if (areaCount == 0) {
                    database.serviceableAreaDao().insertAreas(defaultSeedAreas)
                }

                launch {
                    database.serviceableAreaDao().getAllAreas().collectLatest { areas ->
                        _serviceableAreas.value = areas
                        recalculateServiceEligibility()
                    }
                }

                // Seed and observe mobile device brands
                val brandCount = database.brandDao().getBrandCount()
                if (brandCount == 0) {
                    database.brandDao().insertBrands(
                        defaultSeedBrands.mapIndexed { index, item ->
                            BrandEntity(
                                id = item.id,
                                name = item.name,
                                shortCode = item.shortCode,
                                brandColorHex = item.brandColorHex,
                                textColorHex = item.textColorHex,
                                sortOrder = index,
                                isActive = true
                            )
                        }
                    )
                }

                launch {
                    database.brandDao().getAllBrands().collectLatest { entities ->
                        _allBrandEntities.value = entities
                    }
                }

                launch {
                    database.brandDao().getActiveBrands().collectLatest { entities ->
                        _brands.value = entities.map { entity ->
                            BrandItem(
                                id = entity.id,
                                name = entity.name,
                                shortCode = entity.shortCode,
                                brandColorHex = entity.brandColorHex,
                                textColorHex = entity.textColorHex
                            )
                        }
                    }
                }

                // Categorized catalog observers are attached after device_models and device_services finish seeding.

                launch {
                    database.mobileRepairOrderDao().observeOrdersWithStatusHistory().collectLatest { orders ->
                        _mobileRepairOrders.value = orders
                    }
                }

                // Seed and observe dynamic Device Models
                val modelCount = database.deviceModelDao().getModelCount()
                if (modelCount == 0) {
                    database.deviceModelDao().insertModels(
                        defaultSeedModels.map {
                            com.example.data.local.entity.DeviceModelEntity(
                                id = it.id,
                                brandId = it.brandId,
                                name = it.name,
                                modelNumber = it.modelNumber,
                                deviceType = it.deviceType.name,
                                startingPrice = it.startingPrice,
                                isActive = it.isActive
                            )
                        }
                    )
                }

                launch {
                    database.deviceModelDao().getAllModels().collectLatest { entities ->
                        _allModels.value = entities.map { entity ->
                            DeviceModelItem(
                                id = entity.id,
                                brandId = entity.brandId,
                                name = entity.name,
                                modelNumber = entity.modelNumber,
                                deviceType = try { DeviceType.valueOf(entity.deviceType) } catch (_: Exception) { DeviceType.PHONE },
                                startingPrice = entity.startingPrice,
                                isActive = entity.isActive
                            )
                        }
                    }
                }

                // Seed and observe dynamic Repair Services / Issues
                val issueCount = database.repairIssueDao().getIssueCount()
                if (issueCount == 0) {
                    database.repairIssueDao().insertIssues(
                        defaultSeedIssues.map {
                            com.example.data.local.entity.RepairIssueEntity(
                                id = it.id,
                                title = it.title,
                                subtitle = it.subtitle,
                                tagText = it.tagText,
                                warrantyText = it.warrantyText,
                                estimatedCost = it.estimatedCost,
                                turnaroundMinutes = it.turnaroundMinutes,
                                iconKey = it.iconKey,
                                isActive = it.isActive
                            )
                        }
                    )
                }

                launch {
                    database.repairIssueDao().getAllIssues().collectLatest { entities ->
                        _repairIssues.value = entities.map { entity ->
                            RepairIssueItem(
                                id = entity.id,
                                title = entity.title,
                                subtitle = entity.subtitle,
                                tagText = entity.tagText,
                                warrantyText = entity.warrantyText,
                                estimatedCost = entity.estimatedCost,
                                turnaroundMinutes = entity.turnaroundMinutes,
                                iconKey = entity.iconKey,
                                isActive = entity.isActive
                            )
                        }
                    }
                }

                // Seed and observe dynamic RepairService catalog
                val serviceCount = database.repairServiceDao().getServiceCount()
                if (serviceCount == 0) {
                    val defaultServices = listOf(
                        RepairService(
                            id = "service_screen_oled",
                            title = "OLED Screen & Display Replacement",
                            description = "Cracked glass, line flickering, unresponsive touch or black screen.",
                            cost = 2499,
                            turnaroundMinutes = 30,
                            warrantyMonths = 6,
                            category = "screen",
                            tagText = "Most Popular Fix",
                            iconKey = "screen"
                        ),
                        RepairService(
                            id = "service_battery_high_health",
                            title = "Certified High-Health Battery Replacement",
                            description = "Rapid battery drain, unexpected phone shutdowns, swollen back or overheating.",
                            cost = 1499,
                            turnaroundMinutes = 30,
                            warrantyMonths = 3,
                            category = "battery",
                            tagText = "100% Health Guaranteed",
                            iconKey = "battery"
                        ),
                        RepairService(
                            id = "service_charging_port",
                            title = "Original USB-C / Lightning Port Repair",
                            description = "Loose cable fit, slow power transfer, port debris or moisture alert.",
                            cost = 899,
                            turnaroundMinutes = 30,
                            warrantyMonths = 3,
                            category = "charging",
                            tagText = "Fast Doorstep Fix",
                            iconKey = "charging"
                        ),
                        RepairService(
                            id = "service_camera_lens",
                            title = "Rear Camera Module & Optical Lens Repair",
                            description = "Cracked outer lens, blurry focus, stabilization shake or spots.",
                            cost = 1899,
                            turnaroundMinutes = 45,
                            warrantyMonths = 6,
                            category = "camera",
                            tagText = "Original Clarity",
                            iconKey = "camera"
                        ),
                        RepairService(
                            id = "service_back_glass",
                            title = "Laser Back Glass Panel Replacement",
                            description = "Shattered rear back glass restored to factory-fresh condition.",
                            cost = 1299,
                            turnaroundMinutes = 45,
                            warrantyMonths = 3,
                            category = "back_panel",
                            tagText = "Factory Fit",
                            iconKey = "back_panel"
                        ),
                        RepairService(
                            id = "service_earpiece_speaker",
                            title = "Earpiece Speaker & Microphone Service",
                            description = "Low in-call sound, muffled receiver, mic disturbance or crackling.",
                            cost = 749,
                            turnaroundMinutes = 30,
                            warrantyMonths = 3,
                            category = "speaker",
                            tagText = "Crystal Clear Audio",
                            iconKey = "speaker"
                        )
                    )
                    database.repairServiceDao().insertRepairServices(defaultServices)
                }

                launch {
                    database.repairServiceDao().getAllRepairServices().collectLatest { entities ->
                        _repairServicesCatalog.value = entities
                    }
                }

                // Initialize preferences from Room
                val prefs = database.userPreferenceDao().getUserPreferences()
                if (prefs != null) {
                    _savedCustomerName.value = prefs.savedName
                    _savedCustomerPhone.value = prefs.savedPhone
                    _savedAddress.value = prefs.savedAddress
                    _hasCompletedOnboarding.value = prefs.isOnboarded
                    _currentPincode.value = prefs.savedPincode
                    _isLocationPermissionGranted.value = prefs.isLocationPermissionGranted
                    try {
                        _selectedDeviceType.value = DeviceType.valueOf(prefs.lastSelectedCategory)
                    } catch (_: Exception) {}
                    _selectedBrandId.value = prefs.lastSelectedBrandId
                    allModels.firstOrNull { it.id == prefs.lastSelectedModelId }?.let {
                        _selectedModel.value = it
                    }
                    val validAccessoryIds = accessories.map { it.id }.toSet()
                    _cartItemIds.value = prefs.savedCartItemIds
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() && validAccessoryIds.contains(it) }
                        .toSet()
                    _autoPushNotificationsEnabled.value = prefs.autoPushNotificationsEnabled
                    _manualForceOfflineSyncEnabled.value = prefs.manualForceOfflineSyncEnabled
                } else {
                    // Seed initial user preferences
                    database.userPreferenceDao().savePreferences(
                        UserPreferenceEntity(
                            id = 1,
                            lastSelectedCategory = _selectedDeviceType.value.name,
                            lastSelectedBrandId = _selectedBrandId.value,
                            lastSelectedModelId = _selectedModel.value?.id ?: "",
                            savedName = _savedCustomerName.value,
                            savedPhone = _savedCustomerPhone.value,
                            savedAddress = _savedAddress.value,
                            savedCity = "Delhi NCR",
                            isOnboarded = false,
                            savedPincode = "",
                            isLocationPermissionGranted = false,
                            savedCartItemIds = _cartItemIds.value.joinToString(","),
                            autoPushNotificationsEnabled = _autoPushNotificationsEnabled.value,
                            manualForceOfflineSyncEnabled = _manualForceOfflineSyncEnabled.value
                        )
                    )
                }

                // Check if bookings table has data; seed sample booking only in standalone offline/test mode (not Guest/Cloud)
                val count = database.bookingDao().getBookingCount()
                if (count == 0 && firestore == null && currentUserId == null) {
                    bookingSyncRepository.persistBookingsToRoom(
                        defaultSeedBookings.map { seed ->
                            seed.copy(
                                issuesSummary = seed.selectedIssues.joinToString(", ") { it.title },
                                completionOtp = seed.completionOtp.ifBlank { "4821" }
                            )
                        }
                    )
                }

                // Collect reactive bookings flow from Room
                launch {
                    database.bookingDao().getAllBookings().collectLatest { entities ->
                        if (pendingBookingWriteOps.get() == 0) {
                            _bookings.value = entities.map { entity ->
                                bookingSyncRepository.mapEntityToDomain(entity)
                            }
                        }
                    }
                }

                // Collect reactive warranty claims flow from Room
                launch {
                    database.warrantyClaimDao().getAllClaims().collectLatest { entities ->
                        _warrantyClaims.value = entities.map { entity ->
                            WarrantyClaimItem(
                                claimId = entity.claimId,
                                bookingId = entity.bookingId,
                                userId = entity.userId,
                                customerName = entity.customerName,
                                customerPhone = entity.customerPhone,
                                deviceModelName = entity.deviceModelName,
                                brandName = entity.brandName,
                                issueDescription = entity.issueDescription,
                                status = WarrantyClaimStatus.fromDisplayName(entity.status),
                                resolutionNotes = entity.resolutionNotes,
                                createdAtMillis = entity.createdAtMillis,
                                updatedAtMillis = entity.updatedAtMillis
                            )
                        }
                    }
                }

                // Seed and observe discount codes in Room
                val discountCodeCount = database.discountCodeDao().getDiscountCodeCount()
                if (discountCodeCount == 0) {
                    database.discountCodeDao().insertCodes(
                        defaultSeedOffers.map {
                            DiscountCodeEntity(
                                code = it.couponCode,
                                title = it.title,
                                description = it.description,
                                discountAmount = it.discountAmount,
                                discountType = "FLAT",
                                minOrderValue = it.minOrderValue,
                                isActive = it.isActive
                            )
                        }
                    )
                }

                launch {
                    database.discountCodeDao().getAllDiscountCodes().collectLatest { entities ->
                        _discountCodes.value = entities.map { entity ->
                            OfferItem(
                                id = "off_${entity.code.lowercase()}",
                                title = entity.title,
                                description = entity.description,
                                couponCode = entity.code,
                                discountText = if (entity.discountType == "PERCENTAGE") "${entity.discountAmount}% OFF" else "₹${entity.discountAmount} OFF",
                                discountAmount = entity.discountAmount,
                                minOrderValue = entity.minOrderValue,
                                isActive = entity.isActive
                            )
                        }
                    }
                }

                // Seed and observe device-service associations in Room
                val dsCount = database.deviceServiceDao().getDeviceServiceCount()
                if (dsCount == 0) {
                    val defaultAssocs = mutableListOf<DeviceServiceEntity>()
                    defaultSeedModels.forEach { model ->
                        defaultSeedIssues.forEach { issue ->
                            val cost = when (issue.iconKey) {
                                "screen" -> model.startingPrice
                                "battery" -> (model.startingPrice * 0.6f).toInt().coerceAtLeast(999)
                                "camera" -> (model.startingPrice * 0.7f).toInt().coerceAtLeast(1199)
                                "charging" -> 899
                                "speaker" -> 749
                                "back_panel" -> (model.startingPrice * 0.45f).toInt().coerceAtLeast(799)
                                else -> issue.estimatedCost
                            }
                            defaultAssocs.add(
                                DeviceServiceEntity(
                                    id = "ds_${model.id}_${issue.id}",
                                    deviceModelId = model.id,
                                    serviceId = issue.id,
                                    serviceTitle = issue.title,
                                    serviceSubtitle = issue.subtitle,
                                    tagText = issue.tagText,
                                    warrantyText = issue.warrantyText,
                                    cost = cost,
                                    turnaroundMinutes = issue.turnaroundMinutes,
                                    iconKey = issue.iconKey,
                                    isActive = true
                                )
                            )
                        }
                    }
                    database.deviceServiceDao().insertDeviceServices(defaultAssocs)
                }

                launch {
                    database.deviceServiceDao().getAllDeviceServices().collectLatest { entities ->
                        _deviceServices.value = entities.map { entity ->
                            AssociatedServiceItem(
                                id = entity.id,
                                deviceModelId = entity.deviceModelId,
                                serviceId = entity.serviceId,
                                title = entity.serviceTitle,
                                subtitle = entity.serviceSubtitle,
                                tagText = entity.tagText,
                                warrantyText = entity.warrantyText,
                                cost = entity.cost,
                                turnaroundMinutes = entity.turnaroundMinutes,
                                iconKey = entity.iconKey,
                                isActive = entity.isActive
                            )
                        }
                    }
                }

                launch {
                    database.brandDao().observeBrandsWithModelsAndServices().collectLatest { catalog ->
                        _categorizedServicesCatalog.value = catalog
                    }
                }

                launch {
                    @OptIn(ExperimentalCoroutinesApi::class)
                    _catalogSearchQuery
                        .flatMapLatest { query -> searchCatalogInRoom(query) }
                        .collectLatest { filtered ->
                            _searchedCategorizedCatalog.value = filtered
                        }
                }

                // Seed and observe customer reviews
                val reviewCount = database.reviewDao().getReviewCount()
                if (reviewCount == 0) {
                    database.reviewDao().insertAll(
                        defaultSeedReviews.map {
                            ReviewEntity(
                                id = it.id,
                                customerName = it.customerName,
                                location = it.location,
                                deviceModelId = it.deviceModelId,
                                deviceModelName = it.deviceModelName,
                                brandId = it.brandId,
                                serviceId = it.serviceId,
                                serviceTitle = it.serviceTitle,
                                rating = it.rating,
                                reviewText = it.reviewText,
                                dateText = it.dateText,
                                isVerifiedDoorstep = it.isVerifiedDoorstep,
                                turnaroundMinutes = it.turnaroundMinutes,
                                helpfulCount = it.helpfulCount,
                                timestamp = it.timestamp
                            )
                        }
                    )
                }

                launch {
                    database.reviewDao().getAllReviews().collectLatest { entities ->
                        if (entities.isNotEmpty()) {
                            _customerReviews.value = entities.map { entity ->
                                CustomerReviewItem(
                                    id = entity.id,
                                    customerName = entity.customerName,
                                    location = entity.location,
                                    deviceModelId = entity.deviceModelId,
                                    deviceModelName = entity.deviceModelName,
                                    brandId = entity.brandId,
                                    serviceId = entity.serviceId,
                                    serviceTitle = entity.serviceTitle,
                                    rating = entity.rating,
                                    reviewText = entity.reviewText,
                                    dateText = entity.dateText,
                                    isVerifiedDoorstep = entity.isVerifiedDoorstep,
                                    turnaroundMinutes = entity.turnaroundMinutes,
                                    helpfulCount = entity.helpfulCount,
                                    timestamp = entity.timestamp
                                )
                            }
                        }
                    }
                }

                launch {
                    database.syncHistoryDao().observeSyncHistory().collectLatest { entities ->
                        _syncHistory.value = entities.map { entity ->
                            SyncHistoryItem(
                                id = entity.id,
                                bookingId = entity.bookingId,
                                triggerSource = entity.triggerSource,
                                status = SyncAttemptStatus.fromName(entity.status),
                                attemptedCount = entity.attemptedCount,
                                syncedCount = entity.syncedCount,
                                failedCount = entity.failedCount,
                                message = entity.message,
                                timestampMillis = entity.timestampMillis
                            )
                        }
                    }
                }

                // Start live Cloud Firestore sync once local collectors are wired and user is authenticated
                startCloudRealtimeSync()
                startNetworkReconnectObserver()
                } catch (e: IllegalStateException) {
                    if (database.isOpen) throw e
                } catch (e: android.database.sqlite.SQLiteException) {
                    if (database.isOpen) throw e
                }
            }
        } else {
            startCloudRealtimeSync()
            startNetworkReconnectObserver()
        }
    }

    private fun startNetworkReconnectObserver() {
        val appCtx = context ?: return
        if (networkReconnectObserver != null) return
        val observer = NetworkReconnectSyncObserver(appCtx) {
            if (pendingOfflineSyncCount.value > 0 && isCloudSessionReady()) {
                repoScope.launch {
                    forceSyncPendingOfflineUpdates(triggerSource = "Auto Reconnect Sync")
                }
            }
        }
        networkReconnectObserver = observer
        observer.start()
    }

    fun selectDeviceType(type: DeviceType) {
        _selectedDeviceType.value = type
        persistPreferences()
    }

    fun selectBrand(brandId: String) {
        _selectedBrandId.value = brandId
        persistPreferences()
    }

    fun selectModel(model: DeviceModelItem?) {
        _selectedModel.value = model
        if (model != null) {
            if (model.brandId.isNotBlank() && _selectedBrandId.value != model.brandId) {
                _selectedBrandId.value = model.brandId
            }
            if (_selectedDeviceType.value != model.deviceType) {
                _selectedDeviceType.value = model.deviceType
            }
        }
        persistPreferences()
    }

    fun clearSelectedDevice() {
        _selectedModel.value = null
        _selectedBrandId.value = ""
        persistPreferences()
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleIssue(issueId: String) {
        _selectedIssueIds.update { current ->
            if (current.contains(issueId)) current - issueId else current + issueId
        }
    }

    fun setIssues(issueIds: Set<String>) {
        _selectedIssueIds.value = issueIds
    }

    fun clearIssues() {
        _selectedIssueIds.value = emptySet()
    }

    fun toggleCart(itemId: String) {
        _cartItemIds.update { current ->
            if (current.contains(itemId)) current - itemId else current + itemId
        }
        persistPreferences()
    }

    fun clearCart() {
        if (_cartItemIds.value.isNotEmpty()) {
            _cartItemIds.value = emptySet()
            persistPreferences()
        }
    }

    fun getFilteredModels(brandId: String, deviceType: DeviceType, query: String): List<DeviceModelItem> {
        val trimmed = query.trim()
        if (trimmed.isNotBlank()) {
            return allModels.filter { model ->
                val brand = brands.firstOrNull { it.id == model.brandId }
                model.name.contains(trimmed, ignoreCase = true) ||
                model.modelNumber.contains(trimmed, ignoreCase = true) ||
                model.brandId.contains(trimmed, ignoreCase = true) ||
                (brand != null && brand.name.contains(trimmed, ignoreCase = true)) ||
                model.deviceType.name.contains(trimmed, ignoreCase = true) ||
                model.deviceType.label.contains(trimmed, ignoreCase = true)
            }
        }

        val byBrand = if (brandId.isNotBlank()) {
            allModels.filter { it.brandId == brandId }
        } else {
            allModels
        }

        return when (deviceType) {
            DeviceType.PHONE -> byBrand.filter { it.deviceType == DeviceType.PHONE }
            DeviceType.TABLET -> byBrand.filter { it.deviceType == DeviceType.TABLET }
            DeviceType.IPAD -> allModels.filter { it.deviceType == DeviceType.IPAD }
            DeviceType.APPLE_WATCH -> allModels.filter { it.deviceType == DeviceType.APPLE_WATCH }
        }
    }

    private fun persistPreferences() {
        if (database != null) {
            coroutineScope.launch {
                try {
                    if (database.isOpen) {
                        database.userPreferenceDao().savePreferences(
                            UserPreferenceEntity(
                                id = 1,
                                lastSelectedCategory = _selectedDeviceType.value.name,
                                lastSelectedBrandId = _selectedBrandId.value,
                                lastSelectedModelId = _selectedModel.value?.id ?: "",
                                savedName = _savedCustomerName.value,
                                savedPhone = _savedCustomerPhone.value,
                                savedAddress = _savedAddress.value,
                                savedCity = "Delhi NCR",
                                isOnboarded = _hasCompletedOnboarding.value,
                                savedPincode = _currentPincode.value,
                                isLocationPermissionGranted = _isLocationPermissionGranted.value,
                                savedCartItemIds = _cartItemIds.value.joinToString(","),
                                autoPushNotificationsEnabled = _autoPushNotificationsEnabled.value,
                                manualForceOfflineSyncEnabled = _manualForceOfflineSyncEnabled.value
                            )
                        )
                    }
                } catch (_: Exception) {}
            }
        }
        syncProfileToCloud()
    }

    // Permission, Location and Service Eligibility Management
    fun recalculateServiceEligibility() {
        val clean = _currentPincode.value.trim()
        if (clean.isBlank()) {
            _isCurrentAreaServiceable.value = false
            _serviceEligibility.value = ServiceEligibility.PermissionRequired
            return
        }

        val matched = _serviceableAreas.value.firstOrNull { it.pincode == clean && it.isActive }
        _isCurrentAreaServiceable.value = matched != null

        if (matched != null) {
            _serviceEligibility.value = ServiceEligibility.Eligible(
                pincode = matched.pincode,
                areaName = matched.areaName,
                city = matched.city
            )
        } else {
            val activeHubs = _serviceableAreas.value.filter { it.isActive }.map { "${it.areaName} (${it.pincode})" }
            _serviceEligibility.value = ServiceEligibility.Unsupported(
                pincode = clean,
                detectedArea = _savedAddress.value.ifBlank { "Entered Location" },
                authorizedHubs = activeHubs
            )
        }
    }

    suspend fun detectAndVerifyLocationWithFused(context: Context): ServiceEligibility {
        if (!LocationHelper.hasLocationPermission(context)) {
            setLocationPermissionGranted(false)
            return ServiceEligibility.PermissionRequired
        }
        _serviceEligibility.value = ServiceEligibility.Checking()
        val detected = LocationHelper.detectLocationSilently(context)
        _isLocationPermissionGranted.value = true
        if (detected.pincode.isNotBlank()) {
            _currentPincode.value = detected.pincode
        }
        if (detected.fullAddress.isNotBlank()) {
            _savedAddress.value = detected.fullAddress
        }
        recalculateServiceEligibility()
        persistPreferences()
        return _serviceEligibility.value
    }

    fun setLocationPermissionGranted(granted: Boolean) {
        _isLocationPermissionGranted.value = granted
        recalculateServiceEligibility()
        persistPreferences()
    }

    fun setNotificationPermissionGranted(granted: Boolean) {
        _isNotificationPermissionGranted.value = granted
    }

    fun setCustomerPincode(pincode: String) {
        val clean = pincode.trim()
        _currentPincode.value = clean
        recalculateServiceEligibility()
        persistPreferences()
    }

    fun isPincodeServiceable(pincode: String): Boolean {
        val clean = pincode.trim()
        return _serviceableAreas.value.any { it.pincode == clean && it.isActive }
    }

    fun completeOnboarding(name: String, phone: String, address: String = "", pincode: String = ""): Boolean {
        if (com.example.util.InputValidator.isValidCustomerName(name)) {
            _savedCustomerName.value = name.trim()
        }
        if (com.example.util.InputValidator.isValidIndianMobile(phone)) {
            _savedCustomerPhone.value = com.example.util.InputValidator.formatIndianMobile(phone)
        }
        if (address.isNotBlank()) _savedAddress.value = address.trim()
        val cleanPincode = pincode.trim()
        _currentPincode.value = if (com.example.util.InputValidator.isValidPincode(cleanPincode)) cleanPincode else ""

        val isServiceable = if (_currentPincode.value.isNotBlank()) {
            _serviceableAreas.value.any { it.pincode == _currentPincode.value && it.isActive }
        } else {
            false
        }
        _hasCompletedOnboarding.value = true
        recalculateServiceEligibility()
        persistPreferences()
        return isServiceable
    }

    fun updateCustomerProfile(name: String, phone: String, address: String): Boolean {
        if (!com.example.util.InputValidator.isValidCustomerName(name) ||
            !com.example.util.InputValidator.isValidIndianMobile(phone) ||
            !com.example.util.InputValidator.isValidAddress(address)
        ) {
            return false
        }
        _savedCustomerName.value = name.trim()
        _savedCustomerPhone.value = com.example.util.InputValidator.formatIndianMobile(phone)
        _savedAddress.value = address.trim()
        persistPreferences()
        return true
    }

    fun resetOnboardingForTesting() {
        _hasCompletedOnboarding.value = false
        _isLocationPermissionGranted.value = false
        _serviceEligibility.value = ServiceEligibility.PermissionRequired
        persistPreferences()
    }

    // Admin Panel Management Methods (Interconnected via same Room database)
    fun addServiceableArea(pincode: String, areaName: String, city: String, minOrder: Int = 149) {
        val newArea = ServiceableAreaEntity(
            pincode = pincode.trim(),
            areaName = areaName.trim(),
            city = city.trim(),
            isActive = true,
            minOrderValue = minOrder
        )
        _serviceableAreas.update { current ->
            listOf(newArea) + current.filterNot { it.pincode == newArea.pincode }
        }
        recalculateServiceEligibility()

        if (database != null) {
            coroutineScope.launch {
                database.serviceableAreaDao().insertArea(newArea)
            }
        }
        if (isCloudSessionReady()) {
            coroutineScope.launch {
                firestoreRepo?.upsertServiceableArea(newArea)
            }
        }
    }

    fun toggleAreaStatus(pincode: String, isActive: Boolean) {
        _serviceableAreas.update { current ->
            current.map { if (it.pincode == pincode) it.copy(isActive = isActive) else it }
        }
        recalculateServiceEligibility()

        if (database != null) {
            coroutineScope.launch {
                database.serviceableAreaDao().updateAreaStatus(pincode, isActive)
            }
        }
        if (isCloudSessionReady()) {
            val targetArea = _serviceableAreas.value.firstOrNull { it.pincode == pincode }
            if (targetArea != null) {
                coroutineScope.launch {
                    firestoreRepo?.upsertServiceableArea(targetArea)
                }
            }
        }
    }

    fun deleteArea(pincode: String) {
        _serviceableAreas.update { current ->
            current.filterNot { it.pincode == pincode }
        }
        recalculateServiceEligibility()

        if (database != null) {
            coroutineScope.launch {
                database.serviceableAreaDao().deleteByPincode(pincode)
            }
        }
        if (isCloudSessionReady()) {
            coroutineScope.launch {
                firestoreRepo?.deleteServiceableArea(pincode)
            }
        }
    }

    fun updateBookingStatus(bookingId: String, newStatus: BookingStatus, technicianName: String? = null) {
        val existingBooking = _bookings.value.firstOrNull { it.bookingId == bookingId }
        val matchedTech = technicianName?.let { name -> technicians.firstOrNull { it.name == name } }
        val resolvedTechPhone = if (technicianName != null) {
            matchedTech?.phone ?: existingBooking?.technicianPhone ?: ""
        } else null
        val resolvedTechUid = if (technicianName != null) {
            matchedTech?.uid?.takeIf { it.isNotBlank() } ?: existingBooking?.technicianUid ?: ""
        } else null
        val resolvedCompletedAt = when {
            newStatus == BookingStatus.COMPLETED && (existingBooking?.completedAtMillis ?: 0L) <= 0L ->
                System.currentTimeMillis()
            else -> existingBooking?.completedAtMillis ?: 0L
        }

        _bookings.update { current ->
            current.map { booking ->
                if (booking.bookingId == bookingId) {
                    booking.copy(
                        status = newStatus,
                        technicianName = technicianName ?: booking.technicianName,
                        technicianPhone = resolvedTechPhone ?: booking.technicianPhone,
                        technicianUid = resolvedTechUid ?: booking.technicianUid,
                        completedAtMillis = resolvedCompletedAt
                    )
                } else booking
            }
        }

        val updatedBooking = _bookings.value.firstOrNull { it.bookingId == bookingId }
        val techLabel = updatedBooking?.technicianName?.takeIf { it.isNotBlank() && it != "Awaiting Assignment" } ?: "Field Technician"
        recordAlert(
            bookingId = bookingId,
            title = "Repair Status: ${newStatus.displayName}",
            message = "Booking $bookingId (${updatedBooking?.deviceModelName ?: "Device"}) updated by $techLabel.",
            audience = "CUSTOMER"
        )
        if (newStatus == BookingStatus.ASSIGNED && technicianName != null) {
            recordAlert(
                bookingId = bookingId,
                title = "New Job Dispatched: $bookingId",
                message = "${updatedBooking?.deviceModelName ?: "Repair"} • ${updatedBooking?.address ?: "Customer Doorstep"}",
                audience = "TECHNICIAN"
            )
        }

        launchBookingDbWrite { db ->
            if (technicianName != null) {
                db.bookingDao().updateBookingStatusTechnicianAndUid(
                    bookingId = bookingId,
                    status = newStatus.displayName,
                    technicianName = technicianName,
                    technicianPhone = resolvedTechPhone ?: "",
                    technicianUid = resolvedTechUid ?: ""
                )
                if (resolvedCompletedAt > 0L && newStatus == BookingStatus.COMPLETED) {
                    db.bookingDao().updateBookingStatusWithCompletion(
                        bookingId = bookingId,
                        status = newStatus.displayName,
                        completedAtMillis = resolvedCompletedAt
                    )
                }
            } else if (newStatus == BookingStatus.COMPLETED && resolvedCompletedAt > 0L) {
                db.bookingDao().updateBookingStatusWithCompletion(
                    bookingId = bookingId,
                    status = newStatus.displayName,
                    completedAtMillis = resolvedCompletedAt
                )
            } else {
                db.bookingDao().updateBookingStatus(bookingId, newStatus.displayName)
            }
            recordLinkedOrderTransitionLocked(
                database = db,
                orderId = bookingId,
                simpleStatus = SimpleRepairOrderStatus.fromBookingStatus(newStatus),
                statusNote = "Booking updated to ${newStatus.displayName}${technicianName?.let { " ($it)" } ?: ""}",
                updatedBy = if (technicianName != null) technicianName else "Admin/Dispatch"
            )
        }
        if (isCloudSessionReady()) {
            repoScope.launch {
                val statusResult = firestoreRepo?.adminUpdateBookingStatus(
                    bookingId = bookingId,
                    status = newStatus,
                    technicianName = technicianName,
                    technicianPhone = resolvedTechPhone,
                    technicianUid = resolvedTechUid,
                    completedAtMillis = resolvedCompletedAt.takeIf { it > 0L }
                )
                if (statusResult?.isSuccess == true) {
                    val prevSimple = existingBooking?.let { SimpleRepairOrderStatus.fromBookingStatus(it.status).label }.orEmpty()
                    val nextSimple = SimpleRepairOrderStatus.fromBookingStatus(newStatus)
                    firestoreRepo?.appendBookingStatusHistory(
                        bookingId = bookingId,
                        previousStatus = prevSimple,
                        newStatus = nextSimple.label,
                        statusNote = "Booking updated to ${newStatus.displayName}${technicianName?.let { " ($it)" } ?: ""}",
                        updatedBy = technicianName ?: "Admin/Dispatch",
                        changedAtMillis = System.currentTimeMillis(),
                        technicianUid = resolvedTechUid ?: existingBooking?.technicianUid.orEmpty(),
                        technicianName = technicianName ?: existingBooking?.technicianName.orEmpty()
                    )
                }
            }
        }
    }

    fun assignTechnician(bookingId: String, tech: TechnicianItem) {
        val resolvedUid = tech.uid.ifBlank { tech.id }
        _bookings.update { current ->
            current.map { booking ->
                if (booking.bookingId == bookingId) {
                    booking.copy(
                        status = BookingStatus.ASSIGNED,
                        technicianName = tech.name,
                        technicianPhone = tech.phone,
                        technicianUid = resolvedUid
                    )
                } else booking
            }
        }

        val targetBooking = _bookings.value.firstOrNull { it.bookingId == bookingId }
        recordAlert(
            bookingId = bookingId,
            title = "New Doorstep Job Assigned: $bookingId",
            message = "${targetBooking?.deviceModelName ?: "Device Repair"} • ${targetBooking?.scheduledDate ?: "Today"} (${targetBooking?.timeSlot ?: ""})",
            audience = "TECHNICIAN"
        )
        recordAlert(
            bookingId = bookingId,
            title = "Technician Assigned: ${tech.name}",
            message = "${tech.name} (${tech.phone}) is assigned to your booking $bookingId.",
            audience = "CUSTOMER"
        )

        launchBookingDbWrite { db ->
            db.bookingDao().updateBookingStatusTechnicianAndUid(
                bookingId = bookingId,
                status = BookingStatus.ASSIGNED.displayName,
                technicianName = tech.name,
                technicianPhone = tech.phone,
                technicianUid = resolvedUid
            )
            recordLinkedOrderTransitionLocked(
                database = db,
                orderId = bookingId,
                simpleStatus = SimpleRepairOrderStatus.REQUESTED,
                statusNote = "Technician ${tech.name} assigned for doorstep service",
                updatedBy = "Dispatch"
            )
        }
        if (isCloudSessionReady()) {
            coroutineScope.launch {
                val assignResult = firestoreRepo?.adminUpdateBookingStatus(
                    bookingId = bookingId,
                    status = BookingStatus.ASSIGNED,
                    technicianName = tech.name,
                    technicianPhone = tech.phone,
                    technicianUid = resolvedUid
                )
                if (assignResult?.isSuccess == true) {
                    firestoreRepo?.appendBookingStatusHistory(
                        bookingId = bookingId,
                        previousStatus = SimpleRepairOrderStatus.REQUESTED.label,
                        newStatus = SimpleRepairOrderStatus.REQUESTED.label,
                        statusNote = "Technician ${tech.name} assigned for doorstep service",
                        updatedBy = "Dispatch",
                        changedAtMillis = System.currentTimeMillis(),
                        technicianUid = resolvedUid,
                        technicianName = tech.name
                    )
                }
            }
        }
    }

    fun updateTechnicianJobDetails(
        bookingId: String,
        newStatus: BookingStatus,
        technicianNotes: String,
        proofPhotoUris: List<String>,
        paymentCollectionStatus: String
    ) {
        val cleanNotes = technicianNotes.trim().take(1000)
        val cleanPhotos = proofPhotoUris.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(10)
        val serializedPhotos = cleanPhotos.joinToString(",")
        val resolvedPayment = PaymentCollectionStatus.fromDisplayName(paymentCollectionStatus).displayName
        val previousBooking = _bookings.value.firstOrNull { it.bookingId == bookingId }
        val modifiedAt = System.currentTimeMillis()
        val resolvedCompletedAt = when {
            newStatus == BookingStatus.COMPLETED && (previousBooking?.completedAtMillis ?: 0L) <= 0L ->
                modifiedAt
            else -> previousBooking?.completedAtMillis ?: 0L
        }
        val resolvedWarrantyMonths = previousBooking?.let {
            RepairWarrantyHelper.resolveEffectiveWarrantyMonths(it)
        } ?: 6

        _bookings.update { current ->
            current.map { booking ->
                if (booking.bookingId == bookingId) {
                    booking.copy(
                        status = newStatus,
                        technicianNotes = cleanNotes,
                        proofPhotoUris = cleanPhotos,
                        paymentCollectionStatus = resolvedPayment,
                        completedAtMillis = resolvedCompletedAt,
                        warrantyMonths = resolvedWarrantyMonths,
                        hasPendingOfflineSync = true,
                        lastLocalModifiedAtMillis = modifiedAt
                    )
                } else booking
            }
        }

        if (previousBooking != null && previousBooking.status != newStatus) {
            val techName = previousBooking.technicianName.ifBlank { "Your technician" }
            recordAlert(
                bookingId = bookingId,
                title = "Job Update: ${newStatus.displayName}",
                message = "$techName marked $bookingId (${previousBooking.deviceModelName}) as ${newStatus.displayName}.",
                audience = "CUSTOMER"
            )
            if (isTechnicianSession && newStatus == BookingStatus.COMPLETED) {
                recordAlert(
                    bookingId = bookingId,
                    title = "Repair Completed: $bookingId",
                    message = "${previousBooking.deviceModelName} completed & OTP verified.",
                    audience = "TECHNICIAN"
                )
            }
        }

        if (database != null) {
            repoScope.launch(bookingWriteDispatcher) {
                bookingWriteMutex.withLock {
                    database.bookingDao().updateTechnicianJobDetailsWithCompletion(
                        bookingId = bookingId,
                        status = newStatus.displayName,
                        technicianNotes = cleanNotes,
                        proofPhotoUris = serializedPhotos,
                        paymentCollectionStatus = resolvedPayment,
                        completedAtMillis = resolvedCompletedAt,
                        warrantyMonths = resolvedWarrantyMonths,
                        hasPendingOfflineSync = true,
                        lastLocalModifiedAtMillis = modifiedAt
                    )
                    recordLinkedOrderTransitionLocked(
                        database = database,
                        orderId = bookingId,
                        simpleStatus = SimpleRepairOrderStatus.fromBookingStatus(newStatus),
                        statusNote = cleanNotes.ifBlank { "Technician updated status to ${newStatus.displayName}" },
                        updatedBy = previousBooking?.technicianName?.ifBlank { "Technician" } ?: "Technician"
                    )
                }
            }
        }
        if (isCloudSessionReady()) {
            repoScope.launch {
                val remoteResult = firestoreRepo?.technicianUpdateJobProgress(
                    bookingId = bookingId,
                    status = newStatus,
                    technicianNotes = cleanNotes,
                    proofPhotoUris = serializedPhotos,
                    paymentCollectionStatus = resolvedPayment,
                    completedAtMillis = resolvedCompletedAt.takeIf { it > 0L },
                    warrantyMonths = resolvedWarrantyMonths
                )
                if (remoteResult?.isSuccess == true) {
                    val syncedAt = System.currentTimeMillis()
                    if (database != null) {
                        try {
                            bookingWriteMutex.withLock {
                                database.bookingDao().markBookingSyncState(
                                    bookingId = bookingId,
                                    hasPendingOfflineSync = false,
                                    lastSyncedAtMillis = syncedAt
                                )
                            }
                        } catch (e: IllegalStateException) {
                            if (database.isOpen) throw e
                        } catch (e: android.database.sqlite.SQLiteException) {
                            if (database.isOpen) throw e
                        }
                    }
                    _bookings.update { current ->
                        current.map { b ->
                            if (b.bookingId == bookingId && b.lastLocalModifiedAtMillis == modifiedAt) {
                                b.copy(
                                    hasPendingOfflineSync = false,
                                    lastSyncedAtMillis = syncedAt
                                )
                            } else b
                        }
                    }
                    firestoreRepo?.appendBookingStatusHistory(
                        bookingId = bookingId,
                        previousStatus = previousBooking?.let { SimpleRepairOrderStatus.fromBookingStatus(it.status).label }.orEmpty(),
                        newStatus = SimpleRepairOrderStatus.fromBookingStatus(newStatus).label,
                        statusNote = cleanNotes.ifBlank { "Technician updated status to ${newStatus.displayName}" },
                        updatedBy = previousBooking?.technicianName?.ifBlank { "Technician" } ?: "Technician",
                        changedAtMillis = modifiedAt,
                        technicianUid = previousBooking?.technicianUid.orEmpty(),
                        technicianName = previousBooking?.technicianName.orEmpty()
                    )
                    if (cleanPhotos.isNotEmpty()) {
                        uploadBookingProofPhotosToCloud(bookingId, cleanPhotos)
                    }
                    recordSyncHistoryAttempt(
                        bookingId = bookingId,
                        triggerSource = "Auto Push",
                        status = SyncAttemptStatus.SUCCESS,
                        attemptedCount = 1,
                        syncedCount = 1,
                        failedCount = 0,
                        message = "Synced ${newStatus.displayName} update for $bookingId to Firestore.",
                        timestampMillis = syncedAt
                    )
                } else if (remoteResult != null && remoteResult.isFailure) {
                    recordSyncHistoryAttempt(
                        bookingId = bookingId,
                        triggerSource = "Auto Push",
                        status = SyncAttemptStatus.FAILED,
                        attemptedCount = 1,
                        syncedCount = 0,
                        failedCount = 1,
                        message = remoteResult.exceptionOrNull()?.localizedMessage
                            ?: "Auto push failed; update remains queued offline in Room.",
                        timestampMillis = System.currentTimeMillis()
                    )
                }
            }
        }
    }

    fun completeTechnicianJobWithOtp(
        bookingId: String,
        enteredOtp: String,
        technicianNotes: String,
        proofPhotoUris: List<String>,
        paymentCollectionStatus: String
    ): Pair<Boolean, String> {
        val booking = _bookings.value.firstOrNull { it.bookingId == bookingId }
            ?: return false to "Booking $bookingId not found."

        if (booking.status == BookingStatus.CANCELLED) {
            return false to "Cannot complete a cancelled booking."
        }

        val cleanOtp = enteredOtp.trim()
        if (booking.completionOtp.isNotBlank()) {
            if (cleanOtp != booking.completionOtp.trim()) {
                return false to "Invalid 4-digit handover OTP. Ask the customer for the OTP displayed on My Repairs."
            }
        } else if (!InputValidator.isValidOtp(cleanOtp)) {
            return false to "Please enter a valid 4-digit customer handover OTP."
        }

        val resolvedPayment = PaymentCollectionStatus.fromDisplayName(paymentCollectionStatus)
        if (resolvedPayment == PaymentCollectionStatus.PENDING) {
            return false to "Confirm Cash (COD) or UPI payment collection before completing this job."
        }

        updateTechnicianJobDetails(
            bookingId = bookingId,
            newStatus = BookingStatus.COMPLETED,
            technicianNotes = technicianNotes,
            proofPhotoUris = proofPhotoUris,
            paymentCollectionStatus = resolvedPayment.displayName
        )

        return true to "Job $bookingId verified with OTP and marked Completed & Tested."
    }

    fun rescheduleBooking(bookingId: String, newDate: String, newSlot: String) {
        _bookings.update { current ->
            current.map { booking ->
                if (booking.bookingId == bookingId) {
                    booking.copy(
                        scheduledDate = newDate,
                        timeSlot = newSlot
                    )
                } else booking
            }
        }

        if (database != null) {
            coroutineScope.launch {
                database.bookingDao().updateBookingSchedule(bookingId, newDate, newSlot)
            }
        }
        if (isCloudSessionReady()) {
            coroutineScope.launch {
                firestoreRepo?.rescheduleBooking(bookingId, newDate, newSlot)
            }
        }
    }

    fun cancelBooking(bookingId: String, reason: String) {
        _bookings.update { current ->
            current.map { booking ->
                if (booking.bookingId == bookingId) {
                    booking.copy(
                        status = BookingStatus.CANCELLED,
                        cancellationReason = reason
                    )
                } else booking
            }
        }

        launchBookingDbWrite { db ->
            db.bookingDao().cancelBooking(bookingId, reason)
            recordLinkedOrderTransitionLocked(
                database = db,
                orderId = bookingId,
                simpleStatus = SimpleRepairOrderStatus.CANCELLED,
                statusNote = reason.ifBlank { "Order cancelled by user" },
                updatedBy = "Customer"
            )
        }
        if (isCloudSessionReady()) {
            val cancelBooking = _bookings.value.firstOrNull { it.bookingId == bookingId }
            coroutineScope.launch {
                val cancelResult = firestoreRepo?.cancelBooking(bookingId, reason)
                if (cancelResult?.isSuccess == true) {
                    firestoreRepo?.appendBookingStatusHistory(
                        bookingId = bookingId,
                        previousStatus = cancelBooking?.let { SimpleRepairOrderStatus.fromBookingStatus(it.status).label }
                            ?: SimpleRepairOrderStatus.REQUESTED.label,
                        newStatus = SimpleRepairOrderStatus.CANCELLED.label,
                        statusNote = reason.ifBlank { "Order cancelled by user" },
                        updatedBy = "Customer",
                        changedAtMillis = System.currentTimeMillis(),
                        technicianUid = cancelBooking?.technicianUid.orEmpty(),
                        technicianName = cancelBooking?.technicianName.orEmpty()
                    )
                }
            }
        }
    }

    fun submitRating(bookingId: String, rating: Int) {
        _bookings.update { current ->
            current.map { booking ->
                if (booking.bookingId == bookingId) {
                    booking.copy(rating = rating)
                } else booking
            }
        }

        if (database != null) {
            coroutineScope.launch {
                database.bookingDao().submitRating(bookingId, rating)
            }
        }
        if (isCloudSessionReady()) {
            coroutineScope.launch {
                firestoreRepo?.submitBookingRating(bookingId, rating)
            }
        }
    }

    fun logCustomerContact(bookingId: String, note: String) {
        _bookings.update { current ->
            current.map { booking ->
                if (booking.bookingId == bookingId) {
                    booking.copy(
                        callCount = booking.callCount + 1,
                        lastContactNote = note
                    )
                } else booking
            }
        }

        if (database != null) {
            coroutineScope.launch {
                database.bookingDao().logContact(bookingId, note)
            }
        }
        if (isCloudSessionReady()) {
            val updatedCount = _bookings.value.firstOrNull { it.bookingId == bookingId }?.callCount ?: 1
            coroutineScope.launch {
                firestoreRepo?.adminLogContact(bookingId, updatedCount, note)
            }
        }
    }

    fun createBooking(
        customerName: String,
        phone: String,
        address: String,
        scheduledDate: String,
        timeSlot: String,
        isInspectionOnly: Boolean,
        customBrandName: String? = null,
        customModelName: String? = null,
        customIssues: List<RepairIssueItem>? = null,
        customerNote: String = "",
        alternatePhone: String = "",
        landmark: String = "",
        issuesDetails: String = "",
        customPrice: Int? = null,
        appliedCouponCode: String? = null,
        discountAmount: Int = 0,
        paymentMethod: String = PaymentMethodOption.PAY_AFTER_SERVICE.displayName,
        paymentReference: String = "",
        selectedAccessories: List<String> = emptyList()
    ): RepairBooking {
        val selectedIssuesList = when {
            isInspectionOnly -> emptyList()
            customIssues != null -> customIssues
            else -> repairIssues.filter { _selectedIssueIds.value.contains(it.id) }
        }

        val finalBrandName = customBrandName ?: (brands.firstOrNull { it.id == _selectedBrandId.value }?.name ?: "Apple")
        val finalModelName = customModelName ?: (_selectedModel.value?.name ?: "Doorstep Smartphone")
        val rawTotal = customPrice ?: (if (isInspectionOnly) 149 else selectedIssuesList.sumOf { it.estimatedCost })
        val finalTotal = (rawTotal - discountAmount).coerceAtLeast(0)
        val generatedId = "RD-${10000 + secureRandom.nextInt(90000)}"
        val generatedOtp = (1000 + secureRandom.nextInt(9000)).toString()
        val resolvedWarrantyMonths = RepairWarrantyHelper.inferWarrantyMonths(isInspectionOnly, selectedIssuesList)
        val cleanPaymentMethod = PaymentMethodOption.fromDisplayName(paymentMethod).displayName
        val cleanPaymentRef = paymentReference.trim().take(120)
        val resolvedPaymentStatus = if (cleanPaymentMethod == PaymentMethodOption.UPI_PREPAY.displayName && cleanPaymentRef.isNotBlank()) {
            PaymentCollectionStatus.PAID_ONLINE.displayName
        } else {
            PaymentCollectionStatus.PENDING.displayName
        }

        val finalIssuesDetails = if (!appliedCouponCode.isNullOrBlank()) {
            if (issuesDetails.isNotBlank()) "$issuesDetails | Coupon: $appliedCouponCode (-₹$discountAmount)"
            else "Coupon: $appliedCouponCode (-₹$discountAmount)"
        } else {
            issuesDetails
        }

        val resolvedAccessories = selectedAccessories
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .ifEmpty {
                BookingSyncRepository.extractAccessoriesFromLegacyText(
                    issuesDetails = finalIssuesDetails,
                    customerNote = customerNote
                )
            }

        val computedIssuesSummary = when {
            isInspectionOnly -> "Inspection Diagnostic"
            selectedIssuesList.isNotEmpty() -> selectedIssuesList.joinToString(", ") { it.title }
            finalBrandName.equals("Genuine Accessories", ignoreCase = true) ||
                resolvedAccessories.isNotEmpty() ||
                finalIssuesDetails.contains("Accessories Ordered:", ignoreCase = true) -> "Genuine Accessories Order"
            else -> ""
        }

        val newBooking = RepairBooking(
            bookingId = generatedId,
            customerName = customerName.ifBlank { _savedCustomerName.value },
            customerPhone = phone.ifBlank { _savedCustomerPhone.value },
            alternatePhone = alternatePhone,
            address = address.ifBlank { _savedAddress.value },
            landmark = landmark,
            city = "Delhi NCR",
            deviceModelName = finalModelName,
            brandName = finalBrandName,
            selectedIssues = selectedIssuesList,
            issuesSummary = computedIssuesSummary,
            issuesDetails = finalIssuesDetails,
            customerNote = customerNote,
            scheduledDate = scheduledDate,
            timeSlot = timeSlot,
            status = BookingStatus.SCHEDULED,
            isInspectionOnly = isInspectionOnly,
            totalAmount = finalTotal,
            technicianName = "Awaiting Assignment",
            technicianPhone = "",
            callCount = 0,
            lastContactNote = "",
            rating = 0,
            paymentCollectionStatus = resolvedPaymentStatus,
            completionOtp = generatedOtp,
            paymentMethod = cleanPaymentMethod,
            paymentReference = cleanPaymentRef,
            completedAtMillis = 0L,
            warrantyMonths = resolvedWarrantyMonths,
            selectedAccessories = resolvedAccessories,
            lastSyncedAtMillis = System.currentTimeMillis()
        )

        _savedCustomerName.value = newBooking.customerName
        _savedCustomerPhone.value = newBooking.customerPhone
        _savedAddress.value = newBooking.address
        persistPreferences()

        // In-memory update for fast response
        _bookings.update { listOf(newBooking) + it }
        recordAlert(
            bookingId = newBooking.bookingId,
            title = "Booking Confirmed: ${newBooking.bookingId}",
            message = "${newBooking.deviceModelName} scheduled for ${newBooking.scheduledDate} (${newBooking.timeSlot}). Handover OTP: $generatedOtp",
            audience = "CUSTOMER"
        )

        // Persistent Room insert
        launchBookingDbWrite { db ->
            db.bookingDao().insertBooking(
                bookingSyncRepository.mapDomainToEntity(newBooking)
            )
            val existingOrder = db.mobileRepairOrderDao().getOrderByIdSync(newBooking.bookingId)
            if (existingOrder == null) {
                val simpleOrder = MobileRepairOrderEntity(
                    orderId = newBooking.bookingId,
                    bookingId = newBooking.bookingId,
                    deviceBrand = newBooking.brandName,
                    deviceModel = newBooking.deviceModelName,
                    issueDescription = listOf(
                        newBooking.issuesSummary,
                        newBooking.issuesDetails,
                        newBooking.customerNote
                    ).filter { it.isNotBlank() }.distinct().joinToString(" • ")
                        .ifBlank { "Doorstep Mobile Repair" },
                    preferredAppointmentTime = "${newBooking.scheduledDate} • ${newBooking.timeSlot}",
                    customerName = newBooking.customerName,
                    customerPhone = newBooking.customerPhone,
                    customerAddress = newBooking.address,
                    selectedServiceTitle = newBooking.issuesSummary.ifBlank { "Mobile Repair" },
                    estimatedPrice = newBooking.totalAmount,
                    status = SimpleRepairOrderStatus.REQUESTED.label,
                    createdAtMillis = newBooking.bookingTimestamp,
                    updatedAtMillis = newBooking.bookingTimestamp
                )
                db.mobileRepairOrderDao().createOrderWithInitialStatus(
                    order = simpleOrder,
                    initialNote = "Order created for ${simpleOrder.deviceBrand} ${simpleOrder.deviceModel}",
                    updatedBy = "Customer"
                )
            }
        }

        if (isCloudSessionReady()) {
            repoScope.launch {
                val createResult = firestoreRepo?.createBooking(newBooking)
                if (createResult?.isSuccess == true) {
                    firestoreRepo?.appendBookingStatusHistory(
                        bookingId = newBooking.bookingId,
                        previousStatus = "",
                        newStatus = SimpleRepairOrderStatus.REQUESTED.label,
                        statusNote = "Order booked for ${newBooking.brandName} ${newBooking.deviceModelName}",
                        updatedBy = "Customer",
                        changedAtMillis = newBooking.bookingTimestamp,
                        ownerUserId = currentUserId.orEmpty(),
                        technicianUid = newBooking.technicianUid,
                        technicianName = newBooking.technicianName
                    )
                }
            }
        }

        return newBooking
    }

    fun updateCatalogSearchQuery(query: String) {
        _catalogSearchQuery.value = query
        if (database == null) {
            _searchedCategorizedCatalog.value = filterCatalogWithFuzzyScore(
                fullCatalog = _categorizedServicesCatalog.value,
                sqlMatchedRows = emptyList(),
                query = query
            )
        }
    }

    /**
     * Queries Room DAO using SQL LIKE + compact subsequence wildcards and refines results
     * with Damerau-Levenshtein fuzzy scoring across brand names, model keywords, and service titles.
     */
    fun searchCatalogInRoom(query: String): Flow<List<BrandWithModelsAndServices>> {
        val clean = query.trim()
        val db = database ?: return flowOf(
            filterCatalogWithFuzzyScore(_categorizedServicesCatalog.value, emptyList(), clean)
        )
        if (clean.isBlank()) {
            return db.brandDao().observeBrandsWithModelsAndServices()
        }

        val likePattern = FuzzySearchMatcher.toSqlLikePattern(clean)
        val compactSubsequencePattern = FuzzySearchMatcher.toSqlSubsequencePattern(clean)
        val tokens = FuzzySearchMatcher.extractSearchTokens(clean)
        val firstTokenPattern = tokens.getOrNull(0)?.let { "%${FuzzySearchMatcher.escapeSqlLike(it)}%" } ?: "%"
        val secondTokenPattern = tokens.getOrNull(1)?.let { "%${FuzzySearchMatcher.escapeSqlLike(it)}%" } ?: firstTokenPattern

        return combine(
            db.brandDao().observeBrandsWithModelsAndServices(),
            db.brandDao().searchJoinedMobileRepairServices(
                likePattern = likePattern,
                compactSubsequencePattern = compactSubsequencePattern,
                firstTokenPattern = firstTokenPattern,
                secondTokenPattern = secondTokenPattern
            )
        ) { fullCatalog, sqlMatchedRows ->
            filterCatalogWithFuzzyScore(
                fullCatalog = fullCatalog,
                sqlMatchedRows = sqlMatchedRows,
                query = clean
            )
        }
    }

    private fun filterCatalogWithFuzzyScore(
        fullCatalog: List<BrandWithModelsAndServices>,
        sqlMatchedRows: List<BrandModelServiceRow>,
        query: String
    ): List<BrandWithModelsAndServices> {
        val clean = query.trim()
        if (clean.isBlank()) return fullCatalog

        val sqlMatchedServiceIds = sqlMatchedRows.map { it.serviceRecordId }.toSet()
        val sqlMatchedModelIds = sqlMatchedRows.map { it.deviceModelId }.toSet()
        val sqlMatchedBrandIds = sqlMatchedRows.map { it.brandId }.toSet()

        return fullCatalog.mapNotNull { brandBundle ->
            val brand = brandBundle.brand
            if (!brand.isActive) return@mapNotNull null

            val brandFuzzyScore = FuzzySearchMatcher.fuzzyScore(clean, brand.name, brand.shortCode)
            val filteredModels = brandBundle.modelsWithServices.mapNotNull { modelBundle ->
                val model = modelBundle.model
                if (!model.isActive) return@mapNotNull null

                val modelMatchesSql = sqlMatchedModelIds.contains(model.id)
                val modelFuzzyScore = FuzzySearchMatcher.fuzzyScore(
                    clean,
                    "${brand.name} ${model.name}",
                    model.name,
                    model.modelNumber,
                    brand.name
                )

                val matchedServices = modelBundle.services.filter { service ->
                    service.isActive && (
                        sqlMatchedServiceIds.contains(service.id) ||
                            brandFuzzyScore > 0 ||
                            modelMatchesSql ||
                            modelFuzzyScore > 0 ||
                            FuzzySearchMatcher.matchesFuzzy(
                                clean,
                                service.serviceTitle,
                                service.serviceSubtitle,
                                service.tagText,
                                "${brand.name} ${model.name} ${service.serviceTitle}"
                            )
                        )
                }

                if (matchedServices.isNotEmpty()) {
                    DeviceModelWithServices(model = model, services = matchedServices)
                } else {
                    null
                }
            }

            if (filteredModels.isNotEmpty() || (sqlMatchedBrandIds.contains(brand.id) && filteredModels.isNotEmpty())) {
                BrandWithModelsAndServices(brand = brand, modelsWithServices = filteredModels)
            } else {
                null
            }
        }
    }

    /**
     * Submits a mobile repair booking form order, persisting a MobileRepairOrderEntity,
     * its initial "Requested" state change in repair_order_status_history, and a synced BookingEntity.
     */
    fun submitMobileRepairOrder(
        deviceBrand: String,
        deviceModel: String,
        issueDescription: String,
        preferredAppointmentTime: String,
        customerName: String = _savedCustomerName.value,
        customerPhone: String = _savedCustomerPhone.value,
        customerAddress: String = _savedAddress.value,
        selectedServiceTitle: String = "",
        estimatedPrice: Int = 0
    ): MobileRepairOrderEntity {
        val cleanBrand = deviceBrand.trim().ifBlank { "Smartphone" }
        val cleanModel = deviceModel.trim().ifBlank { "Mobile Device" }
        val cleanIssue = issueDescription.trim()
        val cleanAppointment = preferredAppointmentTime.trim()
        val now = System.currentTimeMillis()

        val issueList = if (selectedServiceTitle.isNotBlank()) {
            listOf(
                RepairIssueItem(
                    id = "custom_${now}",
                    title = selectedServiceTitle.trim(),
                    subtitle = cleanIssue.take(80),
                    warrantyText = "6 Months Warranty",
                    estimatedCost = estimatedPrice.coerceAtLeast(499),
                    turnaroundMinutes = 45,
                    iconKey = "build",
                    isActive = true
                )
            )
        } else {
            listOf(
                RepairIssueItem(
                    id = "req_${now}",
                    title = cleanIssue.take(60).ifBlank { "Mobile Repair Service" },
                    subtitle = "Custom Repair Booking",
                    warrantyText = "6 Months Warranty",
                    estimatedCost = estimatedPrice.coerceAtLeast(499),
                    turnaroundMinutes = 45,
                    iconKey = "build",
                    isActive = true
                )
            )
        }

        val splitAppointment = cleanAppointment.split("•", limit = 2).map { it.trim() }
        val datePart = splitAppointment.getOrNull(0)?.takeIf { it.isNotBlank() } ?: cleanAppointment
        val slotPart = splitAppointment.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "Preferred Slot"

        val linkedBooking = createBooking(
            customerName = customerName.ifBlank { "RepairDekho Customer" },
            phone = customerPhone.ifBlank { "+91 98765 43210" },
            address = customerAddress.ifBlank { "Doorstep Pickup / Service" },
            scheduledDate = datePart,
            timeSlot = slotPart,
            isInspectionOnly = false,
            customBrandName = cleanBrand,
            customModelName = cleanModel,
            customIssues = issueList,
            customerNote = cleanIssue,
            issuesDetails = cleanIssue,
            customPrice = estimatedPrice.takeIf { it > 0 }
        )

        val order = MobileRepairOrderEntity(
            orderId = linkedBooking.bookingId,
            bookingId = linkedBooking.bookingId,
            deviceBrand = cleanBrand,
            deviceModel = cleanModel,
            issueDescription = cleanIssue,
            preferredAppointmentTime = cleanAppointment,
            customerName = linkedBooking.customerName,
            customerPhone = linkedBooking.customerPhone,
            customerAddress = linkedBooking.address,
            selectedServiceTitle = selectedServiceTitle.ifBlank { linkedBooking.issuesSummary },
            estimatedPrice = linkedBooking.totalAmount,
            status = SimpleRepairOrderStatus.REQUESTED.label,
            createdAtMillis = now,
            updatedAtMillis = now
        )

        val initialHistory = RepairOrderStatusHistoryEntity(
            id = now,
            orderId = order.orderId,
            previousStatus = "",
            newStatus = SimpleRepairOrderStatus.REQUESTED.label,
            statusNote = "Order booked for $cleanBrand $cleanModel ($cleanAppointment)",
            updatedBy = "Customer",
            changedAtMillis = now
        )

        _mobileRepairOrders.update { current ->
            listOf(MobileRepairOrderWithHistory(order = order, statusHistory = listOf(initialHistory))) +
                current.filterNot { it.order.orderId == order.orderId }
        }

        if (database != null) {
            repoScope.launch(bookingWriteDispatcher) {
                bookingWriteMutex.withLock {
                    database.mobileRepairOrderDao().insertOrder(order)
                    if (database.mobileRepairOrderDao().getStatusHistoryCountForOrder(order.orderId) == 0) {
                        database.mobileRepairOrderDao().insertStatusHistory(
                            RepairOrderStatusHistoryEntity(
                                orderId = order.orderId,
                                previousStatus = "",
                                newStatus = SimpleRepairOrderStatus.REQUESTED.label,
                                statusNote = "Order booked for $cleanBrand $cleanModel ($cleanAppointment)",
                                updatedBy = "Customer",
                                changedAtMillis = now
                            )
                        )
                    }
                }
            }
        }

        return order
    }

    /**
     * Updates a user's repair order status (Requested -> In Progress -> Repaired -> Delivered)
     * and persists the transition event inside Room's repair_order_status_history table.
     */
    fun updateRepairOrderSimpleStatus(
        orderId: String,
        nextStatus: SimpleRepairOrderStatus,
        statusNote: String = "",
        updatedBy: String = "Order Tracker"
    ) {
        val now = System.currentTimeMillis()
        val resolvedNote = statusNote.trim().ifBlank { nextStatus.subtitle }
        val existingOrder = _mobileRepairOrders.value.firstOrNull { it.order.orderId == orderId }?.order

        _mobileRepairOrders.update { current ->
            current.map { bundle ->
                if (bundle.order.orderId == orderId) {
                    val prevStatus = bundle.order.status
                    val newEvent = RepairOrderStatusHistoryEntity(
                        id = now,
                        orderId = orderId,
                        previousStatus = prevStatus,
                        newStatus = nextStatus.label,
                        statusNote = resolvedNote,
                        updatedBy = updatedBy,
                        changedAtMillis = now
                    )
                    bundle.copy(
                        order = bundle.order.copy(
                            status = nextStatus.label,
                            updatedAtMillis = now
                        ),
                        statusHistory = bundle.statusHistory + newEvent
                    )
                } else {
                    bundle
                }
            }
        }

        val mappedBookingStatus = nextStatus.toBookingStatus()
        _bookings.update { current ->
            current.map { booking ->
                if (booking.bookingId == orderId || booking.bookingId == existingOrder?.bookingId) {
                    booking.copy(
                        status = mappedBookingStatus,
                        completedAtMillis = if (mappedBookingStatus == BookingStatus.COMPLETED && booking.completedAtMillis <= 0L) now else booking.completedAtMillis
                    )
                } else booking
            }
        }

        if (database != null) {
            repoScope.launch(bookingWriteDispatcher) {
                bookingWriteMutex.withLock {
                    database.mobileRepairOrderDao().recordStatusTransition(
                        orderId = orderId,
                        newStatus = nextStatus.label,
                        statusNote = resolvedNote,
                        updatedBy = updatedBy,
                        timestampMillis = now
                    )
                    val targetBookingId = existingOrder?.bookingId?.ifBlank { orderId } ?: orderId
                    if (database.bookingDao().getBookingByIdSync(targetBookingId) != null) {
                        if (mappedBookingStatus == BookingStatus.COMPLETED) {
                            database.bookingDao().updateBookingStatusWithCompletion(
                                bookingId = targetBookingId,
                                status = mappedBookingStatus.displayName,
                                completedAtMillis = now
                            )
                        } else {
                            database.bookingDao().updateBookingStatus(
                                bookingId = targetBookingId,
                                status = mappedBookingStatus.displayName
                            )
                        }
                    }
                }
            }
        }

        if (isCloudSessionReady() && (isAdminSession || isTechnicianSession)) {
            val targetBookingId = existingOrder?.bookingId?.ifBlank { orderId } ?: orderId
            val targetBooking = _bookings.value.firstOrNull { it.bookingId == targetBookingId }
            val previousSimpleLabel = existingOrder?.status.orEmpty()
            repoScope.launch {
                val updateResult = if (isAdminSession) {
                    firestoreRepo?.adminUpdateBookingStatus(
                        bookingId = targetBookingId,
                        status = mappedBookingStatus,
                        technicianName = null,
                        technicianPhone = null,
                        completedAtMillis = if (mappedBookingStatus == BookingStatus.COMPLETED) now else null
                    )
                } else if (targetBooking != null) {
                    firestoreRepo?.technicianUpdateJobProgress(
                        bookingId = targetBookingId,
                        status = mappedBookingStatus,
                        technicianNotes = resolvedNote.ifBlank { targetBooking.technicianNotes },
                        proofPhotoUris = targetBooking.proofPhotoUris.joinToString(","),
                        paymentCollectionStatus = targetBooking.paymentCollectionStatus,
                        completedAtMillis = if (mappedBookingStatus == BookingStatus.COMPLETED) now else null,
                        warrantyMonths = targetBooking.warrantyMonths
                    )
                } else null
                if (updateResult?.isSuccess == true) {
                    firestoreRepo?.appendBookingStatusHistory(
                        bookingId = targetBookingId,
                        previousStatus = previousSimpleLabel,
                        newStatus = nextStatus.label,
                        statusNote = resolvedNote,
                        updatedBy = updatedBy,
                        changedAtMillis = now,
                        technicianUid = targetBooking?.technicianUid.orEmpty(),
                        technicianName = targetBooking?.technicianName.orEmpty()
                    )
                }
            }
        }
    }

    private suspend fun syncOrderStatusHistoryFromCloud(
        database: RepairDatabase,
        repo: RepairFirestoreRepository,
        bookings: List<RepairBooking>
    ) {
        if (!database.isOpen || bookings.isEmpty()) return
        val orderDao = database.mobileRepairOrderDao()
        bookings.forEach { booking ->
            val remoteHistory = repo.fetchBookingStatusHistory(booking.bookingId).getOrNull()
            if (!remoteHistory.isNullOrEmpty() && database.isOpen) {
                val mappedEntities = remoteHistory.map { dto ->
                    RepairOrderStatusHistoryEntity(
                        orderId = booking.bookingId,
                        previousStatus = dto.previousStatus,
                        newStatus = dto.newStatus,
                        statusNote = dto.statusNote,
                        updatedBy = dto.updatedBy,
                        changedAtMillis = dto.changedAtMillis.takeIf { it > 0L }
                            ?: dto.createdAt?.toDate()?.time
                            ?: booking.bookingTimestamp
                    )
                }
                bookingWriteMutex.withLock {
                    if (database.isOpen) {
                        orderDao.mergeRemoteStatusHistory(
                            orderId = booking.bookingId,
                            remoteEvents = mappedEntities
                        )
                    }
                }
            }
        }
    }

    private suspend fun uploadBookingProofPhotosToCloud(
        bookingId: String,
        photoUris: List<String>
    ) {
        val appCtx = context ?: return
        val repo = firestoreRepo ?: return
        if (!isCloudSessionReady() || photoUris.isEmpty()) return
        photoUris.forEach { uriString ->
            if (!ProofPhotoStorageHelper.isReadableLocalPhoto(uriString)) return@forEach
            val photoId = ProofPhotoStorageHelper.extractPhotoId(uriString)
            val encoded = ProofPhotoStorageHelper.encodeCompressedBase64(appCtx, uriString)
                ?: return@forEach
            repo.uploadBookingProofPhoto(
                bookingId = bookingId,
                photoId = photoId,
                imageBase64 = encoded
            )
        }
    }

    private suspend fun syncBookingProofPhotosFromCloud(
        repo: RepairFirestoreRepository,
        bookings: List<RepairBooking>
    ) {
        val appCtx = context ?: return
        if (bookings.isEmpty()) return
        var materializedAny = false
        bookings.forEach { booking ->
            val needsDownload = booking.proofPhotoUris.any { uri ->
                !ProofPhotoStorageHelper.isReadableLocalPhoto(uri) &&
                    !ProofPhotoStorageHelper.isCloudCachedPhotoPresent(appCtx, uri)
            }
            if (!needsDownload) return@forEach
            val remotePhotos = repo.fetchBookingProofPhotos(booking.bookingId).getOrNull()
                ?: return@forEach
            remotePhotos.forEach { dto ->
                val resolvedId = dto.photoId.ifBlank { dto.id }
                if (resolvedId.isNotBlank() && dto.imageBase64.isNotBlank()) {
                    val savedUri = ProofPhotoStorageHelper.saveDecodedCloudPhoto(
                        context = appCtx,
                        photoId = resolvedId,
                        imageBase64 = dto.imageBase64
                    )
                    if (!savedUri.isNullOrBlank()) {
                        materializedAny = true
                    }
                }
            }
        }
        if (materializedAny) {
            _proofPhotoSyncVersion.update { it + 1 }
        }
    }

    private suspend fun syncBookingsIntoMobileRepairOrdersLocked(
        database: RepairDatabase,
        bookings: List<RepairBooking>
    ) {
        val orderDao = database.mobileRepairOrderDao()
        bookings.forEach { booking ->
            val simpleStatus = SimpleRepairOrderStatus.fromBookingStatus(booking.status)
            val existing = orderDao.getOrderByIdSync(booking.bookingId)
                ?: orderDao.getOrderByBookingIdSync(booking.bookingId)
            if (existing == null) {
                val createdOrder = MobileRepairOrderEntity(
                    orderId = booking.bookingId,
                    bookingId = booking.bookingId,
                    deviceBrand = booking.brandName,
                    deviceModel = booking.deviceModelName,
                    issueDescription = listOf(
                        booking.issuesSummary,
                        booking.issuesDetails,
                        booking.customerNote
                    ).filter { it.isNotBlank() }.distinct().joinToString(" • ")
                        .ifBlank { "Doorstep Mobile Repair" },
                    preferredAppointmentTime = "${booking.scheduledDate} • ${booking.timeSlot}",
                    customerName = booking.customerName,
                    customerPhone = booking.customerPhone,
                    customerAddress = booking.address,
                    selectedServiceTitle = booking.issuesSummary.ifBlank { "Mobile Repair" },
                    estimatedPrice = booking.totalAmount,
                    status = simpleStatus.label,
                    createdAtMillis = booking.bookingTimestamp,
                    updatedAtMillis = System.currentTimeMillis()
                )
                orderDao.createOrderWithInitialStatus(
                    order = createdOrder,
                    initialNote = "Synced from booking ${booking.bookingId} (${booking.status.displayName})",
                    updatedBy = "Cloud Sync"
                )
            } else if (!existing.status.equals(simpleStatus.label, ignoreCase = true)) {
                orderDao.recordStatusTransition(
                    orderId = existing.orderId,
                    newStatus = simpleStatus.label,
                    statusNote = "Synced from cloud status: ${booking.status.displayName}",
                    updatedBy = booking.technicianName.takeIf { it.isNotBlank() && it != "Awaiting Assignment" } ?: "Cloud Sync",
                    timestampMillis = System.currentTimeMillis()
                )
            }
        }
    }

    private suspend fun recordLinkedOrderTransitionLocked(
        database: RepairDatabase,
        orderId: String,
        simpleStatus: SimpleRepairOrderStatus,
        statusNote: String,
        updatedBy: String
    ) {
        val existingOrder = database.mobileRepairOrderDao().getOrderByIdSync(orderId)
            ?: database.mobileRepairOrderDao().getOrderByBookingIdSync(orderId)
        if (existingOrder != null) {
            if (!existingOrder.status.equals(simpleStatus.label, ignoreCase = true)) {
                database.mobileRepairOrderDao().recordStatusTransition(
                    orderId = existingOrder.orderId,
                    newStatus = simpleStatus.label,
                    statusNote = statusNote,
                    updatedBy = updatedBy,
                    timestampMillis = System.currentTimeMillis()
                )
            }
        } else {
            val booking = _bookings.value.firstOrNull { it.bookingId == orderId } ?: return
            val createdOrder = MobileRepairOrderEntity(
                orderId = booking.bookingId,
                bookingId = booking.bookingId,
                deviceBrand = booking.brandName,
                deviceModel = booking.deviceModelName,
                issueDescription = listOf(
                    booking.issuesSummary,
                    booking.issuesDetails,
                    booking.customerNote
                ).filter { it.isNotBlank() }.distinct().joinToString(" • ")
                    .ifBlank { "Doorstep Mobile Repair" },
                preferredAppointmentTime = "${booking.scheduledDate} • ${booking.timeSlot}",
                customerName = booking.customerName,
                customerPhone = booking.customerPhone,
                customerAddress = booking.address,
                selectedServiceTitle = booking.issuesSummary.ifBlank { "Mobile Repair" },
                estimatedPrice = booking.totalAmount,
                status = simpleStatus.label,
                createdAtMillis = booking.bookingTimestamp,
                updatedAtMillis = System.currentTimeMillis()
            )
            database.mobileRepairOrderDao().createOrderWithInitialStatus(
                order = createdOrder,
                initialNote = statusNote.ifBlank { "Order transitioned to ${simpleStatus.label}" },
                updatedBy = updatedBy
            )
        }
    }

    fun submitWarrantyClaim(
        bookingId: String,
        issueDescription: String
    ): Pair<Boolean, String> {
        val cleanDescription = issueDescription.trim().take(1000)
        if (cleanDescription.length < 5) {
            return false to "Please describe the recurring issue (at least 5 characters)."
        }
        val booking = _bookings.value.firstOrNull { it.bookingId == bookingId }
            ?: return false to "Booking $bookingId not found."

        if (booking.status != BookingStatus.COMPLETED) {
            return false to "Warranty claims can only be filed for Completed & Tested repairs."
        }
        if (!RepairWarrantyHelper.isWithinWarranty(booking)) {
            return false to "This booking is outside its active doorstep warranty period."
        }

        val now = System.currentTimeMillis()
        val claimId = "WC-${10000 + secureRandom.nextInt(90000)}"
        val newClaim = WarrantyClaimItem(
            claimId = claimId,
            bookingId = booking.bookingId,
            userId = currentUserId.orEmpty(),
            customerName = booking.customerName,
            customerPhone = booking.customerPhone,
            deviceModelName = booking.deviceModelName,
            brandName = booking.brandName,
            issueDescription = cleanDescription,
            status = WarrantyClaimStatus.SUBMITTED,
            resolutionNotes = "",
            createdAtMillis = now,
            updatedAtMillis = now
        )

        _warrantyClaims.update { current -> listOf(newClaim) + current }
        recordAlert(
            bookingId = booking.bookingId,
            title = "Warranty Claim Submitted: $claimId",
            message = "Doorstep warranty support request logged for ${booking.deviceModelName} (${booking.bookingId}).",
            audience = "CUSTOMER"
        )

        if (database != null) {
            repoScope.launch(bookingWriteDispatcher) {
                database.warrantyClaimDao().insertClaim(
                    WarrantyClaimEntity(
                        claimId = newClaim.claimId,
                        bookingId = newClaim.bookingId,
                        userId = newClaim.userId,
                        customerName = newClaim.customerName,
                        customerPhone = newClaim.customerPhone,
                        deviceModelName = newClaim.deviceModelName,
                        brandName = newClaim.brandName,
                        issueDescription = newClaim.issueDescription,
                        status = newClaim.status.displayName,
                        resolutionNotes = newClaim.resolutionNotes,
                        createdAtMillis = newClaim.createdAtMillis,
                        updatedAtMillis = newClaim.updatedAtMillis
                    )
                )
            }
        }

        if (isCloudSessionReady()) {
            repoScope.launch {
                firestoreRepo?.submitWarrantyClaim(newClaim)
            }
        }

        return true to "Warranty claim $claimId submitted! Our senior hub coordinator will contact you shortly."
    }

    fun updateWarrantyClaimStatus(
        claimId: String,
        newStatus: WarrantyClaimStatus,
        resolutionNotes: String
    ) {
        val cleanNotes = resolutionNotes.trim().take(1000)
        val now = System.currentTimeMillis()
        var affectedBookingId = ""
        var affectedDevice = ""
        _warrantyClaims.update { current ->
            current.map { claim ->
                if (claim.claimId == claimId) {
                    affectedBookingId = claim.bookingId
                    affectedDevice = claim.deviceModelName
                    claim.copy(
                        status = newStatus,
                        resolutionNotes = cleanNotes,
                        updatedAtMillis = now
                    )
                } else claim
            }
        }

        if (affectedBookingId.isNotBlank()) {
            recordAlert(
                bookingId = affectedBookingId,
                title = "Warranty Claim $claimId: ${newStatus.displayName}",
                message = if (cleanNotes.isNotBlank()) cleanNotes else "Claim for $affectedDevice updated to ${newStatus.displayName}.",
                audience = "CUSTOMER"
            )
        }

        if (database != null) {
            repoScope.launch(bookingWriteDispatcher) {
                database.warrantyClaimDao().updateClaimStatus(
                    claimId = claimId,
                    status = newStatus.displayName,
                    resolutionNotes = cleanNotes,
                    updatedAtMillis = now
                )
            }
        }

        if (isCloudSessionReady()) {
            repoScope.launch {
                firestoreRepo?.adminUpdateWarrantyClaim(
                    claimId = claimId,
                    newStatus = newStatus,
                    resolutionNotes = cleanNotes
                )
            }
        }
    }

    // Dynamic Model Management (Admin)
    // Dynamic Model Management (Admin)
    fun addCustomModel(
        name: String,
        brandId: String,
        modelNumber: String,
        startingPrice: Int,
        deviceType: DeviceType = DeviceType.PHONE
    ): DeviceModelItem {
        val newId = "m_custom_${System.currentTimeMillis()}"
        val newModel = DeviceModelItem(
            id = newId,
            brandId = brandId,
            name = name.trim(),
            modelNumber = modelNumber.trim(),
            deviceType = deviceType,
            startingPrice = startingPrice,
            isActive = true
        )
        _allModels.update { current -> listOf(newModel) + current }
        if (database != null) {
            coroutineScope.launch {
                val entity = com.example.data.local.entity.DeviceModel(
                    id = newModel.id,
                    brandId = newModel.brandId,
                    name = newModel.name,
                    modelNumber = newModel.modelNumber,
                    deviceType = newModel.deviceType.name,
                    startingPrice = newModel.startingPrice,
                    isActive = newModel.isActive,
                    lastUpdated = System.currentTimeMillis()
                )
                if (firebaseSyncRepository != null) {
                    firebaseSyncRepository.addOrUpdateDeviceModel(entity)
                } else {
                    database.deviceModelDao().insertModel(entity)
                }
                val defaultModelAssocs = defaultSeedIssues.map { issue ->
                    val cost = when (issue.iconKey) {
                        "screen" -> newModel.startingPrice
                        "battery" -> (newModel.startingPrice * 0.6f).toInt().coerceAtLeast(999)
                        "camera" -> (newModel.startingPrice * 0.7f).toInt().coerceAtLeast(1199)
                        "charging" -> 899
                        "speaker" -> 749
                        "back_panel" -> (newModel.startingPrice * 0.45f).toInt().coerceAtLeast(799)
                        else -> issue.estimatedCost
                    }
                    DeviceServiceEntity(
                        id = "ds_${newModel.id}_${issue.id}",
                        deviceModelId = newModel.id,
                        serviceId = issue.id,
                        serviceTitle = issue.title,
                        serviceSubtitle = issue.subtitle,
                        tagText = issue.tagText,
                        warrantyText = issue.warrantyText,
                        cost = cost,
                        turnaroundMinutes = issue.turnaroundMinutes,
                        iconKey = issue.iconKey,
                        isActive = true
                    )
                }
                database.deviceServiceDao().insertDeviceServices(defaultModelAssocs)
            }
        }
        return newModel
    }

    fun updateModelPrice(modelId: String, newPrice: Int) {
        _allModels.update { current ->
            current.map { if (it.id == modelId) it.copy(startingPrice = newPrice) else it }
        }
        val affectedAssocs = _deviceServices.value.filter { it.deviceModelId == modelId }.mapNotNull { item ->
            val updatedCost = when (item.iconKey) {
                "screen", "broken_screen" -> newPrice
                "battery" -> (newPrice * 0.6f).toInt().coerceAtLeast(999)
                "camera" -> (newPrice * 0.7f).toInt().coerceAtLeast(1199)
                "back_panel" -> (newPrice * 0.45f).toInt().coerceAtLeast(799)
                else -> null
            }
            if (updatedCost != null) item.id to updatedCost else null
        }.toMap()
        if (affectedAssocs.isNotEmpty()) {
            _deviceServices.update { current ->
                current.map { item -> affectedAssocs[item.id]?.let { item.copy(cost = it) } ?: item }
            }
        }
        if (database != null) {
            coroutineScope.launch {
                if (firebaseSyncRepository != null) {
                    firebaseSyncRepository.updateModelPrice(modelId, newPrice)
                } else {
                    database.deviceModelDao().updatePrice(modelId, newPrice)
                }
                affectedAssocs.forEach { (dsId, cost) ->
                    database.deviceServiceDao().updateCost(dsId, cost)
                }
            }
        }
    }

    fun toggleModelActive(modelId: String, isActive: Boolean) {
        _allModels.update { current ->
            current.map { if (it.id == modelId) it.copy(isActive = isActive) else it }
        }
        if (database != null) {
            coroutineScope.launch {
                if (firebaseSyncRepository != null) {
                    firebaseSyncRepository.toggleModelActive(modelId, isActive)
                } else {
                    database.deviceModelDao().updateActiveStatus(modelId, isActive)
                }
            }
        }
    }

    fun deleteModel(modelId: String) {
        _allModels.update { current ->
            current.filterNot { it.id == modelId }
        }
        if (database != null) {
            coroutineScope.launch {
                if (firebaseSyncRepository != null) {
                    firebaseSyncRepository.deleteDeviceModel(modelId)
                } else {
                    database.deviceModelDao().deleteModelById(modelId)
                }
            }
        }
    }

    // Dynamic Service / Issue Management (Admin)
    fun addCustomService(
        title: String,
        subtitle: String,
        tagText: String,
        warrantyText: String,
        cost: Int,
        turnaroundMinutes: Int,
        iconKey: String,
        category: String = iconKey,
        warrantyMonths: Int = 6,
        isActive: Boolean = true
    ): RepairIssueItem {
        val newId = "issue_custom_${System.currentTimeMillis()}"
        val resolvedCategory = category.trim().ifBlank { iconKey.ifBlank { "general" } }
        val newService = RepairIssueItem(
            id = newId,
            title = title.trim(),
            subtitle = subtitle.trim(),
            tagText = tagText.trim().ifBlank { "Tap to fix" },
            warrantyText = warrantyText.trim(),
            estimatedCost = cost,
            turnaroundMinutes = turnaroundMinutes,
            iconKey = iconKey,
            isActive = isActive
        )
        _repairIssues.update { current -> listOf(newService) + current }
        if (database != null) {
            coroutineScope.launch {
                database.repairIssueDao().insertIssue(
                    com.example.data.local.entity.RepairIssueEntity(
                        id = newService.id,
                        title = newService.title,
                        subtitle = newService.subtitle,
                        tagText = newService.tagText,
                        warrantyText = newService.warrantyText,
                        estimatedCost = newService.estimatedCost,
                        turnaroundMinutes = newService.turnaroundMinutes,
                        iconKey = newService.iconKey,
                        isActive = newService.isActive
                    )
                )
                // Also sync with RepairService catalog & Firebase backend
                val repairServiceEntity = RepairService(
                    id = newService.id,
                    title = newService.title,
                    description = newService.subtitle,
                    cost = newService.estimatedCost,
                    turnaroundMinutes = newService.turnaroundMinutes,
                    warrantyMonths = warrantyMonths.coerceAtLeast(0),
                    category = resolvedCategory,
                    tagText = newService.tagText,
                    iconKey = newService.iconKey,
                    isActive = isActive,
                    lastUpdated = System.currentTimeMillis()
                )
                if (firebaseSyncRepository != null) {
                    firebaseSyncRepository.addOrUpdateRepairService(repairServiceEntity)
                } else {
                    database.repairServiceDao().insertRepairService(repairServiceEntity)
                }

                // Auto-populate device_services across all existing device models
                val deviceAssocs = _allModels.value.map { model ->
                    DeviceServiceEntity(
                        id = "ds_${model.id}_${newService.id}",
                        deviceModelId = model.id,
                        serviceId = newService.id,
                        serviceTitle = newService.title,
                        serviceSubtitle = newService.subtitle,
                        tagText = newService.tagText,
                        warrantyText = newService.warrantyText,
                        cost = newService.estimatedCost,
                        turnaroundMinutes = newService.turnaroundMinutes,
                        iconKey = newService.iconKey,
                        isActive = newService.isActive
                    )
                }
                if (deviceAssocs.isNotEmpty()) {
                    if (firebaseSyncRepository != null) {
                        firebaseSyncRepository.pushAllDeviceServicesForService(newService.id, deviceAssocs)
                    } else {
                        database.deviceServiceDao().insertDeviceServices(deviceAssocs)
                    }
                }
            }
        }
        return newService
    }

    fun getRepairServicesByCategory(category: String): Flow<List<RepairService>> =
        database?.repairServiceDao()?.getRepairServicesByCategory(category)
            ?: flowOf(emptyList())

    fun searchRepairServicesCatalog(query: String, category: String = ""): Flow<List<RepairService>> =
        database?.repairServiceDao()?.searchCatalogServices(query, category)
            ?: flowOf(emptyList())

    fun addCustomService(
        title: String,
        subtitle: String,
        warrantyText: String,
        estimatedCost: Int,
        turnaroundMinutes: Int,
        iconKey: String
    ): RepairIssueItem = addCustomService(
        title = title,
        subtitle = subtitle,
        tagText = "Tap to fix",
        warrantyText = warrantyText,
        cost = estimatedCost,
        turnaroundMinutes = turnaroundMinutes,
        iconKey = iconKey
    )

    fun updateServiceDetails(
        issueId: String,
        title: String,
        subtitle: String,
        cost: Int,
        turnaroundMinutes: Int,
        warrantyMonths: Int,
        category: String,
        tagText: String,
        iconKey: String,
        isActive: Boolean
    ) {
        val cleanTitle = title.trim().ifBlank { "Repair Service" }
        val cleanSubtitle = subtitle.trim()
        val cleanTag = tagText.trim().ifBlank { "Popular Fix" }
        val safeWarranty = warrantyMonths.coerceIn(0, 60)
        val cleanWarrantyText = if (safeWarranty > 0) "$safeWarranty Months Warranty" else "Standard Service"
        val cleanCategory = category.trim().ifBlank { iconKey.ifBlank { "general" } }
        val cleanIcon = iconKey.trim().ifBlank { cleanCategory }
        val safeCost = cost.coerceAtLeast(49)
        val safeTurnaround = turnaroundMinutes.coerceAtLeast(5)
        val now = System.currentTimeMillis()

        _repairIssues.update { current ->
            current.map { item ->
                if (item.id == issueId) {
                    item.copy(
                        title = cleanTitle,
                        subtitle = cleanSubtitle,
                        tagText = cleanTag,
                        warrantyText = cleanWarrantyText,
                        estimatedCost = safeCost,
                        turnaroundMinutes = safeTurnaround,
                        iconKey = cleanIcon,
                        isActive = isActive
                    )
                } else item
            }
        }

        _deviceServices.update { current ->
            current.map { ds ->
                if (ds.serviceId == issueId) {
                    ds.copy(
                        title = cleanTitle,
                        subtitle = cleanSubtitle,
                        tagText = cleanTag,
                        warrantyText = cleanWarrantyText,
                        turnaroundMinutes = safeTurnaround,
                        iconKey = cleanIcon,
                        isActive = isActive,
                        cost = if (ds.iconKey !in setOf("screen", "broken_screen", "battery", "camera", "back_panel")) safeCost else ds.cost
                    )
                } else ds
            }
        }

        if (database != null) {
            coroutineScope.launch {
                database.repairIssueDao().updateIssueDetails(
                    id = issueId,
                    title = cleanTitle,
                    subtitle = cleanSubtitle,
                    tagText = cleanTag,
                    warrantyText = cleanWarrantyText,
                    estimatedCost = safeCost,
                    turnaroundMinutes = safeTurnaround,
                    iconKey = cleanIcon,
                    isActive = isActive
                )
                val updatedServiceEntity = RepairService(
                    id = issueId,
                    title = cleanTitle,
                    description = cleanSubtitle,
                    cost = safeCost,
                    turnaroundMinutes = safeTurnaround,
                    warrantyMonths = safeWarranty,
                    category = cleanCategory,
                    tagText = cleanTag,
                    iconKey = cleanIcon,
                    isActive = isActive,
                    lastUpdated = now
                )
                if (firebaseSyncRepository != null) {
                    firebaseSyncRepository.addOrUpdateRepairService(updatedServiceEntity)
                } else {
                    database.repairServiceDao().insertRepairService(updatedServiceEntity)
                }
                database.deviceServiceDao().updateServiceMetadataForService(
                    serviceId = issueId,
                    title = cleanTitle,
                    subtitle = cleanSubtitle,
                    tagText = cleanTag,
                    warrantyText = cleanWarrantyText,
                    turnaroundMinutes = safeTurnaround,
                    iconKey = cleanIcon
                )
                database.deviceServiceDao().updateActiveForService(issueId, isActive)
                if (cleanIcon !in setOf("screen", "broken_screen", "battery", "camera", "back_panel")) {
                    database.deviceServiceDao().updateCostForService(issueId, safeCost)
                }
                firebaseSyncRepository?.syncDeviceServicesForService(issueId)
            }
        }
    }

    fun updateServiceCost(issueId: String, newCost: Int) {
        val hardwareSpecificIcons = setOf("screen", "broken_screen", "battery", "camera", "back_panel")
        _repairIssues.update { current ->
            current.map { if (it.id == issueId) it.copy(estimatedCost = newCost) else it }
        }
        _deviceServices.update { current ->
            current.map {
                if (it.serviceId == issueId && it.iconKey !in hardwareSpecificIcons) {
                    it.copy(cost = newCost)
                } else it
            }
        }
        if (database != null) {
            coroutineScope.launch {
                database.repairIssueDao().updateCost(issueId, newCost)
                val linkedRows = database.deviceServiceDao().getServicesByServiceIdSync(issueId)
                    .filter { it.iconKey !in hardwareSpecificIcons }
                linkedRows.forEach { dsRow ->
                    database.deviceServiceDao().updateCost(dsRow.id, newCost)
                }
                if (firebaseSyncRepository != null) {
                    firebaseSyncRepository.updateServiceCost(issueId, newCost)
                } else {
                    database.repairServiceDao().updateServiceCost(issueId, newCost)
                }
            }
        }
    }

    fun toggleServiceActive(issueId: String, isActive: Boolean) {
        _repairIssues.update { current ->
            current.map { if (it.id == issueId) it.copy(isActive = isActive) else it }
        }
        _deviceServices.update { current ->
            current.map { if (it.serviceId == issueId) it.copy(isActive = isActive) else it }
        }
        if (database != null) {
            coroutineScope.launch {
                database.repairIssueDao().updateActiveStatus(issueId, isActive)
                database.deviceServiceDao().updateActiveForService(issueId, isActive)
                if (firebaseSyncRepository != null) {
                    firebaseSyncRepository.toggleServiceActive(issueId, isActive)
                } else {
                    database.repairServiceDao().updateActiveStatus(issueId, isActive)
                }
            }
        }
    }

    fun deleteService(issueId: String) {
        _repairIssues.update { current ->
            current.filterNot { it.id == issueId }
        }
        _deviceServices.update { current ->
            current.filterNot { it.serviceId == issueId }
        }
        if (database != null) {
            coroutineScope.launch {
                database.repairIssueDao().deleteIssueById(issueId)
                if (firebaseSyncRepository != null) {
                    firebaseSyncRepository.deleteRepairService(issueId)
                } else {
                    database.deviceServiceDao().deleteByServiceId(issueId)
                    database.repairServiceDao().deleteRepairServiceById(issueId)
                }
            }
        }
    }

    // Dynamic Brand CRUD (Admin)
    fun addOrUpdateBrand(
        brandId: String? = null,
        name: String,
        shortCode: String,
        brandColorHex: Long,
        textColorHex: Long = 0xFFFFFFFF,
        sortOrder: Int = (_allBrandEntities.value.maxOfOrNull { it.sortOrder } ?: 0) + 1,
        isActive: Boolean = true
    ): BrandEntity {
        val cleanName = name.trim().ifBlank { "Brand" }
        val resolvedId = brandId?.trim()?.takeIf { it.isNotBlank() }
            ?: cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "brand_${System.currentTimeMillis()}" }
        val cleanCode = shortCode.trim().ifBlank { cleanName.take(3).uppercase() }.take(16)
        val entity = BrandEntity(
            id = resolvedId,
            name = cleanName,
            shortCode = cleanCode,
            brandColorHex = brandColorHex,
            textColorHex = textColorHex,
            sortOrder = sortOrder,
            isActive = isActive,
            lastUpdated = System.currentTimeMillis()
        )
        _allBrandEntities.update { current ->
            (current.filterNot { it.id == entity.id } + entity).sortedBy { it.sortOrder }
        }
        _brands.update { current ->
            val updatedList = current.filterNot { it.id == entity.id }
            if (entity.isActive) {
                updatedList + BrandItem(entity.id, entity.name, entity.shortCode, entity.brandColorHex, entity.textColorHex)
            } else {
                updatedList
            }
        }
        if (database != null) {
            coroutineScope.launch {
                if (firebaseSyncRepository != null) {
                    firebaseSyncRepository.addOrUpdateBrand(entity)
                } else {
                    database.brandDao().insertBrand(entity)
                }
            }
        }
        return entity
    }

    fun toggleBrandActive(brandId: String, isActive: Boolean) {
        val ts = System.currentTimeMillis()
        _allBrandEntities.update { current ->
            current.map { if (it.id == brandId) it.copy(isActive = isActive, lastUpdated = ts) else it }
        }
        _brands.value = _allBrandEntities.value.filter { it.isActive }.map {
            BrandItem(it.id, it.name, it.shortCode, it.brandColorHex, it.textColorHex)
        }
        if (database != null) {
            coroutineScope.launch {
                if (firebaseSyncRepository != null) {
                    firebaseSyncRepository.toggleBrandActive(brandId, isActive)
                } else {
                    database.brandDao().updateBrandActiveStatus(brandId, isActive, ts)
                }
            }
        }
    }

    fun deleteBrand(brandId: String) {
        _allBrandEntities.update { current -> current.filterNot { it.id == brandId } }
        _brands.update { current -> current.filterNot { it.id == brandId } }
        if (database != null) {
            coroutineScope.launch {
                if (firebaseSyncRepository != null) {
                    firebaseSyncRepository.deleteBrand(brandId)
                } else {
                    database.brandDao().deleteBrandById(brandId)
                }
            }
        }
    }

    // Per-Model Service Rate Override (Admin)
    fun upsertDeviceServiceRate(
        deviceModelId: String,
        serviceId: String,
        cost: Int,
        isActive: Boolean
    ) {
        val safeCost = cost.coerceAtLeast(49)
        val issue = _repairIssues.value.firstOrNull { it.id == serviceId }
        val existingAssoc = _deviceServices.value.firstOrNull {
            it.deviceModelId == deviceModelId && it.serviceId == serviceId
        }
        val dsId = existingAssoc?.id ?: "ds_${deviceModelId}_${serviceId}"
        val title = existingAssoc?.title ?: issue?.title ?: "Repair Service"
        val subtitle = existingAssoc?.subtitle ?: issue?.subtitle ?: ""
        val tagText = existingAssoc?.tagText ?: issue?.tagText ?: "Popular Fix"
        val warrantyText = existingAssoc?.warrantyText ?: issue?.warrantyText ?: "6 Months Warranty"
        val turnaround = existingAssoc?.turnaroundMinutes ?: issue?.turnaroundMinutes ?: 30
        val iconKey = existingAssoc?.iconKey ?: issue?.iconKey ?: "build"

        val updatedAssoc = AssociatedServiceItem(
            id = dsId,
            deviceModelId = deviceModelId,
            serviceId = serviceId,
            title = title,
            subtitle = subtitle,
            tagText = tagText,
            warrantyText = warrantyText,
            cost = safeCost,
            turnaroundMinutes = turnaround,
            iconKey = iconKey,
            isActive = isActive
        )
        _deviceServices.update { current ->
            listOf(updatedAssoc) + current.filterNot { it.id == dsId }
        }
        if (database != null) {
            val entity = DeviceServiceEntity(
                id = dsId,
                deviceModelId = deviceModelId,
                serviceId = serviceId,
                serviceTitle = title,
                serviceSubtitle = subtitle,
                tagText = tagText,
                warrantyText = warrantyText,
                cost = safeCost,
                turnaroundMinutes = turnaround,
                iconKey = iconKey,
                isActive = isActive
            )
            coroutineScope.launch {
                if (firebaseSyncRepository != null) {
                    firebaseSyncRepository.addOrUpdateDeviceService(entity)
                } else {
                    database.deviceServiceDao().insertDeviceService(entity)
                }
            }
        }
    }

    // Dynamic Technician Fleet CRUD (Admin)
    fun addOrUpdateTechnician(
        uid: String = "",
        name: String,
        phone: String,
        email: String = "",
        specialty: String,
        isActive: Boolean = true,
        existingId: String? = null
    ): TechnicianItem {
        val cleanName = name.trim().ifBlank { "Technician" }
        val cleanPhone = phone.trim().ifBlank { "+91 98000 00000" }
        val cleanSpecialty = specialty.trim().ifBlank { "Doorstep Repair Specialist" }
        val cleanEmailLower = email.trim().lowercase()
        val existing = _technicians.value.firstOrNull {
            (!existingId.isNullOrBlank() && it.id == existingId) ||
                (uid.isNotBlank() && it.uid == uid) ||
                (cleanEmailLower.isNotBlank() && it.email.equals(cleanEmailLower, ignoreCase = true))
        }
        val resolvedId = existing?.id
            ?: existingId?.takeIf { it.isNotBlank() }
            ?: "t_${System.currentTimeMillis()}"
        val resolvedUid = uid.trim().ifBlank {
            existing?.uid?.takeIf { it.isNotBlank() && !it.startsWith("t_") }.orEmpty()
        }
        val item = TechnicianItem(
            id = resolvedId,
            name = cleanName,
            phone = cleanPhone,
            rating = existing?.rating ?: 4.8f,
            specialty = cleanSpecialty,
            completedJobs = existing?.completedJobs ?: 0,
            uid = resolvedUid,
            email = cleanEmailLower,
            isActive = isActive
        )
        _technicians.update { current ->
            (current.filterNot {
                it.id == item.id ||
                    (item.uid.isNotBlank() && it.uid == item.uid) ||
                    (cleanEmailLower.isNotBlank() && it.email.equals(cleanEmailLower, ignoreCase = true))
            } + item).sortedBy { it.name.lowercase() }
        }
        if (isCloudSessionReady() && isAdminSession) {
            repoScope.launch {
                val inviteId = if (cleanEmailLower.contains("@")) {
                    firestoreRepo?.upsertTechnicianInvite(
                        techId = resolvedId,
                        name = cleanName,
                        phone = cleanPhone,
                        email = cleanEmailLower,
                        specialty = cleanSpecialty,
                        rating = item.rating.toDouble(),
                        completedJobs = item.completedJobs,
                        isActive = isActive
                    )?.getOrNull().orEmpty()
                } else {
                    ""
                }
                if (resolvedUid.isNotBlank() && !resolvedUid.startsWith("t_")) {
                    firestoreRepo?.upsertTechnicianProfile(
                        uid = resolvedUid,
                        techId = resolvedId,
                        name = cleanName,
                        phone = cleanPhone,
                        email = cleanEmailLower,
                        specialty = cleanSpecialty,
                        rating = item.rating.toDouble(),
                        completedJobs = item.completedJobs,
                        isActive = isActive,
                        inviteId = inviteId
                    )
                } else {
                    firestoreRepo?.syncClaimedTechnicianDocs(
                        techId = resolvedId,
                        email = cleanEmailLower,
                        name = cleanName,
                        phone = cleanPhone,
                        specialty = cleanSpecialty,
                        rating = item.rating.toDouble(),
                        completedJobs = item.completedJobs,
                        isActive = isActive
                    )
                }
            }
        }
        return item
    }

    fun toggleTechnicianActive(idOrUid: String, isActive: Boolean) {
        var updatedItem: TechnicianItem? = null
        _technicians.update { current ->
            current.map { tech ->
                if (tech.id == idOrUid || (tech.uid.isNotBlank() && tech.uid == idOrUid)) {
                    tech.copy(isActive = isActive).also { updatedItem = it }
                } else tech
            }
        }
        val target = updatedItem ?: return
        if (isCloudSessionReady() && isAdminSession) {
            repoScope.launch {
                if (target.email.contains("@")) {
                    firestoreRepo?.upsertTechnicianInvite(
                        techId = target.id,
                        name = target.name,
                        phone = target.phone,
                        email = target.email,
                        specialty = target.specialty,
                        rating = target.rating.toDouble(),
                        completedJobs = target.completedJobs,
                        isActive = isActive
                    )
                }
                val resolvedUid = target.uid.trim()
                if (resolvedUid.isNotBlank() && !resolvedUid.startsWith("t_")) {
                    firestoreRepo?.upsertTechnicianProfile(
                        uid = resolvedUid,
                        techId = target.id,
                        name = target.name,
                        phone = target.phone,
                        email = target.email,
                        specialty = target.specialty,
                        rating = target.rating.toDouble(),
                        completedJobs = target.completedJobs,
                        isActive = isActive
                    )
                } else {
                    firestoreRepo?.syncClaimedTechnicianDocs(
                        techId = target.id,
                        email = target.email,
                        name = target.name,
                        phone = target.phone,
                        specialty = target.specialty,
                        rating = target.rating.toDouble(),
                        completedJobs = target.completedJobs,
                        isActive = isActive
                    )
                }
            }
        }
    }

    fun deleteTechnician(idOrUid: String) {
        val target = _technicians.value.firstOrNull {
            it.id == idOrUid || (it.uid.isNotBlank() && it.uid == idOrUid)
        }
        _technicians.update { current ->
            current.filterNot { it.id == idOrUid || (it.uid.isNotBlank() && it.uid == idOrUid) }
        }
        if (isCloudSessionReady() && isAdminSession && target != null) {
            repoScope.launch {
                firestoreRepo?.deleteTechnicianInviteByEmailOrId(
                    email = target.email,
                    techId = target.id,
                    uid = target.uid
                )
            }
        }
    }

    suspend fun syncCatalogWithFirebase(): Result<SyncSummary> {
        return firebaseSyncRepository?.synchronizeWithRemoteFirebase()
            ?: Result.success(SyncSummary(0, 0, System.currentTimeMillis(), true))
    }

    // Discount Code CRUD (Admin)
    fun addDiscountCode(
        code: String,
        title: String,
        description: String,
        discountAmount: Int,
        discountType: String = "FLAT",
        minOrderValue: Int = 499
    ) {
        val cleanCode = code.trim().uppercase()
        val newOffer = OfferItem(
            id = "off_${cleanCode.lowercase()}",
            title = title.trim(),
            description = description.trim(),
            couponCode = cleanCode,
            discountText = if (discountType == "PERCENTAGE") "$discountAmount% OFF" else "₹$discountAmount OFF",
            discountAmount = discountAmount,
            minOrderValue = minOrderValue,
            isActive = true
        )
        _discountCodes.update { current ->
            listOf(newOffer) + current.filterNot { it.couponCode == cleanCode }
        }
        if (database != null) {
            coroutineScope.launch {
                database.discountCodeDao().insertCode(
                    DiscountCodeEntity(
                        code = cleanCode,
                        title = newOffer.title,
                        description = newOffer.description,
                        discountAmount = newOffer.discountAmount,
                        discountType = discountType,
                        minOrderValue = newOffer.minOrderValue,
                        isActive = newOffer.isActive
                    )
                )
            }
        }
        if (isCloudSessionReady()) {
            coroutineScope.launch {
                firestoreRepo?.upsertDiscountCode(
                    DiscountCodeEntity(
                        code = cleanCode,
                        title = newOffer.title,
                        description = newOffer.description,
                        discountAmount = newOffer.discountAmount,
                        discountType = discountType,
                        minOrderValue = newOffer.minOrderValue,
                        isActive = newOffer.isActive
                    )
                )
            }
        }
    }

    fun updateDiscountCode(code: String, newAmount: Int, description: String) {
        _discountCodes.update { current ->
            current.map {
                if (it.couponCode == code) it.copy(
                    discountAmount = newAmount,
                    description = description,
                    discountText = "₹$newAmount OFF"
                ) else it
            }
        }
        if (database != null) {
            coroutineScope.launch {
                database.discountCodeDao().updateCodeDetails(code, newAmount, description)
            }
        }
        if (isCloudSessionReady()) {
            val target = _discountCodes.value.firstOrNull { it.couponCode == code }
            if (target != null) {
                coroutineScope.launch {
                    firestoreRepo?.upsertDiscountCode(
                        DiscountCodeEntity(
                            code = target.couponCode,
                            title = target.title,
                            description = target.description,
                            discountAmount = target.discountAmount,
                            discountType = if (target.discountText.contains("%")) "PERCENTAGE" else "FLAT",
                            minOrderValue = target.minOrderValue,
                            isActive = target.isActive
                        )
                    )
                }
            }
        }
    }

    fun toggleDiscountCodeActive(code: String, isActive: Boolean) {
        _discountCodes.update { current ->
            current.map { if (it.couponCode == code) it.copy(isActive = isActive) else it }
        }
        if (database != null) {
            coroutineScope.launch {
                database.discountCodeDao().updateActiveStatus(code, isActive)
            }
        }
        if (isCloudSessionReady()) {
            val target = _discountCodes.value.firstOrNull { it.couponCode == code }
            if (target != null) {
                coroutineScope.launch {
                    firestoreRepo?.upsertDiscountCode(
                        DiscountCodeEntity(
                            code = target.couponCode,
                            title = target.title,
                            description = target.description,
                            discountAmount = target.discountAmount,
                            discountType = if (target.discountText.contains("%")) "PERCENTAGE" else "FLAT",
                            minOrderValue = target.minOrderValue,
                            isActive = target.isActive
                        )
                    )
                }
            }
        }
    }

    fun deleteDiscountCode(code: String) {
        _discountCodes.update { current ->
            current.filterNot { it.couponCode == code }
        }
        if (database != null) {
            coroutineScope.launch {
                database.discountCodeDao().deleteCode(code)
            }
        }
        if (isCloudSessionReady()) {
            coroutineScope.launch {
                firestoreRepo?.deleteDiscountCode(code)
            }
        }
    }

    // Device-Associated Services Query & CRUD
    fun getAssociatedServicesForDevice(deviceModelId: String): List<AssociatedServiceItem> {
        val list = _deviceServices.value.filter { it.deviceModelId == deviceModelId && it.isActive }
        if (list.isNotEmpty()) return list

        val model = allModels.find { it.id == deviceModelId }
        val basePrice = model?.startingPrice ?: 1499
        return repairIssues.filter { it.isActive }.map { issue ->
            val customCost = when (issue.iconKey) {
                "screen" -> basePrice
                "battery" -> (basePrice * 0.6f).toInt().coerceAtLeast(999)
                "camera" -> (basePrice * 0.7f).toInt().coerceAtLeast(1199)
                "charging" -> 899
                "speaker" -> 749
                "back_panel" -> (basePrice * 0.45f).toInt().coerceAtLeast(799)
                else -> issue.estimatedCost
            }
            AssociatedServiceItem(
                id = "ds_${deviceModelId}_${issue.id}",
                deviceModelId = deviceModelId,
                serviceId = issue.id,
                title = issue.title,
                subtitle = issue.subtitle,
                tagText = issue.tagText,
                warrantyText = issue.warrantyText,
                cost = customCost,
                turnaroundMinutes = issue.turnaroundMinutes,
                iconKey = issue.iconKey,
                isActive = true
            )
        }
    }

    fun updateDeviceServiceCost(id: String, newCost: Int) {
        _deviceServices.update { current ->
            current.map { if (it.id == id) it.copy(cost = newCost) else it }
        }
        if (database != null) {
            coroutineScope.launch {
                database.deviceServiceDao().updateCost(id, newCost)
            }
        }
    }

    fun toggleDeviceServiceActive(id: String, isActive: Boolean) {
        _deviceServices.update { current ->
            current.map { if (it.id == id) it.copy(isActive = isActive) else it }
        }
        if (database != null) {
            coroutineScope.launch {
                database.deviceServiceDao().updateActiveStatus(id, isActive)
            }
        }
    }

    fun deleteDeviceService(id: String) {
        _deviceServices.update { current ->
            current.filterNot { it.id == id }
        }
        if (database != null) {
            coroutineScope.launch {
                database.deviceServiceDao().deleteDeviceServiceById(id)
            }
        }
    }

    // Customer Reviews & Wikipedia/AI Knowledge Management
    fun getReviewsForModel(modelId: String): List<CustomerReviewItem> {
        val targetModelName = _allModels.value.firstOrNull { it.id == modelId }?.name?.trim()
        return _customerReviews.value.filter { review ->
            review.deviceModelId == modelId ||
                (targetModelName != null && review.deviceModelName.trim().equals(targetModelName, ignoreCase = true))
        }
    }

    fun getReviewsForModelAndService(modelId: String, serviceId: String): List<CustomerReviewItem> {
        val modelMatches = getReviewsForModel(modelId)
        val cleanServiceId = serviceId.trim().lowercase()
        val keyword = cleanServiceId.removePrefix("issue_")
        return modelMatches.filter { review ->
            review.serviceId.equals(serviceId, ignoreCase = true) ||
                (keyword.isNotBlank() && (
                    review.serviceId.contains(keyword, ignoreCase = true) ||
                        review.serviceTitle.contains(keyword, ignoreCase = true) ||
                        (keyword == "charging" && review.serviceTitle.contains("port", ignoreCase = true))
                ))
        }
    }

    fun resolveModelAndBrandForReview(modelName: String, fallbackModel: DeviceModelItem? = _selectedModel.value): Pair<String, String> {
        val cleanName = modelName.trim()
        val exactMatch = _allModels.value.firstOrNull { it.name.trim().equals(cleanName, ignoreCase = true) }
        if (exactMatch != null) {
            return exactMatch.id to exactMatch.brandId
        }
        if (fallbackModel != null && (cleanName.isBlank() || fallbackModel.name.trim().equals(cleanName, ignoreCase = true))) {
            return fallbackModel.id to fallbackModel.brandId
        }
        val lower = cleanName.lowercase()
        val inferredBrand = when {
            lower.contains("pixel") || lower.contains("google") -> "google"
            lower.contains("iphone") || lower.contains("ipad") || lower.contains("apple") -> "apple"
            lower.contains("samsung") || lower.contains("galaxy") -> "samsung"
            lower.contains("oneplus") -> "oneplus"
            lower.contains("xiaomi") || lower.contains("redmi") || lower.contains("poco") -> "xiaomi"
            lower.contains("vivo") || lower.contains("iqoo") -> "vivo"
            lower.contains("oppo") || lower.contains("realme") -> "realme"
            lower.contains("fold") || lower.contains("flip") -> "samsung"
            lower.contains("watch") -> "apple"
            else -> fallbackModel?.brandId ?: "other"
        }
        val slug = lower.replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "custom_device" }
        return "custom_$slug" to inferredBrand
    }

    fun inferServiceIdFromTitle(serviceTitle: String): String {
        val lower = serviceTitle.trim().lowercase()
        return when {
            lower.contains("battery") || lower.contains("drain") || lower.contains("health") -> "issue_battery"
            lower.contains("charging") || lower.contains("port") || lower.contains("usb") || lower.contains("lightning") -> "issue_charging"
            lower.contains("camera") || lower.contains("lens") -> "issue_camera"
            lower.contains("back") || lower.contains("housing") -> "issue_back_panel"
            lower.contains("speaker") || lower.contains("mic") || lower.contains("earpiece") || lower.contains("audio") -> "issue_speaker"
            lower.contains("water") || lower.contains("liquid") -> "issue_water"
            lower.contains("software") || lower.contains("boot") -> "issue_software"
            lower.contains("screen") || lower.contains("display") || lower.contains("oled") || lower.contains("amoled") || lower.contains("touch") || lower.contains("glass") -> "issue_screen"
            else -> "issue_other"
        }
    }

    fun submitCustomerReview(
        customerName: String,
        location: String,
        deviceModelId: String,
        deviceModelName: String,
        brandId: String,
        serviceId: String,
        serviceTitle: String,
        rating: Int,
        reviewText: String,
        turnaroundMinutes: Int = 30
    ) {
        val newReview = CustomerReviewItem(
            id = "rev_${System.currentTimeMillis()}",
            customerName = customerName.ifBlank { "Verified Customer" },
            location = location.ifBlank { "Delhi NCR Doorstep Hub" },
            deviceModelId = deviceModelId,
            deviceModelName = deviceModelName,
            brandId = brandId,
            serviceId = serviceId,
            serviceTitle = serviceTitle,
            rating = rating.coerceIn(1, 5),
            reviewText = reviewText,
            dateText = "Just now",
            isVerifiedDoorstep = true,
            turnaroundMinutes = turnaroundMinutes,
            helpfulCount = 1,
            timestamp = System.currentTimeMillis()
        )

        _customerReviews.update { listOf(newReview) + it }

        if (database != null) {
            coroutineScope.launch {
                database.reviewDao().insertReview(
                    ReviewEntity(
                        id = newReview.id,
                        customerName = newReview.customerName,
                        location = newReview.location,
                        deviceModelId = newReview.deviceModelId,
                        deviceModelName = newReview.deviceModelName,
                        brandId = newReview.brandId,
                        serviceId = newReview.serviceId,
                        serviceTitle = newReview.serviceTitle,
                        rating = newReview.rating,
                        reviewText = newReview.reviewText,
                        dateText = newReview.dateText,
                        isVerifiedDoorstep = newReview.isVerifiedDoorstep,
                        turnaroundMinutes = newReview.turnaroundMinutes,
                        helpfulCount = newReview.helpfulCount,
                        timestamp = newReview.timestamp
                    )
                )
            }
        }
        if (isCloudSessionReady()) {
            coroutineScope.launch {
                firestoreRepo?.createReview(newReview)
            }
        }
    }

    fun upvoteReviewHelpful(reviewId: String) {
        _customerReviews.update { current ->
            current.map {
                if (it.id == reviewId) it.copy(helpfulCount = it.helpfulCount + 1) else it
            }
        }
        if (database != null) {
            coroutineScope.launch {
                database.reviewDao().incrementHelpful(reviewId)
            }
        }
        if (isCloudSessionReady()) {
            coroutineScope.launch {
                firestoreRepo?.upvoteReviewHelpful(reviewId)
            }
        }
    }

    fun deleteCustomerReview(reviewId: String) {
        _customerReviews.update { current ->
            current.filterNot { it.id == reviewId }
        }
        if (database != null) {
            coroutineScope.launch {
                database.reviewDao().deleteReview(reviewId)
            }
        }
        if (isCloudSessionReady()) {
            coroutineScope.launch {
                firestoreRepo?.deleteReview(reviewId)
            }
        }
    }

    fun getWikiInfoForModel(model: DeviceModelItem): DeviceRepairWikiInfo {
        val brand = brands.firstOrNull { it.id == model.brandId }?.name ?: "Smartphone"
        return when (model.brandId.lowercase()) {
            "apple" -> DeviceRepairWikiInfo(
                modelId = model.id,
                modelName = model.name,
                brandName = brand,
                repairabilityScore = "8.8 / 10 - Highly Serviceable Doorstep Architecture",
                displayTech = "Super Retina XDR OLED with 120Hz ProMotion & Ceramic Shield Glass",
                batteryTech = "High-Cycle Li-Ion with Texas Instruments BMS IC (Zero Error Warning)",
                oemStandardCertification = "Grade A+ TrueTone & Ambient Light Sensor Hardware Recalibrated",
                turnaroundAvg = "25 - 35 Minutes at Customer Doorstep",
                warrantyTerms = "6 Months Doorstep Warranty with 100% Zero-Deductible Coverage",
                summaryArticle = "The ${model.name} features an advanced precision titanium/aluminum chassis with modular display and battery assemblies. RepairDekho doorstep engineers utilize specialized anti-static heating pads and calibrated torque micro-drivers to replace cracked OLED panels and degraded battery cells at the customer's doorstep without compromising FaceID, TrueTone, or IP68 water-resistance sealing.",
                aggregateRating = 4.9f,
                totalReviewsCount = 3840,
                seoAiKnowledgeSnippets = listOf(
                    WikiFaqSnippet(
                        question = "Can ${model.name} screen be replaced at home without losing TrueTone?",
                        answer = "Yes! RepairDekho certified technicians carry hardware EEPROM programmers that read original display calibration data and write it onto the new OEM-grade OLED display, ensuring 100% TrueTone functionality and automatic brightness adaptation."
                    ),
                    WikiFaqSnippet(
                        question = "Does battery replacement show 'Unknown Part' warning in iOS Settings?",
                        answer = "No. Our certified doorstep battery replacement procedures include Texas Instruments BMS chip pairing and battery health calibration, restoring your battery health percentage to 100%."
                    ),
                    WikiFaqSnippet(
                        question = "Is customer personal data safe during doorstep repair?",
                        answer = "100% safe. Since the entire repair is performed live in front of you within 30 minutes, you never need to share passcodes or perform a factory reset."
                    )
                )
            )
            "samsung" -> DeviceRepairWikiInfo(
                modelId = model.id,
                modelName = model.name,
                brandName = brand,
                repairabilityScore = "8.6 / 10 - Modular Display & Sub-board Assembly",
                displayTech = "Dynamic AMOLED 2X with 1-120Hz LTPO & Anti-Reflective Armor",
                batteryTech = "High-Density Li-Ion with 45W Super Fast Charge 2.0 Certified",
                oemStandardCertification = "Ultrasonic Under-Display Biometrics Optical Recalibration",
                turnaroundAvg = "30 Minutes at Customer Doorstep",
                warrantyTerms = "6 Months Doorstep Warranty with Free Re-inspection",
                summaryArticle = "The ${model.name} utilizes a precision-engineered display assembly integrated with an ultrasonic biometric digitizer. Doorstep technicians utilize Samsung-compatible optical calibration software to ensure instant under-display biometric recognition and optimal anti-reflective coating performance.",
                aggregateRating = 4.8f,
                totalReviewsCount = 2950,
                seoAiKnowledgeSnippets = listOf(
                    WikiFaqSnippet(
                        question = "Will ultrasonic fingerprint scanner work after AMOLED screen replacement?",
                        answer = "Yes! Our technicians run biometric optical recalibration on the freshly installed Dynamic AMOLED panel, guaranteeing instant fingerprint recognition."
                    ),
                    WikiFaqSnippet(
                        question = "Does S-Pen work with zero latency on the new screen?",
                        answer = "Yes. The digitizer matrix is Grade A+ OEM certified, preserving full 4096 pressure levels and ultra-low S-Pen latency."
                    )
                )
            )
            else -> DeviceRepairWikiInfo(
                modelId = model.id,
                modelName = model.name,
                brandName = brand,
                repairabilityScore = "8.9 / 10 - High Modular Serviceability",
                displayTech = "Fluid AMOLED / OLED 120Hz High Refresh Rate Panel",
                batteryTech = "High-Health Certified Lithium Polymer Cell with Fast Charging Support",
                oemStandardCertification = "In-Display Biometric & Proximity Sensor Factory Calibrated",
                turnaroundAvg = "25 - 35 Minutes at Customer Doorstep",
                warrantyTerms = "6 Months Doorstep Warranty with On-Spot Claim",
                summaryArticle = "The ${model.name} is engineered for accessible modular hardware servicing. Doorstep repairs for display, battery, and USB-C sub-boards are completed on an anti-static ESD mat in 30 minutes with original factory seals reinstated.",
                aggregateRating = 4.9f,
                totalReviewsCount = 1820,
                seoAiKnowledgeSnippets = listOf(
                    WikiFaqSnippet(
                        question = "Will fast charging (SUPERVOOC / HyperCharge) work after battery replacement?",
                        answer = "Yes. All replacement cells feature authentic temperature-monitoring thermistors and dual-cell power controllers supporting maximum rated fast-charging speeds."
                    ),
                    WikiFaqSnippet(
                        question = "Do I get a warranty on the replaced parts?",
                        answer = "Yes! Every repair comes with a 6-month doorstep warranty backed by a digital QR code invoice for hassle-free on-site service."
                    )
                )
            )
        }
    }

    companion object {
        private const val SESSION_META_PREFS = "repairdekho_session_meta"
        private const val KEY_LAST_SESSION_UID = "last_session_uid"
        private val secureRandom = java.security.SecureRandom()

        suspend fun clearUserSessionCache(database: RepairDatabase, context: Context? = null) {
            if (database.isOpen) {
                runCatching { database.bookingDao().clearAllBookings() }
                runCatching { database.mobileRepairOrderDao().clearAllOrders() }
                runCatching { database.mobileRepairOrderDao().clearAllStatusHistory() }
                runCatching { database.warrantyClaimDao().clearAllClaims() }
                runCatching { database.userPreferenceDao().clearPreferences() }
                runCatching { database.syncHistoryDao().clearSyncHistory() }
            }
            if (context != null) {
                ProofPhotoStorageHelper.clearAllCachedProofPhotos(context)
                context.applicationContext
                    .getSharedPreferences(SESSION_META_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .remove(KEY_LAST_SESSION_UID)
                    .apply()
            }
        }
    }
}
