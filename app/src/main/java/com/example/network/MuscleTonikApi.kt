package com.example.network

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class LoginRequest(
    @Json(name = "identifier") val identifier: String,
    @Json(name = "password") val password: String
)

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    @Json(name = "full_name") val fullName: String,
    @Json(name = "email") val email: String,
    @Json(name = "phone") val phone: String,
    @Json(name = "password") val password: String
)

@JsonClass(generateAdapter = true)
data class RefreshTokenRequest(
    @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordRequest(
    @Json(name = "identifier") val identifier: String
)

@JsonClass(generateAdapter = true)
data class ResetPasswordRequest(
    @Json(name = "token") val token: String,
    @Json(name = "new_password") val newPassword: String
)

@JsonClass(generateAdapter = true)
data class SendOtpRequest(
    @Json(name = "phone") val phone: String
)

@JsonClass(generateAdapter = true)
data class VerifyOtpRequest(
    @Json(name = "phone") val phone: String,
    @Json(name = "otp") val otp: String
)

@JsonClass(generateAdapter = true)
data class UpdateProfileRequest(
    @Json(name = "full_name") val fullName: String,
    @Json(name = "email") val email: String,
    @Json(name = "phone") val phone: String
)

@JsonClass(generateAdapter = true)
data class AddressDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "full_name") val fullName: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "address_line") val addressLine: String = "",
    @Json(name = "city") val city: String = "",
    @Json(name = "state") val state: String = "",
    @Json(name = "pincode") val pincode: String = "",
    @Json(name = "is_default") val isDefault: Boolean = true
)

@JsonClass(generateAdapter = true)
data class RemoteUserDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "full_name") val fullName: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "role") val role: String = "CUSTOMER",
    @Json(name = "permissions") val permissions: List<String> = emptyList(),
    @Json(name = "member_id") val memberId: String = "",
    @Json(name = "pass_token") val passToken: String? = null,
    @Json(name = "tier") val tier: String = "Member",
    @Json(name = "reward_points") val rewardPoints: Int = 0
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "user") val user: RemoteUserDto
)

@JsonClass(generateAdapter = true)
data class BasicMessageResponse(
    @Json(name = "success") val success: Boolean = true,
    @Json(name = "message") val message: String = ""
)

@JsonClass(generateAdapter = true)
data class CouponValidateRequest(
    @Json(name = "code") val code: String,
    @Json(name = "subtotal_inr") val subtotalInr: Int
)

@JsonClass(generateAdapter = true)
data class CouponValidateResponse(
    @Json(name = "valid") val valid: Boolean = false,
    @Json(name = "code") val code: String = "",
    @Json(name = "discount_inr") val discountInr: Int = 0,
    @Json(name = "message") val message: String = ""
)

@JsonClass(generateAdapter = true)
data class RemoteCartItemRequest(
    @Json(name = "product_id") val productId: String,
    @Json(name = "variant") val variant: String,
    @Json(name = "quantity") val quantity: Int
)

@JsonClass(generateAdapter = true)
data class RemoteCartItemDto(
    @Json(name = "id") val id: String,
    @Json(name = "product_id") val productId: String,
    @Json(name = "variant") val variant: String = "",
    @Json(name = "quantity") val quantity: Int = 1,
    @Json(name = "unit_price_inr") val unitPriceInr: Int = 0
)

@JsonClass(generateAdapter = true)
data class RemoteCartResponse(
    @Json(name = "items") val items: List<RemoteCartItemDto> = emptyList(),
    @Json(name = "subtotal_inr") val subtotalInr: Int = 0,
    @Json(name = "discount_inr") val discountInr: Int = 0,
    @Json(name = "shipping_inr") val shippingInr: Int = 0,
    @Json(name = "total_inr") val totalInr: Int = 0
)

@JsonClass(generateAdapter = true)
data class CheckoutValidateRequest(
    @Json(name = "pincode") val pincode: String,
    @Json(name = "payment_method") val paymentMethod: String,
    @Json(name = "promo_code") val promoCode: String? = null,
    @Json(name = "items") val items: List<RemoteOrderItemDto>
)

