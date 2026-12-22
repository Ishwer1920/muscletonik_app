package com.example.network

import com.example.BuildConfig
import com.squareup.moshi.FromJson
import com.squareup.moshi.Json
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonClass
import com.squareup.moshi.JsonQualifier
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.ToJson
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.CookieJar
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@Retention(AnnotationRetention.RUNTIME)
@JsonQualifier
annotation class FlexibleId

class FlexibleIdAdapter {
    @FromJson
    @FlexibleId
    fun fromJson(reader: JsonReader): String {
        return when (reader.peek()) {
            JsonReader.Token.NUMBER -> {
                val raw = reader.nextString()
                raw.removeSuffix(".0")
            }
            JsonReader.Token.STRING -> reader.nextString()
            JsonReader.Token.NULL -> {
                reader.nextNull<Unit>()
                ""
            }
            else -> {
                reader.skipValue()
                ""
            }
        }
    }

    @ToJson
    fun toJson(writer: JsonWriter, @FlexibleId value: String?) {
        writer.value(value)
    }
}

object MuscleTonikJson {
    val moshi: Moshi = Moshi.Builder()
        .add(FlexibleIdAdapter())
        .addLast(KotlinJsonAdapterFactory())
        .build()

    inline fun <reified T> parseFlexibleList(
        rawJson: String?,
        vararg wrapperKeys: String
    ): List<T> {
        if (rawJson.isNullOrBlank()) return emptyList()
        val trimmed = rawJson.trim()
        val listType = Types.newParameterizedType(List::class.java, T::class.java)
        val adapter: JsonAdapter<List<T>> = moshi.adapter(listType)
        return try {
            if (trimmed.startsWith("[")) {
                adapter.fromJson(trimmed).orEmpty()
            } else if (trimmed.startsWith("{")) {
                val obj = JSONObject(trimmed)
                val keys = (wrapperKeys.toList() + listOf("data", "items", "results")).distinct()
                var arr: JSONArray? = null
                for (k in keys) {
                    if (obj.has(k) && obj.optJSONArray(k) != null) {
                        arr = obj.optJSONArray(k)
                        break
                    }
                }
                if (arr != null) adapter.fromJson(arr.toString()).orEmpty() else emptyList()
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
    fun parseApiErrorMessage(rawError: String?, fallback: String): String {
        if (rawError.isNullOrBlank()) return fallback
        return try {
            val obj = JSONObject(rawError)
            val errors = obj.optJSONArray("errors")
            if (errors != null && errors.length() > 0) {
                val msgs = mutableListOf<String>()
                for (i in 0 until errors.length()) {
                    val item = errors.optJSONObject(i)
                    val m = item?.optString("msg").orEmpty().ifBlank { item?.optString("message").orEmpty() }
                    if (m.isNotBlank()) msgs.add(m)
                }
                if (msgs.isNotEmpty()) return msgs.joinToString(" ")
            }
            val msg = obj.optString("message").ifBlank { obj.optString("error") }
            msg.ifBlank { fallback }
        } catch (_: Exception) {
            fallback
        }
    }
}

@JsonClass(generateAdapter = true)
data class LoginRequest(
    @Json(name = "identifier") val identifier: String,
    @Json(name = "password") val password: String,
    @Json(name = "rememberMe") val rememberMe: Boolean = true
)

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    @Json(name = "name") val name: String,
    @Json(name = "email") val email: String,
    @Json(name = "phone") val phone: String,
    @Json(name = "password") val password: String,
    @Json(name = "confirmPassword") val confirmPassword: String = password
)

@JsonClass(generateAdapter = true)
data class RefreshTokenRequest(
    @Json(name = "refreshToken") val refreshToken: String = ""
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordLookupRequest(
    @Json(name = "identifier") val identifier: String
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordChannelDto(
    @Json(name = "id") val id: String = "email",
    @Json(name = "destination") val destination: String = ""
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordLookupResponse(
    @Json(name = "channels") val channels: List<ForgotPasswordChannelDto> = emptyList(),
    @Json(name = "message") val message: String = ""
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordOtpRequest(
    @Json(name = "identifier") val identifier: String,
    @Json(name = "channel") val channel: String = "sms"
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordVerifyRequest(
    @Json(name = "identifier") val identifier: String,
    @Json(name = "code") val code: String
)

@JsonClass(generateAdapter = true)
data class ForgotPasswordVerifyResponse(
    @Json(name = "resetToken") val resetToken: String = "",
    @Json(name = "message") val message: String = ""
)

@JsonClass(generateAdapter = true)
data class ResetPasswordRequest(
    @Json(name = "token") val token: String,
    @Json(name = "password") val password: String
)

@JsonClass(generateAdapter = true)
data class SendOtpRequest(
    @Json(name = "identifier") val identifier: String,
    @Json(name = "name") val name: String = ""
)

@JsonClass(generateAdapter = true)
data class OtpRequestResponse(
    @Json(name = "message") val message: String = "",
    @Json(name = "purpose") val purpose: String = "login",
    @Json(name = "destination") val destination: String = "",
    @Json(name = "devCode") val devCode: String? = null,
    @Json(name = "expiresInMinutes") val expiresInMinutes: Int = 10,
    @Json(name = "resendAfterSeconds") val resendAfterSeconds: Int = 60
)

@JsonClass(generateAdapter = true)
data class VerifyOtpRequest(
    @Json(name = "identifier") val identifier: String,
    @Json(name = "code") val code: String,
    @Json(name = "name") val name: String = ""
)

@JsonClass(generateAdapter = true)
data class UpdateProfileRequest(
    @Json(name = "name") val name: String,
    @Json(name = "email") val email: String,
    @Json(name = "phone") val phone: String,
    @Json(name = "address_line") val addressLine: String? = null,
    @Json(name = "city") val city: String? = null,
    @Json(name = "state") val state: String? = null,
    @Json(name = "pincode") val pincode: String? = null
)

data class RemoteUserDto(
    @FlexibleId @Json(name = "id") val id: String = "",
    @FlexibleId @Json(name = "_id") val mongoId: String = "",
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
data class AuthMeResponse(
    @Json(name = "user") val user: RemoteUserDto? = null,
    @Json(name = "message") val message: String = ""
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    @Json(name = "accessToken") val accessToken: String = "",
    @Json(name = "refreshToken") val refreshToken: String? = null,
    @Json(name = "access_token") val accessTokenSnake: String? = null,
    @Json(name = "refresh_token") val refreshTokenSnake: String? = null,
    @Json(name = "message") val message: String = "",
    @Json(name = "user") val user: RemoteUserDto? = null
) {
    val resolvedAccessToken: String get() = accessToken.ifBlank { accessTokenSnake.orEmpty() }
    val resolvedRefreshToken: String? get() = refreshToken?.takeIf { it.isNotBlank() } ?: refreshTokenSnake
}

@JsonClass(generateAdapter = true)
data class BasicMessageResponse(
    @Json(name = "success") val success: Boolean = true,
    @Json(name = "ok") val ok: Boolean = true,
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
    @Json(name = "discount") val discountAlt: Int = 0,
    @Json(name = "message") val message: String = ""
) {
    val resolvedDiscountInr: Int get() = if (discountInr > 0) discountInr else discountAlt
}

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
    @Json(name = "order_number") val orderNumber: String = "",
    @Json(name = "orderNumber") val orderNumberCamel: String = "",
    @Json(name = "status") val status: String = "PENDING",
    @Json(name = "payment_status") val paymentStatus: String = "PENDING",
    @Json(name = "step_index") val stepIndex: Int = 0,
    @Json(name = "total_inr") val totalInr: Int? = null,
    @Json(name = "total") val totalAlt: Double? = null,
    @Json(name = "items_summary") val itemsSummary: String? = null,
    @Json(name = "payment_method") val paymentMethod: String? = null,
    @Json(name = "delivery_city") val deliveryCity: String? = null,
    @Json(name = "estimated_delivery") val estimatedDelivery: String = "",
    @Json(name = "courier_name") val courierName: String = "",
    @Json(name = "tracking_number") val trackingNumber: String = "",
    @Json(name = "updated_at") val updatedAt: String = "",
    @Json(name = "courier_note") val courierNote: String = ""
) {
    val resolvedOrderNumber: String get() = orderNumber.ifBlank { orderNumberCamel }
    val resolvedTotalInr: Int? get() = totalInr ?: totalAlt?.toInt()
}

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

data class RemoteNotificationDto(
    @FlexibleId @Json(name = "id") val id: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "body") val body: String = "",
    @Json(name = "message") val messageAlt: String = "",
    @Json(name = "timestamp") val timestamp: String = "",
    @Json(name = "createdAt") val createdAt: String = "",
    @Json(name = "category") val category: String = "UPDATE",
    @Json(name = "is_unread") val isUnread: Boolean = true,
    @Json(name = "product_id") val productId: String? = null,
    @Json(name = "order_number") val orderNumber: String? = null
)

data class RemoteBannerDto(
    @FlexibleId @Json(name = "id") val id: String = "",
    @FlexibleId @Json(name = "_id") val mongoId: String = "",
    @Json(name = "layout") val layout: String = "slide",
    @Json(name = "placement") val placement: String = "home",
    @Json(name = "image") val image: String? = null,
    @Json(name = "imageMobile") val imageMobile: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "mainImage") val mainImage: String? = null,
    @Json(name = "alt") val alt: String = "",
    @Json(name = "eyebrow") val eyebrow: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "heading") val heading: String = "",
    @Json(name = "headline") val headline: String = "",
    @Json(name = "subtitle") val subtitle: String = "",
    @Json(name = "subheadingText") val subheadingText: String = "",
    @Json(name = "paragraph") val paragraph: String = "",
    @Json(name = "offerText") val offerText: String = "",
    @Json(name = "price_highlight") val priceHighlight: String = "",
    @Json(name = "ctaText") val ctaText: String = "",
    @Json(name = "cta_label") val ctaLabel: String = "",
    @Json(name = "ctaUrl") val ctaUrl: String = "",
    @Json(name = "href") val href: String = "",
    @Json(name = "badge_text") val badgeText: String = "",
    @Json(name = "linked_product_id") val linkedProductId: String? = null,
    @Json(name = "linked_category") val linkedCategory: String? = null,
    @Json(name = "active") val active: Boolean = true
) {
    val resolvedId: String get() = id.ifBlank { mongoId }
    val resolvedImageUrl: String?
        get() = listOf(imageMobile, image, imageUrl, mainImage)
            .firstOrNull { !it.isNullOrBlank() }
    val resolvedHeadline: String
        get() = listOf(headline, heading, title, alt)
            .firstOrNull { it.isNotBlank() } ?: ""
    val resolvedSubtitle: String
        get() = listOf(subtitle, subheadingText, paragraph)
            .firstOrNull { it.isNotBlank() } ?: ""
    val resolvedCtaLabel: String
        get() = ctaText.ifBlank { ctaLabel }
    val resolvedPriceHighlight: String
        get() = offerText.ifBlank { priceHighlight }
    val resolvedLinkedProductId: String?
        get() {
            if (!linkedProductId.isNullOrBlank()) return linkedProductId
            val targetUrl = ctaUrl.ifBlank { href }
            val match = Regex("[?&]id=([A-Za-z0-9_-]+)").find(targetUrl)
            return match?.groupValues?.getOrNull(1)
        }
}

@JsonClass(generateAdapter = true)
data class SlideshowSettingsDto(
    @Json(name = "intervalSeconds") val intervalSeconds: Double = 3.0,
    @Json(name = "autoplay") val autoplay: Boolean = true
)

@JsonClass(generateAdapter = true)
data class CatalogBannersEnvelope(
    @Json(name = "banners") val banners: List<RemoteBannerDto> = emptyList(),
    @Json(name = "slideshowSettings") val slideshowSettings: SlideshowSettingsDto? = null
)

data class RemoteLookupItemDto(
    @FlexibleId @Json(name = "id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "icon") val icon: String = ""
)

@JsonClass(generateAdapter = true)
data class CatalogLookupsResponse(
    @Json(name = "announcements") val announcements: List<String> = emptyList(),
    @Json(name = "categories") val categories: List<RemoteLookupItemDto> = emptyList(),
    @Json(name = "brands") val brands: List<RemoteLookupItemDto> = emptyList()
)

data class RemoteProductReviewDto(
    @FlexibleId @Json(name = "id") val id: String = "",
    @Json(name = "author_name") val authorName: String = "",
    @Json(name = "userName") val userName: String = "",
    @Json(name = "rating") val rating: Int = 5,
    @Json(name = "comment") val comment: String = "",
    @Json(name = "verified_purchase") val verifiedPurchase: Boolean = true,
    @Json(name = "created_at") val createdAt: String = "",
    @Json(name = "createdAt") val createdAtCamel: String = ""
) {
    val resolvedAuthor: String get() = authorName.ifBlank { userName }.ifBlank { "Verified Buyer" }
    val resolvedDate: String get() = createdAt.ifBlank { createdAtCamel }
}

@JsonClass(generateAdapter = true)
data class CatalogReviewsEnvelope(
    @Json(name = "reviews") val reviews: List<RemoteProductReviewDto> = emptyList(),
    @Json(name = "count") val count: Int = 0,
    @Json(name = "average") val average: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class HealthResponse(
    @Json(name = "status") val status: String = "ok",
    @Json(name = "ok") val ok: Boolean = true
)

@JsonClass(generateAdapter = true)
data class RemoteFlavorDto(
    @Json(name = "name") val name: String = "",
    @Json(name = "image") val image: String = ""
)

data class RemoteProductDto(
    @FlexibleId @Json(name = "id") val id: String = "",
    @FlexibleId @Json(name = "_id") val mongoId: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "brand") val brand: String = "Muscle Tonik",
    @Json(name = "category") val category: String = "whey-protein",
    @Json(name = "price") val price: Double? = null,
    @Json(name = "price_inr") val priceInrSnake: Int? = null,
    @Json(name = "oldPrice") val oldPrice: Double? = null,
    @Json(name = "mrp_inr") val mrpInrSnake: Int? = null,
    @Json(name = "crazyDeal") val crazyDeal: Boolean = false,
    @Json(name = "crazyDealPrice") val crazyDealPrice: Double? = null,
    @Json(name = "weight") val weight: String = "",
    @Json(name = "weight_label") val weightLabelSnake: String = "",
    @Json(name = "weightOptions") val weightOptions: List<String> = emptyList(),
    @Json(name = "size_options") val sizeOptionsSnake: List<String> = emptyList(),
    @Json(name = "images") val images: List<String> = emptyList(),
    @Json(name = "image_url") val imageUrlSnake: String? = null,
    @Json(name = "galleryImages") val galleryImages: List<String> = emptyList(),
    @Json(name = "gallery_urls") val galleryUrlsSnake: List<String> = emptyList(),
    @Json(name = "stock") val stock: Int? = null,
    @Json(name = "stock_quantity") val stockQuantitySnake: Int? = null,
    @Json(name = "in_stock") val inStockSnake: Boolean? = null,
    @Json(name = "status") val status: String = "active",
    @Json(name = "hidden") val hidden: Boolean = false,
    @Json(name = "rating") val rating: Double? = null,
    @Json(name = "reviews") val reviewsCount: Int? = null,
    @Json(name = "review_count") val reviewCountSnake: Int? = null,
    @Json(name = "badge") val badge: String = "",
    @Json(name = "featured") val featured: Boolean = false,
    @Json(name = "deal") val deal: Boolean = false,
    @Json(name = "newArrival") val newArrival: Boolean = false,
    @Json(name = "is_launching_offer") val isLaunchingOfferSnake: Boolean = false,
    @Json(name = "is_trending") val isTrendingSnake: Boolean = false,
    @Json(name = "is_new") val isNewSnake: Boolean = false,
    @Json(name = "short") val shortDesc: String = "",
    @Json(name = "desc") val desc: String = "",
    @Json(name = "description") val descriptionSnake: String = "",
    @Json(name = "benefits") val benefits: List<String> = emptyList(),
    @Json(name = "ingredients") val ingredients: String? = null,
    @Json(name = "nutrition_info") val nutritionInfo: String? = null,
    @Json(name = "protein") val protein: String = "",
    @Json(name = "servings") val servings: Int = 0,
    @Json(name = "calories") val calories: Int = 0,
    @Json(name = "how_to_use") val howToUse: String? = null,
    @Json(name = "flavor") val flavor: String = "",
    @Json(name = "flavors") val flavors: List<RemoteFlavorDto> = emptyList(),
    @Json(name = "flavor_options") val flavorOptionsSnake: List<String> = emptyList()
) {
    val resolvedId: String get() = id.ifBlank { mongoId }
    val resolvedPriceInr: Int
        get() {
            val base = (price?.toInt() ?: priceInrSnake ?: 0)
            val dealP = crazyDealPrice?.toInt() ?: 0
            return if (crazyDeal && dealP in 1 until base) dealP else base
        }
    val resolvedMrpInr: Int
        get() = (oldPrice?.toInt() ?: mrpInrSnake ?: resolvedPriceInr).coerceAtLeast(resolvedPriceInr)
    val resolvedStock: Int
        get() = (stock ?: stockQuantitySnake ?: if (inStockSnake == false) 0 else 25).coerceAtLeast(0)
    val isActiveAndVisible: Boolean
        get() = !hidden && !status.equals("hidden", ignoreCase = true) && !status.equals("archived", ignoreCase = true)
    val resolvedWeight: String
        get() = weight.ifBlank { weightLabelSnake }.ifBlank { "Standard" }
    val resolvedPrimaryImage: String?
        get() = images.firstOrNull { it.isNotBlank() } ?: imageUrlSnake?.takeIf { it.isNotBlank() }
    val resolvedGallery: List<String>
        get() = (images + galleryImages + galleryUrlsSnake).filter { it.isNotBlank() }.distinct()
    val resolvedDescription: String
        get() = desc.ifBlank { descriptionSnake }.ifBlank { shortDesc }
    val resolvedReviewsCount: Int
        get() = reviewsCount ?: reviewCountSnake ?: 0
    val resolvedFlavors: List<String>
        get() {
            val fromObj = flavors.map { it.name.trim() }.filter { it.isNotEmpty() }
            if (fromObj.isNotEmpty()) return fromObj
            val fromStr = flavor.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (fromStr.isNotEmpty()) return fromStr
            return flavorOptionsSnake.ifEmpty { listOf("Standard") }
        }
    val resolvedSizes: List<String>
        get() = weightOptions.ifEmpty { sizeOptionsSnake }.ifEmpty { listOf(resolvedWeight) }
    val resolvedNutritionInfo: String?
        get() {
            if (!nutritionInfo.isNullOrBlank()) return nutritionInfo
            val parts = buildList {
                if (protein.isNotBlank()) add("Protein: $protein")
                if (servings > 0) add("Servings: $servings")
                if (calories > 0) add("Calories: $calories kcal")
            }
            return parts.takeIf { it.isNotEmpty() }?.joinToString(" • ")
        }
}

@JsonClass(generateAdapter = true)
data class CatalogMetaDto(
    @Json(name = "total") val total: Int = 0,
    @Json(name = "page") val page: Int = 1,
    @Json(name = "limit") val limit: Int = 50,
    @Json(name = "totalPages") val totalPages: Int = 1
)

@JsonClass(generateAdapter = true)
data class CatalogProductsEnvelope(
    @Json(name = "data") val data: List<RemoteProductDto> = emptyList(),
    @Json(name = "meta") val meta: CatalogMetaDto? = null
)

data class RemoteCatalogAlertDto(
    @FlexibleId @Json(name = "id") val id: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "description") val description: String = "",
    @Json(name = "body") val body: String = "",
    @Json(name = "type") val type: String = "UPDATE",
    @Json(name = "createdAt") val createdAt: String = "",
    @Json(name = "active") val active: Boolean = true
) {
    val resolvedBody: String get() = description.ifBlank { body }
}

data class FullCatalogResponse(
    @Json(name = "brands") val brands: List<RemoteLookupItemDto> = emptyList(),
    @Json(name = "categories") val categories: List<RemoteLookupItemDto> = emptyList(),
    @Json(name = "products") val products: List<RemoteProductDto> = emptyList(),
    @Json(name = "banners") val banners: List<RemoteBannerDto> = emptyList(),
    @Json(name = "alerts") val alerts: List<RemoteCatalogAlertDto> = emptyList()
)

interface MuscleTonikApiService {

    @GET("catalog")
    suspend fun getFullCatalog(): Response<FullCatalogResponse>

    @GET("catalog/products")
    suspend fun getProducts(
        @Query("search") search: String? = null,
        @Query("category") category: String? = null,
        @Query("brand") brand: String? = null,
        @Query("sort") sort: String? = null,
        @Query("page") page: Int? = 1,
        @Query("limit") limit: Int? = 100
    ): Response<CatalogProductsEnvelope>

    @GET("catalog/products/{id}")
    suspend fun getProductById(@Path("id") id: String): Response<RemoteProductDto>

    @GET("catalog/banners")
    suspend fun getBanners(): Response<CatalogBannersEnvelope>

    @GET("catalog/lookups")
    suspend fun getLookups(): Response<CatalogLookupsResponse>

    @GET("catalog/products/{id}/reviews")
    suspend fun getProductReviews(@Path("id") id: String): Response<CatalogReviewsEnvelope>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest = RefreshTokenRequest()): Response<AuthResponse>

    @POST("auth/otp/request")
    suspend fun requestOtp(@Body request: SendOtpRequest): Response<OtpRequestResponse>

    @POST("auth/otp/verify")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): Response<AuthResponse>

    @POST("auth/forgot-password/lookup")
    suspend fun forgotPasswordLookup(@Body request: ForgotPasswordLookupRequest): Response<ForgotPasswordLookupResponse>

    @POST("auth/forgot-password/otp")
    suspend fun forgotPasswordSendOtp(@Body request: ForgotPasswordOtpRequest): Response<OtpRequestResponse>

    @POST("auth/forgot-password/verify")
    suspend fun forgotPasswordVerifyOtp(@Body request: ForgotPasswordVerifyRequest): Response<ForgotPasswordVerifyResponse>

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<BasicMessageResponse>

    @GET("auth/me")
    suspend fun getProfile(): Response<AuthMeResponse>

    @PATCH("auth/profile")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): Response<AuthMeResponse>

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
    suspend fun getOrders(): Response<ResponseBody>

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
    suspend fun getNotifications(): Response<ResponseBody>
}

object MuscleTonikNetwork {
    private val refreshLock = Any()

