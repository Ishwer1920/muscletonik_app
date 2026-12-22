package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppTab
import com.example.data.Product
import com.example.data.formatInr
import com.example.data.normalizeMediaUrl
import com.example.ui.theme.BottomNavBorder
import com.example.ui.theme.BottomNavDark
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.DarkGraphite
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.DiscountOrange
import com.example.ui.theme.DiscountRed
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.HeartRed
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.OfferYellow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedBlue
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Loads live remote product photography via Coil when the VPS API provides a URL,
 * falling back seamlessly to approved Muscle Tonik brand drawables.
 */
@Composable
fun ProductRemoteOrLocalImage(
    imageUrl: String?,
    fallbackResId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val normalized = normalizeMediaUrl(imageUrl)
    if (!normalized.isNullOrBlank()) {
        AsyncImage(
            model = normalized,
            contentDescription = contentDescription,
            placeholder = painterResource(id = fallbackResId),
            error = painterResource(id = fallbackResId),
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(ElevatedGraphite),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = fallbackResId),
                contentDescription = contentDescription,
                contentScale = contentScale,
                alpha = 0.72f,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Official Muscle Tonik emblem fetched from muscletonik.com, rendered in a crisp
 * rounded white badge with subtle electric-lime edge so it stands out on dark surfaces.
 */
@Composable
fun MuscleTonikLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    cornerRadius: Dp = 10.dp,
    showLimeBorder: Boolean = true
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(PureWhite)
            .then(
                if (showLimeBorder) Modifier.border(1.2.dp, ElectricLime.copy(alpha = 0.85f), shape)
                else Modifier
            )
            .padding((size.value * 0.08f).dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_muscle_tonik_official),
            contentDescription = "Muscle Tonik Official Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Premium Deep Charcoal Top Navigation Header with remote-manageable animated announcement strip,
 * Hamburger menu, Muscle Tonik logo + Lime brand wordmark, Search & Notification controls.
 */
@Composable
fun MuscleTonikTopHeader(
    announcements: List<String>,
    unreadAlertsCount: Int,
    onMenuClick: () -> Unit,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onLogoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeAnnouncements = announcements.ifEmpty { listOf("YOUR FITNESS JOURNEY STARTS HERE") }
    var currentIndex by remember(safeAnnouncements) { mutableIntStateOf(0) }

    LaunchedEffect(safeAnnouncements) {
        while (safeAnnouncements.size > 1) {
            delay(3600L)
            currentIndex = (currentIndex + 1) % safeAnnouncements.size
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(DeepCharcoal)
            .statusBarsPadding()
    ) {
        // Animated Promotional Announcement Strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF171E09), Color(0xFF202A0C), Color(0xFF171E09))
                    )
                )
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = safeAnnouncements[currentIndex % safeAnnouncements.size],
                transitionSpec = {
                    (slideInVertically { it } + fadeIn(tween(240))) togetherWith
                        (slideOutVertically { -it } + fadeOut(tween(220)))
                },
                label = "promo_announcement"
            ) { text ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(ElectricLime)
                    )
                    Text(
                        text = text.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            fontSize = 10.sp
                        ),
                        color = ElectricLime,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Main Navigation Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Hamburger Button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkGraphite)
                    .border(1.dp, GraphiteBorder, RoundedCornerShape(12.dp))
                    .clickable(onClick = onMenuClick)
                    .testTag("top_menu_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Menu,
                    contentDescription = stringResource(R.string.cd_menu),
                    tint = PureWhite,
                    modifier = Modifier.size(21.dp)
                )
            }

            // Center Official Muscle Tonik Logo + MUSCLE TONIK Wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onLogoClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("top_brand_logo")
            ) {
                MuscleTonikLogoMark(size = 36.dp, cornerRadius = 10.dp)
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = PureWhite,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                        ) {
                            append("MUSCLE ")
                        }
                        withStyle(
                            SpanStyle(
                                color = ElectricLime,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                        ) {
                            append("TONIK")
                        }
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp)
                )
            }

            // Right Search & Notification Icons
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkGraphite)
                        .border(1.dp, GraphiteBorder, RoundedCornerShape(12.dp))
                        .clickable(onClick = onSearchClick)
                        .testTag("top_search_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = PureWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkGraphite)
                        .border(1.dp, GraphiteBorder, RoundedCornerShape(12.dp))
                        .clickable(onClick = onNotificationsClick)
                        .testTag("top_notifications_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsNone,
                        contentDescription = stringResource(R.string.cd_notifications),
                        tint = PureWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    if (unreadAlertsCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 9.dp, end = 9.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ElectricLime)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(GraphiteBorder.copy(alpha = 0.7f))
        )
    }
}

