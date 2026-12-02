package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SessionStore
import com.example.data.UserRole
import com.example.network.AdminAuditLogDto
import com.example.network.AdminBannerUpsertRequest
import com.example.network.AdminBatchCodeDto
import com.example.network.AdminBatchCreateRequest
import com.example.network.AdminBroadcastRequest
import com.example.network.AdminCategoryDto
import com.example.network.AdminCategoryUpsertRequest
import com.example.network.AdminCouponDto
import com.example.network.AdminCouponUpsertRequest
import com.example.network.AdminCustomerDto
import com.example.network.AdminDashboardResponse
import com.example.network.AdminOrderDto
import com.example.network.AdminOrderStatusUpdateRequest
import com.example.network.AdminProductUpsertRequest
import com.example.network.AdminStockAdjustRequest
import com.example.network.AdminStoreSettingsDto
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
    MARKETING("Banners & Cats"),
    OPS("Coupons & Ops")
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
    val categories: List<AdminCategoryDto> = emptyList(),
    val banners: List<RemoteBannerDto> = emptyList(),
    val customers: List<AdminCustomerDto> = emptyList(),
    val coupons: List<AdminCouponDto> = emptyList(),
    val batches: List<AdminBatchCodeDto> = emptyList(),
    val settings: AdminStoreSettingsDto? = null,
    val auditLogs: List<AdminAuditLogDto> = emptyList(),
    val statusBanner: String? = null
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionStore = SessionStore(application)
    private val adminApi = MuscleTonikNetwork.createAdminService(
        tokenProvider = { sessionStore.getAccessToken() },
        onUnauthorized = {
            _uiState.update {
                it.copy(
                    isServerAuthorized = false,
                    authError = "Admin session expired. Sign in again with an authorized administrator account."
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
     * Always requires fresh server-side RBAC authorization before rendering administrative controls.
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
                    val role = UserRole.fromApi(body.role)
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
                            verifiedPermissions = body.permissions.toSet()
                        )
                    }
                    refreshAdminData()
                } else {
                    val message = when (resp.code()) {
                        401 -> "Authentication required. Sign in with your Muscle Tonik admin account."
                        403 -> "Access denied by server (HTTP 403). Your account lacks administrator permissions."
                        404 -> "Admin endpoint /api/v1/admin/session/verify is not mounted on muscletonik.com yet. Deploy the VPS backend first."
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
                        authError = "Cannot reach https://muscletonik.com/api/v1/admin/session/verify. Live server authorization is required."
                    )
                }
            }
        }
    }

    fun refreshAdminData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val dashResp = withContext(Dispatchers.IO) { adminApi.getDashboard() }
                val prodResp = withContext(Dispatchers.IO) { adminApi.getAdminProducts() }
                val ordResp = withContext(Dispatchers.IO) { adminApi.getAdminOrders() }
                val catResp = withContext(Dispatchers.IO) { adminApi.getCategories() }
                val banResp = withContext(Dispatchers.IO) { adminApi.getBanners() }
                val custResp = withContext(Dispatchers.IO) { adminApi.getCustomers() }
                val coupResp = withContext(Dispatchers.IO) { adminApi.getCoupons() }
                val batchResp = withContext(Dispatchers.IO) { adminApi.getBatches() }
                val auditResp = withContext(Dispatchers.IO) { adminApi.getAuditLogs() }
                val settingsResp = if (_uiState.value.verifiedRole == UserRole.SUPER_ADMIN) {
                    withContext(Dispatchers.IO) { adminApi.getSettings() }
                } else null

                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        dashboard = dashResp.body() ?: state.dashboard,
                        products = prodResp.body() ?: state.products,
                        orders = ordResp.body() ?: state.orders,
                        categories = catResp.body() ?: state.categories,
                        banners = banResp.body() ?: state.banners,
                        customers = custResp.body() ?: state.customers,
                        coupons = coupResp.body() ?: state.coupons,
                        batches = batchResp.body() ?: state.batches,
                        auditLogs = auditResp.body() ?: state.auditLogs,
                        settings = settingsResp?.body() ?: state.settings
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
                val resp = withContext(Dispatchers.IO) {
                    if (existingId.isNullOrBlank()) adminApi.createProduct(request)
                    else adminApi.updateProduct(existingId, request)
                }
                val saved = resp.body()
                if (resp.isSuccessful && saved != null) {
                    var imageNotice = ""
                    if (selectedImageUri != null) {
                        val uploaded = uploadImageForProductInternal(saved.id, selectedImageUri)
                        if (!uploaded) {
                            imageNotice = " (Image upload failed — verify JPEG/PNG/WebP under 5MB)"
                        }
                    }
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

    private suspend fun uploadImageForProductInternal(productId: String, uri: Uri): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val resolver = getApplication<Application>().contentResolver
                val mime = resolver.getType(uri) ?: "image/jpeg"
                if (mime !in setOf("image/jpeg", "image/png", "image/webp")) return@withContext false
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext false
                if (bytes.isEmpty() || bytes.size > 5 * 1024 * 1024) return@withContext false
                val ext = when (mime) {
                    "image/png" -> "png"
                    "image/webp" -> "webp"
                    else -> "jpg"
                }
                val body = bytes.toRequestBody(mime.toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("image", "product_${productId}.$ext", body)
                adminApi.uploadProductImage(productId, part).isSuccessful
            } catch (_: Exception) {
                false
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
        orderNumber: String,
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
                        orderNumber = orderNumber,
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
                            statusBanner = "Order $orderNumber updated to $newStatus across web & Android."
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

    fun createCategory(name: String, sortOrder: Int, onSynced: () -> Unit) {
        val clean = name.trim()
        if (clean.length < 2) return
        val slug = clean.uppercase().replace(Regex("[^A-Z0-9]+"), "_").trim('_')
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val resp = withContext(Dispatchers.IO) {
                    adminApi.createCategory(AdminCategoryUpsertRequest(name = clean, slug = slug, sortOrder = sortOrder))
                }
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Category '$clean' saved.") }
                    refreshAdminData()
                    onSynced()
                } else {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Category save failed (HTTP ${resp.code()}).") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmitting = false, statusBanner = "Network error creating category.") }
            }
        }
    }

    fun createBanner(request: AdminBannerUpsertRequest, onSynced: () -> Unit) {
        if (request.headline.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val resp = withContext(Dispatchers.IO) { adminApi.createBanner(request) }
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

    fun toggleCoupon(id: String) {
        viewModelScope.launch {
            try {
                val resp = withContext(Dispatchers.IO) { adminApi.toggleCoupon(id) }
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(statusBanner = "Coupon status updated.") }
                    refreshAdminData()
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(statusBanner = "Network error toggling coupon.") }
            }
        }
    }

    fun createBatchCode(batchCode: String, productName: String, importerName: String) {
        if (batchCode.isBlank() || productName.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val resp = withContext(Dispatchers.IO) {
                    adminApi.createBatch(
                        AdminBatchCreateRequest(
                            batchCode = batchCode.trim().uppercase(),
                            productName = productName.trim(),
                            importerName = importerName.trim()
                        )
                    )
                }
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Batch code registered for authenticity verification.") }
                    refreshAdminData()
                } else {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Batch registration failed (HTTP ${resp.code()}).") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmitting = false, statusBanner = "Network error registering batch code.") }
            }
        }
    }

    fun broadcastNotification(title: String, body: String, category: String) {
        if (title.isBlank() || body.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val resp = withContext(Dispatchers.IO) {
                    adminApi.broadcastNotification(AdminBroadcastRequest(title = title.trim(), body = body.trim(), category = category))
                }
                if (resp.isSuccessful) {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Customer notification sent via central backend.") }
                } else {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Notification rejected (HTTP ${resp.code()}).") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmitting = false, statusBanner = "Network error broadcasting notification.") }
            }
        }
    }

    fun saveSettings(settings: AdminStoreSettingsDto) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val resp = withContext(Dispatchers.IO) { adminApi.updateSettings(settings) }
                if (resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            settings = resp.body() ?: settings,
                            statusBanner = "Store & COD configuration saved centrally."
                        )
                    }
                } else {
                    _uiState.update { it.copy(isSubmitting = false, statusBanner = "Settings update rejected (HTTP ${resp.code()}).") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmitting = false, statusBanner = "Network error updating store settings.") }
            }
        }
    }
}
