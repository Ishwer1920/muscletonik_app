package com.example.network

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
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
    @Json(name = "refreshToken") val refreshToken: String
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
    @Json(name = "phone") val phone: String,
    @Json(name = "address_line") val addressLine: String? = null,
    @Json(name = "city") val city: String? = null,
    @Json(name = "state") val state: String? = null,
    @Json(name = "pincode") val pincode: String? = null
)

@JsonClass(generateAdapter = true)
data class RemoteUserDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "_id") val mongoId: String? = null,
    @Json(name = "full_name") val fullName: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "role") val role: String = "CUSTOMER",
    @Json(name = "permissions") val permissions: List<String> = emptyList(),
    @Json(name = "member_id") val memberId: String = "",
    @Json(name = "pass_token") val passToken: String? = null,
    @Json(name = "tier") val tier: String = "Member",
    @Json(name = "reward_points") val rewardPoints: Int = 0
) {
    val resolvedName: String get() = fullName.ifBlank { name }
}

@JsonClass(generateAdapter = true)
data class AuthResponse(
    @Json(name = "accessToken") val accessToken: String = "",
    @Json(name = "refreshToken") val refreshToken: String? = null,
    @Json(name = "access_token") val accessTokenSnake: String? = null,
    @Json(name = "refresh_token") val refreshTokenSnake: String? = null,
    @Json(name = "user") val user: RemoteUserDto? = null
) {
    val resolvedAccessToken: String get() = accessToken.ifBlank { accessTokenSnake.orEmpty() }
    val resolvedRefreshToken: String? get() = refreshToken?.takeIf { it.isNotBlank() } ?: refreshTokenSnake
}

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
data class RemoteOrderItemDto(
    @Json(name = "product_id") val productId: String,
    @Json(name = "variant") val variant: String,
    @Json(name = "quantity") val quantity: Int
)

@JsonClass(generateAdapter = true)
data class CheckoutSessionRequest(
    @Json(name = "items") val items: List<RemoteOrderItemDto>,
    @Json(name = "pincode") val pincode: String,
    @Json(name = "payment_method") val paymentMethod: String,
    @Json(name = "promo_code") val promoCode: String? = null
)

@JsonClass(generateAdapter = true)
data class CheckoutSessionResponse(
    @Json(name = "session_id") val sessionId: String = "",
    @Json(name = "gateway_order_id") val gatewayOrderId: String? = null,
    @Json(name = "amount_inr") val amountInr: Int = 0,
    @Json(name = "cod_eligible") val codEligible: Boolean = true,
    @Json(name = "message") val message: String = ""
)

@JsonClass(generateAdapter = true)
data class CheckoutVerifyRequest(
    @Json(name = "order_number") val orderNumber: String,
    @Json(name = "gateway_order_id") val gatewayOrderId: String = "",
    @Json(name = "gateway_payment_id") val gatewayPaymentId: String = "",
    @Json(name = "gateway_signature") val gatewaySignature: String = ""
)

@JsonClass(generateAdapter = true)
data class RemoteOrderRequest(
    @Json(name = "idempotency_key") val idempotencyKey: String,
    @Json(name = "session_id") val sessionId: String? = null,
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
data class OrderFeedbackRequest(
    @Json(name = "rating") val rating: Int,
    @Json(name = "comment") val comment: String = ""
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
    @Json(name = "id") val id: String = "",
    @Json(name = "_id") val mongoId: String? = null,
    @Json(name = "eyebrow") val eyebrow: String = "",
    @Json(name = "headline") val headline: String = "",
    @Json(name = "price_highlight") val priceHighlight: String = "",
    @Json(name = "subtitle") val subtitle: String = "",
    @Json(name = "cta_label") val ctaLabel: String = "Shop Now",
    @Json(name = "badge_text") val badgeText: String = "",
    @Json(name = "linked_product_id") val linkedProductId: String? = null,
    @Json(name = "linked_category") val linkedCategory: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "active") val active: Boolean = true
) {
    val resolvedId: String get() = id.ifBlank { mongoId.orEmpty() }
}

