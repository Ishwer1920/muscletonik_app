package com.example.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.PartMap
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
    @Json(name = "day_label") val dayLabel: String = "",
    @Json(name = "label") val labelAlt: String = "",
    @Json(name = "revenue_inr") val revenueInr: Int = 0,
    @Json(name = "revenue") val revenueAlt: Double = 0.0,
    @Json(name = "orders_count") val ordersCount: Int = 0
) {
    val resolvedDay: String get() = dayLabel.ifBlank { labelAlt }
    val resolvedRevenue: Int get() = if (revenueInr > 0) revenueInr else revenueAlt.toInt()
}

@JsonClass(generateAdapter = true)
data class AdminTransactionDto(
    @Json(name = "order_number") val orderNumber: String = "",
    @Json(name = "orderNumber") val orderNumberCamel: String = "",
    @Json(name = "customer_name") val customerName: String = "",
    @Json(name = "customerName") val customerNameCamel: String = "",
    @Json(name = "total_inr") val totalInr: Int = 0,
    @Json(name = "total") val totalAlt: Double = 0.0,
    @Json(name = "payment_status") val paymentStatus: String = "PENDING",
    @Json(name = "order_status") val orderStatus: String = "PENDING",
    @Json(name = "status") val statusAlt: String = "",
    @Json(name = "created_at") val createdAt: String = ""
) {
    val resolvedOrderNumber: String get() = orderNumber.ifBlank { orderNumberCamel }
    val resolvedCustomerName: String get() = customerName.ifBlank { customerNameCamel }
    val resolvedTotalInr: Int get() = if (totalInr > 0) totalInr else totalAlt.toInt()
    val resolvedStatus: String get() = statusAlt.ifBlank { orderStatus }
}

@JsonClass(generateAdapter = true)
data class AdminDashboardResponse(
    @Json(name = "total_revenue_inr") val totalRevenueInr: Int = 0,
    @Json(name = "totalRevenue") val totalRevenueCamel: Double = 0.0,
    @Json(name = "today_sales_inr") val todaySalesInr: Int = 0,
    @Json(name = "todaySales") val todaySalesCamel: Double = 0.0,
    @Json(name = "total_orders") val totalOrders: Int = 0,
    @Json(name = "totalOrders") val totalOrdersCamel: Int = 0,
    @Json(name = "pending_orders") val pendingOrders: Int = 0,
    @Json(name = "pendingOrders") val pendingOrdersCamel: Int = 0,
    @Json(name = "delivered_orders") val deliveredOrders: Int = 0,
    @Json(name = "deliveredOrders") val deliveredOrdersCamel: Int = 0,
    @Json(name = "cancelled_orders") val cancelledOrders: Int = 0,
    @Json(name = "total_customers") val totalCustomers: Int = 0,
    @Json(name = "totalCustomers") val totalCustomersCamel: Int = 0,
    @Json(name = "total_products") val totalProducts: Int = 0,
    @Json(name = "totalProducts") val totalProductsCamel: Int = 0,
    @Json(name = "low_stock_products") val lowStockProducts: Int = 0,
    @Json(name = "lowStockProducts") val lowStockProductsCamel: Int = 0,
    @Json(name = "sales_chart") val salesChart: List<AdminDailySalesPoint> = emptyList(),
    @Json(name = "recent_transactions") val recentTransactions: List<AdminTransactionDto> = emptyList()
) {
    val resolvedTotalRevenue: Int get() = if (totalRevenueInr > 0) totalRevenueInr else totalRevenueCamel.toInt()
    val resolvedTodaySales: Int get() = if (todaySalesInr > 0) todaySalesInr else todaySalesCamel.toInt()
    val resolvedTotalOrders: Int get() = if (totalOrders > 0) totalOrders else totalOrdersCamel
    val resolvedPendingOrders: Int get() = if (pendingOrders > 0) pendingOrders else pendingOrdersCamel
    val resolvedDeliveredOrders: Int get() = if (deliveredOrders > 0) deliveredOrders else deliveredOrdersCamel
    val resolvedTotalCustomers: Int get() = if (totalCustomers > 0) totalCustomers else totalCustomersCamel
    val resolvedTotalProducts: Int get() = if (totalProducts > 0) totalProducts else totalProductsCamel
    val resolvedLowStock: Int get() = if (lowStockProducts > 0) lowStockProducts else lowStockProductsCamel
}

