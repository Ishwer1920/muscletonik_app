package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SessionStore
import com.example.data.UserRole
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
import com.example.network.MuscleTonikNetwork
import com.example.network.RemoteBannerDto
import com.example.network.RemoteProductDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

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
    private val adminApi = MuscleTonikNetwork.createAdminService(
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
                        authError = "Cannot reach https://muscletonik.com/api/admin/me. Live server authorization is required."
                    )
                }
            }
        }
    }

    fun refreshAdminData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val statsResp = withContext(Dispatchers.IO) { adminApi.getStats() }
                val analyticsResp = withContext(Dispatchers.IO) { adminApi.getAnalytics() }
                val prodResp = withContext(Dispatchers.IO) { adminApi.getAdminProducts() }
                val invResp = withContext(Dispatchers.IO) { adminApi.getInventory() }
                val ordResp = withContext(Dispatchers.IO) { adminApi.getAdminOrders() }
                val banResp = withContext(Dispatchers.IO) { adminApi.getBanners() }
                val custResp = withContext(Dispatchers.IO) { adminApi.getCustomers() }
                val coupResp = withContext(Dispatchers.IO) { adminApi.getCoupons() }
                val alertsResp = withContext(Dispatchers.IO) { adminApi.getAlerts() }

                val stats = statsResp.body()
                val analytics = analyticsResp.body()
                val mergedDash = if (stats != null || analytics != null) {
                    (stats ?: AdminDashboardResponse()).copy(
                        salesChart = analytics?.salesChart?.takeIf { it.isNotEmpty() }
                            ?: stats?.salesChart.orEmpty(),
                        recentTransactions = analytics?.recentTransactions?.takeIf { it.isNotEmpty() }
                            ?: stats?.recentTransactions.orEmpty()
                    )
                } else null

                val productsList = prodResp.body()?.takeIf { it.isNotEmpty() }
                    ?: invResp.body().orEmpty()

                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        dashboard = mergedDash ?: state.dashboard,
                        products = if (productsList.isNotEmpty()) productsList else state.products,
                        orders = ordResp.body() ?: state.orders,
                        banners = banResp.body() ?: state.banners,
                        customers = custResp.body() ?: state.customers,
                        coupons = coupResp.body() ?: state.coupons,
                        alerts = alertsResp.body() ?: state.alerts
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
        if (request.name.isBlank() || request.priceInr <= 0 || request.stockQuantity < 0) {
            _uiState.update { it.copy(statusBanner = "Provide valid product name, positive price, and non-negative stock.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                var uploadedUrl: String? = request.imageUrl
                var imageNotice = ""
                if (selectedImageUri != null) {
                    val resultUrl = uploadMultipartImage(selectedImageUri, isBanner = false)
                    if (!resultUrl.isNullOrBlank()) {
                        uploadedUrl = resultUrl
                    } else {
                        imageNotice = " (Image upload failed — verify JPEG/PNG/WebP under 5MB)"
                    }
                }
                val finalRequest = request.copy(imageUrl = uploadedUrl)
                val resp = withContext(Dispatchers.IO) {
                    if (existingId.isNullOrBlank()) adminApi.createProduct(finalRequest)
                    else adminApi.updateProduct(existingId, finalRequest)
                }
                val saved = resp.body()
                if (resp.isSuccessful && saved != null) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            statusBanner = "Saved '${saved.name}' to central database$imageNotice. Syncing storefront..."
                        )
                    }
                    refreshAdminData()
                    onSynced()
                } else {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            statusBanner = "Product save rejected by server (HTTP ${resp.code()})."
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isSubmitting = false, statusBanner = "Could not reach central product API.")
                }
            }
        }
    }

    private suspend fun uploadMultipartImage(uri: Uri, isBanner: Boolean): String? {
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
                val part = MultipartBody.Part.createFormData("image", "upload_${System.currentTimeMillis()}.$ext", body)
                val resp = if (isBanner) adminApi.uploadBannerImage(part) else adminApi.uploadProductImage(part)
                if (resp.isSuccessful) resp.body()?.resolvedUrl else null
            } catch (_: Exception) {
                null
            }
        }
    }

    fun archiveProduct(productId: String, onSynced: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val resp = withContext(Dispatchers.IO) { adminApi.archiveProduct(productId) }
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Product archived centrally.") }
                    refreshAdminData()
                    onSynced()
                } else {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Archive failed (HTTP ${resp.code()}).") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmitting = false, statusBanner = "Network error archiving product.") }
            }
        }
    }

    fun toggleProductStatus(productId: String, active: Boolean, onSynced: () -> Unit) {
        viewModelScope.launch {
            try {
                val resp = withContext(Dispatchers.IO) {
                    adminApi.updateProductStatus(productId, AdminProductStatusRequest(active = active))
                }
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(statusBanner = "Product status updated.") }
                    refreshAdminData()
                    onSynced()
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
                    adminApi.adjustStock(productId, AdminStockAdjustRequest(stockQuantity = newStock))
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
        if (request.headline.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val uploadedUrl = if (selectedImageUri != null) {
                    uploadMultipartImage(selectedImageUri, isBanner = true)
                } else request.imageUrl
                val resp = withContext(Dispatchers.IO) {
                    adminApi.createBanner(request.copy(imageUrl = uploadedUrl))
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
}