@JsonClass(generateAdapter = true)
data class CheckoutValidateResponse(
    @Json(name = "valid") val valid: Boolean = false,
    @Json(name = "cod_eligible") val codEligible: Boolean = false,
    @Json(name = "shipping_inr") val shippingInr: Int = 0,
    @Json(name = "discount_inr") val discountInr: Int = 0,
    @Json(name = "grand_total_inr") val grandTotalInr: Int = 0,
    @Json(name = "eta_label") val etaLabel: String = "",
    @Json(name = "message") val message: String = ""
)

@JsonClass(generateAdapter = true)
data class RemoteOrderItemDto(
    @Json(name = "product_id") val productId: String,
    @Json(name = "variant") val variant: String,
    @Json(name = "quantity") val quantity: Int
)

@JsonClass(generateAdapter = true)
data class RemoteOrderRequest(
    @Json(name = "idempotency_key") val idempotencyKey: String,
    @Json(name = "customer_name") val customerName: String,
    @Json(name = "customer_phone") val customerPhone: String,
    @Json(name = "customer_email") val customerEmail: String,
    @Json(name = "items") val items: List<RemoteOrderItemDto>,
    @Json(name = "payment_method") val paymentMethod: String,
    @Json(name = "delivery_address") val deliveryAddress: String,
    @Json(name = "city") val city: String,
    @Json(name = "state") val state: String,
    @Json(name = "pincode") val pincode: String,
    @Json(name = "promo_code") val promoCode: String? = null
)

@JsonClass(generateAdapter = true)
data class RemoteOrderTrackResponse(
    @Json(name = "order_number") val orderNumber: String,
    @Json(name = "status") val status: String,
    @Json(name = "payment_status") val paymentStatus: String = "PENDING",
    @Json(name = "step_index") val stepIndex: Int = 0,
    @Json(name = "total_inr") val totalInr: Int? = null,
    @Json(name = "items_summary") val itemsSummary: String? = null,
    @Json(name = "payment_method") val paymentMethod: String? = null,
    @Json(name = "delivery_city") val deliveryCity: String? = null,
    @Json(name = "estimated_delivery") val estimatedDelivery: String = "",
    @Json(name = "courier_name") val courierName: String = "",
    @Json(name = "tracking_number") val trackingNumber: String = "",
    @Json(name = "updated_at") val updatedAt: String = "",
    @Json(name = "courier_note") val courierNote: String = ""
)

@JsonClass(generateAdapter = true)
data class SealVerifyRequest(
    @Json(name = "batch_code") val batchCode: String
)

@JsonClass(generateAdapter = true)
data class SealVerifyResponse(
    @Json(name = "authentic") val authentic: Boolean = false,
    @Json(name = "product_name") val productName: String = "",
    @Json(name = "batch_info") val batchInfo: String = "",
    @Json(name = "verified_at") val verifiedAt: String = "",
    @Json(name = "message") val message: String = ""
)

@JsonClass(generateAdapter = true)
data class MemberPassResponse(
    @Json(name = "member_id") val memberId: String = "",
    @Json(name = "pass_token") val passToken: String = "",
    @Json(name = "status") val status: String = "Active"
)

@JsonClass(generateAdapter = true)
data class RemoteNotificationDto(
    @Json(name = "id") val id: String,
    @Json(name = "title") val title: String,
    @Json(name = "body") val body: String,
    @Json(name = "timestamp") val timestamp: String = "",
    @Json(name = "category") val category: String = "UPDATE",
    @Json(name = "is_unread") val isUnread: Boolean = true,
    @Json(name = "product_id") val productId: String? = null,
    @Json(name = "order_number") val orderNumber: String? = null
)

