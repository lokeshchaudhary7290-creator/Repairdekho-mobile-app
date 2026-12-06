package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Category
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccessoryItem
import com.example.data.model.AssociatedServiceItem
import com.example.data.model.BrandItem
import com.example.data.model.CustomerReviewItem
import com.example.data.model.DeviceModelItem
import com.example.data.model.DeviceRepairWikiInfo
import com.example.data.model.DeviceType
import com.example.data.model.OfferItem
import com.example.data.model.RepairIssueItem
import com.example.data.model.ServiceEligibility
import com.example.ui.components.AccessoriesStoreSection
import com.example.ui.components.BookingStepperCard
import com.example.ui.components.BrandFooterSection
import com.example.ui.components.BrandModelSelectorCard
import com.example.ui.components.CustomerReviewsSection
import com.example.ui.components.DeviceServicesCatalogLayout
import com.example.ui.components.HeroBanner
import com.example.ui.components.HomeHeader
import com.example.ui.components.ModelSpecificReviewsSection
import com.example.ui.components.ProblemChecklistSection
import com.example.ui.components.PromoCardsSection
import com.example.ui.components.RepairableDevicesSection
import com.example.ui.components.ServiceEligibilityBanner
import com.example.ui.components.WhyChooseRepairDekhoSection
import com.example.ui.dialogs.DeviceBrandModelBottomSheet
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    selectedCity: String,
    onCityClick: () -> Unit,
    onSupportClick: () -> Unit,
    onOffersClick: () -> Unit,
    onAccessoriesClick: () -> Unit,
    selectedDeviceType: DeviceType,
    onSelectDeviceType: (DeviceType) -> Unit,
    brands: List<BrandItem>,
    selectedBrandId: String,
    onSelectBrand: (String) -> Unit,
    models: List<DeviceModelItem>,
    allModels: List<DeviceModelItem> = emptyList(),
    selectedModel: DeviceModelItem?,
    onSelectModel: (DeviceModelItem) -> Unit,
    onClearDevice: () -> Unit = {},
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onHowToFindSnClick: () -> Unit,
    onInitiateRepairClick: () -> Unit,
    issues: List<RepairIssueItem>,
    selectedIssueIds: Set<String>,
    onToggleIssue: (String) -> Unit,
    onStartRepairClick: () -> Unit,
    onBookInspectionClick: () -> Unit,
    accessories: List<AccessoryItem>,
    onAccessoryItemClick: (AccessoryItem) -> Unit,
    associatedServices: List<AssociatedServiceItem> = emptyList(),
    activeCoupons: List<OfferItem> = emptyList(),
    onBookServiceForDevice: (DeviceModelItem, AssociatedServiceItem) -> Unit = { _, _ -> },
    isLocationGranted: Boolean = true,
    onEnableLocationClick: () -> Unit = {},
    serviceEligibility: ServiceEligibility = ServiceEligibility.Eligible(pincode = "110001", areaName = "Central Hub", city = "New Delhi"),
    onUnsupportedClick: (String, List<String>) -> Unit = { _, _ -> },
    onMenuClick: () -> Unit = onSupportClick,
    reviews: List<CustomerReviewItem> = emptyList(),
    wikiInfo: DeviceRepairWikiInfo? = null,
    onUpvoteReview: (String) -> Unit = {},
    onSubmitReview: (name: String, location: String, modelName: String, serviceTitle: String, rating: Int, text: String) -> Unit = { _, _, _, _, _, _ -> },
    onSubmitModelServiceReview: (name: String, location: String, modelId: String, modelName: String, brandId: String, serviceId: String, serviceTitle: String, rating: Int, text: String) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onBrowseServicesClick: () -> Unit = {},
    onOpenBookRepairForm: () -> Unit = {},
    onOpenOrderTracker: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val selectedBrand = brands.firstOrNull { it.id == selectedBrandId } ?: brands.firstOrNull()

    var showDevicePickerSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC))
        ) {
            // Sticky Top Header
            HomeHeader(
                selectedCity = selectedCity,
                onCityClick = onCityClick,
                onSupportClick = onSupportClick,
                onOffersClick = onOffersClick,
                onMenuClick = onMenuClick
            )

            // Scrollable Page Content
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. Hero Promo Carousel (4 photorealistic banner carousel)
                item {
                    HeroBanner(
                        onBannerClick = onInitiateRepairClick
                    )
                }

                // 1b. Service Eligibility Banner (shows verified hub or unsupported notice cleanly without blocking browse)
                if (serviceEligibility !is ServiceEligibility.PermissionRequired) {
                    item {
                        ServiceEligibilityBanner(
                            eligibility = serviceEligibility,
                            onEnableLocationClick = onEnableLocationClick,
                            onUnsupportedClick = onUnsupportedClick
                        )
                    }
                }

                // 2. Repairable Devices Section (Click opens DeviceBrandModelBottomSheet)
                item {
                    RepairableDevicesSection(
                        selectedDeviceType = selectedDeviceType,
                        onSelectDevice = { device ->
                            onSelectDeviceType(device)
                            showDevicePickerSheet = true
                        }
                    )
                }

                // 3. Search Brand & Model Card (with large brand logos, real phone visual, and Clear/Remove device)
                item {
                    BrandModelSelectorCard(
                        brands = brands,
                        selectedBrandId = selectedBrandId,
                        onSelectBrand = onSelectBrand,
                        models = models,
                        selectedModel = selectedModel,
                        onSelectModel = onSelectModel,
                        onClearDevice = onClearDevice,
                        searchQuery = searchQuery,
                        onSearchChange = onSearchChange,
                        onHowToFindSnClick = onHowToFindSnClick,
                        onInitiateRepairClick = onInitiateRepairClick
                    )
                }

                // 3b. Model-Specific Customer Reviews & Wikipedia/AI Knowledge Schema
                if (selectedModel != null && wikiInfo != null) {
                    item {
                        ModelSpecificReviewsSection(
                            model = selectedModel,
                            wikiInfo = wikiInfo,
                            reviews = reviews,
                            onUpvoteReview = onUpvoteReview,
                            onSubmitReview = onSubmitReview
                        )
                    }
                }

                // 3c. Mobile Models & Associated Services Catalog with real Room pricing + per-service reviews
                item {
                    val catalogModels = if (allModels.isNotEmpty()) allModels else models
                    val catalogDisplayModel = selectedModel
                        ?: catalogModels.firstOrNull { it.id == "m_ip15p" }
                        ?: catalogModels.firstOrNull()

                    DeviceServicesCatalogLayout(
                        brands = brands,
                        models = catalogModels,
                        selectedModel = catalogDisplayModel,
                        onSelectModel = onSelectModel,
                        associatedServices = associatedServices,
                        activeCoupons = activeCoupons,
                        onBookServiceForDevice = onBookServiceForDevice,
                        reviews = reviews,
                        onUpvoteReview = onUpvoteReview,
                        onSubmitReview = onSubmitModelServiceReview,
                        isLocationGranted = isLocationGranted,
                        onEnableLocationClick = onEnableLocationClick
                    )
                }

                item {
                    OutlinedButton(
                        onClick = onBrowseServicesClick,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("home_browse_all_services_btn")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Category,
                                    contentDescription = null,
                                    tint = Color(0xFF0F172A),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Services Catalog by Brand & Model",
                                    color = Color(0xFF0F172A),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open full services catalog",
                                tint = Color(0xFFFF6D00),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenBookRepairForm,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFFDBA74)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("home_book_mobile_repair_btn")
                        ) {
                            Text(
                                text = "Book Mobile Repair",
                                color = Color(0xFFEA580C),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenOrderTracker,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("home_order_status_tracker_btn")
                        ) {
                            Text(
                                text = "Live Order Tracker",
                                color = Color(0xFF0F172A),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // 4. Section: What's Wrong With Your Phone? (Issue Grid & Billing Guarantee)
                item {
                    ProblemChecklistSection(
                        issues = issues,
                        selectedIssueIds = selectedIssueIds,
                        onToggleIssue = onToggleIssue,
                        selectedModel = selectedModel,
                        associatedServices = associatedServices,
                        isLocationGranted = isLocationGranted,
                        onEnableLocationClick = onEnableLocationClick
                    )
                }

                // 5. Booking Stepper Card (4 Simple Steps + Start Repair / ₹149 inspection)
                item {
                    BookingStepperCard(
                        brandName = selectedBrand?.name ?: "All Brands",
                        selectedModel = selectedModel,
                        selectedIssuesCount = selectedIssueIds.size,
                        onChangeModelClick = {
                            coroutineScope.launch {
                                listState.animateScrollToItem(2) // Scroll to brand/model card
                            }
                        },
                        onStartRepairClick = onStartRepairClick,
                        onBookInspectionClick = onBookInspectionClick,
                        isLocationGranted = isLocationGranted,
                        onEnableLocationClick = onEnableLocationClick
                    )
                }

                // 6. Why Choose RepairDekho? & 4.8 Rating
                item {
                    WhyChooseRepairDekhoSection()
                }

                // 6b. Verified Customer Reviews & Testimonials Hub (4.9★ from 18,450+ doorstep repairs)
                item {
                    CustomerReviewsSection(
                        reviews = reviews,
                        onUpvoteReview = onUpvoteReview,
                        onSubmitReview = onSubmitReview,
                        defaultModelName = selectedModel?.name ?: "iPhone 15 Pro"
                    )
                }

                // 7. Promo Cards (Offers & Accessories)
                item {
                    PromoCardsSection(
                        onOffersClick = onOffersClick,
                        onAccessoriesClick = onAccessoriesClick
                    )
                }

                // 8. Accessories Store Section
                item {
                    AccessoriesStoreSection(
                        accessories = accessories,
                        onViewAllClick = onAccessoriesClick,
                        onItemClick = onAccessoryItemClick,
                        isLocationGranted = isLocationGranted,
                        onEnableLocationClick = onEnableLocationClick
                    )
                }

                // 9. About RepairDekho & Trust Metrics Footer
                item {
                    BrandFooterSection()
                }

                // Bottom padding for navigation bar
                item {
                    Spacer(modifier = Modifier.height(90.dp))
                }
            }
        }

        // Repairable Devices Bottom Sheet for Brand & Model Selection
        if (showDevicePickerSheet) {
            DeviceBrandModelBottomSheet(
                deviceType = selectedDeviceType,
                onSelectDeviceType = onSelectDeviceType,
                brands = brands,
                selectedBrandId = selectedBrandId,
                onSelectBrand = onSelectBrand,
                allModels = if (allModels.isNotEmpty()) allModels else models,
                selectedModel = selectedModel,
                onSelectModel = onSelectModel,
                onProceedToBooking = onInitiateRepairClick,
                onDismiss = { showDevicePickerSheet = false }
            )
        }
    }
}