@JsonClass(generateAdapter = true)
data class CatalogLookupsResponse(
    @Json(name = "announcements") val announcements: List<String> = emptyList(),
    @Json(name = "categories") val categories: List<String> = emptyList(),
    @Json(name = "brands") val brands: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RemoteProductReviewDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "author_name") val authorName: String = "Verified Buyer",
    @Json(name = "rating") val rating: Int = 5,
    @Json(name = "comment") val comment: String = "",
    @Json(name = "verified_purchase") val verifiedPurchase: Boolean = true,
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class HealthResponse(
    @Json(name = "status") val status: String = "ok",
    @Json(name = "ok") val ok: Boolean = true
)

@JsonClass(generateAdapter = true)
data class RemoteProductDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "_id") val mongoId: String? = null,
    @Json(name = "name") val name: String,
    @Json(name = "brand") val brand: String = "Muscle Tonik",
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
) {
    val resolvedId: String get() = id.ifBlank { mongoId.orEmpty() }
}

interface MuscleTonikApiService {

    @GET("https://muscletonik.com/healthz")
    suspend fun healthCheck(): Response<HealthResponse>

    @GET("catalog/products")
    suspend fun getProducts(
        @Query("search") search: String? = null,
        @Query("category") category: String? = null,
        @Query("brand") brand: String? = null,
        @Query("sort") sort: String? = null,
        @Query("page") page: Int? = null,
        @Query("limit") limit: Int? = null
    ): Response<List<RemoteProductDto>>

    @GET("catalog/products/{id}")
    suspend fun getProductById(@Path("id") id: String): Response<RemoteProductDto>

    @GET("catalog/banners")
    suspend fun getBanners(): Response<List<RemoteBannerDto>>

    @GET("catalog/lookups")
    suspend fun getLookups(): Response<CatalogLookupsResponse>

    @GET("catalog/products/{id}/reviews")
    suspend fun getProductReviews(@Path("id") id: String): Response<List<RemoteProductReviewDto>>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<AuthResponse>

    @POST("auth/otp/request")
    suspend fun requestOtp(@Body request: SendOtpRequest): Response<BasicMessageResponse>