@JsonClass(generateAdapter = true)
data class AdminAnalyticsResponse(
    @Json(name = "sales_chart") val salesChart: List<AdminDailySalesPoint> = emptyList(),
    @Json(name = "recent_transactions") val recentTransactions: List<AdminTransactionDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AdminTaxonomyResponse(
    @Json(name = "brands") val brands: List<RemoteLookupItemDto> = emptyList(),
    @Json(name = "categories") val categories: List<RemoteLookupItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AdminProductUpsertRequest(
    @Json(name = "name") val name: String,
    @Json(name = "brand") val brand: String,
    @Json(name = "category") val category: String,
    @Json(name = "price") val price: Double,
    @Json(name = "oldPrice") val oldPrice: Double,
    @Json(name = "sellingPrice") val sellingPrice: Double = price,
    @Json(name = "mrp") val mrp: Double = oldPrice,
    @Json(name = "stock") val stock: Int,
    @Json(name = "weight") val weight: String = "",
    @Json(name = "desc") val desc: String = "",
    @Json(name = "description") val description: String = desc,
    @Json(name = "status") val status: String = "active",
    @Json(name = "hidden") val hidden: Boolean = false,
    @Json(name = "featured") val featured: Boolean = false,
    @Json(name = "deal") val deal: Boolean = false,
    @Json(name = "newArrival") val newArrival: Boolean = true,
    @Json(name = "images") val images: List<String> = emptyList()
)

data class AdminProductMutationResponse(
    @Json(name = "product") val product: RemoteProductDto? = null,
    @Json(name = "name") val name: String = "",
    @Json(name = "message") val message: String = ""
) {
    val resolvedName: String get() = product?.name?.takeIf { it.isNotBlank() } ?: name
}

@JsonClass(generateAdapter = true)
data class AdminProductStatusRequest(
    @Json(name = "status") val status: String,
    @Json(name = "hidden") val hidden: Boolean,
    @Json(name = "active") val active: Boolean
)

@JsonClass(generateAdapter = true)
data class AdminStockAdjustRequest(
    @Json(name = "stock") val stock: Int,
    @Json(name = "stock_quantity") val stockQuantity: Int,
    @Json(name = "reason") val reason: String = "Mobile admin adjustment"
)

@JsonClass(generateAdapter = true)
data class AdminImageUploadResponse(
    @Json(name = "image_url") val imageUrl: String = "",
    @Json(name = "url") val url: String = "",
    @Json(name = "path") val path: String = "",
    @Json(name = "message") val message: String = "Uploaded"
) {
    val resolvedUrl: String get() = imageUrl.ifBlank { url }.ifBlank { path }
}

@JsonClass(generateAdapter = true)
data class AdminBannerUpsertRequest(
    @Json(name = "title") val title: String,
    @Json(name = "subtitle") val subtitle: String = "",
    @Json(name = "offerText") val offerText: String = "",
    @Json(name = "ctaText") val ctaText: String = "Shop Now",
    @Json(name = "ctaUrl") val ctaUrl: String = "",
    @Json(name = "image") val image: String? = null,
    @Json(name = "imageMobile") val imageMobile: String? = null,
    @Json(name = "active") val active: Boolean = true
)

@JsonClass(generateAdapter = true)
data class AdminToggleRequest(
    @Json(name = "active") val active: Boolean
)

data class AdminOrderDto(
    @FlexibleId @Json(name = "id") val id: String = "",
    @FlexibleId @Json(name = "_id") val mongoId: String = "",
    @Json(name = "order_number") val orderNumber: String = "",
    @Json(name = "orderNumber") val orderNumberCamel: String = "",
    @Json(name = "customer_name") val customerName: String = "",
    @Json(name = "customerName") val customerNameCamel: String = "",
    @Json(name = "customer_phone") val customerPhone: String = "",
    @Json(name = "customerPhone") val customerPhoneCamel: String = "",
    @Json(name = "items_summary") val itemsSummary: String = "",
    @Json(name = "total_inr") val totalInr: Int = 0,
    @Json(name = "total") val totalAlt: Double = 0.0,
    @Json(name = "payment_method") val paymentMethod: String = "",
    @Json(name = "paymentMethod") val paymentMethodCamel: String = "",
    @Json(name = "payment_status") val paymentStatus: String = "PENDING",
    @Json(name = "paymentStatus") val paymentStatusCamel: String = "",
    @Json(name = "status") val status: String = "PENDING",
    @Json(name = "shipping_address") val shippingAddress: String = "",
    @Json(name = "pincode") val pincode: String = "",
    @Json(name = "courier_name") val courierName: String = "",
    @Json(name = "tracking_number") val trackingNumber: String = "",
    @Json(name = "created_at") val createdAt: String = ""
) {
    val resolvedId: String get() = id.ifBlank { mongoId }.ifBlank { resolvedOrderNumber }
    val resolvedOrderNumber: String get() = orderNumber.ifBlank { orderNumberCamel }.ifBlank { resolvedId }
    val resolvedCustomerName: String get() = customerName.ifBlank { customerNameCamel }
    val resolvedCustomerPhone: String get() = customerPhone.ifBlank { customerPhoneCamel }
    val resolvedTotalInr: Int get() = if (totalInr > 0) totalInr else totalAlt.toInt()
    val resolvedPaymentStatus: String get() = paymentStatusCamel.ifBlank { paymentStatus }
}

@JsonClass(generateAdapter = true)
data class AdminOrderStatusUpdateRequest(
    @Json(name = "status") val status: String,
    @Json(name = "courier_name") val courierName: String? = null,
    @Json(name = "tracking_number") val trackingNumber: String? = null,
    @Json(name = "note") val note: String? = null
)

data class AdminCustomerDto(
    @FlexibleId @Json(name = "id") val id: String = "",
    @FlexibleId @Json(name = "_id") val mongoId: String = "",
    @Json(name = "full_name") val fullName: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "role") val role: String = "CUSTOMER",
    @Json(name = "orders_count") val ordersCount: Int = 0,
    @Json(name = "total_spent_inr") val totalSpentInr: Int = 0,
    @Json(name = "created_at") val createdAt: String = ""
) {
    val resolvedId: String get() = id.ifBlank { mongoId }.ifBlank { email }
    val resolvedName: String get() = fullName.ifBlank { name }.ifBlank { email }
}

data class AdminCouponDto(
    @FlexibleId @Json(name = "id") val id: String = "",
    @FlexibleId @Json(name = "_id") val mongoId: String = "",
    @Json(name = "code") val code: String = "",
    @Json(name = "discount_type") val discountType: String = "PERCENT",
    @Json(name = "discount_value") val discountValue: Int = 10,
    @Json(name = "min_order_inr") val minOrderInr: Int = 0,
    @Json(name = "used_count") val usedCount: Int = 0,
    @Json(name = "active") val active: Boolean = true
) {
    val resolvedId: String get() = id.ifBlank { mongoId }.ifBlank { code }
}

@JsonClass(generateAdapter = true)
data class AdminCouponUpsertRequest(
    @Json(name = "code") val code: String,
    @Json(name = "discount_type") val discountType: String,
    @Json(name = "discount_value") val discountValue: Int,
    @Json(name = "min_order_inr") val minOrderInr: Int = 0,
    @Json(name = "active") val active: Boolean = true
)

data class AdminAlertDto(
    @FlexibleId @Json(name = "id") val id: String = "",
    @FlexibleId @Json(name = "_id") val mongoId: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "body") val body: String = "",
    @Json(name = "message") val messageAlt: String = "",
    @Json(name = "category") val category: String = "OFFER",
    @Json(name = "active") val active: Boolean = true,
    @Json(name = "created_at") val createdAt: String = ""
) {
    val resolvedId: String get() = id.ifBlank { mongoId }.ifBlank { title }
    val resolvedBody: String get() = body.ifBlank { messageAlt }
}

