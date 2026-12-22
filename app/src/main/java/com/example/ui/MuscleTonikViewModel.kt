package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.CartItemEntity
import com.example.data.CouponValidationState
import com.example.data.MemberProfile
import com.example.data.MuscleTonikCatalog
import com.example.data.MuscleTonikDatabase
import com.example.data.MuscleTonikRepository
import com.example.data.OrderEntity
import com.example.data.PincodeCheckResult
import com.example.data.PincodeValidator
import com.example.data.Product
import com.example.data.SealVerificationResult
import com.example.data.SessionStore
import com.example.data.SortOption
import com.example.data.StoreAlertItem
import com.example.data.SupplementCategory
import com.example.data.TrackedOrderStatus
import com.example.data.TrainingGoal
import com.example.data.HeroBannerOffer
import com.example.data.UserRole
import com.example.data.normalizeMediaUrl
import com.example.network.CheckoutSessionRequest
import com.example.network.CheckoutVerifyRequest
import com.example.network.CouponValidateRequest
import com.example.network.ForgotPasswordLookupRequest
import com.example.network.ForgotPasswordOtpRequest
import com.example.network.ForgotPasswordVerifyRequest
import com.example.network.LoginRequest
import com.example.network.MuscleTonikJson
import com.example.network.MuscleTonikNetwork
import com.example.network.OrderFeedbackRequest
import com.example.network.PersistentCookieJar
import com.example.network.RefreshTokenRequest
import com.example.network.RegisterRequest
import com.example.network.RemoteBannerDto
import com.example.network.RemoteOrderItemDto
import com.example.network.RemoteOrderRequest
import com.example.network.RemoteOrderTrackResponse
import com.example.network.RemoteProductDto
import com.example.network.ResetPasswordRequest
import com.example.network.SealVerifyRequest
import com.example.network.SendOtpRequest
import com.example.network.UpdateProfileRequest
import com.example.network.VerifyOtpRequest
import com.example.data.SavedWebAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID

data class CartLineItem(
    val entity: CartItemEntity,
    val product: Product
) {
    val lineTotalInr: Int get() = product.priceInr * entity.quantity
    val lineMrpInr: Int get() = product.mrpInr * entity.quantity
}

data class FilterState(
    val selectedBrand: String? = null,
    val selectedGoal: TrainingGoal? = null,
    val codOnly: Boolean = false,
    val inStockOnly: Boolean = false,
    val maxPriceInr: Int = 12000,
    val minRating: Double = 0.0,
    val sortOption: SortOption = SortOption.FEATURED
) {
    val hasActiveFilters: Boolean
        get() = selectedBrand != null ||
            selectedGoal != null ||
            codOnly ||
            inStockOnly ||
            maxPriceInr < 12000 ||
            minRating > 0.0 ||
            sortOption != SortOption.FEATURED
}

data class AuthUiState(
    val isSheetOpen: Boolean = false,
    val isLoading: Boolean = false,
    val otpSentToPhone: String? = null,
    val otpPurpose: String = "login",
    val otpDevCode: String? = null,
    val forgotStep: Int = 1,
    val forgotIdentifier: String = "",
    val forgotChannel: String = "sms",
    val forgotDestination: String = "",
    val forgotResetToken: String? = null,
    val pendingSaveCredential: Pair<String, String>? = null,
    val errorMessage: String? = null,
    val statusNotice: String? = null
)

data class CheckoutFormInput(
    val fullName: String,
    val phone: String,
    val email: String,
    val addressLine: String,
    val city: String,
    val state: String,
    val pincode: String
)

data class MuscleTonikUiState(
    val currentTab: AppTab = AppTab.HOME,
    val isSearchActive: Boolean = false,
    val selectedCategory: SupplementCategory = SupplementCategory.ALL,
    val searchQuery: String = "",
    val recentSearches: List<String> = emptyList(),
    val filterState: FilterState = FilterState(),
    val announcements: List<String> = MuscleTonikCatalog.defaultAnnouncements,
    val heroBanners: List<HeroBannerOffer> = emptyList(),
    val allProducts: List<Product> = emptyList(),
    val filteredProducts: List<Product> = emptyList(),
    val selectedProduct: Product? = null,
    val cartLines: List<CartLineItem> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val orders: List<OrderEntity> = emptyList(),
    val completedIntakeSlotIds: Set<String> = emptySet(),
    val notifications: List<StoreAlertItem> = emptyList(),
    val readAlertIds: Set<String> = emptySet(),
    val memberProfile: MemberProfile = MemberProfile(),
    val isAdminModeOpen: Boolean = false,
    val pincodeCheck: PincodeCheckResult = PincodeValidator.evaluate("144003"),
    val trackedOrder: TrackedOrderStatus? = null,
    val isTrackingLoading: Boolean = false,
    val isCatalogLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isVpsCatalogLive: Boolean = false,
    val isPlacingOrder: Boolean = false,
    val openCheckoutStep: Boolean = false,
    val authUi: AuthUiState = AuthUiState(),
    val savedAccounts: List<SavedWebAccount> = emptyList(),
    val couponState: CouponValidationState = CouponValidationState(),
    val selectedPaymentMethod: String = "UPI (GPay / PhonePe)",
    val passRemainingSeconds: Int = 9 * 3600 + 58 * 60 + 47,
    val passSeedNonce: Int = 1,
    val snackbarMessage: String? = null
) {
    val cartItemCount: Int get() = cartLines.sumOf { it.entity.quantity }
    val cartSubtotalInr: Int get() = cartLines.sumOf { it.lineTotalInr }
    val cartMrpTotalInr: Int get() = cartLines.sumOf { it.lineMrpInr }
    val promoDiscountInr: Int
        get() = if (couponState.isServerVerified && !couponState.code.isNullOrBlank()) {
            couponState.discountInr.coerceIn(0, cartSubtotalInr)
        } else 0
    val deliveryFeeInr: Int
        get() = if (cartSubtotalInr == 0 || cartSubtotalInr >= 1999) 0 else 99
    val cartGrandTotalInr: Int
        get() = (cartSubtotalInr - promoDiscountInr + deliveryFeeInr).coerceAtLeast(0)
    val totalSavingsInr: Int
        get() = (cartMrpTotalInr - cartSubtotalInr + promoDiscountInr).coerceAtLeast(0)
    val unreadAlertsCount: Int
        get() = notifications.count { it.isUnread && it.id !in readAlertIds }
}

private data class LocalUiInputs(
    val currentTab: AppTab = AppTab.HOME,
    val isSearchActive: Boolean = false,
    val selectedCategory: SupplementCategory = SupplementCategory.ALL,
    val searchQuery: String = "",
    val filterState: FilterState = FilterState(),
    val announcements: List<String> = MuscleTonikCatalog.defaultAnnouncements,
    val heroBanners: List<HeroBannerOffer> = emptyList(),
    val liveProducts: List<Product> = emptyList(),
    val brandLookupMap: Map<String, String> = emptyMap(),
    val notifications: List<StoreAlertItem> = emptyList(),
    val isAdminModeOpen: Boolean = false,
    val isCatalogLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isVpsCatalogLive: Boolean = false,
    val isPlacingOrder: Boolean = false,
    val openCheckoutStep: Boolean = false,
    val selectedProductId: String? = null,
    val readAlertIds: Set<String> = emptySet(),
    val trackedOrder: TrackedOrderStatus? = null,
    val isTrackingLoading: Boolean = false,
    val authUi: AuthUiState = AuthUiState(),
    val couponState: CouponValidationState = CouponValidationState(),
    val selectedPaymentMethod: String = "UPI (GPay / PhonePe)",
    val passRemainingSeconds: Int = 9 * 3600 + 58 * 60 + 47,
    val passSeedNonce: Int = 1,
    val snackbarMessage: String? = null
)

private data class PersistedDataBundle(
    val cartEntities: List<CartItemEntity>,
    val favIds: List<String>,
    val orders: List<OrderEntity>,
    val completedSlots: Set<String>
)

class MuscleTonikViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: MuscleTonikRepository = MuscleTonikRepository(
        MuscleTonikDatabase.getInstance(application).dao()
    )
    private val sessionStore = SessionStore(application)
    private val cookieJar = PersistentCookieJar.getInstance(sessionStore)
    private val apiService = MuscleTonikNetwork.createApiService(
        cookieJar = cookieJar,
        tokenProvider = { sessionStore.getAccessToken() },
        refreshTokenProvider = { sessionStore.getRefreshToken() },
        onTokensRefreshed = { access, refresh -> sessionStore.updateTokens(access, refresh) },
        onUnauthorized = { handleExpiredToken() }
    )

    private val localInputs = MutableStateFlow(LocalUiInputs())

    private val persistedFlow = combine(
        repository.cartItems,
        repository.favoriteIds,
        repository.orders,
        repository.dailyIntake
    ) { cartEntities, favIds, orders, intakeList ->
        PersistedDataBundle(
            cartEntities = cartEntities,
            favIds = favIds,
            orders = orders,
            completedSlots = intakeList.filter { it.completed }.map { it.slotId }.toSet()
        )
    }

    val uiState: StateFlow<MuscleTonikUiState> = combine(
        localInputs,
        persistedFlow,
        sessionStore.sessionFlow
    ) { inputs, persisted, session ->
        val filtered = computeFilteredProducts(
            source = inputs.liveProducts,
            category = inputs.selectedCategory,
            query = inputs.searchQuery,
            filter = inputs.filterState
        )
        val cartLines = persisted.cartEntities.mapNotNull { entity ->
            inputs.liveProducts.firstOrNull { it.id == entity.productId }?.let { product ->
                CartLineItem(entity = entity, product = product)
            }
        }
        val pincodeCheck = PincodeValidator.evaluate(session.pincode)
        val resolvedPayment = if (!pincodeCheck.isPunjabCodEligible &&
            inputs.selectedPaymentMethod == "Cash on Delivery"
        ) {
            "UPI (GPay / PhonePe)"
        } else {
            inputs.selectedPaymentMethod
        }

        MuscleTonikUiState(
            currentTab = inputs.currentTab,
            isSearchActive = inputs.isSearchActive,
            selectedCategory = inputs.selectedCategory,
            searchQuery = inputs.searchQuery,
            recentSearches = session.recentSearches,
            filterState = inputs.filterState,
            announcements = inputs.announcements,
            heroBanners = inputs.heroBanners,
            allProducts = inputs.liveProducts,
            filteredProducts = filtered,
            selectedProduct = inputs.selectedProductId?.let { id ->
                inputs.liveProducts.firstOrNull { it.id == id }
            },
            cartLines = cartLines,
            favoriteIds = persisted.favIds.toSet(),
            orders = persisted.orders,
            completedIntakeSlotIds = persisted.completedSlots,
            notifications = inputs.notifications,
            readAlertIds = inputs.readAlertIds,
            memberProfile = MemberProfile(
                isSignedIn = session.isSignedIn,
                isVpsSynced = session.isVpsVerifiedSession,
                role = session.role,
                permissions = session.permissions,
                email = session.email,
                fullName = session.fullName,
                phone = session.phone,
                memberId = session.memberId,
                passToken = session.passToken,
                tier = session.tier,
                rewardPoints = session.rewardPoints,
                addressLine = session.addressLine,
                city = session.city,
                state = session.state,
                pincode = session.pincode
            ),
            isAdminModeOpen = inputs.isAdminModeOpen && session.isSignedIn && session.isVpsVerifiedSession && session.role.isAdminRole,
            pincodeCheck = pincodeCheck,
            trackedOrder = inputs.trackedOrder,
            isTrackingLoading = inputs.isTrackingLoading,
            isCatalogLoading = inputs.isCatalogLoading,
            isRefreshing = inputs.isRefreshing,
            isVpsCatalogLive = inputs.isVpsCatalogLive,
            isPlacingOrder = inputs.isPlacingOrder,
            openCheckoutStep = inputs.openCheckoutStep,
            authUi = inputs.authUi,
            savedAccounts = session.savedAccounts,
            couponState = inputs.couponState,
            selectedPaymentMethod = resolvedPayment,
            passRemainingSeconds = inputs.passRemainingSeconds,
            passSeedNonce = inputs.passSeedNonce,
            snackbarMessage = inputs.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MuscleTonikUiState()
    )

    init {
        startPassTimer()
        syncAllFromVps(isManualRefresh = false)
    }

    private fun handleExpiredToken() {
        viewModelScope.launch {
            val refresh = sessionStore.getRefreshToken()
            val hasCookies = cookieJar.hasActiveCookies()
            if (refresh.isNotBlank() || hasCookies) {
                try {
                    val resp = withContext(Dispatchers.IO) {
                        apiService.refreshToken(RefreshTokenRequest(refreshToken = refresh))
                    }
                    val body = resp.body()
                    if (resp.isSuccessful) {
                        if (body != null && body.resolvedAccessToken.isNotBlank()) {
                            sessionStore.updateTokens(body.resolvedAccessToken, body.resolvedRefreshToken)
                        }
                        syncProfileRoleFromServer()
                        return@launch
                    }
                } catch (_: Exception) {
                    // Fall through to clean sign-out
                }
            }
            cookieJar.clearAll()
            sessionStore.signOut()
            localInputs.update {
                it.copy(
                    isAdminModeOpen = false,
                    snackbarMessage = "Your muscletonik.com session expired. Please sign in again."
                )
            }
        }
    }

    fun onAppForegrounded() {
        syncAllFromVps(isManualRefresh = false)
        syncProfileRoleFromServer()
    }

    fun openAdminDashboard() {
        val profile = uiState.value.memberProfile
        if (!profile.isAdmin) {
            showMessage("Administrator access requires an authorized backend role.")
            return
        }
        localInputs.update { it.copy(isAdminModeOpen = true) }
    }

    fun closeAdminDashboard() {
        localInputs.update { it.copy(isAdminModeOpen = false) }
        syncAllFromVps(isManualRefresh = false)
    }

    fun syncProfileRoleFromServer() {
        viewModelScope.launch {
            if (!sessionStore.hasActiveSessionCredential() && !cookieJar.hasActiveCookies()) return@launch
            try {
                val resp = withContext(Dispatchers.IO) { apiService.getProfile() }
                val user = resp.body()?.user
                if (resp.isSuccessful && user != null) {
                    sessionStore.updateRoleAndProfileFromServer(
                        role = UserRole.fromApi(user.role),
                        permissions = user.permissions.toSet(),
                        email = user.email,
                        fullName = user.resolvedName,
                        phone = user.phone,
                        memberId = user.memberId.ifBlank { user.id.ifBlank { user.mongoId } },
                        passToken = user.passToken,
                        tier = user.tier,
                        rewardPoints = user.rewardPoints
                    )
                }
            } catch (_: Exception) {
                // Keep existing verified session metadata until server is reachable
            }
        }
    }

    private fun startPassTimer() {
        viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                localInputs.update { state ->
                    val next = if (state.passRemainingSeconds > 1) {
                        state.passRemainingSeconds - 1
                    } else {
                        10 * 3600 - 1
                    }
                    state.copy(passRemainingSeconds = next)
                }
            }
        }
    }

    fun syncAllFromVps(isManualRefresh: Boolean = true) {
        viewModelScope.launch {
            localInputs.update {
                it.copy(
                    isCatalogLoading = !isManualRefresh && it.liveProducts.isEmpty(),
                    isRefreshing = isManualRefresh
                )
            }

            var catalogSynced = false
            var brandMap = localInputs.value.brandLookupMap

            // Primary live sync: GET /api/catalog (exact same live feed used by muscletonik.com)
            try {
                val fullResp = withContext(Dispatchers.IO) { apiService.getFullCatalog() }
                val full = fullResp.body()
                if (fullResp.isSuccessful && full != null) {
                    val mappedBrands = full.brands
                        .filter { it.id.isNotBlank() && it.name.isNotBlank() }
                        .associate { it.id.lowercase() to it.name }
                    if (mappedBrands.isNotEmpty()) brandMap = mappedBrands

                    val activeBanners = full.banners.filter { it.active }.map(::mapRemoteBanner)
                    val activeProducts = full.products
                        .filter { it.isActiveAndVisible }
                        .map { dto -> mapRemoteProduct(dto, brandMap) }
                    val mappedAlerts = full.alerts
                        .filter { it.active }
                        .map { dto ->
                            StoreAlertItem(
                                id = dto.id.ifBlank { dto.title },
                                title = dto.title,
                                body = dto.resolvedBody,
                                timestampLabel = dto.createdAt.take(10),
                                categoryTag = dto.type.ifBlank { "UPDATE" }.uppercase(),
                                isUnread = true
                            )
                        }

                    catalogSynced = activeProducts.isNotEmpty()
                    localInputs.update { state ->
                        state.copy(
                            brandLookupMap = brandMap,
                            heroBanners = if (activeBanners.isNotEmpty()) activeBanners else state.heroBanners,
                            liveProducts = if (activeProducts.isNotEmpty()) activeProducts else state.liveProducts,
                            notifications = if (mappedAlerts.isNotEmpty()) mappedAlerts else state.notifications,
                            isVpsCatalogLive = catalogSynced || state.isVpsCatalogLive,
                            isCatalogLoading = false,
                            isRefreshing = false
                        )
                    }
                }
            } catch (_: Exception) {
                // Fall through to granular endpoints
            }

            // Fallback / supplementary lookups & paginated catalog if /catalog didn't hydrate products
            if (!catalogSynced) {
                try {
                    val lookupsResp = withContext(Dispatchers.IO) { apiService.getLookups() }
                    val lookupsBody = lookupsResp.body()
                    if (lookupsResp.isSuccessful && lookupsBody != null) {
                        val remoteAnnouncements = lookupsBody.announcements.filter { it.isNotBlank() }
                        val mappedBrands = lookupsBody.brands
                            .filter { it.id.isNotBlank() && it.name.isNotBlank() }
                            .associate { it.id.lowercase() to it.name }
                        if (mappedBrands.isNotEmpty()) brandMap = mappedBrands
                        localInputs.update {
                            it.copy(
                                announcements = if (remoteAnnouncements.isNotEmpty()) remoteAnnouncements else it.announcements,
                                brandLookupMap = brandMap
                            )
                        }
                    }
                } catch (_: Exception) {
                    // Keep existing lookups
                }

                try {
                    val bannersResp = withContext(Dispatchers.IO) { apiService.getBanners() }
                    val remoteBanners = bannersResp.body()?.banners?.filter { it.active }
                    if (bannersResp.isSuccessful && remoteBanners != null) {
                        localInputs.update { it.copy(heroBanners = remoteBanners.map(::mapRemoteBanner)) }
                    }
                } catch (_: Exception) {
                    // Keep current banners on transient network error
                }

                try {
                    val resp = withContext(Dispatchers.IO) { apiService.getProducts(page = 1, limit = 100) }
                    val remoteItems = resp.body()?.data?.filter { it.isActiveAndVisible }
                    if (resp.isSuccessful && remoteItems != null) {
                        val mapped = remoteItems.map { dto -> mapRemoteProduct(dto, brandMap) }
                        catalogSynced = true
                        localInputs.update {
                            it.copy(
                                liveProducts = mapped,
                                isVpsCatalogLive = true,
                                isCatalogLoading = false,
                                isRefreshing = false
                            )
                        }
                    }
                } catch (_: Exception) {
                    // Keep existing loaded catalog if transient error occurs
                }
            }

            if (!catalogSynced) {
                localInputs.update {
                    it.copy(
                        isCatalogLoading = false,
                        isRefreshing = false,
                        snackbarMessage = if (isManualRefresh) {
                            "Could not reach api.muscletonik.com/api/catalog"
                        } else it.snackbarMessage
                    )
                }
            } else if (isManualRefresh) {
                showMessage("Catalog synced live from muscletonik.com")
            }
        }
    }

    private fun mapRemoteBanner(dto: RemoteBannerDto): HeroBannerOffer {
        val cat = dto.linkedCategory?.let(::resolveCategorySlug)
        return HeroBannerOffer(
            id = dto.resolvedId,
            eyebrow = dto.eyebrow,
            headline = dto.resolvedHeadline,
            priceHighlight = dto.resolvedPriceHighlight,
            subtitle = dto.resolvedSubtitle,
            ctaLabel = dto.resolvedCtaLabel,
            badgeText = dto.badgeText,
            linkedProductId = dto.resolvedLinkedProductId,
            linkedCategory = cat,
            imageResId = com.example.R.drawable.img_prod_whey_1796144121751,
            imageUrl = normalizeMediaUrl(dto.resolvedImageUrl)
        )
    }

    private fun resolveCategorySlug(raw: String): SupplementCategory {
        val normalized = raw.trim().lowercase().replace("_", "-")
        return when (normalized) {
            "whey-protein" -> SupplementCategory.WHEY_PROTEIN
            "whey-protein-isolate", "whey-isolate" -> SupplementCategory.WHEY_ISOLATE
            "mass-gainer" -> SupplementCategory.MASS_GAINER
            "creatine" -> SupplementCategory.CREATINE
            "pre-workout" -> SupplementCategory.PRE_WORKOUT
            "bcaa" -> SupplementCategory.BCAA
            "eaa" -> SupplementCategory.EAA
            "vitamins" -> SupplementCategory.VITAMINS
            "fish-oil" -> SupplementCategory.FISH_OIL
            "peanut-butter" -> SupplementCategory.PEANUT_BUTTER
            "oats", "braekfast", "musli", "snacks" -> SupplementCategory.OATS
            "protein-bars" -> SupplementCategory.PROTEIN_BARS
            "collagen" -> SupplementCategory.COLLAGEN
            "amino-acids" -> SupplementCategory.AMINO_ACIDS
            "electrolytes" -> SupplementCategory.ELECTROLYTES
            "plant-protein" -> SupplementCategory.PLANT_PROTEIN
            "accessories" -> SupplementCategory.ACCESSORIES
            "shaker", "shakers" -> SupplementCategory.SHAKERS
            "wellness", "health-wellness", "greens", "fat-burner", "test-booster" -> SupplementCategory.HEALTH_WELLNESS
            else -> SupplementCategory.entries.firstOrNull {
                it.name.equals(raw.replace("-", "_"), ignoreCase = true) ||
                    it.label.equals(raw, ignoreCase = true)
            } ?: SupplementCategory.HEALTH_WELLNESS
        }
    }

    private fun mapRemoteProduct(dto: RemoteProductDto, brandLookup: Map<String, String>): Product {
        val cat = resolveCategorySlug(dto.category)
        val displayBrand = brandLookup[dto.brand.lowercase()]
            ?: dto.brand.split("-").joinToString(" ") { part ->
                part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
        val stockCount = dto.resolvedStock
        val gallery = dto.resolvedGallery.mapNotNull(::normalizeMediaUrl)
        val primaryImg = normalizeMediaUrl(dto.resolvedPrimaryImage) ?: gallery.firstOrNull()
        return Product(
            id = dto.resolvedId,
            name = dto.name,
            brand = displayBrand,
            category = cat,
            goals = listOf(TrainingGoal.MUSCLE_BUILDING),
            priceInr = dto.resolvedPriceInr,
            mrpInr = dto.resolvedMrpInr,
            weightLabel = dto.resolvedWeight,
            sizeOptions = dto.resolvedSizes,
            flavorOptions = dto.resolvedFlavors,
            defaultFlavor = dto.resolvedFlavors.firstOrNull() ?: "Standard",
            servingsInfo = if (dto.servings > 0) "${dto.servings} Servings" else dto.resolvedWeight,
            rating = dto.rating?.takeIf { it > 0.0 },
            reviewCount = dto.resolvedReviewsCount,
            inStock = stockCount > 0,
            stockQuantity = stockCount,
            tags = listOfNotNull(dto.badge.takeIf { it.isNotBlank() }, dto.category),
            imageResId = com.example.R.drawable.img_prod_whey_1796144121751,
            imageUrl = primaryImg,
            galleryUrls = gallery,
            description = dto.resolvedDescription,
            benefits = dto.benefits,
            ingredients = dto.ingredients,
            nutritionInfo = dto.resolvedNutritionInfo,
            howToUse = dto.howToUse,
            promoLabel = dto.badge.takeIf { it.isNotBlank() },
            isBestseller = dto.featured,
            isTrending = dto.featured || dto.deal,
            isLaunchingOffer = dto.deal || dto.crazyDeal || dto.featured,
            isNew = dto.newArrival || dto.isNewSnake
        )
    }

    private fun computeFilteredProducts(
        source: List<Product>,
        category: SupplementCategory,
        query: String,
        filter: FilterState
    ): List<Product> {
        val trimmed = query.trim().lowercase()
        val matching = source.filter { product ->
            val categoryMatch = category == SupplementCategory.ALL || product.category == category
            val brandMatch = filter.selectedBrand == null ||
                product.brand.equals(filter.selectedBrand, ignoreCase = true)
            val goalMatch = filter.selectedGoal == null || filter.selectedGoal in product.goals
            val codMatch = !filter.codOnly || product.isCodEligible
            val stockMatch = !filter.inStockOnly || product.inStock
            val priceMatch = product.priceInr <= filter.maxPriceInr
            val ratingMatch = filter.minRating <= 0.0 || (product.rating ?: 0.0) >= filter.minRating
            val queryMatch = trimmed.isEmpty() ||
                product.name.lowercase().contains(trimmed) ||
                product.brand.lowercase().contains(trimmed) ||
                product.category.label.lowercase().contains(trimmed) ||
                product.tags.any { it.lowercase().contains(trimmed) }
            categoryMatch && brandMatch && goalMatch && codMatch && stockMatch && priceMatch && ratingMatch && queryMatch
        }

        return when (filter.sortOption) {
            SortOption.FEATURED -> matching.sortedWith(
                compareByDescending<Product> { it.isLaunchingOffer }
                    .thenByDescending { it.isTrending }
                    .thenByDescending { it.discountPercent }
            )
            SortOption.DISCOUNT_HIGH -> matching.sortedByDescending { it.discountPercent }
            SortOption.PRICE_LOW_HIGH -> matching.sortedBy { it.priceInr }
            SortOption.PRICE_HIGH_LOW -> matching.sortedByDescending { it.priceInr }
            SortOption.RATING_HIGH -> matching.sortedByDescending { it.rating ?: 0.0 }
        }
    }

    fun selectTab(tab: AppTab) {
        localInputs.update {
            it.copy(
                currentTab = tab,
                selectedProductId = null,
                openCheckoutStep = if (tab != AppTab.CART) false else it.openCheckoutStep,
                isSearchActive = if (tab != AppTab.HOME) false else it.isSearchActive
            )
        }
        if (tab == AppTab.HOME) {
            syncAllFromVps(isManualRefresh = false)
        }
    }

    fun toggleSearchActive(active: Boolean) {
        localInputs.update {
            it.copy(
                currentTab = AppTab.HOME,
                isSearchActive = active,
                searchQuery = if (!active) "" else it.searchQuery
            )
        }
    }

    fun updateSearchQuery(query: String) {
        localInputs.update { it.copy(searchQuery = query, isSearchActive = true) }
    }

    fun submitSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        localInputs.update { it.copy(searchQuery = clean, isSearchActive = true, currentTab = AppTab.HOME) }
        viewModelScope.launch {
            sessionStore.recordRecentSearch(clean)
            // Query live product search API when available
            try {
                val resp = withContext(Dispatchers.IO) { apiService.getProducts(search = clean, limit = 100) }
                val remoteItems = resp.body()?.data?.filter { it.isActiveAndVisible }
                if (resp.isSuccessful && !remoteItems.isNullOrEmpty()) {
                    val brandMap = localInputs.value.brandLookupMap
                    val mapped = remoteItems.map { dto -> mapRemoteProduct(dto, brandMap) }
                    localInputs.update { state ->
                        val mergedById = (state.liveProducts + mapped).associateBy { it.id }.values.toList()
                        state.copy(liveProducts = mergedById, isVpsCatalogLive = true)
                    }
                }
            } catch (_: Exception) {
                // Local filtered catalog still responds immediately
            }
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { sessionStore.clearRecentSearches() }
    }

    fun selectGoalFilter(goal: TrainingGoal?) {
        localInputs.update {
            val nextGoal = if (it.filterState.selectedGoal == goal) null else goal
            it.copy(
                currentTab = AppTab.HOME,
                filterState = it.filterState.copy(selectedGoal = nextGoal)
            )
        }
    }

    fun selectCategory(category: SupplementCategory) {
        localInputs.update {
            it.copy(currentTab = AppTab.HOME, selectedCategory = category)
        }
    }

    fun updateFilterState(filter: FilterState) {
        localInputs.update { it.copy(filterState = filter) }
    }

    fun filterByBrand(brand: String?) {
        localInputs.update {
            it.copy(
                currentTab = AppTab.HOME,
                selectedCategory = SupplementCategory.ALL,
                filterState = it.filterState.copy(selectedBrand = brand),
                selectedProductId = null
            )
        }
    }

    fun resetFilters() {
        localInputs.update {
            it.copy(
                selectedCategory = SupplementCategory.ALL,
                searchQuery = "",
                isSearchActive = false,
                filterState = FilterState()
            )
        }
    }

    fun openProductDetail(productId: String) {
        localInputs.update { it.copy(selectedProductId = productId) }
        viewModelScope.launch {
            try {
                val detailResp = withContext(Dispatchers.IO) { apiService.getProductById(productId) }
                val reviewsResp = withContext(Dispatchers.IO) { apiService.getProductReviews(productId) }
                val dto = detailResp.body()
                if (detailResp.isSuccessful && dto != null) {
                    val revBody = reviewsResp.body()
                    val reviews = revBody?.reviews.orEmpty()
                    val avgRating = if ((revBody?.average ?: 0.0) > 0.0) revBody?.average
                        else if (reviews.isNotEmpty()) reviews.map { it.rating }.average()
                        else dto.rating
                    val reviewCount = if ((revBody?.count ?: 0) > 0) revBody?.count ?: 0
                        else if (reviews.isNotEmpty()) reviews.size
                        else dto.resolvedReviewsCount
                    localInputs.update { state ->
                        val updated = mapRemoteProduct(dto, state.brandLookupMap).copy(
                            rating = avgRating,
                            reviewCount = reviewCount
                        )
                        val exists = state.liveProducts.any { it.id == productId }
                        val nextList = if (exists) {
                            state.liveProducts.map { if (it.id == productId) updated else it }
                        } else {
                            state.liveProducts + updated
                        }
                        state.copy(liveProducts = nextList)
                    }
                }
            } catch (_: Exception) {
                // Keep cached product details when offline
            }
        }
    }

    fun closeProductDetail() {
        localInputs.update { it.copy(selectedProductId = null) }
    }

    fun markAlertRead(alertId: String) {
        localInputs.update { it.copy(readAlertIds = it.readAlertIds + alertId) }
    }

    fun setCheckoutStep(open: Boolean) {
        localInputs.update { it.copy(openCheckoutStep = open) }
    }

    // Unified Hostinger VPS Account Authentication
    fun openAuthSheet() {
        localInputs.update { it.copy(authUi = AuthUiState(isSheetOpen = true)) }
    }

    fun closeAuthSheet() {
        localInputs.update { it.copy(authUi = AuthUiState(isSheetOpen = false)) }
    }

    fun clearAuthFeedback() {
        localInputs.update {
            it.copy(authUi = it.authUi.copy(errorMessage = null, statusNotice = null))
        }
    }

    fun resetOtpFlow() {
        localInputs.update {
            it.copy(
                authUi = it.authUi.copy(
                    otpSentToPhone = null,
                    otpPurpose = "login",
                    otpDevCode = null,
                    errorMessage = null,
                    statusNotice = null
                )
            )
        }
    }

    fun resetForgotFlow() {
        localInputs.update {
            it.copy(
                authUi = it.authUi.copy(
                    forgotStep = 1,
                    forgotIdentifier = "",
                    forgotChannel = "sms",
                    forgotDestination = "",
                    forgotResetToken = null,
                    errorMessage = null,
                    statusNotice = null
                )
            )
        }
    }

    fun consumePendingSaveCredential() {
        localInputs.update {
            it.copy(authUi = it.authUi.copy(pendingSaveCredential = null))
        }
    }

    fun removeSavedAccount(identifier: String) {
        viewModelScope.launch {
            sessionStore.removeSavedAccount(identifier)
        }
    }

    fun signInWithPassword(
        identifier: String,
        password: String,
        saveToPasswordManager: Boolean = true
    ) {
        val cleanId = identifier.trim()
        if (cleanId.length < 4) {
            setAuthError("Enter a valid email address or 10-digit mobile number.")
            return
        }
        if (password.length < 6) {
            setAuthError("Password must be at least 6 characters.")
            return
        }
        viewModelScope.launch {
            localInputs.update {
                it.copy(authUi = it.authUi.copy(isLoading = true, errorMessage = null, statusNotice = null))
            }
            try {
                val response = withContext(Dispatchers.IO) {
                    apiService.login(LoginRequest(identifier = cleanId, password = password, rememberMe = true))
                }
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val u = body.user
                    val hasCookies = cookieJar.hasActiveCookies()
                    val hasCred = body.resolvedAccessToken.isNotBlank() || hasCookies || u != null
                    val savedEmailOrId = u?.email?.ifBlank { cleanId } ?: cleanId
                    sessionStore.saveAuthenticatedSession(
                        accessToken = body.resolvedAccessToken,
                        refreshToken = body.resolvedRefreshToken,
                        isVpsVerified = hasCred,
                        hasCookieSession = hasCookies || u != null,
                        role = UserRole.fromApi(u?.role),
                        permissions = u?.permissions?.toSet() ?: emptySet(),
                        email = u?.email?.ifBlank { if (cleanId.contains("@")) cleanId else "" } ?: "",
                        fullName = u?.resolvedName?.ifBlank { "Muscle Tonik Member" } ?: "Muscle Tonik Member",
                        phone = u?.phone?.ifBlank { if (!cleanId.contains("@")) cleanId else "" } ?: "",
                        memberId = u?.memberId?.ifBlank { u.id.ifBlank { u.mongoId } }.orEmpty(),
                        passToken = u?.passToken,
                        tier = u?.tier ?: "Member",
                        rewardPoints = u?.rewardPoints ?: 0
                    )
                    localInputs.update {
                        it.copy(
                            authUi = AuthUiState(
                                isSheetOpen = false,
                                pendingSaveCredential = if (saveToPasswordManager) savedEmailOrId to password else null
                            ),
                            snackbarMessage = "Signed in & synced with muscletonik.com"
                        )
                    }
                    syncProfileRoleFromServer()
                    syncOrdersFromVps()
                    refreshMemberPass()
                } else {
                    val errRaw = withContext(Dispatchers.IO) { response.errorBody()?.string() }
                    val fallback = when (response.code()) {
                        401, 403 -> "Incorrect email/mobile or password on muscletonik.com."
                        404 -> "Login service unavailable on api.muscletonik.com."
                        else -> "Sign in failed (HTTP ${response.code()})."
                    }
                    setAuthError(MuscleTonikJson.parseApiErrorMessage(errRaw, fallback))
                }
            } catch (_: Exception) {
                setAuthError("Unable to reach api.muscletonik.com. Please check your internet connection.")
            }
        }
    }

    fun registerAccount(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        saveToPasswordManager: Boolean = true
    ) {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim()
        val cleanPhone = phone.filter { it.isDigit() }
        if (cleanName.length < 2) {
            setAuthError("Enter your full name (at least 2 characters).")
            return
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            setAuthError("Enter a valid email address.")
            return
        }
        if (cleanPhone.length != 10) {
            setAuthError("Enter a valid 10-digit mobile number.")
            return
        }
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        if (password.length < 8 || !hasLetter || !hasDigit) {
            setAuthError("Password must be at least 8 characters with both letters and numbers.")
            return
        }
        viewModelScope.launch {
            localInputs.update {
                it.copy(authUi = it.authUi.copy(isLoading = true, errorMessage = null, statusNotice = null))
            }
            try {
                val response = withContext(Dispatchers.IO) {
                    apiService.register(
                        RegisterRequest(
                            name = cleanName,
                            email = cleanEmail,
                            phone = cleanPhone,
                            password = password,
                            confirmPassword = password
                        )
                    )
                }
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    var finalUser = body.user
                    var finalAccess = body.resolvedAccessToken
                    var finalRefresh = body.resolvedRefreshToken

                    // If register created the account without issuing session cookies/tokens, sign in automatically
                    if (!cookieJar.hasActiveCookies() && finalAccess.isBlank()) {
                        try {
                            val loginResp = withContext(Dispatchers.IO) {
                                apiService.login(LoginRequest(identifier = cleanEmail, password = password, rememberMe = true))
                            }
                            if (loginResp.isSuccessful && loginResp.body() != null) {
                                val lb = loginResp.body()!!
                                finalUser = lb.user ?: finalUser
                                finalAccess = lb.resolvedAccessToken
                                finalRefresh = lb.resolvedRefreshToken
                            }
                        } catch (_: Exception) {
                            // Proceed with registered user details
                        }
                    }

                    val hasCookies = cookieJar.hasActiveCookies()
                    val hasCred = finalAccess.isNotBlank() || hasCookies || finalUser != null
                    sessionStore.saveAuthenticatedSession(
                        accessToken = finalAccess,
                        refreshToken = finalRefresh,
                        isVpsVerified = hasCred,
                        hasCookieSession = hasCookies || finalUser != null,
                        role = UserRole.fromApi(finalUser?.role),
                        permissions = finalUser?.permissions?.toSet() ?: emptySet(),
                        email = finalUser?.email?.ifBlank { cleanEmail } ?: cleanEmail,
                        fullName = finalUser?.resolvedName?.ifBlank { cleanName } ?: cleanName,
                        phone = finalUser?.phone?.ifBlank { cleanPhone } ?: cleanPhone,
                        memberId = finalUser?.memberId?.ifBlank { finalUser.id.ifBlank { finalUser.mongoId } }.orEmpty(),
                        passToken = finalUser?.passToken,
                        tier = finalUser?.tier ?: "Member",
                        rewardPoints = finalUser?.rewardPoints ?: 0
                    )
                    localInputs.update {
                        it.copy(
                            authUi = AuthUiState(
                                isSheetOpen = false,
                                pendingSaveCredential = if (saveToPasswordManager) cleanEmail to password else null
                            ),
                            snackbarMessage = "Account created & synced with muscletonik.com!"
                        )
                    }
                    syncProfileRoleFromServer()
                    syncOrdersFromVps()
                } else {
                    val errRaw = withContext(Dispatchers.IO) { response.errorBody()?.string() }
                    val fallback = when (response.code()) {
                        409 -> "An account with this email or mobile already exists on muscletonik.com."
                        else -> "Registration failed (HTTP ${response.code()})."
                    }
                    setAuthError(MuscleTonikJson.parseApiErrorMessage(errRaw, fallback))
                }
            } catch (_: Exception) {
                setAuthError("Unable to reach api.muscletonik.com for registration. Check your internet.")
            }
        }
    }

    fun requestOtp(rawIdentifier: String, fullName: String = "") {
        val trimmed = rawIdentifier.trim()
        val isEmail = trimmed.contains("@") && trimmed.contains(".")
        val digitsOnly = trimmed.filter { it.isDigit() }
        val cleanId = if (isEmail) trimmed else digitsOnly
        if (!isEmail && digitsOnly.length != 10) {
            setAuthError("Enter a valid 10-digit mobile number or email address.")
            return
        }
        viewModelScope.launch {
            localInputs.update {
                it.copy(authUi = it.authUi.copy(isLoading = true, errorMessage = null, statusNotice = null))
            }
            try {
                val response = withContext(Dispatchers.IO) {
                    apiService.requestOtp(SendOtpRequest(identifier = cleanId, name = fullName.trim()))
                }
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    val devHint = body.devCode?.takeIf { it.isNotBlank() }?.let { " (Code: $it)" }.orEmpty()
                    localInputs.update {
                        it.copy(
                            authUi = it.authUi.copy(
                                isLoading = false,
                                otpSentToPhone = cleanId,
                                otpPurpose = body.purpose.ifBlank { "login" },
                                otpDevCode = body.devCode,
                                statusNotice = (body.message.ifBlank { "6-digit verification code sent to $cleanId" }) + devHint
                            )
                        )
                    }
                } else {
                    val errRaw = withContext(Dispatchers.IO) { response.errorBody()?.string() }
                    val errJson = runCatching { if (!errRaw.isNullOrBlank()) JSONObject(errRaw) else null }.getOrNull()
                    val devCodeFromErr = errJson?.optString("devCode").orEmpty().takeIf { it.isNotBlank() && it != "null" }
                    val purposeFromErr = errJson?.optString("purpose").orEmpty().ifBlank { "login" }
                    val msgFromErr = MuscleTonikJson.parseApiErrorMessage(
                        errRaw,
                        "Could not send OTP (HTTP ${response.code()})."
                    )

                    // Mirror live muscletonik.com/js/auth.js: if server returns 502 with devCode, let shopper continue
                    if (!devCodeFromErr.isNullOrBlank()) {
                        localInputs.update {
                            it.copy(
                                authUi = it.authUi.copy(
                                    isLoading = false,
                                    otpSentToPhone = cleanId,
                                    otpPurpose = purposeFromErr,
                                    otpDevCode = devCodeFromErr,
                                    statusNotice = "Verification code ready for $cleanId (Code: $devCodeFromErr)"
                                )
                            )
                        }
                    } else {
                        val friendly = when {
                            !isEmail && msgFromErr.contains("email", ignoreCase = true) ->
                                "Mobile SMS OTP is paused on the server. Enter your email above, or tap 'Sync Saved Login from Web' on the Login tab."
                            response.code() == 502 ->
                                "Your email was accepted, but the muscletonik.com mail server could not deliver the OTP email right now (HTTP 502). Please check the server's SMTP/email settings, or switch to the Login tab to sign in with your password or saved web login."
                            else -> msgFromErr
                        }
                        setAuthError(friendly)
                    }
                }
            } catch (_: Exception) {
                setAuthError("Unable to reach api.muscletonik.com to send OTP. Check your connection.")
            }
        }
    }

    fun verifyOtp(rawIdentifier: String, otp: String, fullName: String = "") {
        val trimmed = rawIdentifier.trim()
        val cleanId = if (trimmed.contains("@")) trimmed else trimmed.filter { it.isDigit() }
        val cleanOtp = otp.filter { it.isDigit() }
        if (cleanOtp.length != 6) {
            setAuthError("Enter the 6-digit verification code.")
            return
        }
        if (localInputs.value.authUi.otpPurpose == "signup" && fullName.trim().length < 2) {
            setAuthError("Enter your full name to finish creating your account.")
            return
        }
        viewModelScope.launch {
            localInputs.update {
                it.copy(authUi = it.authUi.copy(isLoading = true, errorMessage = null))
            }
            try {
                val response = withContext(Dispatchers.IO) {
                    apiService.verifyOtp(VerifyOtpRequest(identifier = cleanId, code = cleanOtp, name = fullName.trim()))
                }
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val u = body.user
                    val hasCookies = cookieJar.hasActiveCookies()
                    val hasCred = body.resolvedAccessToken.isNotBlank() || hasCookies || u != null
                    sessionStore.saveAuthenticatedSession(
                        accessToken = body.resolvedAccessToken,
                        refreshToken = body.resolvedRefreshToken,
                        isVpsVerified = hasCred,
                        hasCookieSession = hasCookies || u != null,
                        role = UserRole.fromApi(u?.role),
                        permissions = u?.permissions?.toSet() ?: emptySet(),
                        email = u?.email?.ifBlank { if (cleanId.contains("@")) cleanId else "" } ?: "",
                        fullName = u?.resolvedName?.ifBlank { fullName.trim().ifBlank { "Muscle Tonik Member" } } ?: "Muscle Tonik Member",
                        phone = u?.phone?.ifBlank { if (!cleanId.contains("@")) cleanId else "" } ?: "",
                        memberId = u?.memberId?.ifBlank { u.id.ifBlank { u.mongoId } }.orEmpty(),
                        passToken = u?.passToken,
                        tier = u?.tier ?: "Member",
                        rewardPoints = u?.rewardPoints ?: 0
                    )
                    localInputs.update {
                        it.copy(
                            authUi = AuthUiState(isSheetOpen = false),
                            snackbarMessage = "OTP verified • Logged into muscletonik.com"
                        )
                    }
                    syncProfileRoleFromServer()
                    syncOrdersFromVps()
                    refreshMemberPass()
                } else {
                    val errRaw = withContext(Dispatchers.IO) { response.errorBody()?.string() }
                    setAuthError(
                        MuscleTonikJson.parseApiErrorMessage(errRaw, "Invalid or expired OTP code.")
                    )
                }
            } catch (_: Exception) {
                setAuthError("Unable to reach api.muscletonik.com to verify OTP.")
            }
        }
    }

    fun requestPasswordReset(identifier: String) {
        val cleanId = identifier.trim()
        if (cleanId.length < 4) {
            setAuthError("Enter your registered mobile number or email address.")
            return
        }
        viewModelScope.launch {
            localInputs.update {
                it.copy(authUi = it.authUi.copy(isLoading = true, errorMessage = null, statusNotice = null))
            }
            try {
                // Step 1: Lookup account & available OTP channels (SMS / Email) on live server
                val lookupResp = withContext(Dispatchers.IO) {
                    apiService.forgotPasswordLookup(ForgotPasswordLookupRequest(identifier = cleanId))
                }
                if (!lookupResp.isSuccessful || lookupResp.body() == null) {
                    val errRaw = withContext(Dispatchers.IO) { lookupResp.errorBody()?.string() }
                    setAuthError(
                        MuscleTonikJson.parseApiErrorMessage(
                            errRaw,
                            "We could not find an account with that mobile number or email."
                        )
                    )
                    return@launch
                }
                val channels = lookupResp.body()!!.channels
                val preferred = channels.firstOrNull { it.id.equals("sms", ignoreCase = true) }
                    ?: channels.firstOrNull()
                val channelId = preferred?.id ?: if (cleanId.contains("@")) "email" else "sms"

                // Step 2: Request the password-reset OTP on the chosen channel
                val otpResp = withContext(Dispatchers.IO) {
                    apiService.forgotPasswordSendOtp(
                        ForgotPasswordOtpRequest(identifier = cleanId, channel = channelId)
                    )
                }
                val otpBody = otpResp.body()
                if (otpResp.isSuccessful && otpBody != null) {
                    val dest = otpBody.destination.ifBlank { preferred?.destination.orEmpty().ifBlank { cleanId } }
                    val devHint = otpBody.devCode?.takeIf { it.isNotBlank() }?.let { " (Code: $it)" }.orEmpty()
                    localInputs.update {
                        it.copy(
                            authUi = it.authUi.copy(
                                isLoading = false,
                                forgotStep = 2,
                                forgotIdentifier = cleanId,
                                forgotChannel = channelId,
                                forgotDestination = dest,
                                statusNotice = "Verification code sent to $dest.$devHint"
                            )
                        )
                    }
                } else {
                    val errRaw = withContext(Dispatchers.IO) { otpResp.errorBody()?.string() }
                    val errJson = runCatching { if (!errRaw.isNullOrBlank()) JSONObject(errRaw) else null }.getOrNull()
                    val devCodeFromErr = errJson?.optString("devCode").orEmpty().takeIf { it.isNotBlank() && it != "null" }
                    val destFromErr = errJson?.optString("destination").orEmpty().ifBlank { preferred?.destination.orEmpty().ifBlank { cleanId } }
                    if (!devCodeFromErr.isNullOrBlank()) {
                        localInputs.update {
                            it.copy(
                                authUi = it.authUi.copy(
                                    isLoading = false,
                                    forgotStep = 2,
                                    forgotIdentifier = cleanId,
                                    forgotChannel = channelId,
                                    forgotDestination = destFromErr,
                                    statusNotice = "Verification code ready for $destFromErr (Code: $devCodeFromErr)"
                                )
                            )
                        }
                    } else {
                        val fallbackMsg = if (otpResp.code() == 502) {
                            "The muscletonik.com mail server could not deliver the reset email right now (HTTP 502). Please check the server's SMTP mail settings."
                        } else {
                            "Could not send password reset code (HTTP ${otpResp.code()})."
                        }
                        setAuthError(MuscleTonikJson.parseApiErrorMessage(errRaw, fallbackMsg))
                    }
                }
            } catch (_: Exception) {
                setAuthError("Unable to reach api.muscletonik.com for password reset.")
            }
        }
    }

    fun verifyPasswordResetOtp(code: String) {
        val cleanCode = code.filter { it.isDigit() }
        val identifier = localInputs.value.authUi.forgotIdentifier
        if (cleanCode.length != 6) {
            setAuthError("Enter the 6-digit verification code.")
            return
        }
        viewModelScope.launch {
            localInputs.update {
                it.copy(authUi = it.authUi.copy(isLoading = true, errorMessage = null))
            }
            try {
                val resp = withContext(Dispatchers.IO) {
                    apiService.forgotPasswordVerifyOtp(
                        ForgotPasswordVerifyRequest(identifier = identifier, code = cleanCode)
                    )
                }
                val body = resp.body()
                if (resp.isSuccessful && body != null && body.resetToken.isNotBlank()) {
                    localInputs.update {
                        it.copy(
                            authUi = it.authUi.copy(
                                isLoading = false,
                                forgotStep = 3,
                                forgotResetToken = body.resetToken,
                                statusNotice = "Code verified. Choose a new password below."
                            )
                        )
                    }
                } else {
                    val errRaw = withContext(Dispatchers.IO) { resp.errorBody()?.string() }
                    setAuthError(
                        MuscleTonikJson.parseApiErrorMessage(errRaw, "Invalid or expired verification code.")
                    )
                }
            } catch (_: Exception) {
                setAuthError("Unable to verify reset code with api.muscletonik.com.")
            }
        }
    }

    fun confirmPasswordReset(newPassword: String, confirmPassword: String) {
        val token = localInputs.value.authUi.forgotResetToken.orEmpty()
        if (token.isBlank()) {
            setAuthError("Your reset session expired. Please request a new code.")
            return
        }
        if (newPassword != confirmPassword) {
            setAuthError("Passwords do not match.")
            return
        }
        if (newPassword.length < 8 || !newPassword.any { it.isLetter() } || !newPassword.any { it.isDigit() }) {
            setAuthError("Use at least 8 characters with both letters and numbers.")
            return
        }
        viewModelScope.launch {
            localInputs.update {
                it.copy(authUi = it.authUi.copy(isLoading = true, errorMessage = null, statusNotice = null))
            }
            try {
                val resp = withContext(Dispatchers.IO) {
                    apiService.resetPassword(ResetPasswordRequest(token = token, password = newPassword))
                }
                if (resp.isSuccessful) {
                    localInputs.update {
                        it.copy(
                            authUi = AuthUiState(
                                isSheetOpen = true,
                                statusNotice = resp.body()?.message?.ifBlank {
                                    "Password updated on muscletonik.com! You can now sign in."
                                } ?: "Password updated on muscletonik.com! You can now sign in."
                            )
                        )
                    }
                } else {
                    val errRaw = withContext(Dispatchers.IO) { resp.errorBody()?.string() }
                    setAuthError(MuscleTonikJson.parseApiErrorMessage(errRaw, "Password reset failed."))
                }
            } catch (_: Exception) {
                setAuthError("Unable to update password on api.muscletonik.com.")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { apiService.logout() }
            } catch (_: Exception) {
                // Always complete local secure sign-out even if network is offline
            }
            cookieJar.clearAll()
            sessionStore.signOut()
            localInputs.update { it.copy(isAdminModeOpen = false) }
            showMessage("Signed out securely")
        }
    }

    private fun setAuthError(message: String) {
        localInputs.update {
            it.copy(authUi = it.authUi.copy(isLoading = false, errorMessage = message))
        }
    }

    fun updateDeliveryPincode(rawPin: String) {
        val digits = rawPin.filter { it.isDigit() }.take(6)
        viewModelScope.launch {
            sessionStore.updatePincode(digits)
        }
    }

    // Server-side coupon validation (never applies an unverified discount)
    fun validateCoupon(rawCode: String) {
        val code = rawCode.trim().uppercase()
        if (code.isEmpty()) {
            localInputs.update { it.copy(couponState = CouponValidationState()) }
            return
        }
        val subtotal = uiState.value.cartSubtotalInr
        viewModelScope.launch {
            localInputs.update {
                it.copy(couponState = CouponValidationState(code = code, isValidating = true))
            }
            try {
                val resp = withContext(Dispatchers.IO) {
                    apiService.validateCoupon(CouponValidateRequest(code = code, subtotalInr = subtotal))
                }
                val body = resp.body()
                if (resp.isSuccessful && body != null && body.valid) {
                    localInputs.update {
                        it.copy(
                            couponState = CouponValidationState(
                                code = body.code.ifBlank { code },
                                discountInr = body.resolvedDiscountInr.coerceAtLeast(0),
                                isValidating = false,
                                isServerVerified = true,
                                message = body.message.ifBlank { "Coupon $code verified by muscletonik.com!" }
                            ),
                            snackbarMessage = "Coupon $code verified"
                        )
                    }
                } else {
                    val reason = when {
                        body?.message?.isNotBlank() == true -> body.message
                        resp.code() == 404 -> "Coupon validation endpoint /api/v1/coupons/validate is not active on the server yet."
                        else -> "Coupon $code is not eligible for this order (HTTP ${resp.code()})."
                    }
                    localInputs.update {
                        it.copy(
                            couponState = CouponValidationState(
                                code = null,
                                discountInr = 0,
                                isValidating = false,
                                isServerVerified = false,
                                message = reason
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                localInputs.update {
                    it.copy(
                        couponState = CouponValidationState(
                            code = null,
                            discountInr = 0,
                            isValidating = false,
                            isServerVerified = false,
                            message = "Could not reach muscletonik.com to verify $code. Discounts require live server validation."
                        )
                    )
                }
            }
        }
    }

    fun clearCoupon() {
        localInputs.update { it.copy(couponState = CouponValidationState()) }
    }

    fun syncOrdersFromVps() {
        viewModelScope.launch {
            try {
                val resp = withContext(Dispatchers.IO) { apiService.getOrders() }
                val raw = withContext(Dispatchers.IO) { resp.body()?.string() }
                val list = if (resp.isSuccessful && !raw.isNullOrBlank()) {
                    MuscleTonikJson.parseFlexibleList<RemoteOrderTrackResponse>(raw, "orders")
                } else emptyList()
                if (list.isNotEmpty()) {
                    val latest = list.first()
                    localInputs.update {
                        it.copy(
                            trackedOrder = TrackedOrderStatus(
                                orderNumber = latest.resolvedOrderNumber,
                                statusLabel = latest.status,
                                currentStep = latest.stepIndex.coerceIn(0, 3),
                                estimatedDelivery = latest.estimatedDelivery,
                                detailNote = latest.courierNote,
                                courierName = latest.courierName,
                                trackingNumber = latest.trackingNumber,
                                updatedAtLabel = latest.updatedAt,
                                sourceLabel = "Synced live from muscletonik.com"
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                // Local orders remain available
            }
        }
    }

    fun trackOrderById(rawOrderId: String) {
        val orderNum = rawOrderId.trim().uppercase()
        if (orderNum.length < 4) {
            showMessage("Enter a valid Order ID (e.g. MT-123456)")
            return
        }
        viewModelScope.launch {
            localInputs.update { it.copy(isTrackingLoading = true) }
            val remoteTrack = try {
                val resp = withContext(Dispatchers.IO) {
                    apiService.trackOrder(orderNum)
                }
                if (resp.isSuccessful && resp.body() != null) {
                    val b = resp.body()!!
                    TrackedOrderStatus(
                        orderNumber = b.orderNumber,
                        statusLabel = b.status,
                        currentStep = b.stepIndex.coerceIn(0, 3),
                        estimatedDelivery = b.estimatedDelivery,
                        detailNote = b.courierNote,
                        courierName = b.courierName,
                        trackingNumber = b.trackingNumber,
                        updatedAtLabel = b.updatedAt,
                        sourceLabel = "Live from muscletonik.com API"
                    )
                } else null
            } catch (_: Exception) {
                null
            }

            if (remoteTrack != null) {
                localInputs.update {
                    it.copy(isTrackingLoading = false, trackedOrder = remoteTrack)
                }
                return@launch
            }

            val localMatch = uiState.value.orders.firstOrNull {
                it.orderNumber.equals(orderNum, ignoreCase = true)
            }
            if (localMatch != null) {
                localInputs.update {
                    it.copy(
                        isTrackingLoading = false,
                        trackedOrder = TrackedOrderStatus(
                            orderNumber = localMatch.orderNumber,
                            statusLabel = localMatch.status,
                            currentStep = 0,
                            estimatedDelivery = "Awaiting live courier scan",
                            detailNote = "${localMatch.paymentMethod} • ${localMatch.deliveryCity}",
                            sourceLabel = "Cached Order Record"
                        )
                    )
                }
            } else {
                localInputs.update {
                    it.copy(
                        isTrackingLoading = false,
                        trackedOrder = null,
                        snackbarMessage = "Order $orderNum not found on muscletonik.com or locally."
                    )
                }
            }
        }
    }

    /**
     * Authenticity Seal Verification — strictly backend-authoritative.
     * Never displays a fake verified badge without a real backend confirmation.
     */
    suspend fun verifyBatchSeal(rawCode: String): SealVerificationResult {
        val code = rawCode.trim().uppercase()
        if (code.length < 4) {
            return SealVerificationResult(
                isAuthentic = false,
                batchCode = code,
                message = "Enter a valid product batch or authenticity seal code (4+ characters)."
            )
        }
        return try {
            val resp = withContext(Dispatchers.IO) {
                apiService.verifySeal(SealVerifyRequest(batchCode = code))
            }
            val body = resp.body()
            if (resp.isSuccessful && body != null) {
                SealVerificationResult(
                    isAuthentic = body.authentic,
                    batchCode = code,
                    productName = body.productName,
                    batchDetails = body.batchInfo,
                    verifiedAt = body.verifiedAt,
                    message = body.message.ifBlank {
                        if (body.authentic) "Verified authentic by muscletonik.com."
                        else "This code could not be verified in the Muscle Tonik registry."
                    }
                )
            } else {
                SealVerificationResult(
                    isAuthentic = false,
                    isServerError = true,
                    batchCode = code,
                    message = if (resp.code() == 404) {
                        "Live seal verification route /api/v1/verify-seal is not mounted on muscletonik.com yet. Status cannot be verified offline."
                    } else {
                        "Verification service returned HTTP ${resp.code()}. Please retry shortly."
                    }
                )
            }
        } catch (_: Exception) {
            SealVerificationResult(
                isAuthentic = false,
                isServerError = true,
                batchCode = code,
                message = "Unable to connect to https://muscletonik.com/api/v1/verify-seal. Authenticity status is only shown after live server verification."
            )
        }
    }

    fun addToCart(
        product: Product,
        variant: String = product.defaultFlavor,
        quantity: Int = 1,
        openCartCheckout: Boolean = false
    ) {
        viewModelScope.launch {
            repository.addToCart(product.id, variant, quantity)
            localInputs.update {
                it.copy(
                    currentTab = if (openCartCheckout) AppTab.CART else it.currentTab,
                    selectedProductId = if (openCartCheckout) null else it.selectedProductId,
                    openCheckoutStep = if (openCartCheckout) true else it.openCheckoutStep,
                    couponState = CouponValidationState(),
                    snackbarMessage = if (openCartCheckout) {
                        "Ready to checkout ${product.name}"
                    } else {
                        "${product.name} added to cart"
                    }
                )
            }
        }
    }

    fun updateCartQuantity(key: String, newQty: Int) {
        viewModelScope.launch {
            repository.updateCartQuantity(key, newQty)
            localInputs.update { it.copy(couponState = CouponValidationState()) }
        }
    }

    fun removeCartItem(key: String) {
        viewModelScope.launch {
            repository.removeCartItem(key)
            localInputs.update { it.copy(couponState = CouponValidationState()) }
        }
    }

    fun toggleFavorite(productId: String) {
        val isFav = productId in uiState.value.favoriteIds
        viewModelScope.launch {
            repository.toggleFavorite(productId, isFav)
            showMessage(if (isFav) "Removed from wishlist" else "Saved to wishlist")
        }
    }

    fun toggleIntakeSlot(slotId: String) {
        val currentlyCompleted = slotId in uiState.value.completedIntakeSlotIds
        viewModelScope.launch {
            repository.setIntakeCompleted(slotId, !currentlyCompleted)
        }
    }

    fun selectPaymentMethod(method: String) {
        if (method == "Cash on Delivery" && !uiState.value.pincodeCheck.isPunjabCodEligible) {
            showMessage("Preliminary check: COD is available for Punjab PIN codes (140xxx–160xxx). Backend confirms final eligibility.")
            return
        }
        localInputs.update { it.copy(selectedPaymentMethod = method) }
    }

    fun placeOrder(form: CheckoutFormInput) {
        val snapshot = uiState.value
        if (snapshot.isPlacingOrder || snapshot.cartLines.isEmpty()) return

        val cleanName = form.fullName.trim()
        val cleanPhone = form.phone.filter { it.isDigit() }
        val cleanEmail = form.email.trim()
        val cleanAddress = form.addressLine.trim()
        val cleanCity = form.city.trim()
        val cleanState = form.state.trim()
        val pinCheck = PincodeValidator.evaluate(form.pincode)

        if (cleanName.length < 2) {
            showMessage("Enter recipient full name")
            return
        }
        if (cleanPhone.length < 10) {
            showMessage("Enter a valid 10-digit mobile number")
            return
        }
        if (cleanAddress.length < 5 || cleanCity.length < 2) {
            showMessage("Enter your complete shipping address and city")
            return
        }
        if (!pinCheck.isValid) {
            showMessage("Enter a valid 6-digit Indian PIN code")
            return
        }

        val idempotencyKey = UUID.randomUUID().toString()
        val summary = snapshot.cartLines.joinToString(", ") { line ->
            "${line.entity.quantity}x ${line.product.name} (${line.entity.flavor})"
        }
        val orderItems = snapshot.cartLines.map { line ->
            RemoteOrderItemDto(
                productId = line.product.id,
                variant = line.entity.flavor,
                quantity = line.entity.quantity
            )
        }

        viewModelScope.launch {
            localInputs.update { it.copy(isPlacingOrder = true) }
            sessionStore.updateProfile(
                fullName = cleanName,
                phone = cleanPhone,
                email = cleanEmail,
                addressLine = cleanAddress,
                city = cleanCity,
                state = cleanState.ifBlank { "Punjab" },
                pincode = pinCheck.pincode
            )

            try {
                val isCod = snapshot.selectedPaymentMethod == "Cash on Delivery"
                val promoCode = if (snapshot.couponState.isServerVerified) snapshot.couponState.code else null

                val sessionResp = try {
                    withContext(Dispatchers.IO) {
                        apiService.createCheckoutSession(
                            CheckoutSessionRequest(
                                items = orderItems,
                                pincode = pinCheck.pincode,
                                paymentMethod = snapshot.selectedPaymentMethod,
                                promoCode = promoCode
                            )
                        )
                    }
                } catch (_: Exception) {
                    null
                }
                val sessionId = sessionResp?.body()?.sessionId?.takeIf { it.isNotBlank() }

                val orderRequest = RemoteOrderRequest(
                    idempotencyKey = idempotencyKey,
                    sessionId = sessionId,
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    customerEmail = cleanEmail,
                    items = orderItems,
                    paymentMethod = snapshot.selectedPaymentMethod,
                    deliveryAddress = cleanAddress,
                    city = cleanCity,
                    state = cleanState.ifBlank { "Punjab" },
                    pincode = pinCheck.pincode,
                    promoCode = promoCode
                )

                val resp = withContext(Dispatchers.IO) {
                    if (isCod) {
                        apiService.createCodOrder(idempotencyKey = idempotencyKey, request = orderRequest)
                    } else {
                        apiService.createOrder(idempotencyKey = idempotencyKey, request = orderRequest)
                    }
                }
                val body = resp.body()
                if (resp.isSuccessful && body != null) {
                    val authoritativeTotal = body.resolvedTotalInr ?: snapshot.cartGrandTotalInr
                    val orderNum = body.resolvedOrderNumber.ifBlank { "MT-${System.currentTimeMillis() % 1000000}" }
                    repository.placeOrder(
                        OrderEntity(
                            orderNumber = orderNum,
                            itemsSummary = body.itemsSummary ?: summary,
                            itemCount = snapshot.cartItemCount,
                            totalInr = authoritativeTotal,
                            paymentMethod = body.paymentMethod ?: snapshot.selectedPaymentMethod,
                            status = body.status.ifBlank { "Order Placed" },
                            deliveryCity = body.deliveryCity ?: "$cleanCity (${pinCheck.pincode})"
                        )
                    )
                    localInputs.update {
                        it.copy(
                            isPlacingOrder = false,
                            openCheckoutStep = false,
                            couponState = CouponValidationState(),
                            trackedOrder = TrackedOrderStatus(
                                orderNumber = orderNum,
                                statusLabel = body.status.ifBlank { "Order Placed" },
                                currentStep = body.stepIndex.coerceIn(0, 3),
                                estimatedDelivery = body.estimatedDelivery.ifBlank { pinCheck.etaLabel },
                                detailNote = body.courierNote,
                                courierName = body.courierName,
                                trackingNumber = body.trackingNumber,
                                updatedAtLabel = body.updatedAt,
                                sourceLabel = "Confirmed by muscletonik.com"
                            ),
                            snackbarMessage = "Order $orderNum confirmed by muscletonik.com!"
                        )
                    }
                } else {
                    localInputs.update {
                        it.copy(
                            isPlacingOrder = false,
                            snackbarMessage = "Could not place order (HTTP ${resp.code()}). Please verify details and retry."
                        )
                    }
                }
            } catch (_: Exception) {
                localInputs.update {
                    it.copy(
                        isPlacingOrder = false,
                        snackbarMessage = "Could not reach https://muscletonik.com/api/checkout. Your cart is safely saved — retry shortly."
                    )
                }
            }
        }
    }

    fun refreshMemberPass() {
        viewModelScope.launch {
            var tokenUpdated = false
            if (uiState.value.memberProfile.isSignedIn) {
                try {
                    val resp = withContext(Dispatchers.IO) { apiService.getMemberPass() }
                    val token = resp.body()?.passToken
                    if (resp.isSuccessful && !token.isNullOrBlank()) {
                        sessionStore.savePassToken(token)
                        tokenUpdated = true
                    }
                } catch (_: Exception) {
                    // Preserve existing opaque token if offline
                }
            }
            localInputs.update {
                it.copy(
                    passRemainingSeconds = 9 * 3600 + 59 * 60 + 59,
                    passSeedNonce = it.passSeedNonce + 1,
                    snackbarMessage = if (tokenUpdated) {
                        "Member pass token refreshed from muscletonik.com"
                    } else if (!uiState.value.memberProfile.isSignedIn) {
                        "Sign in to sync your live backend QR pass token"
                    } else {
                        "Pass timer refreshed"
                    }
                )
            }
        }
    }

    fun updateMemberProfile(
        fullName: String,
        phone: String,
        email: String,
        addressLine: String,
        city: String,
        state: String,
        pincode: String
    ) {
        val current = uiState.value.memberProfile
        val cleanName = fullName.trim().ifEmpty { current.fullName }
        val cleanPhone = phone.trim().ifEmpty { current.phone }
        val cleanEmail = email.trim().ifEmpty { current.email }
        val cleanAddr = addressLine.trim().ifEmpty { current.addressLine }
        val cleanCity = city.trim().ifEmpty { current.city }
        val cleanState = state.trim().ifEmpty { current.state }
        val cleanPin = pincode.filter { it.isDigit() }.take(6).ifEmpty { current.pincode }

        viewModelScope.launch {
            sessionStore.updateProfile(
                fullName = cleanName,
                phone = cleanPhone,
                email = cleanEmail,
                addressLine = cleanAddr,
                city = cleanCity,
                state = cleanState,
                pincode = cleanPin
            )
            var remoteSynced = false
            if (current.isSignedIn) {
                try {
                    val profileResp = withContext(Dispatchers.IO) {
                        apiService.updateProfile(
                            UpdateProfileRequest(
                                name = cleanName,
                                email = cleanEmail,
                                phone = cleanPhone,
                                addressLine = cleanAddr,
                                city = cleanCity,
                                state = cleanState,
                                pincode = cleanPin
                            )
                        )
                    }
                    remoteSynced = profileResp.isSuccessful
                } catch (_: Exception) {
                    remoteSynced = false
                }
            }
            showMessage(
                if (remoteSynced) "Profile & address synced with muscletonik.com"
                else "Saved address & member details updated"
            )
        }
    }

    fun verifyCheckoutPayment(
        orderNumber: String,
        gatewayOrderId: String,
        gatewayPaymentId: String,
        gatewaySignature: String
    ) {
        viewModelScope.launch {
            try {
                val resp = withContext(Dispatchers.IO) {
                    apiService.verifyCheckoutPayment(
                        CheckoutVerifyRequest(
                            orderNumber = orderNumber,
                            gatewayOrderId = gatewayOrderId,
                            gatewayPaymentId = gatewayPaymentId,
                            gatewaySignature = gatewaySignature
                        )
                    )
                }
                val body = resp.body()
                if (resp.isSuccessful && body != null) {
                    localInputs.update {
                        it.copy(
                            trackedOrder = TrackedOrderStatus(
                                orderNumber = body.orderNumber,
                                statusLabel = body.status,
                                currentStep = body.stepIndex.coerceIn(0, 3),
                                estimatedDelivery = body.estimatedDelivery,
                                detailNote = body.courierNote,
                                courierName = body.courierName,
                                trackingNumber = body.trackingNumber,
                                updatedAtLabel = body.updatedAt,
                                sourceLabel = "Payment verified by muscletonik.com"
                            ),
                            snackbarMessage = "Payment verified for order ${body.orderNumber}"
                        )
                    }
                } else {
                    showMessage("Payment verification pending server confirmation (HTTP ${resp.code()}).")
                }
            } catch (_: Exception) {
                showMessage("Unable to verify payment with muscletonik.com.")
            }
        }
    }

    fun submitOrderFeedback(orderNumber: String, rating: Int, comment: String) {
        if (orderNumber.isBlank() || rating !in 1..5) return
        viewModelScope.launch {
            try {
                val resp = withContext(Dispatchers.IO) {
                    apiService.submitOrderFeedback(
                        orderNumber = orderNumber,
                        request = OrderFeedbackRequest(rating = rating, comment = comment.trim())
                    )
                }
                if (resp.isSuccessful) {
                    showMessage("Thank you! Feedback submitted for $orderNumber.")
                } else {
                    showMessage("Could not submit feedback (HTTP ${resp.code()}).")
                }
            } catch (_: Exception) {
                showMessage("Unable to reach orders feedback API.")
            }
        }
    }

    fun showMessage(message: String) {
        localInputs.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        localInputs.update { it.copy(snackbarMessage = null) }
    }
}