/**
 * Premium 5-Tab Dark Bottom Navigation Bar:
 * Home | Wishlist | Cart (animated Electric Lime badge) | Alerts | Muscle (Verified Blue treatment)
 */
@Composable
fun MuscleTonikBottomBar(
    currentTab: AppTab,
    cartCount: Int,
    unreadAlertsCount: Int,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var badgePulse by remember { mutableStateOf(false) }

    LaunchedEffect(cartCount) {
        if (cartCount > 0) {
            badgePulse = true
            delay(180L)
            badgePulse = false
        }
    }

    val badgeScale by animateFloatAsState(
        targetValue = if (badgePulse) 1.28f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cart_badge_scale"
    )

    Surface(
        color = BottomNavDark,
        shadowElevation = 16.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BottomNavBorder)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(68.dp)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomBarItem(
                    label = stringResource(R.string.nav_home),
                    selected = currentTab == AppTab.HOME,
                    activeColor = ElectricLime,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTab(AppTab.HOME)
                    },
                    testTag = "nav_home",
                    iconContent = {
                        Icon(
                            imageVector = if (currentTab == AppTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = "Home",
                            tint = if (currentTab == AppTab.HOME) ElectricLime else CoolGrey,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                )

                BottomBarItem(
                    label = stringResource(R.string.nav_wishlist),
                    selected = currentTab == AppTab.WISHLIST,
                    activeColor = ElectricLime,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTab(AppTab.WISHLIST)
                    },
                    testTag = "nav_wishlist",
                    iconContent = {
                        Icon(
                            imageVector = if (currentTab == AppTab.WISHLIST) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Wishlist",
                            tint = if (currentTab == AppTab.WISHLIST) ElectricLime else CoolGrey,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                )

                BottomBarItem(
                    label = stringResource(R.string.nav_cart),
                    selected = currentTab == AppTab.CART,
                    activeColor = ElectricLime,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTab(AppTab.CART)
                    },
                    testTag = "nav_cart",
                    iconContent = {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (currentTab == AppTab.CART) Icons.Filled.ShoppingCart else Icons.Outlined.ShoppingCart,
                                contentDescription = "Cart",
                                tint = if (currentTab == AppTab.CART) ElectricLime else CoolGrey,
                                modifier = Modifier.size(23.dp)
                            )
                            if (cartCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 9.dp, y = (-7).dp)
                                        .scale(badgeScale)
                                        .size(19.dp)
                                        .clip(CircleShape)
                                        .background(ElectricLime)
                                        .border(1.5.dp, BottomNavDark, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (cartCount > 9) "9+" else cartCount.toString(),
                                        color = InkBlack,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }
                )

                BottomBarItem(
                    label = stringResource(R.string.nav_alerts),
                    selected = currentTab == AppTab.ALERTS,
                    activeColor = ElectricLime,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTab(AppTab.ALERTS)
                    },
                    testTag = "nav_alerts",
                    iconContent = {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (currentTab == AppTab.ALERTS) Icons.Filled.Notifications else Icons.Outlined.NotificationsNone,
                                contentDescription = "Alerts",
                                tint = if (currentTab == AppTab.ALERTS) ElectricLime else CoolGrey,
                                modifier = Modifier.size(23.dp)
                            )
                            if (unreadAlertsCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-2).dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(ElectricLime)
                                )
                            }
                        }
                    }
                )

                BottomBarItem(
                    label = stringResource(R.string.nav_muscle),
                    selected = currentTab == AppTab.MUSCLE,
                    activeColor = VerifiedBlue,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectTab(AppTab.MUSCLE)
                    },
                    testTag = "nav_muscle",
                    iconContent = {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Muscle Verified Hub",
                            tint = if (currentTab == AppTab.MUSCLE) VerifiedBlue else VerifiedBlue.copy(alpha = 0.78f),
                            modifier = Modifier.size(23.dp)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String,
    iconContent: @Composable () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "nav_item_scale"
    )
    val pillColor by animateColorAsState(
        targetValue = if (selected) activeColor.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(220),
        label = "nav_pill_color"
    )

    Column(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(pillColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        iconContent()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp
            ),
            color = if (selected) activeColor else CoolGrey,
            maxLines = 1
        )
    }
}

/**
 * Dark-Graphite Athletic Product Card with spring Wishlist Heart animation,
 * energetic discount pill, Electric Lime pricing, and animated Add-to-Cart confirmation.
 */