@JsonClass(generateAdapter = true)
data class AdminBroadcastRequest(
    @Json(name = "title") val title: String,
    @Json(name = "body") val body: String,
    @Json(name = "category") val category: String = "OFFER",
    @Json(name = "active") val active: Boolean = true
)

interface MuscleTonikAdminApiService {

    @GET("admin/me")
    suspend fun verifyAdminSession(): Response<AdminSessionVerifyResponse>

    @GET("admin/stats")
    suspend fun getStats(): Response<AdminDashboardResponse>

    @GET("admin/analytics")
    suspend fun getAnalytics(): Response<AdminAnalyticsResponse>

    @GET("admin/taxonomy")
    suspend fun getTaxonomy(): Response<AdminTaxonomyResponse>

    @GET("admin/products")
    suspend fun getAdminProducts(
        @Query("page") page: Int? = 1,
        @Query("limit") limit: Int? = 100,
        @Query("search") search: String? = null
    ): Response<ResponseBody>

    @Multipart
    @POST("admin/products")
    suspend fun createProductMultipart(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part image: MultipartBody.Part? = null
    ): Response<AdminProductMutationResponse>

    @Multipart
    @PATCH("admin/products/{id}")
    suspend fun updateProductMultipart(
        @Path("id") id: String,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part image: MultipartBody.Part? = null
    ): Response<AdminProductMutationResponse>

