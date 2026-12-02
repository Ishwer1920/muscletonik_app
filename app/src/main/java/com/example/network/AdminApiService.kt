package com.example.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class AdminSessionVerifyResponse(
    @Json(name = "authorized") val authorized: Boolean = true,
    @Json(name = "role") val role: String = "CUSTOMER",
    @Json(name = "permissions") val permissions: List<String> = emptyList(),
    @Json(name = "user") val user: RemoteUserDto? = null,
    @Json(name = "server_time") val serverTime: String = ""
) {
    val resolvedRole: String get() = user?.role?.takeIf { it.isNotBlank() } ?: role
    val resolvedPermissions: List<String> get() = permissions.ifEmpty { user?.permissions.orEmpty() }
}

@JsonClass(generateAdapter = true)
data class AdminDailySalesPoint(
    @Json(name = "day_label") val dayLabel: String,
    @Json(name = "revenue_inr") val revenueInr: Int = 0,
    @Json(name = "orders_count") val ordersCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class AdminTransactionDto(
    @Json(name = "order_number") val orderNumber: String,
    @Json(name = "customer_name") val customerName: String = "",
    @Json(name = "total_inr") val totalInr: Int = 0,
    @Json(name = "payment_status") val paymentStatus: String = "PENDING",
    @Json(name = "order_status") val orderStatus: String = "PENDING",
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminDashboardResponse(
    @Json(name = "total_revenue_inr") val totalRevenueInr: Int = 0,
    @Json(name = "today_sales_inr") val todaySalesInr: Int = 0,
    @Json(name = "total_orders") val totalOrders: Int = 0,
    @Json(name = "pending_orders") val pendingOrders: Int = 0,
    @Json(name = "delivered_orders") val deliveredOrders: Int = 0,
    @Json(name = "cancelled_orders") val cancelledOrders: Int = 0,
    @Json(name = "total_customers") val totalCustomers: Int = 0,
    @Json(name = "total_products") val totalProducts: Int = 0,
    @Json(name = "low_stock_products") val lowStockProducts: Int = 0,
    @Json(name = "sales_chart") val salesChart: List<AdminDailySalesPoint> = emptyList(),
    @Json(name = "recent_transactions") val recentTransactions: List<AdminTransactionDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AdminAnalyticsResponse(
    @Json(name = "sales_chart") val salesChart: List<AdminDailySalesPoint> = emptyList(),
    @Json(name = "recent_transactions") val recentTransactions: List<AdminTransactionDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AdminProductUpsertRequest(
    @Json(name = "name") val name: String,
    @Json(name = "brand") val brand: String,
    @Json(name = "category") val category: String,
    @Json(name = "price_inr") val priceInr: Int,
    @Json(name = "mrp_inr") val mrpInr: Int,
    @Json(name = "stock_quantity") val stockQuantity: Int,
    @Json(name = "weight_label") val weightLabel: String = "",
    @Json(name = "description") val description: String = "",
    @Json(name = "nutrition_info") val nutritionInfo: String = "",
    @Json(name = "flavor_options") val flavorOptions: List<String> = emptyList(),
    @Json(name = "size_options") val sizeOptions: List<String> = emptyList(),
    @Json(name = "is_launching_offer") val isLaunchingOffer: Boolean = false,
    @Json(name = "is_trending") val isTrending: Boolean = false,
    @Json(name = "is_new") val isNew: Boolean = false,
    @Json(name = "image_url") val imageUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class AdminProductStatusRequest(
    @Json(name = "active") val active: Boolean
)

@JsonClass(generateAdapter = true)
data class AdminStockAdjustRequest(
    @Json(name = "stock_quantity") val stockQuantity: Int,
    @Json(name = "reason") val reason: String = "Mobile admin adjustment"
)

@JsonClass(generateAdapter = true)
data class AdminImageUploadResponse(
    @Json(name = "image_url") val imageUrl: String = "",
    @Json(name = "url") val url: String? = null,
    @Json(name = "message") val message: String = "Uploaded"
) {
    val resolvedUrl: String get() = imageUrl.ifBlank { url.orEmpty() }
}

@JsonClass(generateAdapter = true)
data class AdminBannerUpsertRequest(
    @Json(name = "eyebrow") val eyebrow: String,
    @Json(name = "headline") val headline: String,
    @Json(name = "price_highlight") val priceHighlight: String,
    @Json(name = "subtitle") val subtitle: String,
    @Json(name = "cta_label") val ctaLabel: String,
    @Json(name = "badge_text") val badgeText: String = "",
    @Json(name = "linked_product_id") val linkedProductId: String? = null,
    @Json(name = "linked_category") val linkedCategory: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "starts_at") val startsAt: String? = null,
    @Json(name = "ends_at") val endsAt: String? = null,
    @Json(name = "active") val active: Boolean = true
)

@JsonClass(generateAdapter = true)
data class AdminOrderDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "order_number") val orderNumber: String = "",
    @Json(name = "customer_name") val customerName: String = "",
    @Json(name = "customer_phone") val customerPhone: String = "",
    @Json(name = "items_summary") val itemsSummary: String = "",
    @Json(name = "total_inr") val totalInr: Int = 0,
    @Json(name = "payment_method") val paymentMethod: String = "",
    @Json(name = "payment_status") val paymentStatus: String = "PENDING",
    @Json(name = "status") val status: String = "PENDING",
    @Json(name = "shipping_address") val shippingAddress: String = "",
    @Json(name = "pincode") val pincode: String = "",
    @Json(name = "courier_name") val courierName: String = "",
    @Json(name = "tracking_number") val trackingNumber: String = "",
    @Json(name = "created_at") val createdAt: String = ""
) {
    val resolvedId: String get() = id.ifBlank { orderNumber }
}

@JsonClass(generateAdapter = true)
data class AdminOrderStatusUpdateRequest(
    @Json(name = "status") val status: String,
    @Json(name = "courier_name") val courierName: String? = null,
    @Json(name = "tracking_number") val trackingNumber: String? = null,
    @Json(name = "note") val note: String? = null
)

@JsonClass(generateAdapter = true)
data class AdminCustomerDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "full_name") val fullName: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "role") val role: String = "CUSTOMER",
    @Json(name = "orders_count") val ordersCount: Int = 0,
    @Json(name = "total_spent_inr") val totalSpentInr: Int = 0,
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminCouponDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "code") val code: String,
    @Json(name = "discount_type") val discountType: String = "PERCENT",
    @Json(name = "discount_value") val discountValue: Int = 10,
    @Json(name = "min_order_inr") val minOrderInr: Int = 0,
    @Json(name = "usage_limit") val usageLimit: Int? = null,
    @Json(name = "used_count") val usedCount: Int = 0,
    @Json(name = "expires_at") val expiresAt: String? = null,
    @Json(name = "active") val active: Boolean = true
)