@JsonClass(generateAdapter = true)
data class RemoteBannerDto(
    @Json(name = "id") val id: String,
    @Json(name = "eyebrow") val eyebrow: String = "",
    @Json(name = "headline") val headline: String,
    @Json(name = "price_highlight") val priceHighlight: String = "",
    @Json(name = "subtitle") val subtitle: String = "",
    @Json(name = "cta_label") val ctaLabel: String = "Shop Now",
    @Json(name = "badge_text") val badgeText: String = "",
    @Json(name = "linked_product_id") val linkedProductId: String? = null,
    @Json(name = "linked_category") val linkedCategory: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "active") val active: Boolean = true
)

@JsonClass(generateAdapter = true)
data class RemotePromotionsResponse(
    @Json(name = "announcements") val announcements: List<String> = emptyList(),
    @Json(name = "banners") val banners: List<RemoteBannerDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class HealthResponse(
    @Json(name = "status") val status: String = "ok",
    @Json(name = "catalog_version") val catalogVersion: String? = null
)

@JsonClass(generateAdapter = true)
data class RemoteProductDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "brand") val brand: String,
    @Json(name = "category") val category: String = "WHEY_PROTEIN",
    @Json(name = "price_inr") val priceInr: Int,
    @Json(name = "mrp_inr") val mrpInr: Int,
    @Json(name = "weight_label") val weightLabel: String = "",
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "gallery_urls") val galleryUrls: List<String>? = null,
    @Json(name = "in_stock") val inStock: Boolean = true,
    @Json(name = "stock_quantity") val stockQuantity: Int = 25,
    @Json(name = "rating") val rating: Double? = null,
    @Json(name = "review_count") val reviewCount: Int = 0,
    @Json(name = "description") val description: String? = null,
    @Json(name = "benefits") val benefits: List<String>? = null,
    @Json(name = "ingredients") val ingredients: String? = null,
    @Json(name = "nutrition_info") val nutritionInfo: String? = null,
    @Json(name = "how_to_use") val howToUse: String? = null,
    @Json(name = "flavor_options") val flavorOptions: List<String>? = null,
    @Json(name = "size_options") val sizeOptions: List<String>? = null,
    @Json(name = "is_launching_offer") val isLaunchingOffer: Boolean = false,
    @Json(name = "is_trending") val isTrending: Boolean = false,
    @Json(name = "is_new") val isNew: Boolean = false
)

interface MuscleTonikApiService {

    @GET("health")
    suspend fun healthCheck(): Response<HealthResponse>

    @GET("promotions")
    suspend fun getPromotions(): Response<RemotePromotionsResponse>

    @GET("offers")
    suspend fun getOffers(): Response<List<RemoteBannerDto>>

    @GET("products")
    suspend fun getProducts(
        @Query("search") search: String? = null,
        @Query("category") category: String? = null,
        @Query("brand") brand: String? = null,
        @Query("sort") sort: String? = null,
        @Query("page") page: Int? = null,
        @Query("limit") limit: Int? = null
    ): Response<List<RemoteProductDto>>

    @GET("products/{id}")
    suspend fun getProductById(@Path("id") id: String): Response<RemoteProductDto>

    @GET("products/search")
    suspend fun searchProducts(@Query("q") query: String): Response<List<RemoteProductDto>>

    @GET("products/featured")
    suspend fun getFeaturedProducts(): Response<List<RemoteProductDto>>

    @GET("products/trending")
    suspend fun getTrendingProducts(): Response<List<RemoteProductDto>>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<AuthResponse>

    @POST("auth/otp/send")
    suspend fun sendOtp(@Body request: SendOtpRequest): Response<BasicMessageResponse>