    fun buildRetrofit(
        baseUrlOverride: String? = null,
        cookieJar: CookieJar = CookieJar.NO_COOKIES,
        tokenProvider: suspend () -> String,
        refreshTokenProvider: (suspend () -> String)? = null,
        onTokensRefreshed: (suspend (String, String?) -> Unit)? = null,
        onUnauthorized: () -> Unit = {}
    ): Retrofit {
        val moshi = MuscleTonikJson.moshi

        val rawUrl = baseUrlOverride ?: BuildConfig.API_BASE_URL
        val baseUrl = if (rawUrl.endsWith("/")) rawUrl else "$rawUrl/"

        val authInterceptor = Interceptor { chain ->
            val token = runBlocking { tokenProvider() }
            val original = chain.request()
            val requestBuilder = original.newBuilder()
                .header("Accept", "application/json")
                .header("X-Client-Platform", "android")
                .header("Cache-Control", "no-store")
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
                val hasCookies = (cookieJar as? PersistentCookieJar)?.hasActiveCookies() == true
                if (refreshToken.isBlank() && !hasCookies) {
                    onUnauthorized()
                    return@Authenticator null
                }

                val refreshClient = OkHttpClient.Builder()
                    .cookieJar(cookieJar)
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(12, TimeUnit.SECONDS)
                    .build()
                val refreshJson = if (refreshToken.isNotBlank()) {
                    moshi.adapter(RefreshTokenRequest::class.java)
                        .toJson(RefreshTokenRequest(refreshToken = refreshToken))
                } else {
                    "{}"
                }
                val refreshReq = Request.Builder()
                    .url("${baseUrl}auth/refresh")
                    .post(refreshJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .header("Accept", "application/json")
                    .header("X-Client-Platform", "android")
                    .build()

                var cookieRefreshed = false
                val refreshed = try {
                    refreshClient.newCall(refreshReq).execute().use { refreshResp ->
                        val bodyStr = refreshResp.body?.string().orEmpty()
                        if (refreshResp.isSuccessful) {
                            cookieRefreshed = true
                            if (bodyStr.isNotBlank()) {
                                runCatching { moshi.adapter(AuthResponse::class.java).fromJson(bodyStr) }.getOrNull()
                            } else null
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
                if (cookieRefreshed) {
                    return@Authenticator response.request.newBuilder().build()
                }

                onUnauthorized()
                null
            }
        }

        val okHttpClient = OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    fun createApiService(
        baseUrlOverride: String? = null,
        cookieJar: CookieJar = CookieJar.NO_COOKIES,
        tokenProvider: suspend () -> String,
        refreshTokenProvider: (suspend () -> String)? = null,
        onTokensRefreshed: (suspend (String, String?) -> Unit)? = null,
        onUnauthorized: () -> Unit = {}
    ): MuscleTonikApiService {
        return buildRetrofit(
            baseUrlOverride = baseUrlOverride,
            cookieJar = cookieJar,
            tokenProvider = tokenProvider,
            refreshTokenProvider = refreshTokenProvider,
            onTokensRefreshed = onTokensRefreshed,
            onUnauthorized = onUnauthorized
        ).create(MuscleTonikApiService::class.java)
    }

    fun createAdminService(
        baseUrlOverride: String? = null,
        cookieJar: CookieJar = CookieJar.NO_COOKIES,
        tokenProvider: suspend () -> String,
        refreshTokenProvider: (suspend () -> String)? = null,
        onTokensRefreshed: (suspend (String, String?) -> Unit)? = null,
        onUnauthorized: () -> Unit = {}
    ): MuscleTonikAdminApiService {
        return buildRetrofit(
            baseUrlOverride = baseUrlOverride,
            cookieJar = cookieJar,
            tokenProvider = tokenProvider,
            refreshTokenProvider = refreshTokenProvider,
            onTokensRefreshed = onTokensRefreshed,
            onUnauthorized = onUnauthorized
        ).create(MuscleTonikAdminApiService::class.java)
    }
}
