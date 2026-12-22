package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

enum class AppTab(val route: String) {
    HOME("home"),
    WISHLIST("wishlist"),
    CART("cart"),
    ALERTS("alerts"),
    MUSCLE("muscle")
}

enum class UserRole(val apiValue: String, val displayName: String) {
    CUSTOMER("CUSTOMER", "Customer"),
    STAFF("STAFF", "Staff"),
    SUPER_ADMIN("SUPER_ADMIN", "Super Admin"),
    PRODUCT_MANAGER("PRODUCT_MANAGER", "Product Manager"),
    ORDER_MANAGER("ORDER_MANAGER", "Order Manager"),
    CUSTOMER_SUPPORT("CUSTOMER_SUPPORT", "Customer Support"),
    INVENTORY_MANAGER("INVENTORY_MANAGER", "Inventory Manager"),
    MARKETING_MANAGER("MARKETING_MANAGER", "Marketing Manager");

    val isAdminRole: Boolean
        get() = this != CUSTOMER

    companion object {
        fun fromApi(raw: String?): UserRole {
            if (raw.isNullOrBlank()) return CUSTOMER
            val normalized = raw.trim().uppercase()
            return when (normalized) {
                "ADMIN", "SUPERUSER", "SUPER_ADMIN" -> SUPER_ADMIN
                "MANAGER", "STAFF" -> STAFF
                else -> entries.firstOrNull { it.apiValue == normalized } ?: CUSTOMER
            }
        }
    }
}

enum class TrainingGoal(
    val label: String,
    val subtitle: String,
    @DrawableRes val imageResId: Int
) {
    MUSCLE_BUILDING("Muscle Building", "Whey proteins & amino blends", R.drawable.img_prod_whey_1796144121751),
    WEIGHT_GAIN("Weight Gain", "Mass gainers & calorie combos", R.drawable.img_prod_preworkout_1796144122266),
    WEIGHT_LOSS("Weight Loss", "Zero-sugar isolates & burners", R.drawable.img_prod_wellness_1796144123199),
    STRENGTH_POWER("Strength & Power", "Micronised creatine & pre-workouts", R.drawable.img_prod_creatine_1796144123371),
    ENDURANCE("Endurance", "Intra-workout BCAAs & electrolytes", R.drawable.img_prod_preworkout_1796144122266),
    RECOVERY("Recovery", "EAAs, glutamine & collagen support", R.drawable.img_prod_whey_1796144121751),
    GENERAL_WELLNESS("General Wellness", "Multivitamins, fish oil & daily fuel", R.drawable.img_prod_wellness_1796144123199)
}

enum class SupplementCategory(val label: String) {
    ALL("All"),
    WHEY_PROTEIN("Whey Protein"),
    WHEY_ISOLATE("Whey Isolate"),
    MASS_GAINER("Mass Gainer"),
    CREATINE("Creatine"),
    PRE_WORKOUT("Pre-Workout"),
    BCAA("BCAA"),
    EAA("EAA"),
    VITAMINS("Vitamins"),
    FISH_OIL("Fish Oil"),
    PEANUT_BUTTER("Peanut Butter"),
    OATS("Oats"),
    PROTEIN_BARS("Protein Bars"),
    COLLAGEN("Collagen"),
    AMINO_ACIDS("Amino Acids"),
    ELECTROLYTES("Electrolytes"),
    PLANT_PROTEIN("Plant Protein"),
    ACCESSORIES("Accessories"),
    SHAKERS("Shakers"),
    HEALTH_WELLNESS("Health & Wellness")
}

enum class SortOption(val label: String) {
    FEATURED("Featured"),
    DISCOUNT_HIGH("Biggest Savings"),
    PRICE_LOW_HIGH("Price: Low to High"),
    PRICE_HIGH_LOW("Price: High to Low"),
    RATING_HIGH("Top Rated")
}

data class HeroBannerOffer(
    val id: String,
    val eyebrow: String,
    val headline: String,
    val priceHighlight: String,
    val subtitle: String,
    val ctaLabel: String,
    val badgeText: String,
    val linkedProductId: String?,
    val linkedCategory: SupplementCategory? = null,
    @DrawableRes val imageResId: Int,
    val imageUrl: String? = null
)

data class StoreAlertItem(
    val id: String,
    val title: String,
    val body: String,
    val timestampLabel: String,
    val categoryTag: String,
    val isUnread: Boolean = true,
    val linkedProductId: String? = null,
    val linkedOrderNumber: String? = null
)

data class ProductFaq(
    val question: String,
    val answer: String
)

data class Product(
    val id: String,
    val name: String,
    val brand: String,
    val category: SupplementCategory,
    val goals: List<TrainingGoal>,
    val priceInr: Int,
    val mrpInr: Int,
    val weightLabel: String,
    val sizeOptions: List<String>,
    val flavorOptions: List<String>,
    val defaultFlavor: String,
    val servingsInfo: String,
    val rating: Double? = null,
    val reviewCount: Int = 0,
    val inStock: Boolean = true,
    val stockQuantity: Int = 25,
    val tags: List<String> = emptyList(),
    @DrawableRes val imageResId: Int,
    val imageUrl: String? = null,
    val galleryUrls: List<String> = emptyList(),
    val description: String,
    val benefits: List<String> = emptyList(),
    val ingredients: String? = null,
    val nutritionInfo: String? = null,
    val howToUse: String? = null,
    val faqs: List<ProductFaq> = emptyList(),
    val batchPrefix: String = "",
    val promoLabel: String? = null,
    val isBestseller: Boolean = false,
    val isTrending: Boolean = false,
    val isLaunchingOffer: Boolean = false,
    val isNew: Boolean = false,
    val freebieBadge: String? = null,
    val isCodEligible: Boolean = true
) {
    val discountPercent: Int
        get() = if (mrpInr > priceInr && mrpInr > 0) (((mrpInr - priceInr) * 100) / mrpInr) else 0
}

