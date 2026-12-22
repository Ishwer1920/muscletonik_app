package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SessionStore
import com.example.data.UserRole
import com.example.data.normalizeMediaUrl
import com.example.network.AdminAlertDto
import com.example.network.AdminBannerUpsertRequest
import com.example.network.AdminBroadcastRequest
import com.example.network.AdminCouponDto
import com.example.network.AdminCouponUpsertRequest
import com.example.network.AdminCustomerDto
import com.example.network.AdminDashboardResponse
import com.example.network.AdminOrderDto
import com.example.network.AdminOrderStatusUpdateRequest
import com.example.network.AdminProductStatusRequest
import com.example.network.AdminProductUpsertRequest
import com.example.network.AdminStockAdjustRequest
import com.example.network.AdminToggleRequest
import com.example.network.MuscleTonikJson
import com.example.network.MuscleTonikNetwork
import com.example.network.PersistentCookieJar
import com.example.network.RemoteBannerDto
import com.example.network.RemoteLookupItemDto
import com.example.network.RemoteProductDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray

enum class AdminSectionTab(val label: String) {
    OVERVIEW("Dashboard"),
    PRODUCTS("Products"),
    ORDERS("Orders"),
    MARKETING("Banners"),
    OPS("Coupons & Alerts")
}

data class AdminDashboardUiState(
    val activeTab: AdminSectionTab = AdminSectionTab.OVERVIEW,
    val isVerifyingAuth: Boolean = false,
    val isServerAuthorized: Boolean = false,
    val verifiedRole: UserRole = UserRole.CUSTOMER,
    val verifiedPermissions: Set<String> = emptySet(),
    val authError: String? = null,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val dashboard: AdminDashboardResponse? = null,
    val brands: List<RemoteLookupItemDto> = emptyList(),
    val categories: List<RemoteLookupItemDto> = emptyList(),
    val products: List<RemoteProductDto> = emptyList(),
    val orders: List<AdminOrderDto> = emptyList(),
    val banners: List<RemoteBannerDto> = emptyList(),
    val customers: List<AdminCustomerDto> = emptyList(),
    val coupons: List<AdminCouponDto> = emptyList(),
    val alerts: List<AdminAlertDto> = emptyList(),
    val statusBanner: String? = null
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionStore = SessionStore(application)
    private val cookieJar = PersistentCookieJar.getInstance(sessionStore)
    private val adminApi = MuscleTonikNetwork.createAdminService(
        cookieJar = cookieJar,
        tokenProvider = { sessionStore.getAccessToken() },
        refreshTokenProvider = { sessionStore.getRefreshToken() },
        onTokensRefreshed = { access, refresh -> sessionStore.updateTokens(access, refresh) },
        onUnauthorized = {
            _uiState.update {
                it.copy(
                    isServerAuthorized = false,
                    authError = "Admin session expired. Sign in again with an authorized admin/staff account."
                )
            }
        }
    )

    private val _uiState = MutableStateFlow(AdminDashboardUiState())
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    fun selectTab(tab: AdminSectionTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    /**
     * Always requires fresh server-side RBAC authorization via GET admin/me before rendering admin controls.
     */
    fun verifyAndLoadAll() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isVerifyingAuth = true,
                    authError = null,
                    statusBanner = null
                )
            }
            try {
                val resp = withContext(Dispatchers.IO) { adminApi.verifyAdminSession() }
                val body = resp.body()
                if (resp.isSuccessful && body != null && body.authorized) {
                    val role = UserRole.fromApi(body.resolvedRole)
                    if (!role.isAdminRole) {
                        _uiState.update {
                            it.copy(
                                isVerifyingAuth = false,
                                isServerAuthorized = false,
                                authError = "Access denied: CUSTOMER accounts cannot access administrative controls."
                            )
                        }
                        return@launch
                    }
                    _uiState.update {
                        it.copy(
                            isVerifyingAuth = false,
                            isServerAuthorized = true,
                            verifiedRole = role,
                            verifiedPermissions = body.resolvedPermissions.toSet()
                        )
                    }
                    refreshAdminData()
                } else {
                    val message = when (resp.code()) {
                        401 -> "Authentication required. Sign in with your Muscle Tonik admin/staff account."
                        403 -> "Access denied by server (HTTP 403). Your account lacks administrator permissions."
                        else -> "Server authorization failed (HTTP ${resp.code()})."
                    }
                    _uiState.update {
                        it.copy(
                            isVerifyingAuth = false,
                            isServerAuthorized = false,
                            authError = message
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isVerifyingAuth = false,
                        isServerAuthorized = false,
                        authError = "Cannot reach api.muscletonik.com/api/admin/me. Live server authorization is required."
                    )
                }
            }
        }
    }

    fun refreshAdminData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val statsResp = withContext(Dispatchers.IO) { runCatching { adminApi.getStats() }.getOrNull() }
                val analyticsResp = withContext(Dispatchers.IO) { runCatching { adminApi.getAnalytics() }.getOrNull() }
                val taxonomyResp = withContext(Dispatchers.IO) { runCatching { adminApi.getTaxonomy() }.getOrNull() }
                val prodResp = withContext(Dispatchers.IO) { runCatching { adminApi.getAdminProducts() }.getOrNull() }
                val invResp = withContext(Dispatchers.IO) { runCatching { adminApi.getInventory() }.getOrNull() }
                val ordResp = withContext(Dispatchers.IO) { runCatching { adminApi.getAdminOrders() }.getOrNull() }
                val banResp = withContext(Dispatchers.IO) { runCatching { adminApi.getBanners() }.getOrNull() }
                val custResp = withContext(Dispatchers.IO) { runCatching { adminApi.getCustomers() }.getOrNull() }
                val coupResp = withContext(Dispatchers.IO) { runCatching { adminApi.getCoupons() }.getOrNull() }
                val alertsResp = withContext(Dispatchers.IO) { runCatching { adminApi.getAlerts() }.getOrNull() }

                val stats = statsResp?.body()
                val analytics = analyticsResp?.body()
                val mergedDash = if (stats != null || analytics != null) {
                    (stats ?: AdminDashboardResponse()).copy(
                        salesChart = analytics?.salesChart?.takeIf { it.isNotEmpty() }
                            ?: stats?.salesChart.orEmpty(),
                        recentTransactions = analytics?.recentTransactions?.takeIf { it.isNotEmpty() }
                            ?: stats?.recentTransactions.orEmpty()
                    )
                } else null

                val prodRaw = withContext(Dispatchers.IO) { prodResp?.body()?.string() }
                val invRaw = withContext(Dispatchers.IO) { invResp?.body()?.string() }
                val ordRaw = withContext(Dispatchers.IO) { ordResp?.body()?.string() }
                val banRaw = withContext(Dispatchers.IO) { banResp?.body()?.string() }
                val custRaw = withContext(Dispatchers.IO) { custResp?.body()?.string() }
                val coupRaw = withContext(Dispatchers.IO) { coupResp?.body()?.string() }
                val alertsRaw = withContext(Dispatchers.IO) { alertsResp?.body()?.string() }

                val productsList = MuscleTonikJson.parseFlexibleList<RemoteProductDto>(prodRaw, "products")
                    .ifEmpty { MuscleTonikJson.parseFlexibleList<RemoteProductDto>(invRaw, "inventory", "products") }
                val ordersList = MuscleTonikJson.parseFlexibleList<AdminOrderDto>(ordRaw, "orders")
                val bannersList = MuscleTonikJson.parseFlexibleList<RemoteBannerDto>(banRaw, "banners")
                val customersList = MuscleTonikJson.parseFlexibleList<AdminCustomerDto>(custRaw, "customers", "users")
                val couponsList = MuscleTonikJson.parseFlexibleList<AdminCouponDto>(coupRaw, "coupons")
                val alertsList = MuscleTonikJson.parseFlexibleList<AdminAlertDto>(alertsRaw, "alerts", "notifications")

                val taxonomy = taxonomyResp?.body()

                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        dashboard = mergedDash ?: state.dashboard,
                        brands = taxonomy?.brands?.takeIf { it.isNotEmpty() } ?: state.brands,
                        categories = taxonomy?.categories?.takeIf { it.isNotEmpty() } ?: state.categories,
                        products = if (productsList.isNotEmpty()) productsList else state.products,
                        orders = if (ordersList.isNotEmpty()) ordersList else state.orders,
                        banners = if (bannersList.isNotEmpty()) bannersList else state.banners,
                        customers = if (customersList.isNotEmpty()) customersList else state.customers,
                        coupons = if (couponsList.isNotEmpty()) couponsList else state.coupons,
                        alerts = if (alertsList.isNotEmpty()) alertsList else state.alerts
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusBanner = "Network error while refreshing admin data from muscletonik.com."
                    )
                }
            }
        }
    }

    fun upsertProduct(
        existingId: String?,
        request: AdminProductUpsertRequest,
        selectedImageUri: Uri?,
        onSynced: () -> Unit
    ) {
        if (request.name.isBlank() || request.price <= 0.0 || request.stock < 0) {
            _uiState.update { it.copy(statusBanner = "Provide valid product name, positive price, and non-negative stock.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val textPlain = "text/plain".toMediaType()
                fun part(value: String): RequestBody = value.toRequestBody(textPlain)

                val imageUrlsJson = JSONArray(request.images).toString()
                val fields = mutableMapOf<String, RequestBody>(
                    "name" to part(request.name.trim()),
                    "brand" to part(request.brand.trim()),
                    "category" to part(request.category.trim()),
                    "sellingPrice" to part(request.price.toInt().toString()),
                    "mrp" to part(request.oldPrice.toInt().coerceAtLeast(request.price.toInt()).toString()),
                    "stock" to part(request.stock.toString()),
                    "weight" to part(request.weight.trim()),
                    "description" to part(request.desc.trim()),
                    "shortDescription" to part(request.desc.trim().take(160)),
                    "status" to part(if (request.hidden) "archived" else "active"),
                    "featured" to part(request.featured.toString()),
                    "deal" to part(request.deal.toString()),
                    "newArrival" to part(request.newArrival.toString()),
                    "trending" to part("false"),
                    "crazyDeal" to part("false"),
                    "nearExpiry" to part("false"),
                    "imageUrls" to part(imageUrlsJson),
                    "galleryUrls" to part("[]"),
                    "weightOptions" to part("[]"),
                    "flavors" to part("[]")
                )

                val imagePart = if (selectedImageUri != null) {
                    buildImagePart(selectedImageUri, fieldName = "images")
                } else null

                val resp = withContext(Dispatchers.IO) {
                    if (existingId.isNullOrBlank()) {
                        adminApi.createProductMultipart(fields = fields, image = imagePart)
                    } else {
                        adminApi.updateProductMultipart(id = existingId, fields = fields, image = imagePart)
                    }
                }
                if (resp.isSuccessful) {
                    val savedName = resp.body()?.resolvedName?.ifBlank { request.name } ?: request.name
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            statusBanner = "Saved '$savedName' live to muscletonik.com & Android storefront!"
                        )
                    }
                    refreshAdminData()
                    onSynced()
                } else {
                    val errRaw = withContext(Dispatchers.IO) { resp.errorBody()?.string() }
                    val msg = MuscleTonikJson.parseApiErrorMessage(errRaw, "Product save rejected (HTTP ${resp.code()}).")
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            statusBanner = msg
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isSubmitting = false, statusBanner = "Could not reach api.muscletonik.com product API.")
                }
            }
        }
    }

    private suspend fun buildImagePart(uri: Uri, fieldName: String): MultipartBody.Part? {
        return withContext(Dispatchers.IO) {
            try {
                val resolver = getApplication<Application>().contentResolver
                val mime = resolver.getType(uri) ?: "image/jpeg"
                if (mime !in setOf("image/jpeg", "image/png", "image/webp")) return@withContext null
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
                if (bytes.isEmpty() || bytes.size > 5 * 1024 * 1024) return@withContext null
                val ext = when (mime) {
                    "image/png" -> "png"
                    "image/webp" -> "webp"
                    else -> "jpg"
                }
                val body = bytes.toRequestBody(mime.toMediaTypeOrNull())
                MultipartBody.Part.createFormData(fieldName, "upload_${System.currentTimeMillis()}.$ext", body)
            } catch (_: Exception) {
                null
            }
        }
    }

    private suspend fun uploadMultipartImage(uri: Uri, isBanner: Boolean): String? {
        return withContext(Dispatchers.IO) {
            try {
                val part = buildImagePart(uri, fieldName = "image") ?: return@withContext null
                val resp = if (isBanner) adminApi.uploadBannerImage(part) else adminApi.uploadProductImage(part)
                if (resp.isSuccessful) resp.body()?.resolvedUrl else null
            } catch (_: Exception) {
                null
            }
        }
    }

    fun deleteProduct(productId: String, onSynced: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val resp = withContext(Dispatchers.IO) { adminApi.archiveProduct(productId) }
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Product deleted centrally.") }
                    refreshAdminData()
                    onSynced()
                } else {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Delete failed (HTTP ${resp.code()}).") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmitting = false, statusBanner = "Network error deleting product.") }
            }
        }
    }

    fun toggleProductStatus(productId: String, active: Boolean, onSynced: () -> Unit) {
        viewModelScope.launch {
            try {
                val resp = withContext(Dispatchers.IO) {
                    adminApi.updateProductStatus(
                        id = productId,
                        request = AdminProductStatusRequest(
                            status = if (active) "active" else "hidden",
                            hidden = !active,
                            active = active
                        )
                    )
                }
                if (resp.isSuccessful) {
                    _uiState.update {
                        it.copy(statusBanner = if (active) "Product set Active." else "Product Hidden from storefront.")
                    }
                    refreshAdminData()
                    onSynced()
                } else {
                    _uiState.update { it.copy(statusBanner = "Status toggle failed (HTTP ${resp.code()}).") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(statusBanner = "Network error updating product status.") }
            }
        }
    }

    fun adjustStock(productId: String, newStock: Int, onSynced: () -> Unit) {
        if (newStock < 0) {
            _uiState.update { it.copy(statusBanner = "Negative inventory is prohibited.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val resp = withContext(Dispatchers.IO) {
                    adminApi.adjustStock(
                        productId = productId,
                        request = AdminStockAdjustRequest(stock = newStock, stockQuantity = newStock)
                    )
                }
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Inventory updated to $newStock units.") }
                    refreshAdminData()
                    onSynced()
                } else {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Stock update rejected (HTTP ${resp.code()}).") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmitting = false, statusBanner = "Network error adjusting inventory.") }
            }
        }
    }

    fun updateOrderStatus(
        orderId: String,
        newStatus: String,
        courierName: String?,
        trackingNumber: String?,
        onSynced: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val resp = withContext(Dispatchers.IO) {
                    adminApi.updateOrderStatus(
                        orderId = orderId,
                        request = AdminOrderStatusUpdateRequest(
                            status = newStatus,
                            courierName = courierName?.takeIf { it.isNotBlank() },
                            trackingNumber = trackingNumber?.takeIf { it.isNotBlank() }
                        )
                    )
                }
                if (resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            statusBanner = "Order $orderId updated to $newStatus across web & Android."
                        )
                    }
                    refreshAdminData()
                    onSynced()
                } else {
                    _uiState.update {
                        it.copy(isSubmitting = false, statusBanner = "Order update rejected (HTTP ${resp.code()}).")
                    }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmitting = false, statusBanner = "Could not update order status.") }
            }
        }
    }

    fun createBanner(request: AdminBannerUpsertRequest, selectedImageUri: Uri? = null, onSynced: () -> Unit) {
        if (request.title.isBlank() && selectedImageUri == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val uploadedUrl = if (selectedImageUri != null) {
                    normalizeMediaUrl(uploadMultipartImage(selectedImageUri, isBanner = true))
                } else request.image
                val resp = withContext(Dispatchers.IO) {
                    adminApi.createBanner(request.copy(image = uploadedUrl, imageMobile = uploadedUrl))
                }
                if (resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            statusBanner = "Promotional banner published to website & Android app."
                        )
                    }
                    refreshAdminData()
                    onSynced()
                } else {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Banner publish failed (HTTP ${resp.code()}).") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmitting = false, statusBanner = "Network error publishing banner.") }
            }
        }
    }

    fun toggleBanner(id: String, active: Boolean, onSynced: () -> Unit) {
        viewModelScope.launch {
            try {
                val resp = withContext(Dispatchers.IO) { adminApi.toggleBanner(id) }
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(statusBanner = "Banner visibility updated.") }
                    refreshAdminData()
                    onSynced()
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(statusBanner = "Network error toggling banner.") }
            }
        }
    }

    fun createCoupon(request: AdminCouponUpsertRequest) {
        if (request.code.isBlank() || request.discountValue <= 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val resp = withContext(Dispatchers.IO) { adminApi.createCoupon(request) }
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Coupon ${request.code.uppercase()} activated centrally.") }
                    refreshAdminData()
                } else {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Coupon creation failed (HTTP ${resp.code()}).") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmitting = false, statusBanner = "Network error creating coupon.") }
            }
        }
    }

    fun broadcastNotification(title: String, body: String, category: String) {
        if (title.isBlank() || body.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val resp = withContext(Dispatchers.IO) {
                    adminApi.broadcastAlert(AdminBroadcastRequest(title = title.trim(), body = body.trim(), category = category))
                }
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Customer alert published via central backend.") }
                    refreshAdminData()
                } else {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Alert rejected (HTTP ${resp.code()}).") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmitting = false, statusBanner = "Network error broadcasting alert.") }
            }
        }
    }

    fun toggleAlert(id: String, active: Boolean) {
        viewModelScope.launch {
            try {
                val resp = withContext(Dispatchers.IO) { adminApi.toggleAlert(id) }
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(statusBanner = "Alert status updated.") }
                    refreshAdminData()
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(statusBanner = "Network error toggling alert.") }
            }
        }
    }
}