    @POST("auth/otp/verify")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): Response<AuthResponse>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<BasicMessageResponse>

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<BasicMessageResponse>

    @GET("auth/me")
    suspend fun getProfile(): Response<RemoteUserDto>

    @PATCH("auth/me")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): Response<RemoteUserDto>

    @GET("auth/addresses")
    suspend fun getAddresses(): Response<List<AddressDto>>

    @POST("auth/addresses")
    suspend fun addAddress(@Body request: AddressDto): Response<AddressDto>

    @PUT("auth/addresses/{id}")
    suspend fun updateAddress(@Path("id") id: String, @Body request: AddressDto): Response<AddressDto>

    @DELETE("auth/addresses/{id}")
    suspend fun deleteAddress(@Path("id") id: String): Response<BasicMessageResponse>

    @POST("auth/logout")
    suspend fun logout(): Response<BasicMessageResponse>

    @GET("cart")
    suspend fun getCart(): Response<RemoteCartResponse>

    @POST("cart/items")
    suspend fun addCartItem(@Body request: RemoteCartItemRequest): Response<RemoteCartResponse>

    @PUT("cart/items/{id}")
    suspend fun updateCartItem(@Path("id") id: String, @Body request: RemoteCartItemRequest): Response<RemoteCartResponse>

    @DELETE("cart/items/{id}")
    suspend fun deleteCartItem(@Path("id") id: String): Response<RemoteCartResponse>

    @POST("cart/apply-coupon")
    suspend fun applyCartCoupon(@Body request: CouponValidateRequest): Response<CouponValidateResponse>

    @POST("coupons/validate")
    suspend fun validateCoupon(@Body request: CouponValidateRequest): Response<CouponValidateResponse>

    @POST("checkout/validate")
    suspend fun validateCheckout(@Body request: CheckoutValidateRequest): Response<CheckoutValidateResponse>

    @GET("orders")
    suspend fun getOrders(): Response<List<RemoteOrderTrackResponse>>

    @GET("orders/{orderNumber}")
    suspend fun getOrderDetails(@Path("orderNumber") orderNumber: String): Response<RemoteOrderTrackResponse>

    @POST("orders")
    suspend fun createOrder(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: RemoteOrderRequest
    ): Response<RemoteOrderTrackResponse>

    @GET("orders/{orderNumber}/track")
    suspend fun trackOrder(@Path("orderNumber") orderNumber: String): Response<RemoteOrderTrackResponse>

    @POST("verify-seal")
    suspend fun verifySeal(@Body request: SealVerifyRequest): Response<SealVerifyResponse>

    @GET("member-pass")
    suspend fun getMemberPass(): Response<MemberPassResponse>

    @GET("notifications")
    suspend fun getNotifications(): Response<List<RemoteNotificationDto>>
}

object MuscleTonikNetwork {
    fun buildRetrofit(
        baseUrlOverride: String? = null,
        tokenProvider: suspend () -> String,
        onUnauthorized: () -> Unit = {}
    ): Retrofit {
        val authInterceptor = Interceptor { chain ->
            val token = runBlocking { tokenProvider() }
            val original = chain.request()
            val requestBuilder = original.newBuilder()
                .header("Accept", "application/json")
                .header("X-Client-Platform", "android")
            if (token.isNotBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            }
            val response = chain.proceed(requestBuilder.build())
            if (response.code == 401 && token.isNotBlank() && !original.url.encodedPath.contains("auth/")) {
                onUnauthorized()
            }
            response
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        val rawUrl = baseUrlOverride ?: BuildConfig.API_BASE_URL
        val baseUrl = if (rawUrl.endsWith("/")) rawUrl else "$rawUrl/"

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    fun createApiService(
        baseUrlOverride: String? = null,
        tokenProvider: suspend () -> String,
        onUnauthorized: () -> Unit = {}
    ): MuscleTonikApiService {
        return buildRetrofit(baseUrlOverride, tokenProvider, onUnauthorized)
            .create(MuscleTonikApiService::class.java)
    }

    fun createAdminService(
        baseUrlOverride: String? = null,
        tokenProvider: suspend () -> String,
        onUnauthorized: () -> Unit = {}
    ): MuscleTonikAdminApiService {
        return buildRetrofit(baseUrlOverride, tokenProvider, onUnauthorized)
            .create(MuscleTonikAdminApiService::class.java)
    }
}