@Composable
fun StorefrontProductCard(
    product: Product,
    isFavorite: Boolean,
    onCardClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var justAdded by remember { mutableStateOf(false) }

    LaunchedEffect(justAdded) {
        if (justAdded) {
            delay(1100L)
            justAdded = false
        }
    }

    val heartScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.18f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "wishlist_heart_scale"
    )

    val ctaBg by animateColorAsState(
        targetValue = if (justAdded) FreshGreen else ElectricLime,
        animationSpec = tween(200),
        label = "add_cart_bg"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = DarkGraphite,
        border = BorderStroke(1.dp, GraphiteBorder),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onCardClick)
            .testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.98f)
                    .background(ElevatedGraphite)
            ) {
                ProductRemoteOrLocalImage(
                    imageUrl = product.imageUrl,
                    fallbackResId = product.imageResId,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize()
                )

                // Subtle bottom vignette for crisp badge readability
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, DarkGraphite.copy(alpha = 0.72f))
                            )
                        )
                )

                // Discount + Promo pills
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (product.discountPercent > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (product.discountPercent >= 50) DiscountRed else DiscountOrange
                        ) {
                            Text(
                                text = "${product.discountPercent}% OFF",
                                color = PureWhite,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    val secondaryTag = when {
                        product.isNew -> "NEW ARRIVAL" to FreshGreen
                        product.promoLabel != null -> product.promoLabel to DeepCharcoal.copy(alpha = 0.88f)
                        product.isBestseller -> "BESTSELLER" to DeepCharcoal.copy(alpha = 0.88f)
                        else -> null
                    }
                    secondaryTag?.let { (text, bg) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = bg,
                            border = if (bg != FreshGreen) BorderStroke(1.dp, ElectricLime.copy(alpha = 0.55f)) else null
                        ) {
                            Text(
                                text = text,
                                color = if (bg == FreshGreen) InkBlack else ElectricLime,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Floating Wishlist Heart Button
                Surface(
                    shape = CircleShape,
                    color = DeepCharcoal.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleFavorite()
                        }
                        .testTag("fav_${product.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = if (isFavorite) HeartRed else PureWhite,
                            modifier = Modifier
                                .size(19.dp)
                                .scale(heartScale)
                        )
                    }
                }

                // Optional freebie ribbon
                product.freebieBadge?.let { freebie ->
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = ElectricLime,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = freebie,
                            color = InkBlack,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 11.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.brand.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        ),
                        color = CoolGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (product.rating != null && product.reviewCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = OfferYellow,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${product.rating}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite
                            )
                        }
                    }
                }

                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = product.weightLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formatInr(product.priceInr),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = ElectricLime
                    )
                    if (product.mrpInr > product.priceInr) {
                        Text(
                            text = formatInr(product.mrpInr),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedGrey,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (product.inStock) ctaBg else ElevatedGraphite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = product.inStock) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            justAdded = true
                            onAddToCart()
                        }
                        .testTag("quick_add_${product.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (justAdded) Icons.Filled.Check else Icons.Outlined.AddShoppingCart,
                            contentDescription = null,
                            tint = if (product.inStock) InkBlack else MutedGrey,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                !product.inStock -> "Out of Stock"
                                justAdded -> "Added"
                                else -> "Add to Cart"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = if (product.inStock) InkBlack else MutedGrey
                        )
                    }
                }
            }
        }
    }
}

/**
 * Large Horizontal Editorial Card for TRENDING RIGHT NOW carousel.
 */
@Composable
fun TrendingProductCard(
    product: Product,
    isFavorite: Boolean,
    onCardClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var addedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(addedFeedback) {
        if (addedFeedback) {
            delay(1000L)
            addedFeedback = false
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = DarkGraphite,
        border = BorderStroke(1.dp, GraphiteBorder),
        shadowElevation = 6.dp,
        modifier = modifier
            .width(248.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onCardClick)
            .testTag("trending_card_${product.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .background(ElevatedGraphite)
            ) {
                ProductRemoteOrLocalImage(
                    imageUrl = product.imageUrl,
                    fallbackResId = product.imageResId,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, DeepCharcoal.copy(alpha = 0.85f))
                            )
                        )
                )

                if (product.discountPercent > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DiscountOrange,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${product.discountPercent}% OFF",
                            color = PureWhite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = DeepCharcoal.copy(alpha = 0.82f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleFavorite()
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = if (isFavorite) HeartRed else PureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = product.brand.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    ),
                    color = ElectricLime,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${product.weightLabel} • ${product.servingsInfo}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = formatInr(product.priceInr),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                            color = ElectricLime
                        )
                        if (product.mrpInr > product.priceInr) {
                            Text(
                                text = formatInr(product.mrpInr),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedGrey,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (addedFeedback) FreshGreen else ElectricLime,
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                addedFeedback = true
                                onAddToCart()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (addedFeedback) Icons.Filled.Check else Icons.Outlined.AddShoppingCart,
                                contentDescription = "Quick Add",
                                tint = InkBlack,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (addedFeedback) "Added" else "Add",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                color = InkBlack
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Smooth Shimmer Skeleton Placeholder for live catalog loading states.
 */
@Composable
fun ProductCardSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )
    val shimmerColor = ElevatedGraphite.copy(alpha = alpha)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = DarkGraphite,
        border = BorderStroke(1.dp, GraphiteBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(shimmerColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmerColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmerColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(shimmerColor)
            )
        }
    }
}