@JsonClass(generateAdapter = true)
data class AdminCouponUpsertRequest(
    @Json(name = "code") val code: String,
    @Json(name = "discount_type") val discountType: String,
    @Json(name = "discount_value") val discountValue: Int,
    @Json(name = "min_order_inr") val minOrderInr: Int = 0,
    @Json(name = "usage_limit") val usageLimit: Int? = null,
    @Json(name = "expires_at") val expiresAt: String? = null,
    @Json(name = "active") val active: Boolean = true
)

@JsonClass(generateAdapter = true)
data class AdminAlertDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "body") val body: String = "",
    @Json(name = "category") val category: String = "OFFER",
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminBroadcastRequest(
    @Json(name = "title") val title: String,
    @Json(name = "body") val body: String,
    @Json(name = "category") val category: String = "OFFER",
    @Json(name = "product_id") val productId: String? = null
)

interface MuscleTonikAdminApiService {

    @GET("admin/me")
    suspend fun verifyAdminSession(): Response<AdminSessionVerifyResponse>

    @GET("admin/stats")
    suspend fun getStats(): Response<AdminDashboardResponse>

    @GET("admin/analytics")
    suspend fun getAnalytics(): Response<AdminAnalyticsResponse>

    @GET("admin/products")
    suspend fun getAdminProducts(@Query("search") search: String? = null): Response<List<RemoteProductDto>>

    @POST("admin/products")
    suspend fun createProduct(@Body request: AdminProductUpsertRequest): Response<RemoteProductDto>

    @PUT("admin/products/{id}")
    suspend fun updateProduct(
        @Path("id") id: String,
        @Body request: AdminProductUpsertRequest
    ): Response<RemoteProductDto>

    @DELETE("admin/products/{id}")
    suspend fun archiveProduct(@Path("id") id: String): Response<BasicMessageResponse>

    @PATCH("admin/products/{id}/status")
    suspend fun updateProductStatus(
        @Path("id") id: String,
        @Body request: AdminProductStatusRequest
    ): Response<RemoteProductDto>

    @GET("admin/inventory")
    suspend fun getInventory(): Response<List<RemoteProductDto>>

    @POST("admin/inventory/{id}/stock")
    suspend fun adjustStock(
        @Path("id") productId: String,
        @Body request: AdminStockAdjustRequest
    ): Response<RemoteProductDto>

    @Multipart
    @POST("admin/uploads/products")
    suspend fun uploadProductImage(
        @Part image: MultipartBody.Part
    ): Response<AdminImageUploadResponse>

    @Multipart
    @POST("admin/uploads/banners")
    suspend fun uploadBannerImage(
        @Part image: MultipartBody.Part
    ): Response<AdminImageUploadResponse>

    @GET("admin/banners")
    suspend fun getBanners(): Response<List<RemoteBannerDto>>

    @POST("admin/banners")
    suspend fun createBanner(@Body request: AdminBannerUpsertRequest): Response<RemoteBannerDto>

    @GET("orders/admin")
    suspend fun getAdminOrders(@Query("status") status: String? = null): Response<List<AdminOrderDto>>

    @PATCH("orders/admin/{id}")
    suspend fun updateOrderStatus(
        @Path("id") orderId: String,
        @Body request: AdminOrderStatusUpdateRequest
    ): Response<AdminOrderDto>

    @GET("admin/customers")
    suspend fun getCustomers(@Query("search") search: String? = null): Response<List<AdminCustomerDto>>

    @GET("admin/coupons")
    suspend fun getCoupons(): Response<List<AdminCouponDto>>

    @POST("admin/coupons")
    suspend fun createCoupon(@Body request: AdminCouponUpsertRequest): Response<AdminCouponDto>

    @GET("admin/alerts")
    suspend fun getAlerts(): Response<List<AdminAlertDto>>

    @POST("admin/alerts")
    suspend fun broadcastAlert(@Body request: AdminBroadcastRequest): Response<BasicMessageResponse>
}
