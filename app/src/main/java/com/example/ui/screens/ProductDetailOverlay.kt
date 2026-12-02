package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PincodeCheckResult
import com.example.data.Product
import com.example.data.formatInr
import com.example.ui.components.ProductRemoteOrLocalImage
import com.example.ui.components.TrendingProductCard
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.DarkGraphite
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.DiscountOrange
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElectricLimeContainer
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.HeartRed
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.OfferYellow
import com.example.ui.theme.PureWhite

private val DETAIL_TABS = listOf(
    "Description",
    "Benefits",
    "Ingredients",
    "Nutrition",
    "How to Use",
    "Reviews",
    "FAQs"
)

@Composable
fun ProductDetailOverlay(
    product: Product,
    relatedProducts: List<Product>,
    favoriteIds: Set<String>,
    isFavorite: Boolean,
    pincodeCheck: PincodeCheckResult,
    onBack: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onUpdatePincode: (String) -> Unit,
    onAddToBag: (variant: String, quantity: Int, buyNow: Boolean) -> Unit,
    onOpenRelatedProduct: (String) -> Unit,
    onQuickAddRelated: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val haptic = LocalHapticFeedback.current

    var selectedFlavor by remember(product.id) { mutableStateOf(product.defaultFlavor) }
    var selectedSize by remember(product.id) {
        mutableStateOf(product.sizeOptions.firstOrNull() ?: product.weightLabel)
    }
    var quantity by remember(product.id) { mutableIntStateOf(1) }
    var selectedTabIndex by remember(product.id) { mutableIntStateOf(0) }
    var pinInput by remember(pincodeCheck.pincode) { mutableStateOf(pincodeCheck.pincode) }

    val galleryUrls: List<String?> = remember(product.id) {
        val remote = (listOfNotNull(product.imageUrl) + product.galleryUrls).distinct()
        if (remote.isNotEmpty()) remote else listOf(null, null)
    }
    val pagerState = rememberPagerState(pageCount = { galleryUrls.size })

    val variantLabel = if (selectedSize.isNotBlank() && selectedSize != product.weightLabel) {
        "$selectedFlavor • $selectedSize"
    } else {
        selectedFlavor
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepCharcoal)
            .testTag("product_detail_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 128.dp)
        ) {
            // Swipeable Product Image Gallery
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(ElevatedGraphite)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    ProductRemoteOrLocalImage(
                        imageUrl = galleryUrls[page],
                        fallbackResId = product.imageResId,
                        contentDescription = "${product.name} image ${page + 1}",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Bottom fade into dark charcoal
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, DeepCharcoal)
                            )
                        )
                )

                // Top floating back & wishlist buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = DeepCharcoal.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onBack)
                            .testTag("detail_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = PureWhite
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = DeepCharcoal.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleFavorite(product.id)
                            }
                            .testTag("detail_fav_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = stringResource(R.string.cd_favorite),
                                tint = if (isFavorite) HeartRed else PureWhite
                            )
                        }
                    }
                }

                // Bottom badges + gallery page indicator
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (product.discountPercent > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = DiscountOrange
                            ) {
                                Text(
                                    text = "${product.discountPercent}% OFF",
                                    color = PureWhite,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = DarkGraphite.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, if (product.inStock) FreshGreen else DiscountOrange)
                        ) {
                            Text(
                                text = if (product.inStock) "In Stock" else "Out of Stock",
                                color = if (product.inStock) FreshGreen else DiscountOrange,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(galleryUrls.size) { index ->
                            val active = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (active) 20.dp else 6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) ElectricLime else GraphiteBorder)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Brand + Verified Reviews (only when supported by real reviews)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.brand.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = ElectricLime
                    )
                    if (product.rating != null && product.reviewCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = OfferYellow,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${product.rating} (${product.reviewCount} reviews)",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite
                            )
                        }
                    }
                }

                Text(
                    text = product.name,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                    color = PureWhite
                )

                // Pricing Block
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = formatInr(product.priceInr),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                        color = ElectricLime
                    )
                    if (product.mrpInr > product.priceInr) {
                        Text(
                            text = formatInr(product.mrpInr),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MutedGrey,
                            textDecoration = TextDecoration.LineThrough,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    product.freebieBadge?.let { freebie ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = FreshGreen
                        ) {
                            Text(
                                text = freebie,
                                color = InkBlack,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Size Selector
                if (product.sizeOptions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Select Size",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(product.sizeOptions) { sizeOpt ->
                                val isSelected = sizeOpt == selectedSize
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) ElectricLime else DarkGraphite,
                                    border = BorderStroke(1.dp, if (isSelected) ElectricLime else GraphiteBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedSize = sizeOpt }
                                ) {
                                    Text(
                                        text = sizeOpt,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) InkBlack else PureWhite,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Flavor / Variant Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Select Flavour / Variant",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(product.flavorOptions) { flavor ->
                            val isSelected = flavor == selectedFlavor
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) ElectricLime else DarkGraphite,
                                border = BorderStroke(1.dp, if (isSelected) ElectricLime else GraphiteBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedFlavor = flavor }
                            ) {
                                Text(
                                    text = flavor,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) InkBlack else PureWhite,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                // Delivery PIN Code Checker
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DarkGraphite,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalShipping,
                                contentDescription = null,
                                tint = ElectricLime,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Check Delivery & COD PIN",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = PureWhite
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(6)
                                    pinInput = digits
                                    if (digits.length == 6) onUpdatePincode(digits)
                                },
                                placeholder = { Text("Enter 6-digit PIN", color = MutedGrey) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricLime,
                                    unfocusedBorderColor = GraphiteBorder,
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite,
                                    focusedContainerColor = DeepCharcoal,
                                    unfocusedContainerColor = DeepCharcoal
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onUpdatePincode(pinInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElevatedGraphite),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Text("Check", color = ElectricLime, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            text = pincodeCheck.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (pincodeCheck.isPunjabCodEligible) FreshGreen else CoolGrey
                        )
                    }
                }

                // 7 Organized Product Information Tabs
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DETAIL_TABS.indices.toList()) { idx ->
                            val selected = selectedTabIndex == idx
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) ElectricLime else DarkGraphite,
                                border = BorderStroke(1.dp, if (selected) ElectricLime else GraphiteBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedTabIndex = idx }
                                    .testTag("detail_tab_$idx")
                            ) {
                                Text(
                                    text = DETAIL_TABS[idx],
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Black else FontWeight.Medium
                                    ),
                                    color = if (selected) InkBlack else CoolGrey,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DarkGraphite,
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AnimatedContent(
                            targetState = selectedTabIndex,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "detail_tab_content",
                            modifier = Modifier.padding(16.dp)
                        ) { tab ->
                            when (tab) {
                                0 -> Text(
                                    text = product.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CoolGrey
                                )
                                1 -> {
                                    if (product.benefits.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            product.benefits.forEach { benefit ->
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = null,
                                                        tint = ElectricLime,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = benefit,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = PureWhite
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "Detailed product benefits sync from muscletonik.com for this SKU.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CoolGrey
                                        )
                                    }
                                }
                                2 -> Text(
                                    text = product.ingredients ?: "Exact ingredient list loads directly from the official muscletonik.com product record to ensure label accuracy.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CoolGrey
                                )
                                3 -> Text(
                                    text = product.nutritionInfo ?: "Nutrition facts panel syncs directly from muscletonik.com. Always verify the physical supplement label upon delivery.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CoolGrey
                                )
                                4 -> Text(
                                    text = product.howToUse ?: "Follow the manufacturer's recommended usage printed on the container.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CoolGrey
                                )
                                5 -> {
                                    if (product.rating != null && product.reviewCount > 0) {
                                        Text(
                                            text = "Verified customer rating: ${product.rating} / 5 across ${product.reviewCount} reviews on muscletonik.com.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PureWhite
                                        )
                                    } else {
                                        Text(
                                            text = "Verified customer reviews will appear here once synced from the muscletonik.com backend.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CoolGrey
                                        )
                                    }
                                }
                                else -> {
                                    if (product.faqs.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            product.faqs.forEach { faq ->
                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Text(
                                                        text = faq.question,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = PureWhite
                                                    )
                                                    Text(
                                                        text = faq.answer,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = CoolGrey
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.VerifiedUser,
                                                    contentDescription = null,
                                                    tint = FreshGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "How do I verify authenticity?",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = PureWhite
                                                )
                                            }
                                            Text(
                                                text = "Open the Muscle tab and enter the product batch code in the Authenticity Seal Verifier to validate against muscletonik.com.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CoolGrey
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Frequently Bought Together / Related Products
                if (relatedProducts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "FREQUENTLY BOUGHT TOGETHER",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = PureWhite
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(relatedProducts, key = { "rel_${it.id}" }) { rel ->
                                TrendingProductCard(
                                    product = rel,
                                    isFavorite = rel.id in favoriteIds,
                                    onCardClick = { onOpenRelatedProduct(rel.id) },
                                    onToggleFavorite = { onToggleFavorite(rel.id) },
                                    onAddToCart = { onQuickAddRelated(rel) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom Purchase Bar: Quantity + Add to Cart + Buy Now
        Surface(
            color = DarkGraphite,
            border = BorderStroke(1.dp, GraphiteBorder),
            shadowElevation = 18.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Quantity Stepper
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DeepCharcoal,
                        border = BorderStroke(1.dp, GraphiteBorder)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clickable { if (quantity > 1) quantity-- },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Remove,
                                    contentDescription = stringResource(R.string.cd_remove_quantity),
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "$quantity",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clickable { quantity++ },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = stringResource(R.string.cd_add_quantity),
                                    tint = ElectricLime,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Add to Cart Button
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAddToBag(variantLabel, quantity, false)
                            onBack()
                        },
                        enabled = product.inStock,
                        border = BorderStroke(1.dp, ElectricLime),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_add_to_bag_button")
                    ) {
                        Text(
                            text = "Add to Cart",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ElectricLime
                        )
                    }

                    // Buy Now Button
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAddToBag(variantLabel, quantity, true)
                        },
                        enabled = product.inStock,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_buy_now_button")
                    ) {
                        Text(
                            text = "Buy Now",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = InkBlack
                        )
                    }
                }
            }
        }
    }
}