@Composable
fun ScallopedMemberAvatar(
    initials: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val petals = 8
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outer = this.size.minDimension * 0.48f
            val inner = this.size.minDimension * 0.37f
            val path = Path()
            val steps = petals * 8
            for (i in 0..steps) {
                val theta = (i.toDouble() / steps) * 2.0 * PI
                val r = inner + (outer - inner) * ((cos(petals * theta) + 1.0) / 2.0)
                val x = cx + (cos(theta) * r).toFloat()
                val y = cy + (sin(theta) * r).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color = ElectricLime)
        }
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
            color = InkBlack
        )
    }
}

/**
 * Renders a crisp athletic QR code matrix from a secure opaque backend pass token
 * (never embedding private customer PII like phone/email/address).
 */
@Composable
fun MuscleTonikQrCanvas(
    opaqueToken: String,
    nonce: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val gridCount = 21
        val padding = size.minDimension * 0.07f
        val drawArea = size.minDimension - padding * 2f
        val cell = drawArea / gridCount
        val darkInk = InkBlack

        fun isFinderZone(r: Int, c: Int): Boolean {
            val topLeft = r < 7 && c < 7
            val topRight = r < 7 && c >= gridCount - 7
            val bottomLeft = r >= gridCount - 7 && c < 7
            val centerLogo = r in 7..13 && c in 7..13
            return topLeft || topRight || bottomLeft || centerLogo
        }

        val seed = (opaqueToken.hashCode() * 31) + (nonce * 997)
        for (r in 0 until gridCount) {
            for (c in 0 until gridCount) {
                if (isFinderZone(r, c)) continue
                val hash = ((r * 73856093) xor (c * 19349663) xor (seed * 83492791))
                val filled = (hash and 0xFF) % 100 < 52
                if (filled) {
                    val left = padding + c * cell + cell * 0.08f
                    val top = padding + r * cell + cell * 0.08f
                    drawRoundRect(
                        color = darkInk,
                        topLeft = Offset(left, top),
                        size = Size(cell * 0.84f, cell * 0.84f),
                        cornerRadius = CornerRadius(cell * 0.28f, cell * 0.28f)
                    )
                }
            }
        }

        fun drawFinder(startRow: Int, startCol: Int) {
            val x = padding + startCol * cell
            val y = padding + startRow * cell
            val outerSize = cell * 6.4f
            drawRoundRect(
                color = darkInk,
                topLeft = Offset(x, y),
                size = Size(outerSize, outerSize),
                cornerRadius = CornerRadius(cell * 1.4f, cell * 1.4f),
                style = Stroke(width = cell * 0.92f)
            )
            val innerMargin = cell * 1.65f
            val innerSize = outerSize - innerMargin * 2f
            drawRoundRect(
                color = ElectricLime,
                topLeft = Offset(x + innerMargin, y + innerMargin),
                size = Size(innerSize, innerSize),
                cornerRadius = CornerRadius(cell * 0.95f, cell * 0.95f)
            )
        }

        drawFinder(0, 0)
        drawFinder(0, gridCount - 7)
        drawFinder(gridCount - 7, 0)

        val badgeSize = cell * 5.4f
        val bx = (size.width - badgeSize) / 2f
        val by = (size.height - badgeSize) / 2f
        drawRoundRect(
            color = DeepCharcoal,
            topLeft = Offset(bx, by),
            size = Size(badgeSize, badgeSize),
            cornerRadius = CornerRadius(cell * 1.2f, cell * 1.2f)
        )

        val mPath = Path().apply {
            val mx = bx + badgeSize * 0.23f
            val myBottom = by + badgeSize * 0.72f
            val myTop = by + badgeSize * 0.30f
            val mw = badgeSize * 0.54f
            moveTo(mx, myBottom)
            lineTo(mx, myTop)
            lineTo(mx + mw * 0.5f, by + badgeSize * 0.56f)
            lineTo(mx + mw, myTop)
            lineTo(mx + mw, myBottom)
        }
        drawPath(
            path = mPath,
            color = ElectricLime,
            style = Stroke(
                width = cell * 0.72f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