    @POST("auth/otp/verify")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): Response<AuthResponse>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<BasicMessageResponse>

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<BasicMessageResponse>

    @GET("auth/me")
    suspend fun getProfile(): Response<RemoteUserDto>

    @POST("auth/profile")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): Response<RemoteUserDto>

    @POST("auth/logout")
    suspend fun logout(): Response<BasicMessageResponse>

    @POST("checkout/coupon")
    suspend fun validateCoupon(@Body request: CouponValidateRequest): Response<CouponValidateResponse>

    @POST("checkout/session")
    suspend fun createCheckoutSession(@Body request: CheckoutSessionRequest): Response<CheckoutSessionResponse>

    @POST("checkout/order")
    suspend fun createOrder(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: RemoteOrderRequest
    ): Response<RemoteOrderTrackResponse>

    @POST("checkout/cod")
    suspend fun createCodOrder(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: RemoteOrderRequest
    ): Response<RemoteOrderTrackResponse>

    @POST("checkout/verify")
    suspend fun verifyCheckoutPayment(@Body request: CheckoutVerifyRequest): Response<RemoteOrderTrackResponse>

    @GET("orders")
    suspend fun getOrders(): Response<List<RemoteOrderTrackResponse>>

    @POST("orders/{orderNumber}/feedback")
    suspend fun submitOrderFeedback(
        @Path("orderNumber") orderNumber: String,
        @Body request: OrderFeedbackRequest
    ): Response<BasicMessageResponse>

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
    private val refreshLock = Any()

    fun buildRetrofit(
        baseUrlOverride: String? = null,
        tokenProvider: suspend () -> String,
        refreshTokenProvider: (suspend () -> String)? = null,
        onTokensRefreshed: (suspend (String, String?) -> Unit)? = null,
        onUnauthorized: () -> Unit = {}
    ): Retrofit {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        val rawUrl = baseUrlOverride ?: BuildConfig.API_BASE_URL
        val baseUrl = if (rawUrl.endsWith("/")) rawUrl else "$rawUrl/"

        val authInterceptor = Interceptor { chain ->
            val token = runBlocking { tokenProvider() }
            val original = chain.request()
            val requestBuilder = original.newBuilder()
                .header("Accept", "application/json")
                .header("X-Client-Platform", "android")
            if (token.isNotBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            }
            chain.proceed(requestBuilder.build())
        }

        val tokenAuthenticator = Authenticator { _, response ->
            val path = response.request.url.encodedPath
            if (path.contains("auth/")) {
                return@Authenticator null
            }
            var count = 1
            var prior = response.priorResponse
            while (prior != null) {
                count++
                prior = prior.priorResponse
            }
            if (count >= 2) {
                onUnauthorized()
                return@Authenticator null
            }

            synchronized(refreshLock) {
                val latestAccess = runBlocking { tokenProvider() }
                val reqAuth = response.request.header("Authorization")
                if (latestAccess.isNotBlank() && reqAuth != "Bearer $latestAccess") {
                    return@Authenticator response.request.newBuilder()
                        .header("Authorization", "Bearer $latestAccess")
                        .build()
                }

                val refreshToken = runBlocking { refreshTokenProvider?.invoke().orEmpty() }
                if (refreshToken.isBlank()) {
                    onUnauthorized()
                    return@Authenticator null
                }

                val refreshClient = OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(12, TimeUnit.SECONDS)
                    .build()
                val refreshJson = moshi.adapter(RefreshTokenRequest::class.java)
                    .toJson(RefreshTokenRequest(refreshToken = refreshToken))
                val refreshReq = Request.Builder()
                    .url("${baseUrl}auth/refresh")
                    .post(refreshJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .header("Accept", "application/json")
                    .header("X-Client-Platform", "android")
                    .build()

                val refreshed = try {
                    refreshClient.newCall(refreshReq).execute().use { refreshResp ->
                        val bodyStr = refreshResp.body?.string().orEmpty()
                        if (refreshResp.isSuccessful && bodyStr.isNotBlank()) {
                            moshi.adapter(AuthResponse::class.java).fromJson(bodyStr)
                        } else null
                    }
                } catch (_: Exception) {
                    null
                }

                val newAccess = refreshed?.resolvedAccessToken.orEmpty()
                if (newAccess.isNotBlank()) {
                    runBlocking {
                        onTokensRefreshed?.invoke(newAccess, refreshed?.resolvedRefreshToken)
                    }
                    return@Authenticator response.request.newBuilder()
                        .header("Authorization", "Bearer $newAccess")
                        .build()
                }

                onUnauthorized()
                null
            }
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    fun createApiService(
        baseUrlOverride: String? = null,
        tokenProvider: suspend () -> String,
        refreshTokenProvider: (suspend () -> String)? = null,
        onTokensRefreshed: (suspend (String, String?) -> Unit)? = null,
        onUnauthorized: () -> Unit = {}
    ): MuscleTonikApiService {
        return buildRetrofit(
            baseUrlOverride = baseUrlOverride,
            tokenProvider = tokenProvider,
            refreshTokenProvider = refreshTokenProvider,
            onTokensRefreshed = onTokensRefreshed,
            onUnauthorized = onUnauthorized
        ).create(MuscleTonikApiService::class.java)
    }

    fun createAdminService(
        baseUrlOverride: String? = null,
        tokenProvider: suspend () -> String,
        refreshTokenProvider: (suspend () -> String)? = null,
        onTokensRefreshed: (suspend (String, String?) -> Unit)? = null,
        onUnauthorized: () -> Unit = {}
    ): MuscleTonikAdminApiService {
        return buildRetrofit(
            baseUrlOverride = baseUrlOverride,
            tokenProvider = tokenProvider,
            refreshTokenProvider = refreshTokenProvider,
            onTokensRefreshed = onTokensRefreshed,
            onUnauthorized = onUnauthorized
        ).create(MuscleTonikAdminApiService::class.java)
    }
}