    @POST("admin/products")
    suspend fun createProduct(@Body request: AdminProductUpsertRequest): Response<AdminProductMutationResponse>

    @PATCH("admin/products/{id}")
    suspend fun updateProduct(
        @Path("id") id: String,
        @Body request: AdminProductUpsertRequest
    ): Response<AdminProductMutationResponse>

    @DELETE("admin/products/{id}")
    suspend fun archiveProduct(@Path("id") id: String): Response<BasicMessageResponse>

    @PATCH("admin/products/{id}")
    suspend fun updateProductStatus(
        @Path("id") id: String,
        @Body request: AdminProductStatusRequest
    ): Response<AdminProductMutationResponse>

    @GET("admin/inventory")
    suspend fun getInventory(): Response<ResponseBody>

    @POST("admin/inventory/{id}/stock")
    suspend fun adjustStock(
        @Path("id") productId: String,
        @Body request: AdminStockAdjustRequest
    ): Response<AdminProductMutationResponse>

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
    suspend fun getBanners(): Response<ResponseBody>

    @POST("admin/banners")
    suspend fun createBanner(@Body request: AdminBannerUpsertRequest): Response<RemoteBannerDto>

    @PATCH("admin/banners/{id}/toggle")
    suspend fun toggleBanner(
        @Path("id") id: String
    ): Response<ResponseBody>

    @GET("orders/admin")
    suspend fun getAdminOrders(@Query("status") status: String? = null): Response<ResponseBody>

    @PATCH("orders/admin/{id}")
    suspend fun updateOrderStatus(
        @Path("id") orderId: String,
        @Body request: AdminOrderStatusUpdateRequest
    ): Response<AdminOrderDto>

    @GET("admin/customers")
    suspend fun getCustomers(@Query("search") search: String? = null): Response<ResponseBody>

    @GET("admin/coupons")
    suspend fun getCoupons(): Response<ResponseBody>

    @POST("admin/coupons")
    suspend fun createCoupon(@Body request: AdminCouponUpsertRequest): Response<AdminCouponDto>

    @GET("admin/alerts")
    suspend fun getAlerts(): Response<ResponseBody>

    @POST("admin/alerts")
    suspend fun broadcastAlert(@Body request: AdminBroadcastRequest): Response<BasicMessageResponse>

    @PATCH("admin/alerts/{id}/toggle")
    suspend fun toggleAlert(
        @Path("id") id: String
    ): Response<ResponseBody>
}