data class DailyStackSlot(
    val id: String,
    val timeLabel: String,
    val title: String,
    val dosage: String,
    val linkedProductId: String
)

data class MemberProfile(
    val isSignedIn: Boolean = false,
    val isVpsSynced: Boolean = false,
    val role: UserRole = UserRole.CUSTOMER,
    val permissions: Set<String> = emptySet(),
    val email: String = "",
    val fullName: String = "",
    val phone: String = "",
    val memberId: String = "",
    val passToken: String? = null,
    val tier: String = "Member",
    val rewardPoints: Int = 0,
    val addressLine: String = "",
    val city: String = "Jalandhar",
    val state: String = "Punjab",
    val pincode: String = "144003"
) {
    val isAdmin: Boolean
        get() = isSignedIn && isVpsSynced && role.isAdminRole

    fun hasPermission(permission: String): Boolean {
        if (!isAdmin) return false
        if (role == UserRole.SUPER_ADMIN || "*" in permissions) return true
        return permission in permissions
    }
}

data class PincodeCheckResult(
    val pincode: String,
    val isValid: Boolean,
    val isPunjabCodEligible: Boolean,
    val etaLabel: String,
    val message: String
)

data class TrackedOrderStatus(
    val orderNumber: String,
    val statusLabel: String,
    val currentStep: Int,
    val estimatedDelivery: String,
    val detailNote: String,
    val courierName: String = "",
    val trackingNumber: String = "",
    val updatedAtLabel: String = "",
    val sourceLabel: String
)

data class CouponValidationState(
    val code: String? = null,
    val discountInr: Int = 0,
    val isValidating: Boolean = false,
    val isServerVerified: Boolean = false,
    val message: String? = null
)

data class SealVerificationResult(
    val isAuthentic: Boolean,
    val isServerError: Boolean = false,
    val batchCode: String,
    val productName: String = "",
    val batchDetails: String = "",
    val verifiedAt: String = "",
    val message: String
)

object PincodeValidator {
    /**
     * Preliminary client-side PIN check for Punjab COD range (140xxx-160xxx).
     * The Muscle Tonik Hostinger VPS backend makes the final delivery & COD eligibility decision.
     */
    fun evaluate(rawPin: String): PincodeCheckResult {
        val pin = rawPin.filter { it.isDigit() }
        if (pin.length != 6 || pin.startsWith("0")) {
            return PincodeCheckResult(
                pincode = pin,
                isValid = false,
                isPunjabCodEligible = false,
                etaLabel = "",
                message = "Enter a valid 6-digit Indian PIN code"
            )
        }
        val prefix3 = pin.take(3).toIntOrNull() ?: 0
        val isPunjab = prefix3 in 140..160
        return if (isPunjab) {
            PincodeCheckResult(
                pincode = pin,
                isValid = true,
                isPunjabCodEligible = true,
                etaLabel = "Est. 1–2 Days • Punjab Hub",
                message = "Preliminary check: Punjab PIN $pin eligible for COD & Prepaid (confirmed by backend at checkout)."
            )
        } else {
            PincodeCheckResult(
                pincode = pin,
                isValid = true,
                isPunjabCodEligible = false,
                etaLabel = "Est. 3–5 Days • Pan-India",
                message = "Preliminary check: PIN $pin supports Prepaid (UPI/Cards/Net Banking). COD is Punjab-only (140xxx–160xxx)."
            )
        }
    }
}

fun normalizeMediaUrl(url: String?): String? {
    val trimmed = url?.trim()
    if (trimmed.isNullOrEmpty()) return null
    val lower = trimmed.lowercase()
    if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("file:")) {
        return null
    }
    return when {
        lower.startsWith("https://") -> trimmed
        lower.startsWith("http://") -> trimmed
        trimmed.startsWith("//") -> "https:$trimmed"
        trimmed.startsWith("/") -> "https://api.muscletonik.com$trimmed"
        else -> "https://muscletonik.com/$trimmed"
    }
}

data class LookupItem(
    val id: String,
    val name: String
)

data class ProductReviewItem(
    val id: String,
    val authorName: String,
    val rating: Int,
    val comment: String,
    val verifiedPurchase: Boolean,
    val createdAt: String
)

fun formatInr(amount: Int): String {
    val negative = amount < 0
    val str = kotlin.math.abs(amount).toString()
    val formatted = if (str.length <= 3) {
        "₹$str"
    } else {
        val lastThree = str.takeLast(3)
        val rest = str.dropLast(3)
        val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
        "₹$grouped,$lastThree"
    }
    return if (negative) "-$formatted" else formatted
}
