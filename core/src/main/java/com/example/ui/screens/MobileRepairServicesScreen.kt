package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.BrandEntity
import com.example.data.local.entity.BrandWithModelsAndServices
import com.example.data.local.entity.DeviceModel
import com.example.data.local.entity.DeviceModelWithServices
import com.example.data.local.entity.DeviceServiceEntity
import com.example.data.model.AssociatedServiceItem
import com.example.data.model.BrandItem
import com.example.data.model.DeviceModelItem
import com.example.data.model.DeviceType
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.RepairDekhoOrangeLight
import com.example.ui.theme.ScreenBackground
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.repairDekhoTextFieldColors
import com.example.util.FuzzySearchMatcher

private data class CategorizedModelSection(
    val brand: BrandEntity,
    val modelItem: DeviceModelItem,
    val modelEntity: DeviceModel,
    val services: List<DeviceServiceEntity>
)

private data class ServiceCategoryChip(
    val key: String,
    val label: String
)

private val serviceCategoryFilters = listOf(
    ServiceCategoryChip("all", "All Services"),
    ServiceCategoryChip("screen", "Screen"),
    ServiceCategoryChip("battery", "Battery"),
    ServiceCategoryChip("charging", "Charging Port"),
    ServiceCategoryChip("camera", "Camera"),
    ServiceCategoryChip("back_panel", "Back Glass"),
    ServiceCategoryChip("speaker", "Speaker & Mic")
)

/**
 * Dedicated Jetpack Compose screen listing available mobile repair services
 * categorized by Brand and Model directly from the Room relational catalog.
 */
