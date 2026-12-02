package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.HeroBannerOffer
import com.example.data.MuscleTonikCatalog
import com.example.data.Product
import com.example.data.SortOption
import com.example.data.SupplementCategory
import com.example.data.TrainingGoal
import com.example.data.formatInr
import com.example.ui.FilterState
import com.example.ui.MuscleTonikUiState
import com.example.ui.components.ProductCardSkeleton
import com.example.ui.components.ProductRemoteOrLocalImage
import com.example.ui.components.StorefrontProductCard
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
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: MuscleTonikUiState,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onCloseSearch: () -> Unit,
    onSelectCategory: (SupplementCategory) -> Unit,
    onSelectGoal: (TrainingGoal?) -> Unit,
    onSelectBrand: (String?) -> Unit,
    onUpdateFilter: (FilterState) -> Unit,
    onResetFilters: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    onOpenTrackOrders: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showFilterSheet by remember { mutableStateOf(false) }
    var showAllCategories by remember { mutableStateOf(false) }

    val specialOffers = remember(uiState.allProducts) {
        uiState.allProducts.filter { it.isLaunchingOffer }.ifEmpty { uiState.allProducts.take(4) }
    }
    val trendingProducts = remember(uiState.allProducts) {
        uiState.allProducts.filter { it.isTrending }.ifEmpty { uiState.allProducts.take(5) }
    }
    val specialOfferRows = remember(specialOffers) { specialOffers.chunked(2) }
    val filteredRows = remember(uiState.filteredProducts) { uiState.filteredProducts.chunked(2) }

    val hasActiveSearchOrFilter = uiState.isSearchActive ||
        uiState.searchQuery.isNotBlank() ||
        uiState.selectedCategory != SupplementCategory.ALL ||
        uiState.filterState.hasActiveFilters

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(DeepCharcoal)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_screen"),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Search Discovery Panel (active when user taps Search icon)
            item {
                AnimatedVisibility(
                    visible = uiState.isSearchActive,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    SearchDiscoveryPanel(
                        query = uiState.searchQuery,
                        recentSearches = uiState.recentSearches,
                        hasActiveFilters = uiState.filterState.hasActiveFilters,
                        onQueryChange = onSearchQueryChange,
                        onSubmitSearch = onSubmitSearch,
                        onClearRecent = onClearRecentSearches,
                        onCloseSearch = onCloseSearch,
                        onOpenFilters = { showFilterSheet = true }
                    )
                }
            }

            if (!hasActiveSearchOrFilter) {
                // Brand Flagship Identity Strip
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MUSCLE TONIK",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 2.sp
                                ),
                                color = ElectricLime
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = DarkGraphite,
                                border = BorderStroke(1.dp, GraphiteBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (uiState.isVpsCatalogLive) FreshGreen else ElectricLime)
                                    )
                                    Text(
                                        text = if (uiState.isVpsCatalogLive) "Live API Synced" else "muscletonik.com",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CoolGrey
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.5).sp
                            ),
                            color = PureWhite
                        )
                    }
                }

                // Hero Promotional Carousel (5 Auto-Advancing Campaigns)
                item {
                    HeroPromotionalCarousel(
                        banners = uiState.heroBanners,
                        onBannerClick = { banner ->
                            if (banner.linkedProductId != null) {
                                onOpenProduct(banner.linkedProductId)
                            } else if (banner.linkedCategory != null) {
                                onSelectCategory(banner.linkedCategory)
                            }
                        }
                    )
                }

                // SPECIAL FITNESS OFFERS (2-column dark-graphite product grid)
                item {
                    SectionHeadingBlock(
                        eyebrow = "LAUNCHING CAMPAIGN",
                        title = stringResource(R.string.section_special_offers),
                        subtitle = stringResource(R.string.section_special_offers_sub),
                        actionLabel = stringResource(R.string.view_all_products),
                        onActionClick = {
                            scope.launch { listState.animateScrollToItem(index = 9) }
                        }
                    )
                }

                if (uiState.isCatalogLoading && uiState.allProducts.isEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProductCardSkeleton(modifier = Modifier.weight(1f))
                            ProductCardSkeleton(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    items(specialOfferRows) { rowProducts ->
                        ProductGridRow(
                            products = rowProducts,
                            favoriteIds = uiState.favoriteIds,
                            onOpenProduct = onOpenProduct,
                            onToggleFavorite = onToggleFavorite,
                            onAddToCart = onAddToCart
                        )
                    }
                }

                // TRENDING RIGHT NOW (Horizontal Large Cards)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeadingBlock(
                            eyebrow = "ATHLETE FAVORITES",
                            title = stringResource(R.string.section_trending),
                            subtitle = "High-demand sports nutrition staples",
                            leadingIcon = Icons.Outlined.TrendingUp
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(trendingProducts, key = { "trending_${it.id}" }) { product ->
                                TrendingProductCard(
                                    product = product,
                                    isFavorite = product.id in uiState.favoriteIds,
                                    onCardClick = { onOpenProduct(product.id) },
                                    onToggleFavorite = { onToggleFavorite(product.id) },
                                    onAddToCart = { onAddToCart(product) }
                                )
                            }
                        }
                    }
                }

                // SHOP BY FITNESS GOALS (7 Visual Athletic Tiles)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeadingBlock(
                            eyebrow = "GOAL-DRIVEN STACKS",
                            title = stringResource(R.string.section_goals),
                            subtitle = "Choose your target — filter authentic stacks instantly",
                            leadingIcon = Icons.Outlined.Bolt
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(TrainingGoal.entries) { goal ->
                                val selected = uiState.filterState.selectedGoal == goal
                                FitnessGoalCard(
                                    goal = goal,
                                    selected = selected,
                                    onClick = { onSelectGoal(goal) }
                                )
                            }
                        }
                    }
                }

                // EXPLORE CATEGORIES (Full 19-category catalog)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeadingBlock(
                            eyebrow = "COMPLETE CATALOG",
                            title = stringResource(R.string.section_categories),
                            subtitle = "19 sports nutrition & wellness categories",
                            actionLabel = if (showAllCategories) "Show Less" else "All 19",
                            onActionClick = { showAllCategories = !showAllCategories }
                        )

                        val categories = SupplementCategory.entries.filter { it != SupplementCategory.ALL }
                        if (showAllCategories) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                categories.forEach { category ->
                                    CategoryTilePill(
                                        category = category,
                                        selected = uiState.selectedCategory == category,
                                        onClick = { onSelectCategory(category) }
                                    )
                                }
                            }
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(categories) { category ->
                                    CategoryTilePill(
                                        category = category,
                                        selected = uiState.selectedCategory == category,
                                        onClick = { onSelectCategory(category) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Authorized Brands Strip
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "VERIFIED BRANDS",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = PureWhite
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Verified,
                                    contentDescription = null,
                                    tint = FreshGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Authentic Seals",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = FreshGreen
                                )
                            }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(MuscleTonikCatalog.featuredBrands) { brand ->
                                val selected = uiState.filterState.selectedBrand == brand
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) ElectricLime else DarkGraphite,
                                    border = BorderStroke(1.dp, if (selected) ElectricLime else GraphiteBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectBrand(if (selected) null else brand) }
                                ) {
                                    Text(
                                        text = brand,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) InkBlack else PureWhite,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // All Supplements / Filtered Catalog Header
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasActiveSearchOrFilter) "FILTERED SUPPLEMENTS" else "ALL SUPPLEMENTS",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                color = PureWhite
                            )
                            Text(
                                text = "${uiState.filteredProducts.size} products available",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (hasActiveSearchOrFilter) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ElevatedGraphite,
                                    border = BorderStroke(1.dp, GraphiteBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onResetFilters)
                                ) {
                                    Text(
                                        text = "Reset",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ElectricLime,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (uiState.filterState.hasActiveFilters) ElectricLime else DarkGraphite,
                                border = BorderStroke(
                                    1.dp,
                                    if (uiState.filterState.hasActiveFilters) ElectricLime else GraphiteBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showFilterSheet = true }
                                    .testTag("open_filter_sheet_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FilterList,
                                        contentDescription = stringResource(R.string.cd_filter),
                                        tint = if (uiState.filterState.hasActiveFilters) InkBlack else PureWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Filter",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (uiState.filterState.hasActiveFilters) InkBlack else PureWhite
                                    )
                                }
                            }
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(SupplementCategory.entries) { category ->
                            val isSelected = uiState.selectedCategory == category
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) ElectricLime else DarkGraphite,
                                border = BorderStroke(1.dp, if (isSelected) ElectricLime else GraphiteBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSelectCategory(category) }
                                    .testTag("chip_${category.name.lowercase()}")
                            ) {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium
                                    ),
                                    color = if (isSelected) InkBlack else CoolGrey,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Product Grid Results
            if (uiState.filteredProducts.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DarkGraphite,
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.catalog_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Text(
                                text = stringResource(R.string.catalog_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoolGrey,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onResetFilters,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    stringResource(R.string.catalog_reset_filters),
                                    color = InkBlack,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            } else {
                items(filteredRows) { rowProducts ->
                    ProductGridRow(
                        products = rowProducts,
                        favoriteIds = uiState.favoriteIds,
                        onOpenProduct = onOpenProduct,
                        onToggleFavorite = onToggleFavorite,
                        onAddToCart = onAddToCart
                    )
                }
            }

            // Trust & Authenticity Section: YOUR FITNESS. YOUR TRUST.
            item {
                TrustAuthenticityBanner(onTrackOrders = onOpenTrackOrders)
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = DarkGraphite,
            contentColor = PureWhite
        ) {
            StorefrontFilterSheet(
                filterState = uiState.filterState,
                onApply = {
                    onUpdateFilter(it)
                    showFilterSheet = false
                },
                onReset = {
                    onResetFilters()
                    showFilterSheet = false
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchDiscoveryPanel(
    query: String,
    recentSearches: List<String>,
    hasActiveFilters: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onClearRecent: () -> Unit,
    onCloseSearch: () -> Unit,
    onOpenFilters: () -> Unit
) {
    Surface(
        color = DarkGraphite,
        border = BorderStroke(1.dp, GraphiteBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DeepCharcoal,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = ElectricLime,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.catalog_search_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedGrey,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(query) }),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = PureWhite),
                                cursorBrush = SolidColor(ElectricLime),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("catalog_search_input")
                            )
                        }
                        IconButton(
                            onClick = onCloseSearch,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close search",
                                tint = CoolGrey,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasActiveFilters) ElectricLime else ElevatedGraphite,
                    border = BorderStroke(1.dp, if (hasActiveFilters) ElectricLime else GraphiteBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenFilters)
                        .testTag("catalog_filter_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.FilterList,
                            contentDescription = stringResource(R.string.cd_filter),
                            tint = if (hasActiveFilters) InkBlack else PureWhite
                        )
                    }
                }
            }

            if (recentSearches.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = CoolGrey,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Recent Searches",
                                style = MaterialTheme.typography.labelMedium,
                                color = CoolGrey
                            )
                        }
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricLime,
                            modifier = Modifier.clickable(onClick = onClearRecent)
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        recentSearches.forEach { term ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ElevatedGraphite,
                                border = BorderStroke(1.dp, GraphiteBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSubmitSearch(term) }
                            ) {
                                Text(
                                    text = term,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Popular Searches",
                    style = MaterialTheme.typography.labelMedium,
                    color = CoolGrey
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MuscleTonikCatalog.popularSearches.forEach { term ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ElectricLimeContainer,
                            border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSubmitSearch(term) }
                        ) {
                            Text(
                                text = term,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ElectricLime,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPromotionalCarousel(
    banners: List<HeroBannerOffer>,
    onBannerClick: (HeroBannerOffer) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { banners.size })
    val scope = rememberCoroutineScope()

    // Smooth automatic campaign rotation
    LaunchedEffect(pagerState.currentPage, banners.size) {
        delay(5000L)
        if (banners.size > 1) {
            val next = (pagerState.currentPage + 1) % banners.size
            pagerState.animateScrollToPage(next)
        }
    }

    // Subtle animated atmospheric lime glow
    val glowTransition = rememberInfiniteTransition(label = "hero_glow")
    val glowShift by glowTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_glow_shift"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .height(242.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, GraphiteBorder, RoundedCornerShape(24.dp))
                .background(DarkGraphite)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val banner = banners[page]
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onBannerClick(banner) }
                        .testTag("hero_banner_${banner.id}")
                ) {
                    // Deep athletic backdrop with subtle dynamic radial Electric Lime aura
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFF1E1E22), Color(0xFF131316), Color(0xFF0C0C0E))
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    ElectricLime.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * glowShift, size.height * 0.22f),
                                radius = size.minDimension * 0.85f
                            ),
                            radius = size.minDimension * 0.85f,
                            center = Offset(size.width * glowShift, size.height * 0.22f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1.15f),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = DiscountOrange
                            ) {
                                Text(
                                    text = banner.badgeText,
                                    color = PureWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            Text(
                                text = banner.headline,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 26.sp,
                                    letterSpacing = (-0.5).sp
                                ),
                                color = PureWhite,
                                maxLines = 2
                            )

                            Text(
                                text = banner.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ElectricLime,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onBannerClick(banner) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = banner.ctaLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                        color = InkBlack
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = null,
                                        tint = InkBlack,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Right Studio Product Showcase Frame
                        Box(
                            modifier = Modifier
                                .size(134.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, ElectricLime.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                .background(ElevatedGraphite)
                        ) {
                            ProductRemoteOrLocalImage(
                                imageUrl = banner.imageUrl,
                                fallbackResId = banner.imageResId,
                                contentDescription = banner.headline,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = DeepCharcoal.copy(alpha = 0.88f),
                                border = BorderStroke(1.dp, ElectricLime.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = banner.priceHighlight,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = ElectricLime,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Minimal translucent swipe controls
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(DeepCharcoal.copy(alpha = 0.72f))
                            .border(1.dp, GraphiteBorder, CircleShape)
                            .clickable {
                                val prev = (pagerState.currentPage - 1 + banners.size) % banners.size
                                scope.launch { pagerState.animateScrollToPage(prev) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Previous slide",
                            tint = PureWhite,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(DeepCharcoal.copy(alpha = 0.72f))
                            .border(1.dp, GraphiteBorder, CircleShape)
                            .clickable {
                                val next = (pagerState.currentPage + 1) % banners.size
                                scope.launch { pagerState.animateScrollToPage(next) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Next slide",
                            tint = ElectricLime,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

        // Animated Lime Pill Indicators
        Row(
            modifier = Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(banners.size) { index ->
                val isCurrent = pagerState.currentPage == index
                val indicatorWidth by animateDpAsState(
                    targetValue = if (isCurrent) 30.dp else 7.dp,
                    animationSpec = tween(220),
                    label = "carousel_dot_width"
                )
                Box(
                    modifier = Modifier
                        .height(7.dp)
                        .width(indicatorWidth)
                        .clip(RoundedCornerShape(50))
                        .background(if (isCurrent) ElectricLime else GraphiteBorder)
                )
            }
        }
    }
}

@Composable
private fun SectionHeadingBlock(
    eyebrow: String,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(ElectricLime)
                )
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = ElectricLime,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp
                    ),
                    color = ElectricLime
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.4).sp
                ),
                color = PureWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CoolGrey
            )
        }

        if (actionLabel != null && onActionClick != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("section_action_${title.lowercase().replace(" ", "_")}")
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = ElectricLime
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = ElectricLime,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun FitnessGoalCard(
    goal: TrainingGoal,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DarkGraphite,
        border = BorderStroke(1.5.dp, if (selected) ElectricLime else GraphiteBorder),
        modifier = Modifier
            .width(156.dp)
            .height(126.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("goal_${goal.name.lowercase()}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = goal.imageResId),
                contentDescription = goal.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                DeepCharcoal.copy(alpha = 0.25f),
                                DeepCharcoal.copy(alpha = 0.92f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = goal.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = if (selected) ElectricLime else PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = goal.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGrey,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CategoryTilePill(
    category: SupplementCategory,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) ElectricLime else DarkGraphite,
        border = BorderStroke(1.dp, if (selected) ElectricLime else GraphiteBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("cat_${category.name.lowercase()}")
    ) {
        Text(
            text = category.label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                fontSize = 13.sp
            ),
            color = if (selected) InkBlack else PureWhite,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun TrustAuthenticityBanner(onTrackOrders: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = DarkGraphite,
        border = BorderStroke(1.dp, GraphiteBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "MUSCLE TONIK PROMISE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp
                    ),
                    color = ElectricLime
                )
                Text(
                    text = stringResource(R.string.section_trust_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = PureWhite
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TrustFeatureRow(
                    icon = Icons.Outlined.VerifiedUser,
                    title = "Authentic Products & Verified Brands",
                    subtitle = "Sourced through authorized distribution with seal verification."
                )
                TrustFeatureRow(
                    icon = Icons.Outlined.Lock,
                    title = "Secure Payments",
                    subtitle = "HTTPS-encrypted checkout supporting UPI, cards, net banking & Punjab COD."
                )
                TrustFeatureRow(
                    icon = Icons.Outlined.LocalShipping,
                    title = "Order Tracking",
                    subtitle = "Four-stage order visibility synced directly with muscletonik.com."
                )
                TrustFeatureRow(
                    icon = Icons.Outlined.SupportAgent,
                    title = "Customer Support",
                    subtitle = "Dedicated assistance from Muscle Tonik Jalandhar Hub."
                )
            }

            OutlinedButton(
                onClick = onTrackOrders,
                border = BorderStroke(1.dp, ElectricLime),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text(
                    text = "Track an Existing Order",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ElectricLime
                )
            }
        }
    }
}

@Composable
private fun TrustFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ElectricLimeContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ElectricLime,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = PureWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CoolGrey
            )
        }
    }
}

@Composable
private fun ProductGridRow(
    products: List<Product>,
    favoriteIds: Set<String>,
    onOpenProduct: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (Product) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        products.forEach { product ->
            StorefrontProductCard(
                product = product,
                isFavorite = product.id in favoriteIds,
                onCardClick = { onOpenProduct(product.id) },
                onToggleFavorite = { onToggleFavorite(product.id) },
                onAddToCart = { onAddToCart(product) },
                modifier = Modifier.weight(1f)
            )
        }
        if (products.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun StorefrontFilterSheet(
    filterState: FilterState,
    onApply: (FilterState) -> Unit,
    onReset: () -> Unit
) {
    var draft by remember(filterState) { mutableStateOf(filterState) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Filter & Sort Supplements",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
            color = PureWhite
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Sort by", style = MaterialTheme.typography.labelLarge, color = CoolGrey)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SortOption.entries) { option ->
                    FilterChip(
                        selected = draft.sortOption == option,
                        onClick = { draft = draft.copy(sortOption = option) },
                        label = { Text(option.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricLime,
                            selectedLabelColor = InkBlack,
                            containerColor = ElevatedGraphite,
                            labelColor = PureWhite
                        )
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Max Price", style = MaterialTheme.typography.labelLarge, color = CoolGrey)
                Text(
                    text = if (draft.maxPriceInr >= 12000) "Any" else "Up to ${formatInr(draft.maxPriceInr)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = ElectricLime
                )
            }
            Slider(
                value = draft.maxPriceInr.toFloat(),
                onValueChange = { draft = draft.copy(maxPriceInr = (it.toInt() / 500) * 500) },
                valueRange = 500f..12000f,
                colors = SliderDefaults.colors(
                    thumbColor = ElectricLime,
                    activeTrackColor = ElectricLime,
                    inactiveTrackColor = GraphiteBorder
                )
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Brand", style = MaterialTheme.typography.labelLarge, color = CoolGrey)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = draft.selectedBrand == null,
                        onClick = { draft = draft.copy(selectedBrand = null) },
                        label = { Text("All Brands") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricLime,
                            selectedLabelColor = InkBlack,
                            containerColor = ElevatedGraphite,
                            labelColor = PureWhite
                        )
                    )
                }
                items(MuscleTonikCatalog.featuredBrands) { brand ->
                    FilterChip(
                        selected = draft.selectedBrand == brand,
                        onClick = { draft = draft.copy(selectedBrand = brand) },
                        label = { Text(brand) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricLime,
                            selectedLabelColor = InkBlack,
                            containerColor = ElevatedGraphite,
                            labelColor = PureWhite
                        )
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "In-Stock Only",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite
                )
                Text(
                    text = "Hide unavailable SKUs",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey
                )
            }
            Switch(
                checked = draft.inStockOnly,
                onCheckedChange = { draft = draft.copy(inStockOnly = it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = InkBlack,
                    checkedTrackColor = ElectricLime
                )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Punjab COD Eligible",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite
                )
                Text(
                    text = "Preliminary check for PIN 140xxx–160xxx",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey
                )
            }
            Switch(
                checked = draft.codOnly,
                onCheckedChange = { draft = draft.copy(codOnly = it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = InkBlack,
                    checkedTrackColor = ElectricLime
                )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onReset,
                border = BorderStroke(1.dp, GraphiteBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Reset", color = PureWhite)
            }
            Button(
                onClick = { onApply(draft) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricLime),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1.4f)
                    .height(48.dp)
            ) {
                Text("Apply Filters", color = InkBlack, fontWeight = FontWeight.Black)
            }
        }
    }
}