@Composable
fun MobileRepairServicesScreen(
    categorizedCatalog: List<BrandWithModelsAndServices>,
    fallbackBrands: List<BrandItem> = emptyList(),
    fallbackModels: List<DeviceModelItem> = emptyList(),
    fallbackDeviceServices: List<AssociatedServiceItem> = emptyList(),
    initialBrandId: String? = null,
    initialModelId: String? = null,
    searchQuery: String? = null,
    onSearchQueryChange: ((String) -> Unit)? = null,
    onBookService: (DeviceModelItem, String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBackClick()
    }

    var selectedBrandId by rememberSaveable { mutableStateOf(initialBrandId) }
    var selectedModelId by rememberSaveable { mutableStateOf(initialModelId) }
    var selectedServiceCategory by rememberSaveable { mutableStateOf("all") }
    var localSearchQuery by rememberSaveable { mutableStateOf("") }
    val activeSearchQuery = searchQuery ?: localSearchQuery
    val updateSearchQuery: (String) -> Unit = { newValue ->
        if (onSearchQueryChange != null) {
            onSearchQueryChange(newValue)
        } else {
            localSearchQuery = newValue
        }
    }

    val resolvedCatalog = remember(
        categorizedCatalog,
        fallbackBrands,
        fallbackModels,
        fallbackDeviceServices,
        activeSearchQuery
    ) {
        if (activeSearchQuery.isNotBlank() ||
            (categorizedCatalog.isNotEmpty() && categorizedCatalog.any { it.modelsWithServices.isNotEmpty() })
        ) {
            categorizedCatalog
        } else {
            val servicesByModel = fallbackDeviceServices.groupBy { it.deviceModelId }
            fallbackBrands.mapIndexed { idx, brand ->
                val brandModels = fallbackModels
                    .filter { it.brandId.equals(brand.id, ignoreCase = true) && it.isActive }
                    .map { m ->
                        val modelEntity = DeviceModel(
                            id = m.id,
                            brandId = m.brandId,
                            name = m.name,
                            modelNumber = m.modelNumber,
                            deviceType = m.deviceType.name,
                            startingPrice = m.startingPrice,
                            isActive = m.isActive
                        )
                        val mappedServices = servicesByModel[m.id].orEmpty()
                            .filter { it.isActive }
                            .map { ds ->
                                DeviceServiceEntity(
                                    id = ds.id,
                                    deviceModelId = ds.deviceModelId,
                                    serviceId = ds.serviceId,
                                    serviceTitle = ds.title,
                                    serviceSubtitle = ds.subtitle,
                                    tagText = ds.tagText,
                                    warrantyText = ds.warrantyText,
                                    cost = ds.cost,
                                    turnaroundMinutes = ds.turnaroundMinutes,
                                    iconKey = ds.iconKey,
                                    isActive = ds.isActive
                                )
                            }
                        DeviceModelWithServices(model = modelEntity, services = mappedServices)
                    }
                BrandWithModelsAndServices(
                    brand = BrandEntity(
                        id = brand.id,
                        name = brand.name,
                        shortCode = brand.shortCode,
                        brandColorHex = brand.brandColorHex,
                        textColorHex = brand.textColorHex,
                        sortOrder = idx
                    ),
                    modelsWithServices = brandModels
                )
            }
        }
    }

    val activeBrands = remember(resolvedCatalog) {
        resolvedCatalog
            .filter { it.brand.isActive && it.modelsWithServices.any { mw -> mw.model.isActive } }
            .map { it.brand }
    }

    val availableModelsForBrand = remember(resolvedCatalog, selectedBrandId) {
        resolvedCatalog
            .filter { selectedBrandId == null || it.brand.id.equals(selectedBrandId, ignoreCase = true) }
            .flatMap { it.modelsWithServices }
            .map { it.model }
            .filter { it.isActive }
            .sortedBy { it.name }
    }

    val cleanQuery = activeSearchQuery.trim()
    val filteredModelSections = remember(
        resolvedCatalog,
        selectedBrandId,
        selectedModelId,
        selectedServiceCategory,
        cleanQuery
    ) {
        val sections = mutableListOf<CategorizedModelSection>()
        resolvedCatalog.forEach { brandBundle ->
            val brand = brandBundle.brand
            if (!brand.isActive) return@forEach
            if (selectedBrandId != null && !brand.id.equals(selectedBrandId, ignoreCase = true)) {
                return@forEach
            }

            brandBundle.modelsWithServices
                .filter { it.model.isActive }
                .sortedBy { it.model.name }
                .forEach { modelBundle ->
                    val model = modelBundle.model
                    if (selectedModelId != null && model.id != selectedModelId) {
                        return@forEach
                    }

                    val modelMatchesFuzzy = cleanQuery.isBlank() || FuzzySearchMatcher.matchesFuzzy(
                        cleanQuery,
                        "${brand.name} ${model.name}",
                        brand.name,
                        brand.shortCode,
                        model.name,
                        model.modelNumber
                    )

                    val filteredServices = modelBundle.services
                        .filter { it.isActive }
                        .filter { svc ->
                            val matchesCat = selectedServiceCategory == "all" ||
                                svc.iconKey.equals(selectedServiceCategory, ignoreCase = true) ||
                                (selectedServiceCategory == "screen" && svc.iconKey == "broken_screen")
                            val matchesSearch = cleanQuery.isBlank() ||
                                modelMatchesFuzzy ||
                                FuzzySearchMatcher.matchesFuzzy(
                                    cleanQuery,
                                    svc.serviceTitle,
                                    svc.serviceSubtitle,
                                    svc.tagText,
                                    "${brand.name} ${model.name} ${svc.serviceTitle}"
                                )
                            matchesCat && matchesSearch
                        }
                        .sortedByDescending { it.cost }

                    if (filteredServices.isNotEmpty()) {
                        val domainModel = DeviceModelItem(
                            id = model.id,
                            brandId = model.brandId,
                            name = model.name,
                            modelNumber = model.modelNumber,
                            deviceType = try {
                                DeviceType.valueOf(model.deviceType)
                            } catch (_: Exception) {
                                DeviceType.PHONE
                            },
                            startingPrice = model.startingPrice,
                            isActive = model.isActive
                        )
                        sections += CategorizedModelSection(
                            brand = brand,
                            modelItem = domainModel,
                            modelEntity = model,
                            services = filteredServices
                        )
                    }
                }
        }
        sections
    }

    val visibleBrandCount = remember(filteredModelSections) {
        filteredModelSections.map { it.brand.id }.distinct().size
    }
    val visibleServiceCount = remember(filteredModelSections) {
        filteredModelSections.sumOf { it.services.size }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("mobile_repair_services_screen"),
        containerColor = ScreenBackground,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(BrandDarkNavy, Color(0xFF1E293B))
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag("services_catalog_header")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("services_catalog_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to home",
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = "Mobile Repair Services",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Categorized by Brand & Model • Room Catalog",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RepairDekhoOrange.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, RepairDekhoOrange.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "$visibleServiceCount Fixes",
                            color = Color(0xFFFDBA74),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .testTag("services_catalog_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "filter_panel") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = activeSearchQuery,
                                onValueChange = updateSearchQuery,
                                placeholder = {
                                    Text(
                                        text = "Fuzzy search brand or model (e.g. iphne 15, samung)...",
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search services",
                                        tint = RepairDekhoOrange,
                                        modifier = Modifier.size(19.dp)
                                    )
                                },
                                trailingIcon = {
                                    if (activeSearchQuery.isNotBlank()) {
                                        IconButton(
                                            onClick = { updateSearchQuery("") },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("services_catalog_search_clear_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear search",
                                                tint = TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = repairDekhoTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("services_catalog_search_input")
                            )

                            // Brand Filter Row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Brand:",
                                    color = BrandDarkNavy,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("services_brand_filter_row")
                                ) {
                                    item {
                                        FilterChip(
                                            selected = selectedBrandId == null,
                                            onClick = {
                                                selectedBrandId = null
                                                selectedModelId = null
                                            },
                                            label = {
                                                Text(
                                                    text = "All (${activeBrands.size})",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = BrandDarkNavy,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("services_brand_chip_all")
                                        )
                                    }
                                    items(activeBrands, key = { it.id }) { brand ->
                                        val isSelected = selectedBrandId.equals(brand.id, ignoreCase = true)
                                        val brandColor = Color(brand.brandColorHex)
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                if (isSelected) {
                                                    selectedBrandId = null
                                                    selectedModelId = null
                                                } else {
                                                    selectedBrandId = brand.id
                                                    val stillValid = availableModelsForBrand.any {
                                                        it.id == selectedModelId && it.brandId.equals(brand.id, ignoreCase = true)
                                                    }
                                                    if (!stillValid) selectedModelId = null
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = brand.name,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = brandColor,
                                                selectedLabelColor = Color(brand.textColorHex)
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("services_brand_chip_${brand.id}")
                                        )
                                    }
                                }
                            }

                            // Model Filter Row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Model:",
                                    color = BrandDarkNavy,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("services_model_filter_row")
                                ) {
                                    item {
                                        FilterChip(
                                            selected = selectedModelId == null,
                                            onClick = { selectedModelId = null },
                                            label = {
                                                Text(
                                                    text = "All (${availableModelsForBrand.size})",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RepairDekhoOrange,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("services_model_chip_all")
                                        )
                                    }
                                    items(availableModelsForBrand, key = { it.id }) { model ->
                                        val isSelected = selectedModelId == model.id
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                selectedModelId = if (isSelected) null else model.id
                                            },
                                            label = {
                                                Text(
                                                    text = model.name,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RepairDekhoOrange,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("services_model_chip_${model.id}")
                                        )
                                    }
                                }
                            }

                            // Service Category Row
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("services_category_filter_row")
                            ) {
                                items(serviceCategoryFilters, key = { it.key }) { filter ->
                                    val isSelected = selectedServiceCategory == filter.key
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedServiceCategory = if (isSelected && filter.key != "all") "all" else filter.key
                                        },
                                        label = {
                                            Text(
                                                text = filter.label,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFF059669),
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("services_category_chip_${filter.key}")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "summary_bar") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFEFF6FF),
                        border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("services_catalog_summary_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Category,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Showing $visibleServiceCount service(s) across ${filteredModelSections.size} model(s) • $visibleBrandCount brand(s)",
                                color = BrandDarkNavy,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (filteredModelSections.isEmpty()) {
                    item(key = "empty_state") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("services_catalog_empty")
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .background(RepairDekhoOrangeLight, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhoneAndroid,
                                        contentDescription = null,
                                        tint = RepairDekhoOrange,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No Matching Repair Services Found",
                                    color = BrandDarkNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Try clearing your brand, model, or search filter to view all mobile repair services.",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = {
                                        selectedBrandId = null
                                        selectedModelId = null
                                        selectedServiceCategory = "all"
                                        updateSearchQuery("")
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("services_reset_filters_btn")
                                ) {
                                    Text(
                                        text = "Reset All Filters",
                                        color = BrandDarkNavy,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val groupedByBrand = filteredModelSections.groupBy { it.brand.id }
                    groupedByBrand.forEach { (_, brandSections) ->
                        val brand = brandSections.first().brand
                        val brandTotalServices = brandSections.sumOf { it.services.size }

                        item(key = "brand_header_${brand.id}") {
                            BrandCategoryHeader(
                                brand = brand,
                                modelCount = brandSections.size,
                                serviceCount = brandTotalServices
                            )
                        }

                        brandSections.forEach { section ->
                            item(key = "model_header_${section.modelEntity.id}") {
                                ModelCategoryHeaderCard(section = section)
                            }

                            items(
                                items = section.services,
                                key = { "service_${it.id}" }
                            ) { service ->
                                RepairServiceCatalogRow(
                                    service = service,
                                    onBookClick = { onBookService(section.modelItem, service.serviceId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandCategoryHeader(
    brand: BrandEntity,
    modelCount: Int,
    serviceCount: Int
) {
    val brandBg = Color(brand.brandColorHex)
    val brandFg = Color(brand.textColorHex)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderSubtle),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("services_brand_section_${brand.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(brandBg, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = brand.shortCode,
                    color = brandFg,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = brand.name,
                    color = BrandDarkNavy,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "$modelCount model(s) • $serviceCount repair services",
                    color = TextSecondary,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

@Composable
private fun ModelCategoryHeaderCard(
    section: CategorizedModelSection
) {
    val model = section.modelEntity
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderSubtle),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("services_model_section_${model.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(RepairDekhoOrangeLight, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Smartphone,
                        contentDescription = null,
                        tint = RepairDekhoOrange,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = model.name,
                        color = BrandDarkNavy,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${section.brand.name} • ${model.modelNumber.ifBlank { model.deviceType }}",
                        color = TextSecondary,
                        fontSize = 11.5.sp
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFECFDF5)
            ) {
                Text(
                    text = "From ₹${model.startingPrice}",
                    color = BrandGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepairServiceCatalogRow(
    service: DeviceServiceEntity,
    onBookClick: () -> Unit
) {
    val iconTint = when (service.iconKey) {
        "screen", "broken_screen" -> RepairDekhoOrange
        "battery" -> BrandGreen
        "charging" -> BrandBlue
        "camera" -> Color(0xFF7C3AED)
        "back_panel" -> Color(0xFF0284C7)
        "speaker" -> Color(0xFFD97706)
        else -> BrandDarkNavy
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("services_item_card_${service.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(iconTint.copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = resolveCatalogServiceIcon(service.iconKey),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = service.serviceTitle,
                        color = BrandDarkNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (service.serviceSubtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = service.serviceSubtitle,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "₹${service.cost}",
                    color = BrandDarkNavy,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (service.warrantyText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFECFDF5)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = BrandGreen,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = service.warrantyText,
                                    color = BrandGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFEFF6FF)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${service.turnaroundMinutes} mins",
                                color = BrandBlue,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onBookClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RepairDekhoOrange,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("services_book_btn_${service.id}")
                ) {
                    Text(
                        text = "Book Fix",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Book ${service.serviceTitle}",
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

private fun resolveCatalogServiceIcon(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "screen", "broken_screen" -> Icons.Default.Smartphone
    "battery" -> Icons.Default.BatteryChargingFull
    "charging" -> Icons.Default.Power
    "camera" -> Icons.Default.CameraAlt
    "speaker" -> Icons.AutoMirrored.Filled.VolumeUp
    "back_panel" -> Icons.Default.PhoneAndroid
    else -> Icons.Default.Build
}
